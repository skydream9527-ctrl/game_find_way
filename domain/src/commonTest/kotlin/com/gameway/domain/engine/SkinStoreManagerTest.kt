package com.gameway.domain.engine

import com.gameway.domain.model.Currency
import com.gameway.domain.model.PurchaseResult
import com.gameway.domain.model.Skin
import com.gameway.domain.repository.SkinRepository
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SkinStoreManagerTest {

    private class FakeSkinRepository(
        private val initialCoins: Int = 0,
        private val initiallyOwned: Set<String> = emptySet()
    ) : SkinRepository {
        var coins: Int = initialCoins
            private set
        val owned: MutableSet<String> = initiallyOwned.toMutableSet()
        var purchaseSkinWithCoinsCallCount = 0
            private set
        var deductCoinsCallCount = 0
            private set

        override suspend fun getAllSkins(): List<Skin> = Skin.getAllSkins()
        override suspend fun getOwnedSkins(): List<Skin> = getAllSkins().filter { owned.contains(it.id) || it.isDefault }
        override suspend fun purchaseSkin(skinId: String) { owned.add(skinId) }
        override suspend fun equipSkin(skinId: String) {}
        override suspend fun getEquippedSkin(): Skin? = getAllSkins().find { it.isDefault }
        override suspend fun isSkinOwned(skinId: String): Boolean =
            owned.contains(skinId) || getAllSkins().find { it.id == skinId }?.isDefault == true
        override suspend fun getPlayerCoins(): Int = coins
        override suspend fun deductCoins(amount: Int) {
            deductCoinsCallCount++
            coins = (coins - amount).coerceAtLeast(0)
        }

        override suspend fun purchaseSkinWithCoins(skinId: String, price: Int): Boolean {
            purchaseSkinWithCoinsCallCount++
            if (coins < price) return false
            if (owned.contains(skinId)) return false
            coins -= price
            owned.add(skinId)
            return true
        }
    }

    @Test
    fun `purchaseWithCoins succeeds when player has enough coins`() = runBlocking {
        val targetSkin = Skin.COIN_SKINS.first()
        val repo = FakeSkinRepository(initialCoins = targetSkin.price + 100)
        val manager = SkinStoreManager(repo)

        val result = manager.purchaseWithCoins(targetSkin.id)

        assertEquals(PurchaseResult.SUCCESS, result)
        assertEquals(1, repo.purchaseSkinWithCoinsCallCount, "應使用原子方法購買")
        assertEquals(0, repo.deductCoinsCallCount, "不應再呼叫非原子的 deductCoins")
        assertTrue(repo.owned.contains(targetSkin.id))
        assertEquals(100, repo.coins, "扣款金額應等於皮膚價格")
    }

    @Test
    fun `purchaseWithCoins fails when player has insufficient coins`() = runBlocking {
        val targetSkin = Skin.COIN_SKINS.first()
        val repo = FakeSkinRepository(initialCoins = targetSkin.price - 1)
        val manager = SkinStoreManager(repo)

        val result = manager.purchaseWithCoins(targetSkin.id)

        assertEquals(PurchaseResult.NOT_ENOUGH_COINS, result)
        assertEquals(0, repo.purchaseSkinWithCoinsCallCount, "金幣不足時不應呼叫原子購買")
        assertFalse(repo.owned.contains(targetSkin.id))
    }

    @Test
    fun `purchaseWithCoins returns ALREADY_OWNED for default skin`() = runBlocking {
        val defaultSkin = Skin.DEFAULT_SKINS.first()
        val repo = FakeSkinRepository(initialCoins = 1000)
        val manager = SkinStoreManager(repo)

        val result = manager.purchaseWithCoins(defaultSkin.id)

        assertEquals(PurchaseResult.ALREADY_OWNED, result)
        assertEquals(0, repo.purchaseSkinWithCoinsCallCount, "預設皮膚不應進入扣幣流程")
    }

    @Test
    fun `purchaseWithCoins returns PAYMENT_FAILED for RMB skin`() = runBlocking {
        val rmbSkin = Skin.RMB_SKINS.first()
        val repo = FakeSkinRepository(initialCoins = 10000)
        val manager = SkinStoreManager(repo)

        val result = manager.purchaseWithCoins(rmbSkin.id)

        assertEquals(PurchaseResult.PAYMENT_FAILED, result, "RMB 皮膚不能用金幣購買")
        assertEquals(0, repo.purchaseSkinWithCoinsCallCount)
        assertFalse(repo.owned.contains(rmbSkin.id))
    }

    @Test
    fun `purchaseWithCoins returns SKIN_NOT_FOUND for unknown skin`() = runBlocking {
        val repo = FakeSkinRepository(initialCoins = 10000)
        val manager = SkinStoreManager(repo)

        val result = manager.purchaseWithCoins("non_existent_skin_id")

        assertEquals(PurchaseResult.SKIN_NOT_FOUND, result)
        assertEquals(0, repo.purchaseSkinWithCoinsCallCount)
    }
}
