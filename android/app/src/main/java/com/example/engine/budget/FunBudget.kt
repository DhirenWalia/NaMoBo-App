package com.example.engine.budget

import com.example.engine.config.EngineConfig
import java.time.LocalTime
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

class FunBudget(private val cfg: EngineConfig) {

    /**
     * Week index starts at 1 for the first week after the first real level.
     * budget = max(floorMinutes, round(baselineMinutes * (1 - weeklyCut)^weekIndex))
     */
    fun minutesFor(baselineMinutes: Double, weekIndex: Int, extraMinutesToday: Int = 0): Int {
        val cutFactor = (1.0 - cfg.funBudget.weeklyCut).pow(weekIndex.coerceAtLeast(1).toDouble())
        val base = max(cfg.funBudget.floorMinutes, (baselineMinutes * cutFactor).roundToInt())
        return base + extraMinutesToday.coerceAtLeast(0)
    }

    fun weekIndexForDaysSinceFirstLevel(daysSinceFirstLevel: Long): Int {
        return (daysSinceFirstLevel.coerceAtLeast(0) / 7L).toInt() + 1
    }
}

object NightWindow {
    fun contains(time: LocalTime, start: LocalTime, end: LocalTime): Boolean {
        return if (start > end) {
            time >= start || time < end
        } else {
            time >= start && time < end
        }
    }

    fun parseTime(hhMm: String, fallback: LocalTime): LocalTime {
        return runCatching { LocalTime.parse(hhMm) }.getOrDefault(fallback)
    }
}
