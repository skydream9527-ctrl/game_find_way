package com.gameway.domain.usecase

import com.gameway.domain.model.LeaderboardEntry
import com.gameway.domain.repository.GameSettings
import com.gameway.domain.repository.LeaderboardRepository
import com.gameway.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SaveScoreUseCaseTest {

    @Test
    fun `invoke writes sessionPlayTime and sessionDeaths to repository`() = runBlocking {
        var totalPlayTimeWrites = 0L
        var deathIncrementTotal = 0
        var deathIncrementCalls = 0
        var savedEntry: LeaderboardEntry? = null
        val leaderboardRepo = object : LeaderboardRepository {
            override suspend fun saveScore(entry: LeaderboardEntry) { savedEntry = entry }
            override suspend fun getLeaderboard(limit: Int) = emptyList<LeaderboardEntry>()
            override suspend fun getPersonalBest(): LeaderboardEntry? = null
            override fun observeLeaderboard(limit: Int): Flow<List<LeaderboardEntry>> = flowOf(emptyList())
            override fun observePersonalBest(): Flow<LeaderboardEntry?> = flowOf(null)
            override suspend fun updatePlayTime(additionalTime: Long) { totalPlayTimeWrites += additionalTime }
            override suspend fun incrementDeaths(by: Int) {
                deathIncrementTotal += by
                deathIncrementCalls++
            }
            override suspend fun incrementDeaths() = incrementDeaths(1)
            override suspend fun clearLeaderboard() {}
        }
        val settingsRepo = object : SettingsRepository {
            override suspend fun getSettings() = Result.success(GameSettings(playerName = "測試玩家"))
            override suspend fun saveSettings(settings: GameSettings) = Result.success(Unit)
            override suspend fun updateBgmVolume(volume: Float) = Result.success(Unit)
            override suspend fun updateSfxVolume(volume: Float) = Result.success(Unit)
            override suspend fun updatePlayerName(name: String) = Result.success(Unit)
        }
        val useCase = SaveScoreUseCase(leaderboardRepo, settingsRepo)

        val result = useCase(
            score = 150,
            chapter = 2,
            level = 3,
            sessionPlayTimeMs = 12_000L,
            sessionDeaths = 2
        )

        assertEquals(12_000L, totalPlayTimeWrites, "updatePlayTime 應被呼叫並寫入本局遊玩時間")
        assertEquals(2, deathIncrementTotal, "incrementDeaths 應以單次呼叫累加 sessionDeaths")
        assertEquals(1, deathIncrementCalls, "incrementDeaths 應只被呼叫一次而非逐次累加")
        assertEquals("測試玩家", result.playerName, "playerName 應從 SettingsRepository 讀取而非硬編碼")
        assertEquals(150, result.highScore)
        assertEquals(2, result.highestChapter)
        assertEquals(3, result.highestLevel)
        assertTrue(result.id.isNotBlank(), "應產生非空 id")
        assertTrue(savedEntry != null, "saveScore 應被呼叫")
    }

    @Test
    fun `invoke with zero playTime and zero deaths does not call updatePlayTime or incrementDeaths`() = runBlocking {
        var totalPlayTimeWrites = 0L
        var deathIncrementTotal = 0
        var deathIncrementCalls = 0
        val leaderboardRepo = object : LeaderboardRepository {
            override suspend fun saveScore(entry: LeaderboardEntry) {}
            override suspend fun getLeaderboard(limit: Int) = emptyList<LeaderboardEntry>()
            override suspend fun getPersonalBest(): LeaderboardEntry? = null
            override fun observeLeaderboard(limit: Int): Flow<List<LeaderboardEntry>> = flowOf(emptyList())
            override fun observePersonalBest(): Flow<LeaderboardEntry?> = flowOf(null)
            override suspend fun updatePlayTime(additionalTime: Long) { totalPlayTimeWrites += additionalTime }
            override suspend fun incrementDeaths(by: Int) {
                deathIncrementTotal += by
                deathIncrementCalls++
            }
            override suspend fun incrementDeaths() = incrementDeaths(1)
            override suspend fun clearLeaderboard() {}
        }
        val settingsRepo = object : SettingsRepository {
            override suspend fun getSettings() = Result.success(GameSettings(playerName = "玩家"))
            override suspend fun saveSettings(settings: GameSettings) = Result.success(Unit)
            override suspend fun updateBgmVolume(volume: Float) = Result.success(Unit)
            override suspend fun updateSfxVolume(volume: Float) = Result.success(Unit)
            override suspend fun updatePlayerName(name: String) = Result.success(Unit)
        }
        val useCase = SaveScoreUseCase(leaderboardRepo, settingsRepo)

        useCase(score = 50, chapter = 1, level = 1)

        assertEquals(0L, totalPlayTimeWrites, "sessionPlayTimeMs=0 時不應呼叫 updatePlayTime")
        assertEquals(0, deathIncrementTotal, "sessionDeaths=0 時不應呼叫 incrementDeaths")
        assertEquals(0, deathIncrementCalls, "sessionDeaths=0 時不應呼叫 incrementDeaths")
    }
}
