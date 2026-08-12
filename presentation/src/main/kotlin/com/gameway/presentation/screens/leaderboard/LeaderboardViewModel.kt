package com.gameway.presentation.screens.leaderboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gameway.domain.model.LeaderboardEntry
import com.gameway.domain.usecase.GetLeaderboardUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class LeaderboardUiState(
    val entries: List<LeaderboardEntry> = emptyList(),
    val personalBest: LeaderboardEntry? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)

class LeaderboardViewModel(
    private val getLeaderboardUseCase: GetLeaderboardUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(LeaderboardUiState())
    val uiState: StateFlow<LeaderboardUiState> = _uiState.asStateFlow()

    init {
        observeLeaderboard()
    }

    private fun observeLeaderboard() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            combine(
                getLeaderboardUseCase.observe(10),
                getLeaderboardUseCase.observePersonalBest()
            ) { entries, personalBest -> entries to personalBest }
                .collect { (entries, personalBest) ->
                    _uiState.value = _uiState.value.copy(
                        entries = entries,
                        personalBest = personalBest,
                        isLoading = false
                    )
                }
        }
    }

    fun loadLeaderboard() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val entries = getLeaderboardUseCase(10)
                val personalBest = getLeaderboardUseCase.getPersonalBest()
                _uiState.value = LeaderboardUiState(
                    entries = entries,
                    personalBest = personalBest,
                    isLoading = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message
                )
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}
