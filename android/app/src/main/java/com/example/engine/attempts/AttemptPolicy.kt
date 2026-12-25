package com.example.engine.attempts

import com.example.engine.config.EngineConfig

enum class BreakOutcome { CORRECT, FAILED_PAUSED, NO_AUDIO, DISMISSED }

data class AttemptState(
    val tryNumber: Int = 0, // number of tries already consumed
    val isPractice: Boolean = false,
    val pauseMinutesOverride: Int? = null
)

data class AttemptOutcome(
    val finished: Boolean,
    val correct: Boolean,
    val tryNumber: Int,
    val maxTries: Int,
    val showHint: Boolean,
    val rapidGuess: Boolean,
    val starsEarned: Int,
    val triggerPauseMinutes: Int,
    val breakOutcome: BreakOutcome?
)

class AttemptPolicy(private val cfg: EngineConfig) {

    fun onAnswer(state: AttemptState, correct: Boolean, responseMs: Long): AttemptOutcome {
        val nextTry = state.tryNumber + 1
        val maxTries = cfg.tries.max
        val isRapid = !correct && responseMs in 0 until cfg.breaks.rapidGuessMs

        if (correct) {
            val stars = when (nextTry) {
                1 -> cfg.stars.firstTry
                2 -> cfg.stars.secondTry
                else -> cfg.stars.laterTry
            }
            return AttemptOutcome(
                finished = true,
                correct = true,
                tryNumber = nextTry,
                maxTries = maxTries,
                showHint = false,
                rapidGuess = false,
                starsEarned = stars,
                triggerPauseMinutes = 0,
                breakOutcome = BreakOutcome.CORRECT
            )
        }

        if (nextTry >= maxTries) {
            val pauseMins = if (state.isPractice) {
                0
            } else {
                (state.pauseMinutesOverride ?: cfg.pause.defaultMinutes)
                    .coerceIn(cfg.pause.minMinutes, cfg.pause.maxMinutes)
            }
            return AttemptOutcome(
                finished = true,
                correct = false,
                tryNumber = nextTry,
                maxTries = maxTries,
                showHint = true,
                rapidGuess = isRapid,
                starsEarned = cfg.stars.failedButTried,
                triggerPauseMinutes = pauseMins,
                breakOutcome = BreakOutcome.FAILED_PAUSED
            )
        }

        return AttemptOutcome(
            finished = false,
            correct = false,
            tryNumber = nextTry,
            maxTries = maxTries,
            showHint = nextTry + 1 >= cfg.tries.hintFromTry, // show hint when entering try 3+
            rapidGuess = isRapid,
            starsEarned = 0,
            triggerPauseMinutes = 0,
            breakOutcome = null
        )
    }

    fun starsForReadAloud(bestAccuracy: Double): Int {
        return if (bestAccuracy >= cfg.readAloud.goodAccuracy) {
            cfg.stars.readAloudGood
        } else {
            cfg.stars.readAloudTried
        }
    }

    fun clampPracticeStars(alreadyEarnedToday: Int, newStars: Int): Int {
        val remaining = (cfg.stars.practiceDailyCap - alreadyEarnedToday).coerceAtLeast(0)
        return newStars.coerceIn(0, remaining)
    }
}
