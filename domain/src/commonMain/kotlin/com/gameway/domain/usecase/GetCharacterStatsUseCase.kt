package com.gameway.domain.usecase

import com.gameway.domain.model.CharacterStats
import com.gameway.domain.model.GameProgress
import com.gameway.domain.model.SkillType
import com.gameway.domain.repository.GameProgressRepository

class GetCharacterStatsUseCase(private val repository: GameProgressRepository) {
    suspend operator fun invoke(): Result<CharacterStats> = runCatching {
        val progress = repository.getProgress().getOrDefault(GameProgress())
        statsFor(progress)
    }

    companion object {
        fun statsFor(progress: GameProgress): CharacterStats {
            val totalCompleted = progress.completedLevels.values.sumOf { it.size }
            // 每完成 5 關增加 1 點生命，上限 6
            val health = (3 + totalCompleted / 5).coerceAtMost(6)
            // 跳躍力/移動速度依完成度線性成長，0~1.5
            val jumpPower = (1.0f + (totalCompleted.coerceAtMost(50) / 50f) * 0.5f)
            val moveSpeed = (1.0f + (totalCompleted.coerceAtMost(50) / 50f) * 0.5f)

            val skills = mutableSetOf<SkillType>()
            if (totalCompleted >= 5) skills.add(SkillType.DOUBLE_JUMP)
            if (totalCompleted >= 15) skills.add(SkillType.JUMP_BOOST_10)
            if (totalCompleted >= 25) skills.add(SkillType.SPEED_BOOST_10)
            if (totalCompleted >= 40) skills.add(SkillType.JUMP_BOOST_20)
            if (totalCompleted >= 60) skills.add(SkillType.TRIPLE_JUMP)

            return CharacterStats(
                health = health,
                jumpPower = jumpPower,
                moveSpeed = moveSpeed,
                unlockedSkills = skills
            )
        }
    }
}
