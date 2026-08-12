package com.gameway.domain.usecase

import com.gameway.domain.model.Chapter
import com.gameway.domain.repository.GameProgressRepository

/**
 * 載入所有章節並合併玩家的實際進度（已完成關卡數、解鎖狀態）。
 * 章節解鎖規則：第 1 章永遠解鎖；第 N 章（N > 1）於第 N-1 章所有關卡完成時解鎖。
 */
class GetChaptersUseCase(
    private val gameProgressRepository: GameProgressRepository
) {
    suspend operator fun invoke(): List<Chapter> {
        val progress = gameProgressRepository.getProgress().getOrNull()
            ?: return Chapter.getAllChapters()

        val completedByChapter = progress.completedLevels
        val baseChapters = Chapter.getAllChapters()

        return baseChapters.mapIndexed { index, chapter ->
            val completedCount = completedByChapter[chapter.id]?.size ?: 0
            val isPreviousCompleted = if (index == 0) {
                true
            } else {
                val prevChapter = baseChapters[index - 1]
                val prevCompleted = completedByChapter[prevChapter.id]?.size ?: 0
                prevCompleted >= prevChapter.totalLevels
            }
            chapter.copy(
                unlocked = isPreviousCompleted,
                completedLevels = completedCount.coerceAtMost(chapter.totalLevels)
            )
        }
    }
}
