package com.example.engine.level

import com.example.engine.config.DailyEstimate
import com.example.engine.config.EngineConfig
import com.example.engine.config.Level
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class LevelInputs(
    val funMinutesPerDay: Double,
    val nightMinutesPerDay: Double,
    val sessionsPerDay: Double,
    val checklistAnswers: List<Int>
)

data class LevelResult(
    val score: Double,
    val level: Level,
    val subScores: Map<String, Double>
)

class LevelCalculator(private val cfg: EngineConfig) {

    fun compute(inputs: LevelInputs): LevelResult {
        val funSub = interpolateCurve(inputs.funMinutesPerDay, cfg.level.curves.funMinutesPerDay)
        val nightSub = interpolateCurve(inputs.nightMinutesPerDay, cfg.level.curves.nightMinutesPerDay)
        val sessionsSub = interpolateCurve(inputs.sessionsPerDay, cfg.level.curves.sessionsPerDay)
        val checklistSub = computeChecklistSubScore(inputs.checklistAnswers)

        return buildResult(funSub, nightSub, sessionsSub, checklistSub)
    }

    fun provisional(estimate: DailyEstimate, checklistAnswers: List<Int>): LevelResult {
        val prov = cfg.level.provisional
        val funMinutes = prov.dailyEstimateMinutes[estimate.name] ?: 90.0
        val nightAnswer = checklistAnswers.getOrElse(prov.nightQuestionIndex) { 0 }.coerceIn(0, prov.nightAnswerMinutes.lastIndex)
        val nightMinutes = prov.nightAnswerMinutes[nightAnswer]

        val funSub = interpolateCurve(funMinutes, cfg.level.curves.funMinutesPerDay)
        val nightSub = interpolateCurve(nightMinutes, cfg.level.curves.nightMinutesPerDay)
        val sessionsSub = prov.sessionsSubScore
        val checklistSub = computeChecklistSubScore(checklistAnswers)

        return buildResult(funSub, nightSub, sessionsSub, checklistSub)
    }

    private fun buildResult(
        funSub: Double,
        nightSub: Double,
        sessionsSub: Double,
        checklistSub: Double
    ): LevelResult {
        val w = cfg.level.weights
        val score = (w.funWeight * funSub) +
            (w.night * nightSub) +
            (w.sessions * sessionsSub) +
            (w.checklist * checklistSub)
        val clamped = score.coerceIn(0.0, 100.0)
        val level = levelForScore(clamped)
        return LevelResult(
            score = clamped,
            level = level,
            subScores = mapOf(
                "fun" to funSub,
                "night" to nightSub,
                "sessions" to sessionsSub,
                "checklist" to checklistSub
            )
        )
    }

    fun levelForScore(score: Double): Level {
        val b = cfg.level.bands
        return when {
            score >= b.red -> Level.RED
            score >= b.orange -> Level.ORANGE
            score >= b.yellow -> Level.YELLOW
            else -> Level.GREEN
        }
    }

    fun nextLevel(current: Level?, computed: Level, isFirstReal: Boolean): Level {
        if (current == null || isFirstReal) return computed
        val maxStep = cfg.level.maxStepPerRecheck
        val diff = computed.ordinal - current.ordinal
        return if (abs(diff) <= maxStep) {
            computed
        } else {
            val step = if (diff > 0) maxStep else -maxStep
            Level.entries[(current.ordinal + step).coerceIn(0, Level.entries.lastIndex)]
        }
    }

    private fun computeChecklistSubScore(answers: List<Int>): Double {
        if (answers.isEmpty()) return 0.0
        val clampedSum = answers.sumOf { it.coerceIn(0, 3) }
        val maxPossible = (answers.size * 3).coerceAtLeast(1)
        // Standard 10-question checklist has max 30
        val denominator = if (answers.size == 10) 30.0 else maxPossible.toDouble()
        return (clampedSum / denominator * 100.0).coerceIn(0.0, 100.0)
    }

    fun interpolateCurve(x: Double, points: List<List<Double>>): Double {
        if (points.isEmpty()) return 0.0
        val sorted = points.sortedBy { it[0] }
        if (x <= sorted.first()[0]) return sorted.first()[1].coerceIn(0.0, 100.0)
        if (x >= sorted.last()[0]) return sorted.last()[1].coerceIn(0.0, 100.0)

        for (i in 0 until sorted.lastIndex) {
            val p0 = sorted[i]
            val p1 = sorted[i + 1]
            if (x in p0[0]..p1[0]) {
                val dx = p1[0] - p0[0]
                if (dx == 0.0) return p1[1]
                val t = (x - p0[0]) / dx
                val y = p0[1] + t * (p1[1] - p0[1])
                return max(0.0, min(100.0, y))
            }
        }
        return sorted.last()[1]
    }
}
