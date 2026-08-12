package com.gameway.domain.repository

import com.gameway.domain.model.LeaderboardEntry
import kotlinx.coroutines.flow.Flow

interface LeaderboardRepository {
    suspend fun saveScore(entry: LeaderboardEntry)
    suspend fun getLeaderboard(limit: Int = 10): List<LeaderboardEntry>
    fun observeLeaderboard(limit: Int = 10): Flow<List<LeaderboardEntry>>
    suspend fun getPersonalBest(): LeaderboardEntry?
    fun observePersonalBest(): Flow<LeaderboardEntry?>
    suspend fun updatePlayTime(additionalTime: Long)
    suspend fun incrementDeaths()
    suspend fun incrementDeaths(by: Int)
    suspend fun clearLeaderboard()
}
