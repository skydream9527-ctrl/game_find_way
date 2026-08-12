package com.gameway.domain.usecase

import com.gameway.domain.model.LeaderboardEntry
import com.gameway.domain.repository.LeaderboardRepository
import kotlinx.coroutines.flow.Flow

class GetLeaderboardUseCase(
    private val repository: LeaderboardRepository
) {
    suspend operator fun invoke(limit: Int = 10): List<LeaderboardEntry> {
        return repository.getLeaderboard(limit)
    }

    fun observe(limit: Int = 10): Flow<List<LeaderboardEntry>> {
        return repository.observeLeaderboard(limit)
    }

    suspend fun getPersonalBest(): LeaderboardEntry? {
        return repository.getPersonalBest()
    }

    fun observePersonalBest(): Flow<LeaderboardEntry?> {
        return repository.observePersonalBest()
    }
}
