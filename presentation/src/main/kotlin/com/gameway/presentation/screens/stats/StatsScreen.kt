package com.gameway.presentation.screens.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import com.gameway.domain.model.SkillType
import com.gameway.domain.usecase.GetCharacterStatsUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class StatsUiState(
    val isLoading: Boolean = true,
    val health: Int = 3,
    val jumpPower: Float = 1.0f,
    val moveSpeed: Float = 1.0f,
    val totalCompleted: Int = 0,
    val totalCoins: Int = 0,
    val unlockedSkills: Set<SkillType> = emptySet(),
    val error: String? = null
)

class StatsViewModel(
    private val getCharacterStatsUseCase: GetCharacterStatsUseCase,
    private val gameProgressRepository: com.gameway.domain.repository.GameProgressRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(StatsUiState())
    val uiState: StateFlow<StatsUiState> = _uiState.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            try {
                val progress = gameProgressRepository.getProgress().getOrDefault(GameProgress())
                val stats = getCharacterStatsUseCase().getOrDefault(
                    GetCharacterStatsUseCase.statsFor(progress)
                )
                _uiState.value = StatsUiState(
                    isLoading = false,
                    health = stats.health,
                    jumpPower = stats.jumpPower,
                    moveSpeed = stats.moveSpeed,
                    totalCompleted = progress.completedLevels.values.sumOf { it.size },
                    totalCoins = progress.totalCoins,
                    unlockedSkills = stats.unlockedSkills
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = "加载失败")
            }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun StatsScreen(viewModel: StatsViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.isLoading) {
        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF1A237E)), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF1A237E)).padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp)).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(80.dp).background(Color(0xFFE3F2FD), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                Text(text = "🧙", fontSize = 40.sp)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(text = "冒险者", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = "已通关: ${state.totalCompleted} | 金币: ${state.totalCoins}", fontSize = 14.sp, color = Color.White.copy(alpha = 0.8f))
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        // 生命值固定為 3，跳躍力/移動速度成長上限為 1.5
        StatBar("❤️ 生命值", state.health / 6f, Color(0xFFF44336))
        StatBar("🦘 跳跃力", (state.jumpPower - 0.5f) / 1.0f, Color(0xFF2196F3))
        StatBar("🏃 移动速度", (state.moveSpeed - 0.5f) / 1.0f, Color(0xFF4CAF50))

        Spacer(modifier = Modifier.height(24.dp))
        Text(text = "已解锁技能", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(bottom = 12.dp))

        val allSkills = SkillType.values()
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            allSkills.forEach { skill ->
                val unlocked = skill in state.unlockedSkills
                val label = when (skill) {
                    SkillType.DOUBLE_JUMP -> "二段跳"
                    SkillType.TRIPLE_JUMP -> "三段跳"
                    SkillType.JUMP_BOOST_10 -> "跳跃力+10%"
                    SkillType.JUMP_BOOST_20 -> "跳跃力+20%"
                    SkillType.SPEED_BOOST_10 -> "速度+10%"
                }
                Text(
                    text = if (unlocked) "✅ $label" else "🔒 $label",
                    modifier = Modifier
                        .background(
                            if (unlocked) Color(0xFFE8F5E9) else Color(0xFFFFF3E0),
                            RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    color = if (unlocked) Color(0xFF2E7D32) else Color(0xFFE65100),
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth().height(48.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3))) { Text("返回", fontSize = 16.sp) }
    }
}

@Composable
private fun StatBar(label: String, progress: Float, color: Color) {
    val p = progress.coerceIn(0f, 1f)
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Text(text = label, fontSize = 12.sp, color = Color.White.copy(alpha = 0.8f), modifier = Modifier.padding(bottom = 4.dp))
        Box(modifier = Modifier.fillMaxWidth().height(8.dp).background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(4.dp))) {
            Box(modifier = Modifier.fillMaxWidth(p).height(8.dp).background(color, RoundedCornerShape(4.dp)))
        }
    }
}
