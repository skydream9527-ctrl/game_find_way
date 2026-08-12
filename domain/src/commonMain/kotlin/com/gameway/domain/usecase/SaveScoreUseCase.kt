package com.gameway.domain.usecase

import com.gameway.domain.model.LeaderboardEntry
import com.gameway.domain.repository.LeaderboardRepository
import java.util.UUID

class SaveScoreUseCase(
    private val repository: LeaderboardRepository
) {
    suspend operator fun invoke(
        score: Int,
        chapter: Int,
        level: Int,
        playerName: String = "Player",
        sessionPlayTimeMs: Long = 0L,
        sessionDeaths: Int = 0
    ): LeaderboardEntry {
        // 先將本局累積的遊玩時間與死亡次數寫入 prefs，
        // saveScore 內部會把 prefs 中的累積值帶入 entry
        if (sessionPlayTimeMs > 0L) {
            repository.updatePlayTime(sessionPlayTimeMs)
        }
        repeat(sessionDeaths) { repository.incrementDeaths() }

        val entry = LeaderboardEntry(
            id = UUID.randomUUID().toString(),
            playerName = playerName,
            highScore = score,
            highestChapter = chapter,
            highestLevel = level,
            totalPlayTime = sessionPlayTimeMs,
            totalDeaths = sessionDeaths,
            timestamp = System.currentTimeMillis()
        )
        repository.saveScore(entry)
        return entry
    }
}
