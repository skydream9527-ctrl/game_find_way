package com.gameway.domain.usecase

import com.gameway.domain.model.LeaderboardEntry
import com.gameway.domain.repository.LeaderboardRepository
import com.gameway.domain.repository.SettingsRepository
import java.util.UUID

class SaveScoreUseCase(
    private val repository: LeaderboardRepository,
    private val settingsRepository: SettingsRepository
) {
    suspend operator fun invoke(
        score: Int,
        chapter: Int,
        level: Int,
        sessionPlayTimeMs: Long = 0L,
        sessionDeaths: Int = 0
    ): LeaderboardEntry {
        // 先將本局累積的遊玩時間與死亡次數寫入 prefs，
        // saveScore 內部會把 prefs 中的累積值帶入 entry
        if (sessionPlayTimeMs > 0L) {
            repository.updatePlayTime(sessionPlayTimeMs)
        }
        if (sessionDeaths > 0) {
            repository.incrementDeaths(sessionDeaths)
        }

        // 從設定檔讀取玩家名稱，避免硬編碼 "Player"
        val playerName = settingsRepository.getSettings().getOrNull()?.playerName ?: "玩家"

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
