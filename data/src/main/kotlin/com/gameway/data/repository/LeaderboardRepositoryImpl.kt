package com.gameway.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.gameway.domain.model.LeaderboardEntry
import com.gameway.domain.repository.LeaderboardRepository
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.leaderboardDataStore: DataStore<Preferences> by preferencesDataStore(name = "leaderboard")

class LeaderboardRepositoryImpl(
    private val context: Context
) : LeaderboardRepository {

    private object Keys {
        val LEADERBOARD = stringPreferencesKey("leaderboard_entries")
        val PERSONAL_BEST = stringPreferencesKey("personal_best")
        val TOTAL_PLAY_TIME = longPreferencesKey("total_play_time")
        val TOTAL_DEATHS = intPreferencesKey("total_deaths")
        val HIGHEST_CHAPTER = intPreferencesKey("highest_chapter")
        val HIGHEST_LEVEL = intPreferencesKey("highest_level")
    }

    private val dataStore: DataStore<Preferences>
        get() = context.leaderboardDataStore

    override suspend fun saveScore(entry: LeaderboardEntry) {
        dataStore.edit { prefs ->
            // totalPlayTime/totalDeaths 為跨場次累積統計，從 prefs 帶入 entry，
            // 避免呼叫端傳 0 進來時排行榜顯示永遠為 0
            val accumulatedPlayTime = prefs[Keys.TOTAL_PLAY_TIME] ?: 0L
            val accumulatedDeaths = prefs[Keys.TOTAL_DEATHS] ?: 0
            val entryWithAccumulated = entry.copy(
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

    override suspend fun updatePlayTime(additionalTime: Long) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.TOTAL_PLAY_TIME] ?: 0L
            prefs[Keys.TOTAL_PLAY_TIME] = current + additionalTime
        }
    }

    override suspend fun incrementDeaths(by: Int) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.TOTAL_DEATHS] ?: 0
            prefs[Keys.TOTAL_DEATHS] = current + by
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
            emptyList()
        }
    }

    private fun getPersonalBestFromPrefs(prefs: Preferences): LeaderboardEntry? {
        val json = prefs[Keys.PERSONAL_BEST] ?: return null
        return try {
            Json.decodeFromString(json)
        } catch (e: Exception) {
            null
        }
    }
}
