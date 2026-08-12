package com.gameway.domain.repository

data class GameSettings(
    val bgmVolume: Float = 0.8f,
    val sfxVolume: Float = 0.8f,
    val vibrate: Boolean = true,
    val language: String = "zh",
    val playerName: String = "玩家"
)

interface SettingsRepository {
    suspend fun getSettings(): Result<GameSettings>
    suspend fun saveSettings(settings: GameSettings): Result<Unit>
    suspend fun updateBgmVolume(volume: Float): Result<Unit>
    suspend fun updateSfxVolume(volume: Float): Result<Unit>
    suspend fun updatePlayerName(name: String): Result<Unit>
}