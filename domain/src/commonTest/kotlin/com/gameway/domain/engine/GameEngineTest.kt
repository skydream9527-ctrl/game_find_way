package com.gameway.domain.engine

import com.gameway.core.GameConstants
import com.gameway.domain.model.*
import com.gameway.domain.repository.GameSettings
import com.gameway.domain.repository.LeaderboardRepository
import com.gameway.domain.repository.SettingsRepository
import com.gameway.domain.usecase.SaveScoreUseCase
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlin.test.*

class GameEngineTest {

    // SaveScoreUseCase 實際依賴 LeaderboardRepository 與 SettingsRepository
    // （非 GameProgressRepository），此處以 fake 避免觸碰 DataStore。
    private class FakeLeaderboardRepository : LeaderboardRepository {
        override suspend fun saveScore(entry: LeaderboardEntry) {}
        override suspend fun getLeaderboard(limit: Int): List<LeaderboardEntry> = emptyList()
        override fun observeLeaderboard(limit: Int): Flow<List<LeaderboardEntry>> = flowOf(emptyList())
        override suspend fun getPersonalBest(): LeaderboardEntry? = null
        override fun observePersonalBest(): Flow<LeaderboardEntry?> = flowOf(null)
        override suspend fun updatePlayTime(additionalTime: Long) {}
        override suspend fun incrementDeaths() {}
        override suspend fun incrementDeaths(by: Int) {}
        override suspend fun clearLeaderboard() {}
    }

    private class FakeSettingsRepository : SettingsRepository {
        override suspend fun getSettings(): Result<GameSettings> = Result.success(GameSettings())
        override suspend fun saveSettings(settings: GameSettings): Result<Unit> = Result.success(Unit)
        override suspend fun updateBgmVolume(volume: Float): Result<Unit> = Result.success(Unit)
        override suspend fun updateSfxVolume(volume: Float): Result<Unit> = Result.success(Unit)
        override suspend fun updatePlayerName(name: String): Result<Unit> = Result.success(Unit)
    }

    private fun newEngine(): GameEngine {
        val saveScoreUseCase = SaveScoreUseCase(FakeLeaderboardRepository(), FakeSettingsRepository())
        // soundPlayer = null、bgmManager = null：避免任何平台相依副作用
        return GameEngine(saveScoreUseCase)
    }

    private fun testLevel(): Level = Level(
        id = 1,
        chapterId = 1,
        levelNumber = 1,
        difficulty = Difficulty.EASY,
        platforms = listOf(Platform(id = 1, x = 0f, y = 400f, width = 200f)),
        powerUps = emptyList(),
        coins = emptyList(),
        targetScore = 0,
        type = LevelType.NORMAL,
        boss = null
    )

    // ===== 1. 初始狀態為 Loading =====
    @Test
    fun `initial state is Loading`() {
        val engine = newEngine()
        assertIs<GameState.Loading>(engine.getGameState())
    }

    // ===== 2. startLevel 進入 Countdown =====
    @Test
    fun `startLevel transitions to Countdown`() {
        val engine = newEngine()
        engine.startLevel(testLevel(), CharacterType.CAT)
        assertIs<GameState.Countdown>(engine.getGameState())
    }

    // ===== 3. Countdown 階段 update 仍為 Countdown（時間未到）=====
    @Test
    fun `update during Countdown stays Countdown when time not elapsed`() {
        val engine = newEngine()
        engine.startLevel(testLevel(), CharacterType.CAT)
        val state = engine.update()
        assertIs<GameState.Countdown>(state)
    }

    // ===== 4. Countdown 結束後 update 進入 Playing（無 boss）=====
    @Test
    fun `update transitions to Playing after countdown duration`() = runBlocking {
        val engine = newEngine()
        engine.startLevel(testLevel(), CharacterType.CAT)
        // 等待超過 COUNTDOWN_DURATION 後，update 應將 Countdown 推進至 Playing
        delay(GameConstants.COUNTDOWN_DURATION + 500L)
        val state = engine.update()
        assertIs<GameState.Playing>(state)
        engine.release()
    }

    // ===== 5. pause 在非 Playing 狀態無效 =====
    @Test
    fun `pause is no-op when not in Playing state`() {
        val engine = newEngine()
        engine.startLevel(testLevel(), CharacterType.CAT)
        engine.pause()
        assertIs<GameState.Countdown>(engine.getGameState())
    }

    // ===== 6. resume 在非 Paused 狀態無效 =====
    @Test
    fun `resume is no-op when not in Paused state`() {
        val engine = newEngine()
        engine.startLevel(testLevel(), CharacterType.CAT)
        engine.resume()
        assertIs<GameState.Countdown>(engine.getGameState())
    }

    @Test
    fun `resume is no-op in Loading state`() {
        val engine = newEngine()
        engine.resume()
        assertIs<GameState.Loading>(engine.getGameState())
    }

    // ===== 7. getCharacter / getScore / getLevel / getBoss 初始值正確 =====
    @Test
    fun `getCharacter getScore getLevel getBoss return correct values after startLevel`() {
        val engine = newEngine()
        val level = testLevel()
        engine.startLevel(level, CharacterType.DOG)
        assertEquals(0, engine.getScore())
        assertEquals(level, engine.getLevel())
        assertEquals(CharacterType.DOG, engine.getCharacter().type)
        assertNull(engine.getBoss(), "無 boss 關卡應回傳 null")
    }

    @Test
    fun `getSurvivalTime and getScreenShakeIntensity are zero initially`() {
        val engine = newEngine()
        assertEquals(0f, engine.getSurvivalTime())
        assertEquals(0f, engine.getScreenShakeIntensity())
    }

    // ===== 8. triggerScreenShake + updateScreenShake 衰減 =====
    @Test
    fun `triggerScreenShake sets intensity`() {
        val engine = newEngine()
        engine.triggerScreenShake(20f)
        assertEquals(20f, engine.getScreenShakeIntensity())
    }

    @Test
    fun `updateScreenShake decays intensity and eventually reaches zero`() {
        val engine = newEngine()
        engine.triggerScreenShake(20f)
        assertEquals(20f, engine.getScreenShakeIntensity())

        // 單次衰減：仍大於 0 但小於初始值
        engine.updateScreenShake()
        assertTrue(engine.getScreenShakeIntensity() > 0f, "一次衰減後仍應大於 0")
        assertTrue(engine.getScreenShakeIntensity() < 20f, "衰減後應小於初始值")

        // 多次衰減最終歸零（else 分支將值設為 0f）
        repeat(100) { engine.updateScreenShake() }
        assertEquals(0f, engine.getScreenShakeIntensity())
    }

    // ===== 9. jump 在非 Playing/BossActive 狀態無效 =====
    @Test
    fun `jump is no-op in Loading state`() {
        val engine = newEngine()
        engine.jump()
        assertIs<GameState.Loading>(engine.getGameState())
    }

    @Test
    fun `jump is no-op in Countdown state`() {
        val engine = newEngine()
        engine.startLevel(testLevel(), CharacterType.CAT)
        engine.jump()
        assertIs<GameState.Countdown>(engine.getGameState())
    }

    // ===== 10. restart 重新進入 Countdown =====
    @Test
    fun `restart re-enters Countdown`() {
        val engine = newEngine()
        engine.startLevel(testLevel(), CharacterType.CAT)
        engine.restart()
        assertIs<GameState.Countdown>(engine.getGameState())
    }

    @Test
    fun `restart preserves level and character type`() {
        val engine = newEngine()
        val level = testLevel()
        engine.startLevel(level, CharacterType.HORSE)
        engine.restart()
        assertEquals(level, engine.getLevel())
        assertEquals(CharacterType.HORSE, engine.getCharacter().type)
    }

    // ===== 11. release 不拋例外且不改變 gameState =====
    @Test
    fun `release does not throw and does not change gameState`() {
        val engine = newEngine()
        engine.startLevel(testLevel(), CharacterType.CAT)
        engine.release()
        // release 僅取消 scope 並釋放 BGM，不應改變 gameState
        assertIs<GameState.Countdown>(engine.getGameState())
    }
}
