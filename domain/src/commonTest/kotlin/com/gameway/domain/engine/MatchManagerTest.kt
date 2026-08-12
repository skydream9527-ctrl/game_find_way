package com.gameway.domain.engine

import com.gameway.domain.model.Match
import com.gameway.domain.model.MatchResult
import com.gameway.domain.model.MatchStatus
import com.gameway.domain.repository.MatchRepository
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MatchManagerTest {

    private class FakeMatchRepository(initialMatches: List<Match> = emptyList()) : MatchRepository {
        val matches: MutableList<Match> = initialMatches.toMutableList()

        override suspend fun createMatch(match: Match) { matches.add(match) }
        override suspend fun updateMatch(match: Match): Match {
            val index = matches.indexOfFirst { it.id == match.id }
            if (index >= 0) {
                matches[index] = match
            } else {
                // 與 MatchRepositoryImpl 的 upsert 行為一致
                matches.add(match)
            }
            return match
        }
        override suspend fun getMatch(matchId: String): Match? = matches.find { it.id == matchId }
        override suspend fun getPendingMatchesForPlayer(playerId: String): List<Match> =
            matches.filter { it.status == MatchStatus.PENDING && it.challengedId == playerId }
        override suspend fun getActiveMatches(): List<Match> = matches.filter { it.status == MatchStatus.ACCEPTED }
        override suspend fun getCompletedMatches(limit: Int): List<Match> =
            matches.filter { it.status == MatchStatus.COMPLETED }.sortedByDescending { it.completedAt ?: 0L }.take(limit)
        override suspend fun deleteMatch(matchId: String) { matches.removeAll { it.id == matchId } }
    }

    private fun match(
        id: String = "m1",
        challengerId: String = "challenger",
        challengedId: String = "challenged",
        status: MatchStatus = MatchStatus.PENDING,
        challengerScore: Int = 0,
        challengedScore: Int = 0
    ) = Match(
        id = id,
        challengerId = challengerId,
        challengerName = "挑戰者",
        challengedId = challengedId,
        challengedName = "被挑戰者",
        chapter = 1,
        level = 1,
        challengerScore = challengerScore,
        challengedScore = challengedScore,
        status = status,
        createdAt = 1000L
    )

    @Test
    fun `acceptMatch returns updated match when matchId exists`() = runBlocking {
        val repo = FakeMatchRepository(listOf(match()))
        val manager = MatchManager(repo)

        val result = manager.acceptMatch("m1")

        assertEquals(MatchStatus.ACCEPTED, result?.status)
        assertEquals(MatchStatus.ACCEPTED, repo.matches.first().status)
    }

    @Test
    fun `acceptMatch returns null when matchId does not exist`() = runBlocking {
        val repo = FakeMatchRepository(emptyList())
        val manager = MatchManager(repo)

        val result = manager.acceptMatch("non_existent")

        assertNull(result)
    }

    @Test
    fun `submitScore returns result with empty fields when match not found`() = runBlocking {
        val repo = FakeMatchRepository(emptyList())
        val manager = MatchManager(repo)

        val result = manager.submitScore("missing", "anyone", 100)

        assertEquals("missing", result.matchId)
        assertNull(result.winnerId)
        assertFalse(result.isDraw)
        assertEquals("", result.challengerId)
        assertEquals("", result.challengerName)
        assertEquals("", result.challengedId)
        assertEquals("", result.challengedName)
        assertEquals(0, result.challengerScore)
        assertEquals(0, result.challengedScore)
    }

    @Test
    fun `submitScore updates challenger score and waits for opponent`() = runBlocking {
        val repo = FakeMatchRepository(listOf(match(challengerScore = 0, challengedScore = 0)))
        val manager = MatchManager(repo)

        val result = manager.submitScore("m1", "challenger", 200)

        assertEquals(200, repo.matches.first().challengerScore)
        assertNull(result.winnerId, "對手尚未提交分數時不應有勝者")
        assertFalse(result.isDraw)
        assertEquals(200, result.challengerScore)
        assertEquals(0, result.challengedScore)
    }

    @Test
    fun `submitScore returns winner when both scores submitted`() = runBlocking {
        val repo = FakeMatchRepository(listOf(match(challengerScore = 150, challengedScore = 0)))
        val manager = MatchManager(repo)

        val result = manager.submitScore("m1", "challenged", 200)

        assertEquals(MatchStatus.COMPLETED, repo.matches.first().status, "兩人都提交後比賽應完成")
        assertEquals("challenged", result.winnerId, "200 > 150，被挑戰者獲勝")
        assertEquals("被挑戰者", result.winnerName)
        assertFalse(result.isDraw)
        assertEquals(150, result.challengerScore)
        assertEquals(200, result.challengedScore)
    }

    @Test
    fun `submitScore returns draw when both scores equal`() = runBlocking {
        val repo = FakeMatchRepository(listOf(match(challengerScore = 100, challengedScore = 0)))
        val manager = MatchManager(repo)

        val result = manager.submitScore("m1", "challenged", 100)

        assertTrue(result.isDraw, "兩人分數相同應為平手")
        assertNull(result.winnerId)
    }

    @Test
    fun `submitScore for unknown playerId returns current state without winner`() = runBlocking {
        val repo = FakeMatchRepository(listOf(match(challengerScore = 100, challengedScore = 50)))
        val manager = MatchManager(repo)

        val result = manager.submitScore("m1", "unknown_player", 999)

        assertNull(result.winnerId)
        assertEquals(100, result.challengerScore)
        assertEquals(50, result.challengedScore, "未知玩家不應改變分數")
        assertEquals(100, repo.matches.first().challengerScore, "未知玩家不應持久化任何分數")
        assertEquals(50, repo.matches.first().challengedScore)
    }
}
