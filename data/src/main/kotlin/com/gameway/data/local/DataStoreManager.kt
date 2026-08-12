package com.gameway.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "findway_settings")

class DataStoreManager(private val context: Context) {
    
    private val dataStore = context.dataStore
    
    object Keys {
        val CURRENT_CHAPTER = intPreferencesKey("current_chapter")
        val TOTAL_COINS = intPreferencesKey("total_coins")
        val COMPLETED_LEVELS = stringPreferencesKey("completed_levels")
        val OWNED_SKINS = stringPreferencesKey("owned_skins")
        val EQUIPPED_SKIN = stringPreferencesKey("equipped_skin")
        val BGM_VOLUME = floatPreferencesKey("bgm_volume")
        val SFX_VOLUME = floatPreferencesKey("sfx_volume")
        val VIBRATE = booleanPreferencesKey("vibrate")
        val LANGUAGE = stringPreferencesKey("language")
        val PLAYER_NAME = stringPreferencesKey("player_name")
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