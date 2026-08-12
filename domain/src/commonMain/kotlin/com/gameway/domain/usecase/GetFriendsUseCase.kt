package com.gameway.domain.usecase

import com.gameway.domain.model.Friend
import com.gameway.domain.repository.FriendRepository
import kotlinx.coroutines.flow.Flow

class GetFriendsUseCase(
    private val repository: FriendRepository
) {
    suspend operator fun invoke(): List<Friend> {
        return repository.getFriends()
    }

    fun observe(): Flow<List<Friend>> {
        return repository.observeFriends()
    }

    suspend fun search(query: String): List<Friend> {
        return repository.searchFriends(query)
    }
}
