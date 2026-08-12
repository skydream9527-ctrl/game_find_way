package com.gameway.presentation.screens.friend

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gameway.domain.model.Friend
import com.gameway.domain.model.LeaderboardEntry
import com.gameway.domain.usecase.AddFriendUseCase
import com.gameway.domain.usecase.GetFriendsUseCase
import com.gameway.domain.usecase.GetLeaderboardUseCase
import com.gameway.domain.usecase.RemoveFriendUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class FriendUiState(
    val friends: List<Friend> = emptyList(),
    val isLoading: Boolean = false,
    val showAddDialog: Boolean = false,
    val leaderboardEntries: List<LeaderboardEntry> = emptyList(),
    val error: String? = null
)

class FriendViewModel(
    private val getFriendsUseCase: GetFriendsUseCase,
    private val addFriendUseCase: AddFriendUseCase,
    private val removeFriendUseCase: RemoveFriendUseCase,
    private val getLeaderboardUseCase: GetLeaderboardUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(FriendUiState())
    val uiState: StateFlow<FriendUiState> = _uiState.asStateFlow()

    init {
        observeFriends()
        loadLeaderboard()
    }

    private fun observeFriends() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            getFriendsUseCase.observe().collect { friends ->
                _uiState.value = _uiState.value.copy(
                    friends = friends,
                    isLoading = false
                )
            }
        }
    }

    private fun loadLeaderboard() {
        viewModelScope.launch {
            try {
                val leaderboard = getLeaderboardUseCase(20)
                _uiState.value = _uiState.value.copy(leaderboardEntries = leaderboard)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "加载失败")
            }
        }
    }

    fun loadFriends() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val friends = getFriendsUseCase()
                val leaderboard = getLeaderboardUseCase(20)
                _uiState.value = FriendUiState(
                    friends = friends,
                    leaderboardEntries = leaderboard,
                    isLoading = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = "加载失败")
            }
        }
    }

    fun showAddDialog() {
        _uiState.value = _uiState.value.copy(showAddDialog = true)
    }

    fun hideAddDialog() {
        _uiState.value = _uiState.value.copy(showAddDialog = false)
    }

    fun addFriend(playerName: String, playerId: String, note: String = "") {
        viewModelScope.launch {
            try {
                addFriendUseCase(playerName = playerName, playerId = playerId, note = note)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "操作失败")
            }
            loadFriends()
            hideAddDialog()
        }
    }

    fun addFriendFromLeaderboard(entry: LeaderboardEntry) {
        viewModelScope.launch {
            try {
                addFriendUseCase(
                    playerName = entry.playerName,
                    playerId = entry.id,
                    highScore = entry.highScore,
                    highestChapter = entry.highestChapter,
                    highestLevel = entry.highestLevel
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "操作失败")
            }
            loadFriends()
        }
    }

    fun removeFriend(friendId: String) {
        viewModelScope.launch {
            try {
                removeFriendUseCase(friendId)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "操作失败")
            }
            loadFriends()
        }
    }
}
