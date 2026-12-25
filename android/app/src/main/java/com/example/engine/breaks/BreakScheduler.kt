package com.example.engine.breaks

import com.example.engine.config.EngineConfig
import com.example.engine.config.ItemKind
import com.example.engine.config.Level

data class BreakState(
    val breaksEnabled: Boolean,
    val isFunAppForeground: Boolean,
    val inCall: Boolean,
    val otherOverlayShowing: Boolean,
    val pauseActive: Boolean,
    val nightRestActive: Boolean,
    val budgetExhausted: Boolean,
    val sessionAgeSeconds: Long,
    val funSecondsSinceBreak: Double,
    val level: Level,
    val parentGapAdjust: Int = 0,
    val demoGapMinutesOverride: Int? = null
)

class BreakScheduler(private val cfg: EngineConfig) {

    fun gapMinutes(level: Level, parentAdjust: Int, demoOverride: Int? = null): Int {
        if (demoOverride != null && demoOverride > 0) return demoOverride
        val base = cfg.breaks.gapMinutes[level.name] ?: 20
        return (base + parentAdjust).coerceIn(cfg.breaks.gapFloorMinutes, cfg.breaks.gapCeilingMinutes)
    }

    fun isDue(state: BreakState): Boolean {
        if (!state.breaksEnabled) return false
        if (!state.isFunAppForeground) return false
        if (state.inCall || state.otherOverlayShowing) return false
        if (state.pauseActive || state.nightRestActive || state.budgetExhausted) return false
        val minSessionSec = if (state.demoGapMinutesOverride != null) 5L else cfg.breaks.minSessionSecondsBeforeFirstBreak.toLong()
        if (state.sessionAgeSeconds < minSessionSec) return false
        val gapSeconds = gapMinutes(state.level, state.parentGapAdjust, state.demoGapMinutesOverride) * 60.0
        return state.funSecondsSinceBreak >= gapSeconds
    }

    /**
     * Weighted 10-slot rotation built from the parent's priority ranking:
     *   Rank 1 -> 5 slots (50% majority)
     *   Rank 2 -> 3 slots (30%)
     *   Rank 3 -> 1 slot  (10%)
     *   Rank 4 -> 1 slot  (10%)
     * Falls back to the highest-ranked eligible category if a slot cannot run
     * (e.g. DRAWING for Class 4+ or READ_ALOUD without microphone).
     */
    fun kindFor(
        breakCounter: Int,
        micAllowed: Boolean,
        hasReadAloudItems: Boolean = true,
        classLevel: Int = 5,
        hasDrawingItems: Boolean = true,
        categoryOrder: List<ItemKind> = emptyList()
    ): ItemKind {
        fun isEligible(kind: ItemKind): Boolean = when (kind) {
            ItemKind.READ_ALOUD -> micAllowed && hasReadAloudItems
            ItemKind.DRAWING -> classLevel <= 3 && hasDrawingItems
            ItemKind.QUIZ, ItemKind.PUZZLE -> true
        }

        val normalizedOrder = if (categoryOrder.isNotEmpty()) {
            val base = categoryOrder.distinct()
            val missing = DEFAULT_CATEGORY_ORDER.filter { it !in base }
            base + missing
        } else {
            emptyList()
        }

        if (normalizedOrder.isNotEmpty()) {
            val weights = listOf(5, 3, 1, 1)
            val weighted = buildList {
                normalizedOrder.forEachIndexed { idx, kind ->
                    val w = weights.getOrElse(idx) { 1 }
                    repeat(w) { add(kind) }
                }
            }
            val slot = weighted[Math.floorMod(breakCounter, weighted.size)]
            if (isEligible(slot)) return slot
            return normalizedOrder.firstOrNull(::isEligible) ?: ItemKind.QUIZ
        }

        val rotation = cfg.breaks.rotation
        if (rotation.isEmpty()) return ItemKind.QUIZ
        val rawName = rotation[Math.floorMod(breakCounter, rotation.size)]
        val slot = runCatching { ItemKind.valueOf(rawName) }.getOrDefault(ItemKind.QUIZ)
        return if (isEligible(slot)) slot else ItemKind.QUIZ
    }

    companion object {
        val DEFAULT_CATEGORY_ORDER: List<ItemKind> = listOf(
            ItemKind.QUIZ,
            ItemKind.PUZZLE,
            ItemKind.READ_ALOUD,
            ItemKind.DRAWING
        )

        fun parseCategoryOrder(csv: String): List<ItemKind> {
            val parsed = csv.split(",")
                .mapNotNull { raw -> runCatching { ItemKind.valueOf(raw.trim().uppercase()) }.getOrNull() }
                .distinct()
            val missing = DEFAULT_CATEGORY_ORDER.filter { it !in parsed }
            return parsed + missing
        }

        fun categoryOrderToCsv(order: List<ItemKind>): String {
            val clean = order.distinct()
            val missing = DEFAULT_CATEGORY_ORDER.filter { it !in clean }
            return (clean + missing).joinToString(",") { it.name }
        }

        fun weightPercentForRank(rankIndex: Int): Int = when (rankIndex) {
            0 -> 50
            1 -> 30
            2 -> 10
            else -> 10
        }
    }
}
