package com.gameway.presentation.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.gameway.domain.repository.GameSettings
import com.gameway.domain.repository.SettingsRepository
import com.gameway.core.GameConstants
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SettingsUiState(
    val isLoading: Boolean = true,
    val bgmVolume: Float = 0.8f,
    val sfxVolume: Float = 0.8f,
    val vibrate: Boolean = true,
    val language: String = "zh",
    val playerName: String = "玩家"
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            val s = settingsRepository.getSettings().getOrDefault(GameSettings())
            _uiState.value = SettingsUiState(
                isLoading = false,
                bgmVolume = s.bgmVolume,
                sfxVolume = s.sfxVolume,
                vibrate = s.vibrate,
                language = s.language,
                playerName = s.playerName
            )
        }
    }

    fun setBgmVolume(v: Float) {
        _uiState.value = _uiState.value.copy(bgmVolume = v)
    }

    fun saveBgmVolume(v: Float) {
        viewModelScope.launch { settingsRepository.updateBgmVolume(v) }
    }

    fun setSfxVolume(v: Float) {
        _uiState.value = _uiState.value.copy(sfxVolume = v)
    }

    fun saveSfxVolume(v: Float) {
        viewModelScope.launch { settingsRepository.updateSfxVolume(v) }
    }

    fun setVibrate(v: Boolean) {
        _uiState.value = _uiState.value.copy(vibrate = v)
        viewModelScope.launch {
            settingsRepository.saveSettings(
                GameSettings(
                    bgmVolume = _uiState.value.bgmVolume,
                    sfxVolume = _uiState.value.sfxVolume,
                    vibrate = v,
                    language = _uiState.value.language,
                    playerName = _uiState.value.playerName
                )
            )
        }
    }

    fun setPlayerName(v: String) {
        _uiState.value = _uiState.value.copy(playerName = v)
    }

    fun savePlayerName() {
        viewModelScope.launch { settingsRepository.updatePlayerName(_uiState.value.playerName) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.bgmVolume) {
        delay(500)
        viewModel.saveBgmVolume(state.bgmVolume)
    }
    LaunchedEffect(state.sfxVolume) {
        delay(500)
        viewModel.saveSfxVolume(state.sfxVolume)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("设置") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            SettingSlider(
                label = "🎵 音乐音量",
                value = state.bgmVolume,
                onValueChange = viewModel::setBgmVolume
            )
            SettingSlider(
                label = "🔊 音效音量",
                value = state.sfxVolume,
                onValueChange = viewModel::setSfxVolume
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF5F5F5), RoundedCornerShape(12.dp))
                    .padding(16.dp)
            ) {
                Text("昵称", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = state.playerName,
                    onValueChange = { input ->
                        if (input.length <= GameConstants.PLAYER_NAME_MAX_LENGTH) {
                            viewModel.setPlayerName(input)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("输入昵称") },
                    supportingText = { Text("${state.playerName.length}/${GameConstants.PLAYER_NAME_MAX_LENGTH}") }
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = viewModel::savePlayerName,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3))
                ) { Text("保存昵称") }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF5F5F5), RoundedCornerShape(12.dp))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("震动反馈", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Switch(checked = state.vibrate, onCheckedChange = viewModel::setVibrate)
            }

            Spacer(modifier = Modifier.weight(1f))
            Button(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3))
            ) { Text("完成", fontSize = 16.sp) }
        }
    }
}

@Composable
private fun SettingSlider(label: String, value: Float, onValueChange: (Float) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFF5F5F5), RoundedCornerShape(12.dp))
            .padding(16.dp)
    ) {
        Text("$label: ${(value * 100).toInt()}%", fontSize = 16.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(8.dp))
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..1f
        )
    }
}
