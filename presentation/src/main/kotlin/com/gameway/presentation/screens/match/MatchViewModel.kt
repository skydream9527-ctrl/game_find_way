package com.gameway.presentation.screens.match

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gameway.domain.model.Friend
import com.gameway.domain.model.Match
import com.gameway.domain.model.MatchResult
import com.gameway.domain.repository.SettingsRepository
import com.gameway.domain.usecase.AcceptMatchUseCase
import com.gameway.domain.usecase.CreateMatchUseCase
import com.gameway.domain.usecase.GetFriendsUseCase
import com.gameway.domain.usecase.GetLeaderboardUseCase
import com.gameway.domain.usecase.SubmitScoreUseCase
import com.gameway.domain.engine.MatchManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class MatchUiState(
    val pendingMatches: List<Match> = emptyList(),
    val activeMatches: List<Match> = emptyList(),
    val friends: List<Friend> = emptyList(),
    // 由 SettingsRepository 注入的持久化玩家身分；空字串表示尚未載入完成。
    val currentPlayerId: String = "",
    val currentPlayerName: String = "",
    val isLoading: Boolean = false,
    val showCreateDialog: Boolean = false,
    val matchResult: MatchResult? = null,
    val activeMatchId: String? = null,
    val error: String? = null
)

class MatchViewModel(
    private val matchManager: MatchManager,
    private val createMatchUseCase: CreateMatchUseCase,
    private val acceptMatchUseCase: AcceptMatchUseCase,
    private val submitScoreUseCase: SubmitScoreUseCase,
    private val getFriendsUseCase: GetFriendsUseCase,
    private val getLeaderboardUseCase: GetLeaderboardUseCase,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MatchUiState())
    val uiState: StateFlow<MatchUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            // 先載入玩家身分：playerId 首次讀取時由 SettingsRepository 自動生成並持久化。
            // 取代先前硬編碼的 "local_player" / "我"，避免對戰系統無法識別本地玩家。
            settingsRepository.getSettings().getOrNull()?.let { s ->
                _uiState.value = _uiState.value.copy(
                    currentPlayerId = s.playerId,
                    currentPlayerName = s.playerName
                )
            }
            loadMatches()
        }
    }

    fun loadMatches() {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true)
                val pending = matchManager.getPendingMatches(_uiState.value.currentPlayerId)
                val active = matchManager.getActiveMatches()
                val friends = getFriendsUseCase()
                _uiState.value = _uiState.value.copy(
                    pendingMatches = pending,
                    activeMatches = active,
                    friends = friends,
                    isLoading = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = "加载失败")
            }
        }
    }

    fun showCreateDialog() {
        _uiState.value = _uiState.value.copy(showCreateDialog = true)
    }

    fun hideCreateDialog() {
        _uiState.value = _uiState.value.copy(showCreateDialog = false)
    }

    fun createMatch(challengedId: String, challengedName: String, chapter: Int, level: Int) {
        viewModelScope.launch {
            try {
                createMatchUseCase(
                    challengerId = _uiState.value.currentPlayerId,
                    challengerName = _uiState.value.currentPlayerName,
                    challengedId = challengedId,
                    challengedName = challengedName,
                    chapter = chapter,
                    level = level
                )
                hideCreateDialog()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "操作失败")
            }
            loadMatches()
        }
    }

    fun acceptMatch(matchId: String) {
        viewModelScope.launch {
            try {
                acceptMatchUseCase(matchId)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "操作失败")
            }
            loadMatches()
        }
    }

    fun rejectMatch(matchId: String) {
        viewModelScope.launch {
            try {
                acceptMatchUseCase.reject(matchId)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "操作失败")
            }
            loadMatches()
        }
    }

    fun submitScore(matchId: String, score: Int) {
        viewModelScope.launch {
            try {
                val result = submitScoreUseCase(matchId, _uiState.value.currentPlayerId, score)
                _uiState.value = _uiState.value.copy(matchResult = result, activeMatchId = null)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "操作失败")
            }
            loadMatches()
        }
    }

    fun setActiveMatch(matchId: String) {
        _uiState.value = _uiState.value.copy(activeMatchId = matchId)
    }

    fun submitActiveMatchScore(score: Int) {
        val matchId = _uiState.value.activeMatchId ?: return
        submitScore(matchId, score)
    }

    /**
     * 玩家從 Game 畫面通關返回後，用個人最佳成績提交對戰分數。
     * 跨畫面分數回傳需要 SavedStateHandle 重構，先以個人最佳為近似值。
     */
    fun submitActiveMatchWithPersonalBest() {
        val matchId = _uiState.value.activeMatchId ?: return
        viewModelScope.launch {
            try {
                val best = getLeaderboardUseCase.getPersonalBest()
                val score = best?.score ?: 0
                val result = submitScoreUseCase(matchId, _uiState.value.currentPlayerId, score)
                _uiState.value = _uiState.value.copy(matchResult = result, activeMatchId = null)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "操作失败")
            }
            loadMatches()
        }
    }

    fun dismissResult() {
        _uiState.value = _uiState.value.copy(matchResult = null)
    }
}
