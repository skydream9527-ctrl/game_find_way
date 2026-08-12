package com.gameway.data.repository

import com.gameway.core.GameConstants
import com.gameway.data.local.DataStoreManager
import com.gameway.data.local.DataStoreManager.Keys
import com.gameway.domain.model.GameProgress
import com.gameway.domain.repository.GameProgressRepository

class GameProgressRepositoryImpl(private val dataStoreManager: DataStoreManager) : GameProgressRepository {

    override suspend fun getProgress(): Result<GameProgress> = runCatching {
        GameProgress(
            currentChapter = dataStoreManager.getOnce(Keys.CURRENT_CHAPTER, 1),
            totalCoins = dataStoreManager.getOnce(Keys.TOTAL_COINS, 0),
            completedLevels = parseCompletedLevels(dataStoreManager.getOnce(Keys.COMPLETED_LEVELS, ""))
        )
    }

    override suspend fun saveProgress(progress: GameProgress): Result<Unit> = runCatching {
        dataStoreManager.save(Keys.CURRENT_CHAPTER, progress.currentChapter)
        // 完整性校驗：金幣不得為負，且不得超過上限
        dataStoreManager.save(Keys.TOTAL_COINS, progress.totalCoins.coerceIn(0, GameConstants.MAX_COINS))
        dataStoreManager.save(Keys.COMPLETED_LEVELS, serializeCompletedLevels(progress.completedLevels))
    }

    override suspend fun updateCoins(amount: Int): Result<Unit> = runCatching {
        val current = dataStoreManager.getOnce(Keys.TOTAL_COINS, 0)
        // 完整性校驗：累加後仍須在 [0, MAX_COINS] 範圍內
        val updated = (current + amount).coerceIn(0, GameConstants.MAX_COINS)
        dataStoreManager.save(Keys.TOTAL_COINS, updated)
    }

    override suspend fun completeLevel(chapterId: Int, levelNumber: Int): Result<Unit> = runCatching {
        val progress = getProgress().getOrThrow()
        val completedLevels = progress.completedLevels.toMutableMap()
        val chapterLevels = completedLevels[chapterId]?.toMutableList() ?: mutableListOf()
        if (!chapterLevels.contains(levelNumber)) {
            chapterLevels.add(levelNumber)
            completedLevels[chapterId] = chapterLevels
        }
        dataStoreManager.save(Keys.COMPLETED_LEVELS, serializeCompletedLevels(completedLevels))
    }

    private fun parseCompletedLevels(data: String): Map<Int, List<Int>> {
        if (data.isEmpty()) return emptyMap()
        // 每個條目獨立 try-catch，單一壞條目不會讓整個進度載入失敗
        val result = mutableMapOf<Int, List<Int>>()
        for (pair in data.split(";")) {
            if (pair.isBlank()) continue
            try {
                val parts = pair.split(":")
                if (parts.size != 2) continue
                val chapter = parts[0].toInt()
                val levels = parts[1].split(",").filter { it.isNotBlank() }.map { it.toInt() }
                if (chapter > 0) {
                    result[chapter] = levels
                }
            } catch (_: NumberFormatException) {
                // 忽略格式錯誤的條目，保留可解析的部分
            }
        }
        return result
    }

    private fun serializeCompletedLevels(levels: Map<Int, List<Int>>): String {
        return levels.entries.joinToString(";") { (chapter, levelList) ->
            "$chapter:${levelList.joinToString(",")}"
        }
    }
}