package com.gameway.domain.usecase

import com.gameway.domain.model.Chapter
import com.gameway.domain.model.GameProgress
import com.gameway.domain.repository.GameProgressRepository
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GetChaptersUseCaseTest {

    private fun repoWith(progress: GameProgress) = object : GameProgressRepository {
        override suspend fun getProgress() = Result.success(progress)
        override suspend fun saveProgress(progress: GameProgress) = Result.success(Unit)
        override suspend fun updateCoins(amount: Int) = Result.success(Unit)
        override suspend fun completeLevel(chapterId: Int, levelNumber: Int) = Result.success(Unit)
    }

    @Test
    fun `chapter 1 is always unlocked`() = runBlocking {
        val useCase = GetChaptersUseCase(repoWith(GameProgress()))
        val chapters = useCase()

        assertTrue(chapters.first().unlocked, "第 1 章必須永遠解鎖")
        assertEquals(0, chapters.first().completedLevels)
    }

    @Test
    fun `chapter N is locked when previous chapter is not fully completed`() = runBlocking {
        // 第 1 章只完成 5/10 關，未全部完成，第 2 章應被鎖定
        val progress = GameProgress(completedLevels = mapOf(1 to listOf(1, 2, 3, 4, 5)))
        val useCase = GetChaptersUseCase(repoWith(progress))
        val chapters = useCase()

        assertTrue(chapters[0].unlocked, "第 1 章解鎖")
        assertFalse(chapters[1].unlocked, "第 1 章未完成所有關卡時，第 2 章應鎖定")
        assertEquals(5, chapters[0].completedLevels)
    }

    @Test
    fun `chapter N is unlocked when previous chapter is fully completed`() = runBlocking {
        // 第 1 章完成 10/10 關，第 2 章應解鎖；第 2 章未完成，第 3 章應鎖定
        val totalLevels = Chapter.getAllChapters().first().totalLevels
        val completedFirstChapter = (1..totalLevels).toList()
        val progress = GameProgress(completedLevels = mapOf(1 to completedFirstChapter))
        val useCase = GetChaptersUseCase(repoWith(progress))
        val chapters = useCase()

        assertTrue(chapters[1].unlocked, "第 1 章全部完成時，第 2 章應解鎖")
        assertFalse(chapters[2].unlocked, "第 2 章未完成所有關卡時，第 3 章應鎖定")
        assertEquals(totalLevels, chapters[0].completedLevels)
    }

    @Test
    fun `completedLevels are clamped to chapter totalLevels`() = runBlocking {
        // 即使 completedLevels 回報超過 totalLevels，也應被夾回 totalLevels
        val totalLevels = Chapter.getAllChapters().first().totalLevels
        val progress = GameProgress(completedLevels = mapOf(1 to (1..(totalLevels + 5)).toList()))
        val useCase = GetChaptersUseCase(repoWith(progress))
        val chapters = useCase()

        assertEquals(totalLevels, chapters[0].completedLevels, "完成數不應超過 totalLevels")
    }

    @Test
    fun `returns base chapters when progress fails`() = runBlocking {
        val failingRepo = object : GameProgressRepository {
            override suspend fun getProgress(): Result<GameProgress> = Result.failure(RuntimeException("no prefs"))
            override suspend fun saveProgress(progress: GameProgress) = Result.success(Unit)
            override suspend fun updateCoins(amount: Int) = Result.success(Unit)
            override suspend fun completeLevel(chapterId: Int, levelNumber: Int) = Result.success(Unit)
        }
        val useCase = GetChaptersUseCase(failingRepo)
        val chapters = useCase()

        assertEquals(Chapter.getAllChapters().size, chapters.size)
        assertTrue(chapters.first().unlocked, "進度讀取失敗時第 1 章仍應解鎖")
    }
}
