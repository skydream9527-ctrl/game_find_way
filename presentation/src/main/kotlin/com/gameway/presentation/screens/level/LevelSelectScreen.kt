package com.gameway.presentation.screens.level

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gameway.domain.model.GameProgress
import com.gameway.domain.repository.GameProgressRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LevelSelectUiState(
    val isLoading: Boolean = true,
    val chapterId: Int = 1,
    val completedLevels: Set<Int> = emptySet(),
    val maxUnlockedLevel: Int = 1
)

class LevelSelectViewModel(
    private val gameProgressRepository: GameProgressRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(LevelSelectUiState())
    val uiState: StateFlow<LevelSelectUiState> = _uiState.asStateFlow()

    fun load(chapterId: Int) {
        viewModelScope.launch {
            val progress = gameProgressRepository.getProgress().getOrDefault(GameProgress())
            val completed = progress.completedLevels[chapterId]?.toSet() ?: emptySet()
            // 第 1 關永遠解鎖；第 K 關解鎖當第 K-1 關已完成。
            // 亦即可玩關卡 = 已完成關卡中最大者 + 1。
            val unlocked = if (completed.isEmpty()) 1 else (completed.max() + 1).coerceIn(1, 10)
            _uiState.value = LevelSelectUiState(
                isLoading = false,
                chapterId = chapterId,
                completedLevels = completed,
                maxUnlockedLevel = unlocked
            )
        }
    }
}

@Composable
fun LevelSelectScreen(
    viewModel: LevelSelectViewModel,
    chapterId: Int,
    onLevelSelected: (Int) -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    androidx.compose.runtime.LaunchedEffect(chapterId) { viewModel.load(chapterId) }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF1A237E)).padding(16.dp)) {
        Text(text = "章节 $chapterId - 选择关卡", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(bottom = 16.dp))

        LazyVerticalGrid(columns = GridCells.Fixed(5), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items((1..10).toList()) { levelNumber ->
                val isCompleted = levelNumber in state.completedLevels
                val isUnlocked = levelNumber <= state.maxUnlockedLevel
                LevelCard(
                    levelNumber = levelNumber,
                    isCompleted = isCompleted,
                    isUnlocked = isUnlocked,
                    onClick = {
                        if (isUnlocked) onLevelSelected(levelNumber)
                    }
                )
            }
        }
    }
}

@Composable
private fun LevelCard(
    levelNumber: Int,
    isCompleted: Boolean,
    isUnlocked: Boolean,
    onClick: () -> Unit
) {
    val bgColor = when {
        isCompleted -> Color(0xFF4CAF50)
        isUnlocked -> Color(0xFF3F51B5)
        else -> Color(0xFF616161)
    }
    val clickModifier = if (isUnlocked) Modifier.clickable(onClick = onClick) else Modifier
    Box(
        modifier = Modifier.fillMaxWidth().height(60.dp)
            .background(bgColor, RoundedCornerShape(8.dp))
            .then(clickModifier).padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        val label = when {
            isCompleted -> "✅ $levelNumber"
            isUnlocked -> "关卡 $levelNumber"
            else -> "🔒"
        }
        Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}
