package com.gameway.domain.usecase

import com.gameway.core.GameConstants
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

        // 完整性校驗：分數必須在合理範圍內，避免異常值（負數、溢出）寫入排行榜
        val sanitizedScore = score.coerceIn(GameConstants.MIN_SCORE, GameConstants.MAX_SCORE_PER_LEVEL)

        val entry = LeaderboardEntry(
            id = UUID.randomUUID().toString(),
            playerName = playerName,
            highScore = sanitizedScore,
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
