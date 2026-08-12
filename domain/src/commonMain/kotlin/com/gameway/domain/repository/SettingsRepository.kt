package com.gameway.domain.repository

data class GameSettings(
    val bgmVolume: Float = 0.8f,
    val sfxVolume: Float = 0.8f,
    val vibrate: Boolean = true,
    val language: String = "zh",
    val playerName: String = "玩家",
    // 玩家唯一識別：由 SettingsRepository 首次讀取時自動生成並持久化，
    // 不會透過 saveSettings 覆寫。對戰系統依賴此 ID 識別本地玩家。
    val playerId: String = ""
)

interface SettingsRepository {
    suspend fun getSettings(): Result<GameSettings>
    suspend fun saveSettings(settings: GameSettings): Result<Unit>
    suspend fun updateBgmVolume(volume: Float): Result<Unit>
    suspend fun updateSfxVolume(volume: Float): Result<Unit>
    suspend fun updatePlayerName(name: String): Result<Unit>
}