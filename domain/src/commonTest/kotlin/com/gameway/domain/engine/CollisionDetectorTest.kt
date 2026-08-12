package com.gameway.domain.engine

import com.gameway.domain.model.*
import kotlin.test.*

class CollisionDetectorTest {

    // ===== checkCollisions: FellOffScreen =====
    // charBottom = character.position.y; triggers when position.y > GAME_WORLD_HEIGHT (600f)
    @Test
    fun `test checkCollisions FellOffScreen when character below world`() {
        data class Case(val name: String, val posY: Float, val expectedFellOff: Boolean)
        val cases = listOf(
            Case("y > 600 triggers FellOffScreen", 601f, true),
            Case("y far below triggers FellOffScreen", 700f, true),
            Case("y = 600 boundary not triggered (strict >)", 600f, false),
            Case("y < 600 not triggered", 400f, false)
        )
        for ((name, posY, expectedFellOff) in cases) {
            val character = Character.createDefault().copy(
                position = Vector2(100f, posY),
                velocity = Vector2.ZERO
            )
            val results = CollisionDetector.checkCollisions(character, emptyList(), emptyList(), emptyList())
            val hasFellOff = results.any { it is CollisionResult.FellOffScreen }
            assertEquals(expectedFellOff, hasFellOff, "Case: $name")
            if (expectedFellOff) {
                assertEquals(1, results.size, "Case: $name should only contain FellOffScreen (early return)")
            }
        }
    }

    // ===== checkCollisions: LandedOnPlatform =====
    // char at (100, 200): charLeft=85, charRight=115, charTop=160, charBottom=200
    // Platform x=90, y=190, w=30, h=12: platLeft=90, platRight=120, platTop=190, platBottom=202
    // overlapTop = 200-190 = 10 (smallest) -> LandedOnPlatform branch, requires velocity.y > 0
    @Test
    fun `test checkCollisions LandedOnPlatform scenarios`() {
        data class Case(val name: String, val velocityY: Float, val expected: Boolean)
        val cases = listOf(
            Case("falling (velocity.y > 0)", 5f, true),
            Case("boundary velocity.y = 0 (strict >)", 0f, false),
            Case("jumping up (velocity.y < 0)", -5f, false)
        )
        val platform = Platform(id = 7, x = 90f, y = 190f, width = 30f)
        for ((name, velocityY, expected) in cases) {
            val character = Character.createDefault().copy(
                position = Vector2(100f, 200f),
                velocity = Vector2(0f, velocityY)
            )
            val results = CollisionDetector.checkCollisions(character, listOf(platform), emptyList(), emptyList())
            val landed = results.filterIsInstance<CollisionResult.LandedOnPlatform>().firstOrNull()
            assertEquals(expected, landed != null, "Case: $name")
            if (expected) {
                assertEquals(platform, landed!!.platform, "Case: $name should return the collided platform")
            }
        }
    }

    // ===== checkCollisions: HitSideOfPlatform =====
    // char at (100, 200): charLeft=85, charRight=115, charTop=160, charBottom=200
    // Platform x=110, y=180, w=30, h=12: platLeft=110, platRight=140, platTop=180, platBottom=192
    // overlapLeft = 115-110 = 5 (smallest) -> HitSideOfPlatform branch, requires velocity.y >= 0
    @Test
    fun `test checkCollisions HitSideOfPlatform scenarios`() {
        data class Case(val name: String, val velocityY: Float, val expected: Boolean)
        val cases = listOf(
            Case("velocity.y = 0 hits side", 0f, true),
            Case("velocity.y > 0 hits side", 1f, true),
            Case("velocity.y < 0 no side hit (jumping)", -1f, false)
        )
        val platform = Platform(id = 3, x = 110f, y = 180f, width = 30f)
        for ((name, velocityY, expected) in cases) {
            val character = Character.createDefault().copy(
                position = Vector2(100f, 200f),
                velocity = Vector2(0f, velocityY)
            )
            val results = CollisionDetector.checkCollisions(character, listOf(platform), emptyList(), emptyList())
            val hitSide = results.filterIsInstance<CollisionResult.HitSideOfPlatform>().firstOrNull()
            assertEquals(expected, hitSide != null, "Case: $name")
            if (expected) {
                assertEquals(platform, hitSide!!.platform, "Case: $name should return the collided platform")
            }
        }
    }

    // ===== checkCollisions: CollectedCoin =====
    // dx*dx + dy*dy < 900f (strict); collected=true skipped
    @Test
    fun `test checkCollisions coin collection scenarios`() {
        data class Case(val name: String, val dx: Float, val dy: Float, val collected: Boolean, val expected: Boolean)
        val cases = listOf(
            Case("within range", 10f, 10f, false, true),         // 100+100=200 < 900
            Case("at boundary (strict <)", 30f, 0f, false, false), // 900 not < 900
            Case("out of range", 40f, 0f, false, false),         // 1600
            Case("already collected skipped", 10f, 10f, true, false)
        )
        for ((name, dx, dy, collected, expected) in cases) {
            val character = Character.createDefault().copy(
                position = Vector2(100f, 400f),
                velocity = Vector2.ZERO
            )
            val coin = Coin(id = 1, x = 100f + dx, y = 400f + dy, collected = collected)
            val results = CollisionDetector.checkCollisions(character, emptyList(), listOf(coin), emptyList())
            val hasCoin = results.any { it is CollisionResult.CollectedCoin }
            assertEquals(expected, hasCoin, "Case: $name")
        }
    }

    // ===== checkCollisions: CollectedPowerUp =====
    // dx*dx + dy*dy < 900f (strict); collected=true skipped
    @Test
    fun `test checkCollisions powerUp collection scenarios`() {
        data class Case(val name: String, val dx: Float, val dy: Float, val collected: Boolean, val expected: Boolean)
        val cases = listOf(
            Case("within range", 10f, 10f, false, true),
            Case("at boundary (strict <)", 30f, 0f, false, false),
            Case("out of range", 40f, 0f, false, false),
            Case("already collected skipped", 10f, 10f, true, false)
        )
        for ((name, dx, dy, collected, expected) in cases) {
            val character = Character.createDefault().copy(
                position = Vector2(100f, 400f),
                velocity = Vector2.ZERO
            )
            val powerUp = PowerUp(
                id = 1,
                x = 100f + dx,
                y = 400f + dy,
                type = PowerUpType.GEM,
                isPermanent = true,
                collected = collected
            )
            val results = CollisionDetector.checkCollisions(character, emptyList(), emptyList(), listOf(powerUp))
            val hasPowerUp = results.any { it is CollisionResult.CollectedPowerUp }
            assertEquals(expected, hasPowerUp, "Case: $name")
        }
    }

    // ===== checkCollisions: no collision returns empty =====
    @Test
    fun `test checkCollisions returns empty list when no collisions`() {
        val character = Character.createDefault().copy(
            position = Vector2(100f, 100f),
            velocity = Vector2.ZERO
        )
        val results = CollisionDetector.checkCollisions(character, emptyList(), emptyList(), emptyList())
        assertTrue(results.isEmpty(), "Should return empty list when no collisions")
    }

    // ===== checkBossCollisions: projectile hit =====
    // character at (100, 100); projectile at (px, 100), radius r
    // circleCollision: (100-px)^2 < (CHARACTER_RADIUS + r)^2 = (20 + r)^2 (strict)
    @Test
    fun `test checkBossCollisions projectile hit scenarios`() {
        data class Case(
            val name: String,
            val projectileX: Float,
            val projectileRadius: Float,
            val damage: Int,
            val expectedHit: Boolean
        )
        val cases = listOf(
            Case("projectile within radius", 110f, 5f, 1, true),          // dx^2=100 < 625
            Case("projectile at boundary (strict <)", 125f, 5f, 1, false), // dx^2=625 not < 625
            Case("projectile out of range", 130f, 5f, 1, false),         // dx^2=900
            Case("projectile with damage 2", 110f, 5f, 2, true)
        )
        for ((name, px, r, damage, expectedHit) in cases) {
            val character = Character.createDefault().copy(
                position = Vector2(100f, 100f),
                velocity = Vector2.ZERO
            )
            // boss far away and not dashing, laser off -> isolates projectile check
            val boss = Boss.create(chapter = 1).copy(
                state = BossState.IDLE,
                position = Vector2(500f, 500f)
            )
            val projectile = Projectile(
                position = Vector2(px, 100f),
                velocity = Vector2.ZERO,
                radius = r,
                damage = damage
            )
            val result = CollisionDetector.checkBossCollisions(
                character, boss, listOf(projectile), laserActive = false, laserAngle = 0f
            )
            if (expectedHit) {
                assertTrue(result is CollisionResult.Hit, "Case: $name should be Hit")
                assertEquals(damage, result.damage, "Case: $name damage")
            } else {
                assertTrue(result is CollisionResult.None, "Case: $name should be None")
            }
        }
    }

    // ===== checkBossCollisions: boss DASHING hit =====
    // character at (100, 100); boss DASHING at (bx, 100)
    // circleCollision: (100-bx)^2 < (CHARACTER_RADIUS + BOSS_DASH_RADIUS)^2 = (20 + 40)^2 = 3600 (strict)
    @Test
    fun `test checkBossCollisions boss DASHING hit scenarios`() {
        data class Case(val name: String, val bossX: Float, val bossState: BossState, val expectedHit: Boolean)
        val cases = listOf(
            Case("dashing within range", 110f, BossState.DASHING, true),          // dx^2=100 < 3600
            Case("dashing at boundary (strict <)", 160f, BossState.DASHING, false), // dx^2=3600 not < 3600
            Case("dashing out of range", 200f, BossState.DASHING, false),         // dx^2=10000
            Case("close but not dashing (IDLE)", 110f, BossState.IDLE, false)
        )
        for ((name, bossX, bossState, expectedHit) in cases) {
            val character = Character.createDefault().copy(
                position = Vector2(100f, 100f),
                velocity = Vector2.ZERO
            )
            val boss = Boss.create(chapter = 1).copy(
                state = bossState,
                position = Vector2(bossX, 100f)
            )
            val result = CollisionDetector.checkBossCollisions(
                character, boss, emptyList(), laserActive = false, laserAngle = 0f
            )
            if (expectedHit) {
                assertTrue(result is CollisionResult.Hit, "Case: $name should be Hit")
                assertEquals(1, result.damage, "Case: $name damage")
            } else {
                assertTrue(result is CollisionResult.None, "Case: $name should be None")
            }
        }
    }

    // ===== checkBossCollisions: laser hit =====
    // boss at (0, 300), laserAngle = 0 -> horizontal laser along y=300
    // checkLaserCollision: pointToLineDistance < CHARACTER_RADIUS + 10 = 30 (strict)
    @Test
    fun `test checkBossCollisions laser hit scenarios`() {
        data class Case(val name: String, val charY: Float, val laserActive: Boolean, val expectedHit: Boolean)
        val cases = listOf(
            Case("on laser line", 300f, true, true),           // distance 0 < 30
            Case("within laser range", 320f, true, true),      // distance 20 < 30
            Case("at laser boundary (strict <)", 330f, true, false), // distance 30 not < 30
            Case("out of laser range", 350f, true, false),     // distance 50
            Case("on line but laser inactive", 300f, false, false)
        )
        for ((name, charY, laserActive, expectedHit) in cases) {
            val character = Character.createDefault().copy(
                position = Vector2(100f, charY),
                velocity = Vector2.ZERO
            )
            // boss.state != DASHING -> dash check skipped; empty projectiles -> isolates laser check
            val boss = Boss.create(chapter = 1).copy(
                state = BossState.LASERING,
                position = Vector2(0f, 300f)
            )
            val result = CollisionDetector.checkBossCollisions(
                character, boss, emptyList(), laserActive = laserActive, laserAngle = 0f
            )
            if (expectedHit) {
                assertTrue(result is CollisionResult.Hit, "Case: $name should be Hit")
                assertEquals(1, result.damage, "Case: $name damage")
            } else {
                assertTrue(result is CollisionResult.None, "Case: $name should be None")
            }
        }
    }

    // ===== checkBossCollisions: no collision returns None =====
    @Test
    fun `test checkBossCollisions returns None when no collisions`() {
        val character = Character.createDefault().copy(
            position = Vector2(100f, 100f),
            velocity = Vector2.ZERO
        )
        val boss = Boss.create(chapter = 1).copy(
            state = BossState.IDLE,
            position = Vector2(500f, 500f)
        )
        val result = CollisionDetector.checkBossCollisions(
            character, boss, emptyList(), laserActive = false, laserAngle = 0f
        )
        assertTrue(result is CollisionResult.None, "Should return None when no collisions")
    }
}
