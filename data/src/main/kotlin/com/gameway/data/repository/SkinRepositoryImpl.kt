package com.gameway.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import com.gameway.data.local.DataStoreManager
import com.gameway.data.local.DataStoreManager.Keys
import com.gameway.data.local.skinDataStore
import com.gameway.domain.model.Skin
import com.gameway.domain.repository.SkinRepository
import kotlinx.coroutines.flow.first

class SkinRepositoryImpl(
    private val context: Context,
    private val dataStoreManager: DataStoreManager
) : SkinRepository {

    // 金幣與皮膚擁有清單統一由 DataStoreManager（findway_settings）管理，
    // 與 GameProgressRepository 共用同一份金幣，且能在同一個 edit 區塊中原子地扣幣+加皮膚。
    // 舊 skinDataStore 僅保留以向後相容舊資料（不再寫入）。
    private val legacySkinDataStore: DataStore<Preferences>
        get() = context.skinDataStore

    override suspend fun getAllSkins(): List<Skin> = Skin.getAllSkins()

    override suspend fun getOwnedSkins(): List<Skin> {
        val ownedIds = getOwnedSkinIds()
        return getAllSkins().filter { ownedIds.contains(it.id) || it.isDefault }
    }

    override suspend fun purchaseSkin(skinId: String) {
        dataStoreManager.edit { prefs ->
            val current = getOwnedSkinIds(prefs).toMutableSet()
            current.add(skinId)
            prefs[Keys.OWNED_SKINS] = current.joinToString(",")
        }
    }

    override suspend fun equipSkin(skinId: String) {
        dataStoreManager.save(Keys.EQUIPPED_SKIN, skinId)
    }

    override suspend fun getEquippedSkin(): Skin? {
        val equippedId = dataStoreManager.getOnce(Keys.EQUIPPED_SKIN, "")
        return if (equippedId.isNotEmpty()) {
            getAllSkins().find { it.id == equippedId }
        } else {
            getAllSkins().find { it.isDefault }
        }
    }

    override suspend fun isSkinOwned(skinId: String): Boolean {
        val ownedIds = getOwnedSkinIds()
        return ownedIds.contains(skinId) || getAllSkins().find { it.id == skinId }?.isDefault == true
    }

    override suspend fun getPlayerCoins(): Int {
        return dataStoreManager.getOnce(Keys.TOTAL_COINS, 0)
    }

    override suspend fun deductCoins(amount: Int) {
        dataStoreManager.edit { prefs ->
            val current = prefs[Keys.TOTAL_COINS] ?: 0
            // 防止負數金幣，並限制單次扣除不超過當前餘額
            val safeAmount = amount.coerceIn(0, current)
            prefs[Keys.TOTAL_COINS] = (current - safeAmount).coerceAtLeast(0)
        }
    }

    override suspend fun purchaseSkinWithCoins(skinId: String, price: Int): Boolean {
        var success = false
        dataStoreManager.edit { prefs ->
            val currentCoins = prefs[Keys.TOTAL_COINS] ?: 0
            if (currentCoins < price) return@edit
            val owned = getOwnedSkinIds(prefs).toMutableSet()
            if (owned.contains(skinId)) return@edit
            owned.add(skinId)
            prefs[Keys.TOTAL_COINS] = currentCoins - price
            prefs[Keys.OWNED_SKINS] = owned.joinToString(",")
            success = true
        }
        return success
    }

    private suspend fun getOwnedSkinIds(): Set<String> {
        // 優先讀新位置；若為空嘗試從舊 skinDataStore 遷移
        val fromNew = dataStoreManager.getOnce(Keys.OWNED_SKINS, "")
        if (fromNew.isNotEmpty()) return fromNew.split(",").filter { it.isNotBlank() }.toSet()
        val legacy = legacySkinDataStore.data.first()[Keys.LEGACY_OWNED_SKINS]
        return legacy?.split(",")?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
    }

    private fun getOwnedSkinIds(prefs: MutablePreferences): Set<String> {
        val stored = prefs[Keys.OWNED_SKINS] ?: return emptySet()
        return stored.split(",").filter { it.isNotBlank() }.toSet()
    }
}
