package com.gameway.data.repository

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import com.gameway.core.GameConstants
import com.gameway.data.local.DataStoreManager.Keys
import com.gameway.data.local.leaderboardDataStore
import com.gameway.domain.model.LeaderboardEntry
import com.gameway.domain.repository.LeaderboardRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class LeaderboardRepositoryImpl(
    private val context: Context
) : LeaderboardRepository {

    private val dataStore: DataStore<Preferences>
        get() = context.leaderboardDataStore

    override suspend fun saveScore(entry: LeaderboardEntry) {
        dataStore.edit { prefs ->
            // 完整性校驗：分數必須在合理範圍內（雙重防護，use case 已先校驗）
            val sanitizedScore = entry.highScore.coerceIn(
                GameConstants.MIN_SCORE, GameConstants.MAX_SCORE_PER_LEVEL
            )
            // totalPlayTime/totalDeaths 為跨場次累積統計，從 prefs 帶入 entry，
            // 避免呼叫端傳 0 進來時排行榜顯示永遠為 0
            val accumulatedPlayTime = prefs[Keys.TOTAL_PLAY_TIME] ?: 0L
            val accumulatedDeaths = prefs[Keys.TOTAL_DEATHS] ?: 0
            val entryWithAccumulated = entry.copy(
                highScore = sanitizedScore,
                totalPlayTime = accumulatedPlayTime,
                totalDeaths = accumulatedDeaths
            )

            val currentEntries = getLeaderboardFromPrefs(prefs).toMutableList()
            currentEntries.add(entryWithAccumulated)
            currentEntries.sortByDescending { it.highScore }
            val top10 = currentEntries.take(10)

            prefs[Keys.LEADERBOARD] = Json.encodeToString(top10)

            val currentBest = getPersonalBestFromPrefs(prefs)
            if (currentBest == null || entryWithAccumulated.highScore > currentBest.highScore) {
                prefs[Keys.PERSONAL_BEST] = Json.encodeToString(entryWithAccumulated)
            }

            if (entryWithAccumulated.highestChapter > (prefs[Keys.HIGHEST_CHAPTER] ?: 0)) {
                prefs[Keys.HIGHEST_CHAPTER] = entryWithAccumulated.highestChapter
            }
            if (entryWithAccumulated.highestLevel > (prefs[Keys.HIGHEST_LEVEL] ?: 0)) {
                prefs[Keys.HIGHEST_LEVEL] = entryWithAccumulated.highestLevel
            }
        }
    }

    override suspend fun getLeaderboard(limit: Int): List<LeaderboardEntry> {
        return dataStore.data.first().let { prefs ->
            getLeaderboardFromPrefs(prefs).take(limit)
        }
    }

    override suspend fun getPersonalBest(): LeaderboardEntry? {
        return dataStore.data.first().let { prefs ->
            getPersonalBestFromPrefs(prefs)
        }
    }

    override fun observeLeaderboard(limit: Int): Flow<List<LeaderboardEntry>> {
        return dataStore.data.map { prefs ->
            getLeaderboardFromPrefs(prefs).take(limit)
        }
    }

    override fun observePersonalBest(): Flow<LeaderboardEntry?> {
        return dataStore.data.map { prefs ->
            getPersonalBestFromPrefs(prefs)
        }
    }

    override suspend fun updatePlayTime(additionalTime: Long) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.TOTAL_PLAY_TIME] ?: 0L
            prefs[Keys.TOTAL_PLAY_TIME] = current + additionalTime
        }
    }

    override suspend fun incrementDeaths(by: Int) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.TOTAL_DEATHS] ?: 0
            // 防止呼叫端誤傳負數導致累積死亡數被減少
            prefs[Keys.TOTAL_DEATHS] = current + by.coerceAtLeast(0)
        }
    }

    override suspend fun incrementDeaths() = incrementDeaths(1)

    override suspend fun clearLeaderboard() {
        dataStore.edit { it.clear() }
    }

    private fun getLeaderboardFromPrefs(prefs: Preferences): List<LeaderboardEntry> {
        val json = prefs[Keys.LEADERBOARD] ?: return emptyList()
        return try {
            Json.decodeFromString(json)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to decode leaderboard entries, returning empty", e)
            emptyList()
        }
    }

    private fun getPersonalBestFromPrefs(prefs: Preferences): LeaderboardEntry? {
        val json = prefs[Keys.PERSONAL_BEST] ?: return null
        return try {
            Json.decodeFromString(json)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to decode personal best, returning null", e)
            null
        }
    }

    private companion object {
        const val TAG = "LeaderboardRepository"
    }
}
