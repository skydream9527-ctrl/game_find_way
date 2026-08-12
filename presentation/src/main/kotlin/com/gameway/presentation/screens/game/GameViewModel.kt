package com.gameway.presentation.screens.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gameway.domain.engine.GameEngine
import com.gameway.domain.model.Character
import com.gameway.domain.model.CharacterType
import com.gameway.domain.model.GameState
import com.gameway.domain.model.Skin
import com.gameway.domain.repository.SkinRepository
import com.gameway.domain.usecase.GetLevelUseCase
import com.gameway.domain.usecase.SaveProgressUseCase
import com.gameway.domain.usecase.SaveScoreUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class GameUiState(
    val character: Character = Character.createDefault(),
    val gameState: GameState = GameState.Loading,
    val scrollX: Float = 0f,
    val score: Int = 0,
    val chapterId: Int = 1,
    val levelNumber: Int = 1,
    val level: com.gameway.domain.model.Level? = null,
    val animationFrame: Int = 0,
    val boss: com.gameway.domain.model.Boss? = null,
    val projectiles: List<com.gameway.domain.model.Projectile> = emptyList(),
    val survivalTime: Float = 0f,
    val screenShakeIntensity: Float = 0f,
    val equippedSkin: Skin? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)

class GameViewModel(
    private val getLevelUseCase: GetLevelUseCase,
    private val saveProgressUseCase: SaveProgressUseCase,
    private val saveScoreUseCase: SaveScoreUseCase,
    private val skinRepository: SkinRepository,
    private val gameEngine: GameEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var gameLoopActive = false
    private var animationFrame = 0
    private var gameLoopJob: Job? = null

    fun loadLevel(chapterId: Int, levelNumber: Int, characterType: CharacterType) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val level = getLevelUseCase(chapterId, levelNumber)
                val equipped = skinRepository.getEquippedSkin()
                gameEngine.startLevel(
                    newLevel = level,
                    characterType = characterType,
                    bossLevel = level.boss,
                    chapterNum = chapterId,
                    levelNum = levelNumber
                )
                _uiState.value = _uiState.value.copy(
                    chapterId = chapterId,
                    levelNumber = levelNumber,
                    level = level,
                    boss = level.boss,
                    equippedSkin = equipped,
                    gameState = GameState.Countdown,
                    isLoading = false
                )
                startGameLoop()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = "加载关卡失败")
            }
        }
    }

    private fun startGameLoop() {
        gameLoopJob?.cancel()
        gameLoopActive = true

        gameLoopJob = viewModelScope.launch {
            while (gameLoopActive) {
                gameEngine.update()
                animationFrame++
                val state = gameEngine.getGameState()
                _uiState.value = _uiState.value.copy(
                    character = gameEngine.getCharacter(),
                    gameState = state,
                    scrollX = gameEngine.getScrollX(),
                    score = gameEngine.getScore(),
                    animationFrame = animationFrame,
                    boss = gameEngine.getBoss(),
                    projectiles = gameEngine.getProjectiles(),
                    survivalTime = gameEngine.getSurvivalTime(),
                    screenShakeIntensity = gameEngine.getScreenShakeIntensity()
                )

                if (state is GameState.Completed || state is GameState.Failed) {
                    gameLoopActive = false
                    break
                }

                delay(16L)
            }
        }
    }

    fun onTap() { gameEngine.jump() }

    fun restart() {
        gameLoopJob?.cancel()
        gameEngine.restart()
        _uiState.value = _uiState.value.copy(gameState = GameState.Countdown, error = null)
        startGameLoop()
    }

    fun completeLevel() {
        viewModelScope.launch {
            try {
                val state = _uiState.value
                saveProgressUseCase(com.gameway.domain.model.GameProgress(currentChapter = state.chapterId, completedLevels = mapOf(state.chapterId to listOf(state.levelNumber))))
            } catch (e: Exception) {
                // 进度保存失败不影响游戏流程
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        gameLoopActive = false
        gameEngine.release()
    }
}
