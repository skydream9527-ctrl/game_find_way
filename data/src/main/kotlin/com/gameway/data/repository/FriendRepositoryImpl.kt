package com.gameway.data.repository

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import com.gameway.data.local.DataStoreManager.Keys
import com.gameway.data.local.friendDataStore
import com.gameway.domain.model.Friend
import com.gameway.domain.repository.FriendRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class FriendRepositoryImpl(
    private val context: Context
) : FriendRepository {

    private val dataStore: DataStore<Preferences>
        get() = context.friendDataStore

    override suspend fun addFriend(friend: Friend) {
        dataStore.edit { prefs ->
            val current = getFriendList(prefs).toMutableList()
            if (current.none { it.playerId == friend.playerId }) {
                current.add(friend)
                prefs[Keys.FRIENDS] = Json.encodeToString(current)
            }
        }
    }

    override suspend fun removeFriend(friendId: String) {
        dataStore.edit { prefs ->
            val current = getFriendList(prefs).filter { it.id != friendId }
            prefs[Keys.FRIENDS] = Json.encodeToString(current)
        }
    }

    override suspend fun updateFriend(friend: Friend) {
        dataStore.edit { prefs ->
            val current = getFriendList(prefs).toMutableList()
            val index = current.indexOfFirst { it.id == friend.id }
            if (index >= 0) {
                current[index] = friend
                prefs[Keys.FRIENDS] = Json.encodeToString(current)
            }
        }
    }

    override suspend fun getFriends(): List<Friend> {
        return dataStore.data.first().let { getFriendList(it) }
    }

    override fun observeFriends(): Flow<List<Friend>> {
        return dataStore.data.map { getFriendList(it) }
    }

    override suspend fun findFriendByPlayerId(playerId: String): Friend? {
        return getFriends().find { it.playerId == playerId }
    }

    override suspend fun searchFriends(query: String): List<Friend> {
        return getFriends().filter {
            it.playerName.contains(query, ignoreCase = true) ||
            it.playerId.contains(query, ignoreCase = true)
        }
    }

    private fun getFriendList(prefs: Preferences): List<Friend> {
        val json = prefs[Keys.FRIENDS] ?: return emptyList()
        return try {
            Json.decodeFromString(json)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to decode friends list, returning empty", e)
            emptyList()
        }
    }

    private companion object {
        const val TAG = "FriendRepository"
    }
}
