package com.gameway.data.repository

import com.gameway.core.GameConstants
import com.gameway.data.local.DataStoreManager
import com.gameway.data.local.DataStoreManager.Keys
import com.gameway.domain.repository.GameSettings
import com.gameway.domain.repository.SettingsRepository
import java.util.UUID

class SettingsRepositoryImpl(private val dataStoreManager: DataStoreManager) : SettingsRepository {

    override suspend fun getSettings(): Result<GameSettings> = runCatching {
        // 首次讀取時自動生成 playerId 並持久化，確保對戰系統有穩定的本地玩家識別。
        var playerId = dataStoreManager.getOnce(Keys.PLAYER_ID, "")
        if (playerId.isEmpty()) {
            playerId = UUID.randomUUID().toString()
            dataStoreManager.save(Keys.PLAYER_ID, playerId)
        }
        GameSettings(
            bgmVolume = dataStoreManager.getOnce(Keys.BGM_VOLUME, 0.8f),
            sfxVolume = dataStoreManager.getOnce(Keys.SFX_VOLUME, 0.8f),
            vibrate = dataStoreManager.getOnce(Keys.VIBRATE, true),
            language = dataStoreManager.getOnce(Keys.LANGUAGE, "zh"),
            playerName = dataStoreManager.getOnce(Keys.PLAYER_NAME, "玩家"),
            playerId = playerId
        )
    }

    override suspend fun saveSettings(settings: GameSettings): Result<Unit> = runCatching {
        // 故意不寫入 playerId：playerId 由 getSettings() 自動管理，
        // 避免呼叫端誤傳空字串覆蓋已生成的識別。
        dataStoreManager.save(Keys.BGM_VOLUME, settings.bgmVolume.coerceIn(0f, 1f))
        dataStoreManager.save(Keys.SFX_VOLUME, settings.sfxVolume.coerceIn(0f, 1f))
        dataStoreManager.save(Keys.VIBRATE, settings.vibrate)
        dataStoreManager.save(Keys.LANGUAGE, settings.language)
        dataStoreManager.save(Keys.PLAYER_NAME, sanitizePlayerName(settings.playerName))
    }

    override suspend fun updateBgmVolume(volume: Float): Result<Unit> = runCatching {
        dataStoreManager.save(Keys.BGM_VOLUME, volume.coerceIn(0f, 1f))
    }

    override suspend fun updateSfxVolume(volume: Float): Result<Unit> = runCatching {
        dataStoreManager.save(Keys.SFX_VOLUME, volume.coerceIn(0f, 1f))
    }

    override suspend fun updatePlayerName(name: String): Result<Unit> = runCatching {
        dataStoreManager.save(Keys.PLAYER_NAME, sanitizePlayerName(name))
    }

    private fun sanitizePlayerName(name: String): String {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return "玩家"
        // 限制最大長度避免異常長字串寫入 DataStore
        return if (trimmed.length > GameConstants.PLAYER_NAME_MAX_LENGTH) {
            trimmed.take(GameConstants.PLAYER_NAME_MAX_LENGTH)
        } else {
            trimmed
        }
    }
}