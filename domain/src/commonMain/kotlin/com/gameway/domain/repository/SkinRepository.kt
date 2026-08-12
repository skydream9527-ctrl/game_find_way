package com.gameway.domain.repository

import com.gameway.domain.model.Skin

interface SkinRepository {
    suspend fun getAllSkins(): List<Skin>
    suspend fun getOwnedSkins(): List<Skin>
    suspend fun purchaseSkin(skinId: String)
    suspend fun equipSkin(skinId: String)
    suspend fun getEquippedSkin(): Skin?
    suspend fun isSkinOwned(skinId: String): Boolean
    suspend fun getPlayerCoins(): Int
    suspend fun deductCoins(amount: Int)

    /**
     * 原子地扣幣並將皮膚加入擁有清單。
     * 在同一個 DataStore edit 區塊中執行，避免「已扣幣但未擁有皮膚」的競態。
     * @return true 表示購買成功；false 表示金幣不足或已擁有。
     */
    suspend fun purchaseSkinWithCoins(skinId: String, price: Int): Boolean
}