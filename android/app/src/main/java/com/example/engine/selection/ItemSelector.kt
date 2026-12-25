package com.example.engine.selection

import com.example.engine.config.EngineConfig
import com.example.engine.config.ItemFormat
import com.example.engine.config.ItemKind
import com.example.engine.config.Lang
import com.example.engine.config.Subject
import kotlin.math.abs
import kotlin.random.Random

data class EngineContentItem(
    val id: String,
    val kind: ItemKind,
    val format: ItemFormat,
    val subject: Subject,
    val classLevel: Int,
    val lang: Lang,
    val topic: String,
    val difficulty: Int,
    val prompt: String,
    val ttsText: String? = null,
    val options: List<String> = emptyList(),
    val answer: String = "",
    val hint: String? = null,
    val explanation: String? = null,
    val speakable: Boolean = false,
    val reviewed: Boolean = false,
    val text: String? = null
)

data class ReviewEntry(
    val itemId: String,
    val firstBreakNo: Int,
    val nextDueBreakNo: Int,
    val remaining: Int
)

data class SelectionContext(
    val breakNo: Int,
    val kind: ItemKind,
    val classLevel: Int,
    val learningLanguage: Lang,
    val weakSubjects: Set<Subject>,
    val preferredTopics: Set<String>,
    val subjectDifficulties: Map<Subject, Int>,
    val readingDifficulty: Int,
    val lastReadAloudLang: Lang? = null,
    val recentItemIds: Set<String>,
    val pendingReviews: List<ReviewEntry>,
    val catalog: List<EngineContentItem>,
    val reviewedOnly: Boolean = false,
    val excludeItemIds: Set<String> = emptySet(),
    val recentTexts: Set<String> = emptySet(),
    val recentItemOrder: List<String> = emptyList()
)

data class SelectedItem(
    val item: EngineContentItem,
    val isReview: Boolean,
    val reviewEntry: ReviewEntry? = null
)

class ItemSelector(
    private val cfg: EngineConfig,
    private val random: Random = Random.Default
) {
    /** Computes next due break number after initial break [firstBreakNo] and completed count. */
    fun scheduleNextReview(itemId: String, firstBreakNo: Int): ReviewEntry {
        val interval = cfg.repeat.everyNthBreak
        return ReviewEntry(
            itemId = itemId,
            firstBreakNo = firstBreakNo,
            nextDueBreakNo = firstBreakNo + interval,
            remaining = cfg.repeat.times
        )
    }

    fun advanceReview(entry: ReviewEntry): ReviewEntry? {
        val nextRemaining = entry.remaining - 1
        if (nextRemaining <= 0) return null
        return entry.copy(
            nextDueBreakNo = entry.nextDueBreakNo + cfg.repeat.everyNthBreak,
            remaining = nextRemaining
        )
    }

    private fun isFresh(item: EngineContentItem, ctx: SelectionContext): Boolean {
        if (item.id in ctx.excludeItemIds) return false
        if (item.id in ctx.recentItemIds) return false
        if (ctx.recentTexts.isNotEmpty() && questionSignature(item) in ctx.recentTexts) return false
        return true
    }

    private fun orderedClasses(center: Int): List<Int> {
        val c = center.coerceIn(0, 8)
        return (0..8).sortedBy { cls ->
            val dist = abs(cls - c)
            val tie = if (cls <= c) 0 else 1
            dist * 2 + tie
        }
    }

    private fun pickLeastRecentlySeen(
        pool: List<EngineContentItem>,
        ctx: SelectionContext
    ): EngineContentItem {
        if (pool.size == 1 || ctx.recentItemOrder.isEmpty()) {
            return pickFromPool(pool, ctx, useTopicWeights = false)
        }
        val rankById = HashMap<String, Int>(ctx.recentItemOrder.size * 2)
        ctx.recentItemOrder.forEachIndexed { idx, id ->
            // index 0 = most recent; keep the smallest index (most recently seen)
            rankById.putIfAbsent(id, idx)
        }
        val maxRank = pool.maxOf { item -> rankById[item.id] ?: Int.MAX_VALUE }
        val oldestPool = pool.filter { (rankById[it.id] ?: Int.MAX_VALUE) == maxRank }
        return pickFromPool(oldestPool, ctx, useTopicWeights = false)
    }

    fun next(ctx: SelectionContext): SelectedItem? {
        val usableCatalog = if (ctx.reviewedOnly) ctx.catalog.filter { it.reviewed } else ctx.catalog
        if (usableCatalog.isEmpty()) return null

        val effectiveKind = if (ctx.kind == ItemKind.DRAWING && ctx.classLevel > 3) ItemKind.QUIZ else ctx.kind
        val effCtx = if (effectiveKind != ctx.kind) ctx.copy(kind = effectiveKind) else ctx

        // 1. Due review first (only in QUIZ/PUZZLE slots and never if repeated within the no-repeat window)
        if (effectiveKind != ItemKind.READ_ALOUD && effectiveKind != ItemKind.DRAWING) {
            val due = effCtx.pendingReviews
                .filter { it.remaining > 0 && it.nextDueBreakNo <= effCtx.breakNo && it.itemId !in effCtx.excludeItemIds }
                .sortedBy { it.nextDueBreakNo }
            for (review in due) {
                val item = usableCatalog.firstOrNull { it.id == review.itemId }
                if (item != null &&
                    isFresh(item, effCtx) &&
                    (item.kind != ItemKind.DRAWING || effCtx.classLevel <= 3)
                ) {
                    return SelectedItem(item = item, isReview = true, reviewEntry = review)
                }
            }
        }

        val waitingReviewIds = effCtx.pendingReviews.filter { it.remaining > 0 }.map { it.itemId }.toSet()
        val effectiveClass = effCtx.classLevel.coerceIn(0, 8)
        val classOrder = orderedClasses(effectiveClass)

        // 2. Strict no-repeat pass (by BOTH item ID AND question text), starting at child's class
        //    and expanding outward to adjacent classes before ever allowing a repeat.
        for (targetClass in classOrder) {
            val isExactClass = targetClass == effectiveClass
            val pool = usableCatalog.filter { item ->
                item.classLevel == targetClass &&
                    item.kind == effectiveKind &&
                    matchesLanguage(item, effCtx) &&
                    isFresh(item, effCtx) &&
                    item.id !in waitingReviewIds
            }
            if (pool.isNotEmpty()) {
                return SelectedItem(
                    item = pickFromPool(pool, effCtx, useTopicWeights = isExactClass),
                    isReview = false
                )
            }
        }

        // 3. Still strictly no-repeat within 100, allowing items queued for future review if needed
        for (targetClass in classOrder) {
            val pool = usableCatalog.filter { item ->
                item.classLevel == targetClass &&
                    item.kind == effectiveKind &&
                    matchesLanguage(item, effCtx) &&
                    isFresh(item, effCtx)
            }
            if (pool.isNotEmpty()) {
                return SelectedItem(
                    item = pickFromPool(pool, effCtx, useTopicWeights = false),
                    isReview = false
                )
            }
        }

        // 4. Any class & language, still strictly no-repeat (by ID and text)
        val freshAnyLang = usableCatalog.filter { item ->
            item.kind == effectiveKind && isFresh(item, effCtx)
        }
        if (freshAnyLang.isNotEmpty()) {
            return SelectedItem(
                item = pickFromPool(freshAnyLang, effCtx, useTopicWeights = false),
                isReview = false
            )
        }

        // 5. All unique items exhausted (e.g. >40 drawings or >30 reading lines in last 100):
        //    pick the least-recently-seen item so the gap between repeats is as large as possible.
        val fallbackNotExcludedLang = usableCatalog.filter {
            it.kind == effectiveKind && it.id !in effCtx.excludeItemIds && matchesLanguage(it, effCtx)
        }
        if (fallbackNotExcludedLang.isNotEmpty()) {
            return SelectedItem(item = pickLeastRecentlySeen(fallbackNotExcludedLang, effCtx), isReview = false)
        }

        val fallbackAnyLangNotExcluded = usableCatalog.filter {
            it.kind == effectiveKind && it.id !in effCtx.excludeItemIds
        }
        if (fallbackAnyLangNotExcluded.isNotEmpty()) {
            return SelectedItem(item = pickLeastRecentlySeen(fallbackAnyLangNotExcluded, effCtx), isReview = false)
        }

        val fallbackPool = usableCatalog.filter { it.kind == effectiveKind && matchesLanguage(it, effCtx) }
            .ifEmpty { usableCatalog.filter { it.kind == effectiveKind } }
        if (fallbackPool.isNotEmpty()) {
            return SelectedItem(item = pickLeastRecentlySeen(fallbackPool, effCtx), isReview = false)
        }

        return null
    }

    companion object {
        private val MULTI_SPACE = Regex("\\s+")

        /**
         * Stable normalized signature used to prevent repeating the same question text
         * even when multiple pack items share the same prompt under different IDs.
         */
        fun questionSignature(item: EngineContentItem): String {
            return when (item.kind) {
                ItemKind.READ_ALOUD -> normalize(item.text ?: item.prompt)
                ItemKind.PUZZLE -> {
                    val p = normalize(item.prompt)
                    if (item.format == ItemFormat.ODD_ONE_OUT && item.options.isNotEmpty()) {
                        "$p|${item.options.map(::normalize).sorted().joinToString(",")}"
                    } else p
                }
                else -> normalize(item.prompt)
            }
        }

        fun normalize(raw: String): String =
            raw.trim().lowercase().replace(MULTI_SPACE, " ")
    }

    private fun matchesLanguage(item: EngineContentItem, ctx: SelectionContext): Boolean {
        return when (item.kind) {
            ItemKind.READ_ALOUD -> {
                val desired = if (ctx.lastReadAloudLang == Lang.EN) Lang.HI else Lang.EN
                // Prefer alternating language, fall back later if pool empty
                item.lang == desired
            }
            else -> when (item.subject) {
                Subject.ENGLISH -> item.lang == Lang.EN
                Subject.HINDI -> item.lang == Lang.HI
                Subject.MATHS, Subject.EVS -> item.lang == ctx.learningLanguage
            }
        }
    }

    private fun pickFromPool(
        pool: List<EngineContentItem>,
        ctx: SelectionContext,
        useTopicWeights: Boolean
    ): EngineContentItem {
        if (ctx.kind == ItemKind.READ_ALOUD) {
            return pickNearestDifficulty(pool, ctx.readingDifficulty, useTopicWeights, ctx.preferredTopics)
        }

        val bySubject = pool.groupBy { it.subject }
        val subjectWeights = bySubject.keys.map { subject ->
            val w = if (subject in ctx.weakSubjects) {
                cfg.selection.weakSubjectWeight
            } else {
                cfg.selection.otherSubjectWeight
            }
            subject to w
        }
        val chosenSubject = weightedPick(subjectWeights)
        val subjectPool = bySubject[chosenSubject] ?: pool
        val targetDiff = ctx.subjectDifficulties[chosenSubject]
            ?: if (ctx.classLevel <= 1) cfg.difficulty.startClass1 else cfg.difficulty.startDefault
        return pickNearestDifficulty(subjectPool, targetDiff, useTopicWeights, ctx.preferredTopics)
    }

    private fun pickNearestDifficulty(
        pool: List<EngineContentItem>,
        targetDifficulty: Int,
        useTopicWeights: Boolean,
        preferredTopics: Set<String>
    ): EngineContentItem {
        // Order: d, d-1, d+1, d-2, d+2, ...
        val bestDiff = pool.minByOrNull { item ->
            val dist = abs(item.difficulty - targetDifficulty)
            val tieBreaker = if (item.difficulty < targetDifficulty) 0 else 1
            dist * 10 + tieBreaker
        }?.difficulty ?: targetDifficulty

        val diffPool = pool.filter { it.difficulty == bestDiff }
        if (!useTopicWeights || preferredTopics.isEmpty()) {
            return diffPool[random.nextInt(diffPool.size)]
        }
        val weighted = diffPool.map { item ->
            val w = if (item.topic in preferredTopics) {
                cfg.selection.preferredTopicWeight
            } else {
                1
            }
            item to w
        }
        return weightedPick(weighted)
    }

    private fun <T> weightedPick(entries: List<Pair<T, Int>>): T {
        val total = entries.sumOf { it.second.coerceAtLeast(1) }
        var roll = random.nextInt(total)
        for ((value, weight) in entries) {
            roll -= weight.coerceAtLeast(1)
            if (roll < 0) return value
        }
        return entries.last().first
    }
}
