package com.gameway.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

// 各模組使用獨立的 DataStore 檔案以達成關注點分離與效能隔離，
// 但所有 DataStore 實例與 Key 都集中於此檔管理，避免散落各 Repository。
val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "findway_settings")
val Context.matchDataStore: DataStore<Preferences> by preferencesDataStore(name = "matches")
val Context.leaderboardDataStore: DataStore<Preferences> by preferencesDataStore(name = "leaderboard")
val Context.friendDataStore: DataStore<Preferences> by preferencesDataStore(name = "friends")
val Context.skinDataStore: DataStore<Preferences> by preferencesDataStore(name = "skins")

class DataStoreManager(private val context: Context) {

    private val dataStore = context.settingsDataStore

    object Keys {
        // 遊戲進度
        val CURRENT_CHAPTER = intPreferencesKey("current_chapter")
        val TOTAL_COINS = intPreferencesKey("total_coins")
        val COMPLETED_LEVELS = stringPreferencesKey("completed_levels")
        // 皮膚
        val OWNED_SKINS = stringPreferencesKey("owned_skins")
        val EQUIPPED_SKIN = stringPreferencesKey("equipped_skin")
        // 設定
        val BGM_VOLUME = floatPreferencesKey("bgm_volume")
        val SFX_VOLUME = floatPreferencesKey("sfx_volume")
        val VIBRATE = booleanPreferencesKey("vibrate")
        val LANGUAGE = stringPreferencesKey("language")
        val PLAYER_NAME = stringPreferencesKey("player_name")
        // 玩家唯一識別（首次讀取時自動生成並持久化，不可由使用者編輯）
        val PLAYER_ID = stringPreferencesKey("player_id")
        // 對戰
        val MATCHES = stringPreferencesKey("matches_list")
        // 排行榜
        val LEADERBOARD = stringPreferencesKey("leaderboard_entries")
        val PERSONAL_BEST = stringPreferencesKey("personal_best")
        val TOTAL_PLAY_TIME = longPreferencesKey("total_play_time")
        val TOTAL_DEATHS = intPreferencesKey("total_deaths")
        val HIGHEST_CHAPTER = intPreferencesKey("highest_chapter")
        val HIGHEST_LEVEL = intPreferencesKey("highest_level")
        // 好友
        val FRIENDS = stringPreferencesKey("friends_list")
        // 皮膚舊版遷移用（已不再寫入，僅供讀取舊資料）
        val LEGACY_OWNED_SKINS = stringPreferencesKey("owned_skins")
    }

    suspend fun <T> save(key: Preferences.Key<T>, value: T) {
        dataStore.edit { preferences ->
            preferences[key] = value
        }
    }

    /**
     * 在同一個 DataStore edit 區塊中執行多個寫入，確保跨欄位操作（如扣幣 + 加皮膚）的原子性。
     */
    suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        dataStore.edit { preferences -> block(preferences) }
    }
    
    fun <T> get(key: Preferences.Key<T>, default: T) = dataStore.data.map { preferences ->
        preferences[key] ?: default
    }
    
    suspend fun <T> getOnce(key: Preferences.Key<T>, default: T): T {
        return dataStore.data.map { preferences ->
            preferences[key] ?: default
        }.first()
    }
}