package com.example.engine.config

import kotlin.math.abs

enum class Level { GREEN, YELLOW, ORANGE, RED }

enum class ItemKind { QUIZ, PUZZLE, READ_ALOUD, DRAWING }

enum class ItemFormat { MCQ, NUMBER, PATTERN, ODD_ONE_OUT, SEQUENCE, READ_ALOUD, DRAWING }

enum class Subject { MATHS, ENGLISH, HINDI, EVS }

enum class Lang(val code: String) {
    EN("en"),
    HI("hi");

    companion object {
        fun fromCode(code: String): Lang = if (code.equals("hi", ignoreCase = true)) HI else EN
    }
}

enum class DailyEstimate { UNDER_1H, H1_2, H2_4, OVER_4H }

data class ObservationConfig(
    val enabled: Boolean = true,
    val days: Int = 7,
    val minActiveDays: Int = 3,
    val maxExtraDays: Int = 7
)

data class LevelWeights(
    val funWeight: Double = 0.40,
    val night: Double = 0.20,
    val sessions: Double = 0.15,
    val checklist: Double = 0.25
)

data class LevelBands(
    val yellow: Double = 25.0,
    val orange: Double = 50.0,
    val red: Double = 75.0
)

data class LevelCurves(
    val funMinutesPerDay: List<List<Double>> = listOf(
        listOf(0.0, 0.0), listOf(60.0, 25.0), listOf(120.0, 50.0), listOf(240.0, 75.0), listOf(360.0, 100.0)
    ),
    val nightMinutesPerDay: List<List<Double>> = listOf(
        listOf(0.0, 0.0), listOf(15.0, 25.0), listOf(30.0, 50.0), listOf(60.0, 75.0), listOf(120.0, 100.0)
    ),
    val sessionsPerDay: List<List<Double>> = listOf(
        listOf(0.0, 0.0), listOf(2.0, 25.0), listOf(4.0, 50.0), listOf(6.0, 75.0), listOf(10.0, 100.0)
    )
)

data class ProvisionalConfig(
    val dailyEstimateMinutes: Map<String, Double> = mapOf(
        "UNDER_1H" to 30.0,
        "H1_2" to 90.0,
        "H2_4" to 180.0,
        "OVER_4H" to 300.0
    ),
    val nightQuestionIndex: Int = 2,
    val nightAnswerMinutes: List<Double> = listOf(0.0, 15.0, 30.0, 60.0),
    val sessionsSubScore: Double = 25.0
)

data class LevelConfig(
    val weights: LevelWeights = LevelWeights(),
    val bands: LevelBands = LevelBands(),
    val curves: LevelCurves = LevelCurves(),
    val provisional: ProvisionalConfig = ProvisionalConfig(),
    val recheckDays: Int = 14,
    val windowDays: Int = 7,
    val maxStepPerRecheck: Int = 1
)

data class NightWindowConfig(
    val start: String = "20:00",
    val end: String = "06:00"
)

data class BreaksConfig(
    val gapMinutes: Map<String, Int> = mapOf(
        "GREEN" to 30,
        "YELLOW" to 20,
        "ORANGE" to 15,
        "RED" to 10
    ),
    val parentAdjustMinutes: List<Int> = listOf(-5, 0, 5, 10),
    val gapFloorMinutes: Int = 8,
    val gapCeilingMinutes: Int = 45,
    val minSessionSecondsBeforeFirstBreak: Int = 120,
    val rotation: List<String> = listOf("QUIZ", "QUIZ", "PUZZLE", "READ_ALOUD"),
    val optionsUnlockMs: Long = 1500L,
    val rapidGuessMs: Long = 1200L
)

data class TriesConfig(
    val max: Int = 5,
    val hintFromTry: Int = 3
)

data class PauseConfig(
    val defaultMinutes: Int = 2,
    val minMinutes: Int = 2,
    val maxMinutes: Int = 5
)

data class RepeatConfig(
    val everyNthBreak: Int = 3,
    val times: Int = 4
)

data class SelectionConfig(
    val weakSubjectWeight: Int = 3,
    val otherSubjectWeight: Int = 1,
    val preferredTopicWeight: Int = 3,
    val noRepeatWithinBreaks: Int = 20
)

data class DifficultyConfig(
    val min: Int = 1,
    val max: Int = 5,
    val startDefault: Int = 2,
    val startClass1: Int = 1,
    val upAfterFirstTryCorrectInARow: Int = 3,
    val downAfterStrugglesInARow: Int = 2,
    val struggleIfTriesAtLeast: Int = 3
)

data class StarsConfig(
    val firstTry: Int = 5,
    val secondTry: Int = 3,
    val laterTry: Int = 1,
    val failedButTried: Int = 1,
    val readAloudGood: Int = 5,
    val readAloudTried: Int = 2,
    val practiceDailyCap: Int = 100
)

data class ReadAloudConfig(
    val maxAttempts: Int = 3,
    val goodAccuracy: Double = 0.80,
    val okAccuracy: Double = 0.50,
    val wordMatchSimilarity: Double = 0.80,
    val maxListenSeconds: Int = 12,
    val maxTipsPerItem: Int = 2
)

data class NightRestConfig(
    val defaultOnFor: List<String> = listOf("ORANGE", "RED")
)

data class FunBudgetConfig(
    val defaultOnFor: List<String> = listOf("RED"),
    val weeklyCut: Double = 0.20,
    val floorMinutes: Int = 60,
    val parentExtraMinutes: Int = 15
)

data class EngineConfig(
    val configVersion: Int = 1,
    val observation: ObservationConfig = ObservationConfig(),
    val level: LevelConfig = LevelConfig(),
    val nightWindow: NightWindowConfig = NightWindowConfig(),
    val sessionMergeMinutes: Int = 5,
    val breaks: BreaksConfig = BreaksConfig(),
    val tries: TriesConfig = TriesConfig(),
    val pause: PauseConfig = PauseConfig(),
    val repeat: RepeatConfig = RepeatConfig(),
    val selection: SelectionConfig = SelectionConfig(),
    val difficulty: DifficultyConfig = DifficultyConfig(),
    val stars: StarsConfig = StarsConfig(),
    val readAloud: ReadAloudConfig = ReadAloudConfig(),
    val nightRest: NightRestConfig = NightRestConfig(),
    val funBudget: FunBudgetConfig = FunBudgetConfig(),
    val exemptPackages: List<String> = listOf(
        "com.android.phone",
        "com.android.server.telecom",
        "com.android.incallui",
        "com.google.android.dialer",
        "com.samsung.android.incallui",
        "com.android.emergency",
        "com.google.android.apps.safetyhub",
        "com.android.systemui"
    ),
    val funSuggestions: List<String> = listOf(
        "com.google.android.youtube",
        "com.google.android.apps.youtube.kids"
    ),
    val learningSuggestions: List<String> = emptyList()
) {
    /** Validates tuning invariants per spec section 10. Returns error message or null if valid. */
    fun validate(): String? {
        val w = level.weights
        val sum = w.funWeight + w.night + w.sessions + w.checklist
        if (abs(sum - 1.0) > 0.01) {
            return "Level weights must sum to 1.0 (±0.01), got $sum"
        }
        val b = level.bands
        if (!(b.yellow > 0 && b.yellow < b.orange && b.orange < b.red && b.red <= 100.0)) {
            return "Level bands must be strictly rising inside (0, 100], got $b"
        }
        if (breaks.gapMinutes.values.any { it !in 5..60 }) {
            return "Break gaps must be between 5 and 60 minutes, got ${breaks.gapMinutes}"
        }
        if (tries.max !in 1..10) {
            return "Max tries must be between 1 and 10, got ${tries.max}"
        }
        if (level.curves.funMinutesPerDay.size < 2 ||
            level.curves.nightMinutesPerDay.size < 2 ||
            level.curves.sessionsPerDay.size < 2
        ) {
            return "Each level curve must contain at least 2 points"
        }
        return null
    }

    companion object {
        fun validatedOrDefault(candidate: EngineConfig?, fallback: EngineConfig = EngineConfig()): EngineConfig {
            if (candidate == null) return fallback
            return if (candidate.validate() == null) candidate else fallback
        }
    }
}
