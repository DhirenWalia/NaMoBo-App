package com.example.engine.difficulty

import com.example.engine.config.EngineConfig

data class SkillProgress(
    val difficulty: Int,
    val firstTryStreak: Int = 0,
    val struggleStreak: Int = 0
)

class DifficultyTracker(private val cfg: EngineConfig) {

    fun initialDifficulty(classLevel: Int): Int {
        return if (classLevel <= 1) cfg.difficulty.startClass1 else cfg.difficulty.startDefault
    }

    fun recordQuizResult(
        current: SkillProgress,
        tries: Int,
        failed: Boolean,
        isReview: Boolean
    ): SkillProgress {
        if (isReview) return current
        val firstTryCorrect = !failed && tries == 1
        val isStruggle = failed || tries >= cfg.difficulty.struggleIfTriesAtLeast
        return applyOutcome(current, firstTryCorrect, isStruggle)
    }

    fun recordReadAloudResult(
        current: SkillProgress,
        firstAttemptAccuracy: Double,
        finalBestAccuracy: Double
    ): SkillProgress {
        val firstTryCorrect = firstAttemptAccuracy >= cfg.readAloud.goodAccuracy
        val isStruggle = finalBestAccuracy < cfg.readAloud.okAccuracy
        return applyOutcome(current, firstTryCorrect, isStruggle)
    }

    private fun applyOutcome(
        current: SkillProgress,
        firstTryCorrect: Boolean,
        isStruggle: Boolean
    ): SkillProgress {
        val dCfg = cfg.difficulty
        return when {
            firstTryCorrect -> {
                val streak = current.firstTryStreak + 1
                if (streak >= dCfg.upAfterFirstTryCorrectInARow) {
                    SkillProgress(
                        difficulty = (current.difficulty + 1).coerceAtMost(dCfg.max),
                        firstTryStreak = 0,
                        struggleStreak = 0
                    )
                } else {
                    current.copy(firstTryStreak = streak, struggleStreak = 0)
                }
            }
            isStruggle -> {
                val streak = current.struggleStreak + 1
                if (streak >= dCfg.downAfterStrugglesInARow) {
                    SkillProgress(
                        difficulty = (current.difficulty - 1).coerceAtLeast(dCfg.min),
                        firstTryStreak = 0,
                        struggleStreak = 0
                    )
                } else {
                    current.copy(firstTryStreak = 0, struggleStreak = streak)
                }
            }
            else -> {
                // Middle result (e.g. try 2 correct) resets both streaks
                current.copy(firstTryStreak = 0, struggleStreak = 0)
            }
        }
    }
}
