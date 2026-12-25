package com.example.data.config

import android.content.Context
import com.example.engine.config.*
import org.json.JSONArray
import org.json.JSONObject

class EngineConfigLoader(private val context: Context) {

    @Volatile
    private var cached: EngineConfig? = null

    fun load(): EngineConfig {
        cached?.let { return it }
        val loaded = runCatching {
            val json = context.assets.open("config/engine_config.json").bufferedReader().use { it.readText() }
            parseJson(json)
        }.getOrElse { EngineConfig() }
        val validated = EngineConfig.validatedOrDefault(loaded)
        cached = validated
        return validated
    }

    fun parseJson(raw: String): EngineConfig {
        val root = JSONObject(raw)
        val obsObj = root.optJSONObject("observation")
        val lvlObj = root.optJSONObject("level")
        val wObj = lvlObj?.optJSONObject("weights")
        val bObj = lvlObj?.optJSONObject("bands")
        val cObj = lvlObj?.optJSONObject("curves")
        val pObj = lvlObj?.optJSONObject("provisional")
        val nwObj = root.optJSONObject("nightWindow")
        val brObj = root.optJSONObject("breaks")
        val trObj = root.optJSONObject("tries")
        val paObj = root.optJSONObject("pause")
        val rpObj = root.optJSONObject("repeat")
        val selObj = root.optJSONObject("selection")
        val difObj = root.optJSONObject("difficulty")
        val stObj = root.optJSONObject("stars")
        val raObj = root.optJSONObject("readAloud")
        val nrObj = root.optJSONObject("nightRest")
        val fbObj = root.optJSONObject("funBudget")

        return EngineConfig(
            configVersion = root.optInt("configVersion", 1),
            observation = if (obsObj != null) ObservationConfig(
                enabled = obsObj.optBoolean("enabled", true),
                days = obsObj.optInt("days", 7),
                minActiveDays = obsObj.optInt("minActiveDays", 3),
                maxExtraDays = obsObj.optInt("maxExtraDays", 7)
            ) else ObservationConfig(),
            level = LevelConfig(
                weights = if (wObj != null) LevelWeights(
                    funWeight = wObj.optDouble("fun", 0.40),
                    night = wObj.optDouble("night", 0.20),
                    sessions = wObj.optDouble("sessions", 0.15),
                    checklist = wObj.optDouble("checklist", 0.25)
                ) else LevelWeights(),
                bands = if (bObj != null) LevelBands(
                    yellow = bObj.optDouble("yellow", 25.0),
                    orange = bObj.optDouble("orange", 50.0),
                    red = bObj.optDouble("red", 75.0)
                ) else LevelBands(),
                curves = if (cObj != null) LevelCurves(
                    funMinutesPerDay = cObj.optJSONArray("funMinutesPerDay")?.toDoubleMatrix() ?: LevelCurves().funMinutesPerDay,
                    nightMinutesPerDay = cObj.optJSONArray("nightMinutesPerDay")?.toDoubleMatrix() ?: LevelCurves().nightMinutesPerDay,
                    sessionsPerDay = cObj.optJSONArray("sessionsPerDay")?.toDoubleMatrix() ?: LevelCurves().sessionsPerDay
                ) else LevelCurves(),
                provisional = if (pObj != null) ProvisionalConfig(
                    dailyEstimateMinutes = pObj.optJSONObject("dailyEstimateMinutes")?.toDoubleMap() ?: ProvisionalConfig().dailyEstimateMinutes,
                    nightQuestionIndex = pObj.optInt("nightQuestionIndex", 2),
                    nightAnswerMinutes = pObj.optJSONArray("nightAnswerMinutes")?.toDoubleList() ?: ProvisionalConfig().nightAnswerMinutes,
                    sessionsSubScore = pObj.optDouble("sessionsSubScore", 25.0)
                ) else ProvisionalConfig(),
                recheckDays = lvlObj?.optInt("recheckDays", 14) ?: 14,
                windowDays = lvlObj?.optInt("windowDays", 7) ?: 7,
                maxStepPerRecheck = lvlObj?.optInt("maxStepPerRecheck", 1) ?: 1
            ),
            nightWindow = if (nwObj != null) NightWindowConfig(
                start = nwObj.optString("start", "20:00"),
                end = nwObj.optString("end", "06:00")
            ) else NightWindowConfig(),
            sessionMergeMinutes = root.optInt("sessionMergeMinutes", 5),
            breaks = if (brObj != null) BreaksConfig(
                gapMinutes = brObj.optJSONObject("gapMinutes")?.toIntMap() ?: BreaksConfig().gapMinutes,
                parentAdjustMinutes = brObj.optJSONArray("parentAdjustMinutes")?.toIntList() ?: BreaksConfig().parentAdjustMinutes,
                gapFloorMinutes = brObj.optInt("gapFloorMinutes", 8),
                gapCeilingMinutes = brObj.optInt("gapCeilingMinutes", 45),
                minSessionSecondsBeforeFirstBreak = brObj.optInt("minSessionSecondsBeforeFirstBreak", 120),
                rotation = brObj.optJSONArray("rotation")?.toStringList() ?: BreaksConfig().rotation,
                optionsUnlockMs = brObj.optLong("optionsUnlockMs", 1500L),
                rapidGuessMs = brObj.optLong("rapidGuessMs", 1200L)
            ) else BreaksConfig(),
            tries = if (trObj != null) TriesConfig(
                max = trObj.optInt("max", 5),
                hintFromTry = trObj.optInt("hintFromTry", 3)
            ) else TriesConfig(),
            pause = if (paObj != null) PauseConfig(
                defaultMinutes = paObj.optInt("defaultMinutes", 2),
                minMinutes = paObj.optInt("minMinutes", 2),
                maxMinutes = paObj.optInt("maxMinutes", 5)
            ) else PauseConfig(),
            repeat = if (rpObj != null) RepeatConfig(
                everyNthBreak = rpObj.optInt("everyNthBreak", 3),
                times = rpObj.optInt("times", 4)
            ) else RepeatConfig(),
            selection = if (selObj != null) SelectionConfig(
                weakSubjectWeight = selObj.optInt("weakSubjectWeight", 3),
                otherSubjectWeight = selObj.optInt("otherSubjectWeight", 1),
                preferredTopicWeight = selObj.optInt("preferredTopicWeight", 3),
                noRepeatWithinBreaks = selObj.optInt("noRepeatWithinBreaks", 20)
            ) else SelectionConfig(),
            difficulty = if (difObj != null) DifficultyConfig(
                min = difObj.optInt("min", 1),
                max = difObj.optInt("max", 5),
                startDefault = difObj.optInt("startDefault", 2),
                startClass1 = difObj.optInt("startClass1", 1),
                upAfterFirstTryCorrectInARow = difObj.optInt("upAfterFirstTryCorrectInARow", 3),
                downAfterStrugglesInARow = difObj.optInt("downAfterStrugglesInARow", 2),
                struggleIfTriesAtLeast = difObj.optInt("struggleIfTriesAtLeast", 3)
            ) else DifficultyConfig(),
            stars = if (stObj != null) StarsConfig(
                firstTry = stObj.optInt("firstTry", 5),
                secondTry = stObj.optInt("secondTry", 3),
                laterTry = stObj.optInt("laterTry", 1),
                failedButTried = stObj.optInt("failedButTried", 1),
                readAloudGood = stObj.optInt("readAloudGood", 5),
                readAloudTried = stObj.optInt("readAloudTried", 2),
                practiceDailyCap = stObj.optInt("practiceDailyCap", 100)
            ) else StarsConfig(),
            readAloud = if (raObj != null) ReadAloudConfig(
                maxAttempts = raObj.optInt("maxAttempts", 3),
                goodAccuracy = raObj.optDouble("goodAccuracy", 0.80),
                okAccuracy = raObj.optDouble("okAccuracy", 0.50),
                wordMatchSimilarity = raObj.optDouble("wordMatchSimilarity", 0.80),
                maxListenSeconds = raObj.optInt("maxListenSeconds", 12),
                maxTipsPerItem = raObj.optInt("maxTipsPerItem", 2)
            ) else ReadAloudConfig(),
            nightRest = if (nrObj != null) NightRestConfig(
                defaultOnFor = nrObj.optJSONArray("defaultOnFor")?.toStringList() ?: listOf("ORANGE", "RED")
            ) else NightRestConfig(),
            funBudget = if (fbObj != null) FunBudgetConfig(
                defaultOnFor = fbObj.optJSONArray("defaultOnFor")?.toStringList() ?: listOf("RED"),
                weeklyCut = fbObj.optDouble("weeklyCut", 0.20),
                floorMinutes = fbObj.optInt("floorMinutes", 60),
                parentExtraMinutes = fbObj.optInt("parentExtraMinutes", 15)
            ) else FunBudgetConfig(),
            exemptPackages = root.optJSONArray("exemptPackages")?.toStringList() ?: EngineConfig().exemptPackages,
            funSuggestions = root.optJSONArray("funSuggestions")?.toStringList() ?: EngineConfig().funSuggestions,
            learningSuggestions = root.optJSONArray("learningSuggestions")?.toStringList() ?: emptyList()
        )
    }

    private fun JSONArray.toStringList(): List<String> = List(length()) { optString(it) }
    private fun JSONArray.toIntList(): List<Int> = List(length()) { optInt(it) }
    private fun JSONArray.toDoubleList(): List<Double> = List(length()) { optDouble(it) }
    private fun JSONArray.toDoubleMatrix(): List<List<Double>> = List(length()) { i ->
        val inner = optJSONArray(i) ?: return@List listOf(0.0, 0.0)
        List(inner.length()) { j -> inner.optDouble(j) }
    }
    private fun JSONObject.toIntMap(): Map<String, Int> {
        val m = mutableMapOf<String, Int>()
        keys().forEach { k -> m[k] = optInt(k) }
        return m
    }
    private fun JSONObject.toDoubleMap(): Map<String, Double> {
        val m = mutableMapOf<String, Double>()
        keys().forEach { k -> m[k] = optDouble(k) }
        return m
    }
}
