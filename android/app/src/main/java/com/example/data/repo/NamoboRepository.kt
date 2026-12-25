package com.example.data.repo

import com.example.Features
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.example.BuildConfig
import com.example.data.config.EngineConfigLoader
import com.example.data.content.ContentLoader
import com.example.data.content.toEngineItem
import com.example.data.db.NamoboDatabase
import com.example.data.db.entity.*
import com.example.data.prefs.AppPrefs
import com.example.data.prefs.PreferencesStore
import com.example.engine.attempts.AttemptPolicy
import com.example.engine.breaks.BreakScheduler
import com.example.engine.budget.FunBudget
import com.example.engine.config.*
import com.example.engine.difficulty.DifficultyTracker
import com.example.engine.difficulty.SkillProgress
import com.example.engine.level.LevelCalculator
import com.example.engine.level.LevelInputs
import com.example.engine.selection.*
import com.example.engine.speech.ReadAloudScorer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.random.Random

data class AppUsageRow(
    val packageName: String,
    val label: String,
    val category: String,
    val seconds: Int
) {
    val minutes: Int get() = seconds / 60
}

data class ChildDailySummary(
    val child: ChildProfileEntity,
    val funMinutesToday: Int,
    val learningAppMinutesToday: Int,
    val namoboLearningMinutesToday: Int,
    val starsToday: Int,
    val totalStars: Int,
    val blockedAttemptsToday: Int,
    val firstTryRateWeek: Int,
    val readAloudAvgWeek: Int,
    val observationDaysLeft: Int,
    val isInObservation: Boolean,
    val baselineFunMinutes: Int,
    val weekFunMinutes: List<Pair<String, Int>>, // date label -> mins
    val weekLearningMinutes: List<Pair<String, Int>>,
    val todayBudgetMinutes: Int?,
    val budgetUsedMinutes: Int,
    val recheckDue: Boolean,
    val popupsToday: Int = 0,
    val popupsWeek: Int = 0,
    val appBreakdownToday: List<AppUsageRow> = emptyList(),
    val appBreakdownWeek: List<AppUsageRow> = emptyList()
)

data class SessionSummary(
    val durationMinutes: Int,
    val funMinutes: Int,
    val learningMinutes: Int,
    val correctAnswers: Int,
    val totalAnswered: Int,
    val starsEarned: Int
)

/** Builds privacy-safe sync payloads — strictly omits nickname, avatar, and parent name. */
object SyncPayloadBuilder {
    fun buildChildPayload(child: ChildProfileEntity): Map<String, Any?> = mapOf(
        "id" to child.id,
        "age" to child.age,
        "birthYear" to child.birthYear,
        "birthMonth" to child.birthMonth,
        "classLevel" to child.classLevel,
        "learningLanguage" to child.learningLanguage,
        "weakSubjects" to child.weakSubjectsCsv.split(",").filter { it.isNotBlank() },
        "topics" to child.topicsCsv.split(",").filter { it.isNotBlank() },
        "skills" to child.skillsCsv.split(",").filter { it.isNotBlank() },
        "mainUses" to child.mainUsesCsv.split(",").filter { it.isNotBlank() },
        "parentCanHelp" to child.parentCanHelp,
        "dailyEstimate" to child.dailyEstimate,
        "currentLevel" to child.currentLevel,
        "isProvisional" to child.isProvisional,
        "observationSkipped" to child.observationSkipped,
        "nightRestOn" to child.nightRestOn,
        "funBudgetOn" to child.funBudgetOn
    )

    fun buildConsentPayload(consent: ConsentRecordEntity): Map<String, Any?> = mapOf(
        "version" to consent.version,
        "acceptedAt" to consent.acceptedAt,
        "withdrawnAt" to consent.withdrawnAt
    )
}

class NamoboRepository(
    private val context: Context,
    val db: NamoboDatabase,
    val prefs: PreferencesStore,
    val configLoader: EngineConfigLoader,
    val contentLoader: ContentLoader,
    private val baseClock: Clock = Clock.systemDefaultZone(),
    private val random: Random = Random.Default
) {
    val config: EngineConfig get() = configLoader.load()
    val levelCalc get() = LevelCalculator(config)
    val scheduler get() = BreakScheduler(config)
    val attemptPolicy get() = AttemptPolicy(config)
    val difficultyTracker get() = DifficultyTracker(config)
    val funBudget get() = FunBudget(config)
    val readAloudScorer get() = ReadAloudScorer(config)

    suspend fun effectiveNow(): Instant {
        val offsetDays = prefs.current().demoClockOffsetDays.toLong()
        return baseClock.instant().plus(offsetDays, ChronoUnit.DAYS)
    }

    suspend fun effectiveDate(): LocalDate {
        return effectiveNow().atZone(baseClock.zone).toLocalDate()
    }

    suspend fun effectiveTime(): LocalTime {
        return LocalTime.now(baseClock)
    }

    fun observeChildren(): Flow<List<ChildProfileEntity>> = db.childDao().observeAll()
    fun observeChild(id: String): Flow<ChildProfileEntity?> = db.childDao().observeById(id)
    fun observeAppRules(): Flow<List<AppRuleEntity>> = db.appRuleDao().observeAll()
    fun observeCheckins(): Flow<List<ParentCheckinEntity>> = db.parentDao().observeCheckins()
    fun observeLatestConsent(): Flow<ConsentRecordEntity?> = db.parentDao().observeLatestConsent()
    fun observeLevels(childId: String): Flow<List<LevelRecordEntity>> = db.childDao().observeLevels(childId)
    fun observeTotalStars(childId: String): Flow<Int> = db.learningDao().observeTotalStars(childId)
    fun observeTodayStars(childId: String, date: String): Flow<Int> = db.learningDao().observeTodayStars(childId, date)
    fun observeUsageForDate(childId: String, date: String): Flow<List<UsageHourlyEntity>> = db.usageDao().observeUsageForDate(childId, date)

    suspend fun ensureInitialized() {
        contentLoader.ensurePackLoaded()
        if (db.appRuleDao().getAll().isEmpty()) {
            syncInstalledApps()
        }
    }

    suspend fun saveConsent(parentName: String, relationship: String, items: List<String>) {
        db.parentDao().insertConsent(
            ConsentRecordEntity(
                id = UUID.randomUUID().toString(),
                version = 1,
                parentName = parentName.trim(),
                relationship = relationship.trim(),
                itemsCsv = items.joinToString(","),
                acceptedAt = effectiveNow().toEpochMilli()
            )
        )
    }

    suspend fun addChildWithChecklist(
        nickname: String,
        avatarId: Int,
        age: Int,
        birthYear: Int = 0,
        birthMonth: Int = 0,
        classLevel: Int,
        learningLanguage: String,
        weakSubjects: Set<String>,
        topics: Set<String>,
        skills: Set<String>,
        mainUses: Set<String>,
        parentCanHelp: Boolean,
        dailyEstimate: DailyEstimate,
        checklistAnswers: List<Int>
    ): Pair<ChildProfileEntity, LevelRecordEntity> = withContext(Dispatchers.IO) {
        val nowMs = effectiveNow().toEpochMilli()
        val today = effectiveDate().toString()
        val result = levelCalc.provisional(dailyEstimate, checklistAnswers)
        val childId = UUID.randomUUID().toString()
        val nightDefault = false
        val budgetDefault = false
        val baseline = config.level.provisional.dailyEstimateMinutes[dailyEstimate.name] ?: 90.0

        val child = ChildProfileEntity(
            id = childId,
            nickname = nickname.trim().take(24),
            avatarId = avatarId,
            age = age,
            birthYear = birthYear,
            birthMonth = birthMonth,
            classLevel = classLevel,
            learningLanguage = learningLanguage,
            weakSubjectsCsv = weakSubjects.joinToString(","),
            topicsCsv = topics.joinToString(","),
            skillsCsv = skills.joinToString(","),
            mainUsesCsv = mainUses.joinToString(","),
            parentCanHelp = parentCanHelp,
            dailyEstimate = dailyEstimate.name,
            createdAt = nowMs,
            currentLevel = result.level.name,
            currentScore = result.score,
            isProvisional = true,
            levelSince = today,
            nextRecheckAt = effectiveDate().plusDays(config.level.recheckDays.toLong()).toString(),
            baselineFunMinutes = baseline,
            nightRestOn = nightDefault,
            nightStart = config.nightWindow.start,
            nightEnd = config.nightWindow.end,
            funBudgetOn = budgetDefault
        )
        db.childDao().upsert(child)

        db.childDao().insertChecklist(
            ChecklistResponseEntity(
                id = UUID.randomUUID().toString(),
                childId = childId,
                answersCsv = checklistAnswers.joinToString(","),
                score = checklistAnswers.sum(),
                takenAt = nowMs
            )
        )

        val levelRecord = LevelRecordEntity(
            id = UUID.randomUUID().toString(),
            childId = childId,
            level = result.level.name,
            score = result.score,
            subScoresJson = JSONObject(result.subScores).toString(),
            isProvisional = true,
            windowStart = today,
            windowEnd = today,
            computedAt = nowMs,
            reason = "PROVISIONAL"
        )
        db.childDao().insertLevel(levelRecord)

        // Init subject difficulties
        val startDiff = difficultyTracker.initialDifficulty(classLevel)
        listOf("MATHS", "ENGLISH", "HINDI", "EVS", "READING").forEach { subj ->
            db.learningDao().upsertSkill(SubjectSkillEntity(childId, subj, startDiff, 0, 0))
        }
        child to levelRecord
    }

    suspend fun syncInstalledApps(): List<AppRuleEntity> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = pm.queryIntentActivities(intent, 0)
        val existing = db.appRuleDao().getAll().associateBy { it.packageName }
        // Exclude Play Store and system/exempt packages from parent picker
        val exempt = config.exemptPackages.toSet() + context.packageName + setOf(
            "com.android.vending",
            "com.android.settings"
        )
        val nowMs = effectiveNow().toEpochMilli()

        val updated = resolved.mapNotNull { info ->
            val pkg = info.activityInfo.packageName
            if (pkg in exempt || pkg.contains("dialer")) return@mapNotNull null
            if (existing.containsKey(pkg)) return@mapNotNull existing[pkg]

            val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
            AppRuleEntity(pkg, label, "BLOCKED", nowMs)
        }.distinctBy { it.packageName }.sortedBy { it.label.lowercase() }

        if (updated.isNotEmpty()) {
            db.appRuleDao().upsertAll(updated)
        }
        db.appRuleDao().getAll()
            .filter { it.packageName != "com.android.vending" && it.packageName != context.packageName }
            .sortedBy { it.label.lowercase() }
    }

    suspend fun updateAppRule(packageName: String, label: String, rule: String) {
        db.appRuleDao().upsert(AppRuleEntity(packageName, label, rule, effectiveNow().toEpochMilli()))
    }

    suspend fun recordChildAssent(childId: String, accepted: Boolean) {
        val c = db.childDao().getById(childId) ?: return
        db.childDao().upsert(c.copy(assent = if (accepted) "YES" else "NO"))
    }

    suspend fun skipObservationAndStartBreaks(childId: String) {
        val c = db.childDao().getById(childId) ?: return
        db.childDao().upsert(c.copy(observationSkipped = true))
    }

    suspend fun updateChildSettings(child: ChildProfileEntity) {
        db.childDao().upsert(child)
    }

    suspend fun updateChildProfile(
        childId: String,
        nickname: String,
        avatarId: Int,
        birthYear: Int,
        birthMonth: Int,
        age: Int,
        classLevel: Int,
        weakSubjects: Set<String>,
        topics: Set<String>
    ) = withContext(Dispatchers.IO) {
        val existing = db.childDao().getById(childId) ?: return@withContext
        db.childDao().upsert(
            existing.copy(
                nickname = nickname.trim().take(24).ifBlank { existing.nickname },
                avatarId = avatarId,
                birthYear = birthYear,
                birthMonth = birthMonth,
                age = age.coerceIn(1, 18),
                classLevel = classLevel.coerceIn(0, 8),
                weakSubjectsCsv = weakSubjects.joinToString(","),
                topicsCsv = topics.joinToString(",")
            )
        )
    }

    suspend fun grantExtraFunMinutes(childId: String, extraMinutes: Int = 15) {
        val c = db.childDao().getById(childId) ?: return
        val today = effectiveDate().toString()
        val prev = if (c.extraBudgetMinutesDate == today) c.extraBudgetMinutes else 0
        db.childDao().upsert(c.copy(extraBudgetMinutesDate = today, extraBudgetMinutes = prev + extraMinutes))
    }

    fun averageLevel(children: List<ChildProfileEntity>): Level {
        if (children.isEmpty()) return Level.YELLOW
        val avgScore = children.map { it.currentScore }.average()
        return levelCalc.levelForScore(avgScore)
    }

    fun averageClassLevel(children: List<ChildProfileEntity>, fallback: Int): Int {
        if (children.isEmpty()) return fallback
        return kotlin.math.round(children.map { it.classLevel }.average()).toInt().coerceIn(0, 8)
    }

    suspend fun selectNextItem(
        child: ChildProfileEntity,
        kind: ItemKind,
        isPractice: Boolean = false,
        subjectFilter: Subject? = null,
        langOverride: Lang? = null,
        classLevelOverride: Int? = null,
        excludeItemIds: Set<String> = emptySet(),
        extraRecentItemOrder: List<String> = emptyList()
    ): SelectedItem? = withContext(Dispatchers.IO) {
        contentLoader.ensurePackLoaded()
        val p = prefs.current()
        val effectiveClass = (classLevelOverride ?: child.classLevel).coerceIn(0, 8)
        val effectiveKind = if (kind == ItemKind.DRAWING && effectiveClass > 3) ItemKind.QUIZ else kind
        val classWindow = listOf(effectiveClass, (effectiveClass - 1).coerceAtLeast(0), (effectiveClass + 1).coerceAtMost(8)).distinct()
        val noRepeatWindow = config.selection.noRepeatWithinBreaks.coerceAtLeast(100)

        // Most-recent-first order combining DB history (100 breaks/practice) + in-memory shown IDs
        val dbRecentOrder = db.learningDao().getRecentBreaks(child.id, noRepeatWindow).map { it.itemId }
        val combinedOrder = buildList {
            addAll(extraRecentItemOrder)
            addAll(dbRecentOrder)
        }.distinct().take(noRepeatWindow)
        val recentIds = combinedOrder.toSet()

        // Resolve normalized text signatures for all recently shown items in a single small indexed query
        val recentTexts = if (recentIds.isEmpty()) {
            emptySet()
        } else {
            val lookupIds = recentIds.toList()
            buildSet {
                lookupIds.chunked(200).forEach { chunk ->
                    db.learningDao().getContentByIds(chunk).forEach { entity ->
                        add(ItemSelector.questionSignature(entity.toEngineItem()))
                    }
                }
            }
        }

        val reviews = if (isPractice || subjectFilter != null) emptyList() else {
            db.learningDao().getPendingReviews(child.id).map {
                ReviewEntry(it.itemId, it.firstBreakNo, it.nextDueBreakNo, it.remaining)
            }
        }
        val skills = db.learningDao().getSkills(child.id)
        val subjDiffs = skills.filter { it.subject != "READING" }.mapNotNull { s ->
            runCatching { Subject.valueOf(s.subject) to s.difficulty }.getOrNull()
        }.toMap()
        val readingDiff = skills.firstOrNull { it.subject == "READING" }?.difficulty
            ?: difficultyTracker.initialDifficulty(effectiveClass)

        val weakSubjects = if (isPractice && subjectFilter == null) {
            // Truly random spread across all subjects in Learning Lab when no specific subject is selected
            emptySet()
        } else {
            child.weakSubjectsCsv.split(",")
                .mapNotNull { runCatching { Subject.valueOf(it.trim()) }.getOrNull() }.toSet()
        }
        val preferredTopics = child.topicsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val reviewedOnly = BuildConfig.REVIEWED_ONLY && !p.demoMode

        val effectiveLastRaLang = when (langOverride) {
            Lang.EN -> Lang.HI // forces ItemSelector to pick EN
            Lang.HI -> Lang.EN // forces ItemSelector to pick HI
            null -> child.lastReadAloudLang?.let { Lang.fromCode(it) }
        }

        // First query only the local class window (~90–500 rows) for speed
        val localRows = when {
            subjectFilter != null && langOverride != null -> {
                db.learningDao().getContentByKindSubjectAndClasses(effectiveKind.name, subjectFilter.name, classWindow)
                    .filter { it.lang == langOverride.code }
                    .ifEmpty {
                        db.learningDao().getContentByKindSubjectAndClasses(effectiveKind.name, subjectFilter.name, classWindow)
                    }
            }
            subjectFilter != null -> {
                db.learningDao().getContentByKindSubjectAndClasses(effectiveKind.name, subjectFilter.name, classWindow)
            }
            langOverride != null -> {
                db.learningDao().getContentByKindLangAndClasses(effectiveKind.name, langOverride.code, classWindow)
            }
            else -> {
                db.learningDao().getContentByKindAndClasses(effectiveKind.name, classWindow)
            }
        }
        val localItems = localRows.map { it.toEngineItem() }
        val hasFreshLocal = localItems.any { item ->
            item.id !in excludeItemIds &&
                item.id !in recentIds &&
                ItemSelector.questionSignature(item) !in recentTexts
        }

        // Only widen to all classes of the matching kind when the local class window has no unseen questions left
        val filteredCatalog = if (hasFreshLocal && localItems.isNotEmpty()) {
            localItems
        } else {
            val wideRows = when {
                subjectFilter != null -> db.learningDao().getContentByKindSubject(effectiveKind.name, subjectFilter.name)
                langOverride != null -> db.learningDao().getContentByKindAndLang(effectiveKind.name, langOverride.code)
                    .ifEmpty { db.learningDao().getContentByKind(effectiveKind.name) }
                else -> db.learningDao().getContentByKind(effectiveKind.name)
            }
            wideRows.ifEmpty { db.learningDao().getContentByKind(effectiveKind.name) }
                .map { it.toEngineItem() }
        }

        val selector = ItemSelector(config, random)
        selector.next(
            SelectionContext(
                breakNo = child.breakCounter + 1,
                kind = effectiveKind,
                classLevel = effectiveClass,
                learningLanguage = if (Features.HINDI) langOverride ?: Lang.fromCode(child.learningLanguage) else Lang.EN,
                weakSubjects = weakSubjects,
                preferredTopics = preferredTopics,
                subjectDifficulties = subjDiffs,
                readingDifficulty = readingDiff,
                lastReadAloudLang = effectiveLastRaLang,
                recentItemIds = recentIds,
                pendingReviews = reviews,
                catalog = filteredCatalog,
                reviewedOnly = reviewedOnly,
                excludeItemIds = excludeItemIds,
                recentTexts = recentTexts,
                recentItemOrder = combinedOrder
            )
        )
    }

    suspend fun getItemById(id: String): EngineContentItem? = withContext(Dispatchers.IO) {
        contentLoader.ensurePackLoaded()
        db.learningDao().getContentById(id)?.toEngineItem()
    }

    suspend fun recordBreakCompletion(
        childId: String,
        sessionId: String,
        source: String, // BREAK, PRACTICE
        item: EngineContentItem,
        isReview: Boolean,
        tries: Int,
        outcome: String, // CORRECT, FAILED_PAUSED, NO_AUDIO, DISMISSED
        rawStars: Int,
        mediaNotPaused: Boolean = false
    ): Int = withContext(Dispatchers.IO) {
        val child = db.childDao().getById(childId) ?: return@withContext 0
        val nowMs = effectiveNow().toEpochMilli()
        val today = effectiveDate().toString()
        val stars = if (source == "PRACTICE") {
            val earnedToday = db.learningDao().getPracticeStarsToday(childId, today)
            attemptPolicy.clampPracticeStars(earnedToday, rawStars)
        } else rawStars

        val breakId = UUID.randomUUID().toString()
        db.learningDao().upsertBreak(
            BreakEventEntity(
                id = breakId,
                childId = childId,
                sessionId = sessionId,
                source = source,
                kind = item.kind.name,
                format = item.format.name,
                itemId = item.id,
                subject = item.subject.name,
                classLevel = item.classLevel,
                difficulty = item.difficulty,
                isReview = isReview,
                triggeredAt = nowMs - 10_000L,
                completedAt = nowMs,
                tries = tries,
                outcome = outcome,
                stars = stars,
                mediaNotPaused = mediaNotPaused,
                configVersion = config.configVersion
            )
        )

        if (stars > 0) {
            db.learningDao().insertStar(
                StarLedgerEntity(
                    id = UUID.randomUUID().toString(),
                    childId = childId,
                    date = today,
                    at = nowMs,
                    delta = stars,
                    reason = if (item.kind == ItemKind.READ_ALOUD) "READ_ALOUD" else source
                )
            )
        }

        // Update breakCounter, spaced repetition, and adaptive difficulty for completed breaks
        if (source == "BREAK" && outcome != "DISMISSED") {
            val nextCounter = child.breakCounter + 1
            val nextLastRaLang = if (item.kind == ItemKind.READ_ALOUD) item.lang.code else child.lastReadAloudLang
            db.childDao().upsert(child.copy(breakCounter = nextCounter, lastReadAloudLang = nextLastRaLang))

            if (item.kind != ItemKind.READ_ALOUD && item.kind != ItemKind.DRAWING) {
                val selector = ItemSelector(config, random)
                if (isReview) {
                    val existing = db.learningDao().getPendingReviews(childId).firstOrNull { it.itemId == item.id }
                    if (existing != null) {
                        val adv = selector.advanceReview(ReviewEntry(existing.itemId, existing.firstBreakNo, existing.nextDueBreakNo, existing.remaining))
                        if (adv == null) db.learningDao().deleteReview(childId, item.id)
                        else db.learningDao().upsertReview(existing.copy(nextDueBreakNo = adv.nextDueBreakNo, remaining = adv.remaining))
                    }
                } else {
                    val scheduled = selector.scheduleNextReview(item.id, nextCounter)
                    db.learningDao().upsertReview(
                        ReviewQueueEntity(childId, item.id, scheduled.firstBreakNo, scheduled.nextDueBreakNo, scheduled.remaining)
                    )
                }

                // Update subject difficulty (review items never change difficulty)
                val currSkill = db.learningDao().getSkills(childId).firstOrNull { it.subject == item.subject.name }
                    ?: SubjectSkillEntity(childId, item.subject.name, difficultyTracker.initialDifficulty(child.classLevel), 0, 0)
                val nextProg = difficultyTracker.recordQuizResult(
                    SkillProgress(currSkill.difficulty, currSkill.firstTryStreak, currSkill.struggleStreak),
                    tries = tries,
                    failed = outcome == "FAILED_PAUSED",
                    isReview = isReview
                )
                db.learningDao().upsertSkill(currSkill.copy(difficulty = nextProg.difficulty, firstTryStreak = nextProg.firstTryStreak, struggleStreak = nextProg.struggleStreak))
            }
        }
        stars
    }

    suspend fun recordReadAloudAttempt(
        childId: String,
        breakId: String,
        itemId: String,
        attemptNo: Int,
        accuracy: Double,
        missedWords: List<String>,
        recognizer: String
    ) {
        db.learningDao().insertReadAloudResult(
            ReadAloudResultEntity(
                id = UUID.randomUUID().toString(),
                breakId = breakId,
                itemId = itemId,
                attemptNo = attemptNo,
                accuracy = accuracy,
                missedWordsCsv = missedWords.joinToString(","),
                recognizer = recognizer
            )
        )
        if (attemptNo == 1) {
            val c = db.childDao().getById(childId) ?: return
            val curr = db.learningDao().getSkills(childId).firstOrNull { it.subject == "READING" }
                ?: SubjectSkillEntity(childId, "READING", difficultyTracker.initialDifficulty(c.classLevel), 0, 0)
            val next = difficultyTracker.recordReadAloudResult(
                SkillProgress(curr.difficulty, curr.firstTryStreak, curr.struggleStreak),
                firstAttemptAccuracy = accuracy,
                finalBestAccuracy = accuracy
            )
            db.learningDao().upsertSkill(curr.copy(difficulty = next.difficulty, firstTryStreak = next.firstTryStreak, struggleStreak = next.struggleStreak))
        }
    }

    suspend fun recordWeeklyCheckin(fights: Int, sleep: Int, outdoorPlay: Int) {
        db.parentDao().insertCheckin(
            ParentCheckinEntity(
                id = UUID.randomUUID().toString(),
                weekStart = effectiveDate().minusDays(6).toString(),
                fights = fights,
                sleep = sleep,
                outdoorPlay = outdoorPlay,
                at = effectiveNow().toEpochMilli()
            )
        )
    }

    suspend fun evaluateObservationAndLevel(childId: String, forceDemoFinish: Boolean = false): LevelRecordEntity? = withContext(Dispatchers.IO) {
        val child = db.childDao().getById(childId) ?: return@withContext null
        val today = effectiveDate()
        val obsStartStr = child.observationStart ?: return@withContext null
        val obsStart = LocalDate.parse(obsStartStr)
        val daysElapsed = ChronoUnit.DAYS.between(obsStart, today).toInt()
        val obsDays = config.observation.days

        val shouldComputeFirst = child.isProvisional && (forceDemoFinish || daysElapsed >= obsDays)
        val nextRecheck = child.nextRecheckAt?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val shouldRecheck = !child.isProvisional && nextRecheck != null && !today.isBefore(nextRecheck)

        if (!shouldComputeFirst && !shouldRecheck) return@withContext null

        val windowStart = today.minusDays((config.level.windowDays - 1).toLong())
        val usage = db.usageDao().getUsageInRange(childId, windowStart.toString(), today.toString())
        val activeDays = usage.map { it.date }.toSet().size
        if (shouldComputeFirst && !forceDemoFinish && activeDays < config.observation.minActiveDays && daysElapsed < obsDays + config.observation.maxExtraDays) {
            return@withContext null
        }

        val funSecTotal = usage.filter { it.category == "FUN" }.sumOf { it.seconds }
        val nightStart = LocalTime.parse(child.nightStart)
        val nightEnd = LocalTime.parse(child.nightEnd)
        val nightFunSec = usage.filter { it.category == "FUN" }.filter { entry ->
            com.example.engine.budget.NightWindow.contains(LocalTime.of(entry.hour, 0), nightStart, nightEnd)
        }.sumOf { it.seconds }

        val windowStartMs = windowStart.atStartOfDay(baseClock.zone).toInstant().toEpochMilli()
        val windowEndMs = today.plusDays(1).atStartOfDay(baseClock.zone).toInstant().toEpochMilli()
        val sessions = db.usageDao().getSessionsInWindow(childId, windowStartMs, windowEndMs)
        val daysDenom = config.level.windowDays.toDouble()
        val funMinPerDay = (funSecTotal / 60.0) / daysDenom
        val nightMinPerDay = (nightFunSec / 60.0) / daysDenom
        val sessionsPerDay = sessions.size.toDouble() / daysDenom
        val checklist = db.childDao().getLatestChecklist(childId)?.answersCsv
            ?.split(",")?.mapNotNull { it.toIntOrNull() } ?: List(10) { 1 }

        val computed = levelCalc.compute(LevelInputs(funMinPerDay, nightMinPerDay, sessionsPerDay, checklist))
        val finalLevel = levelCalc.nextLevel(
            current = runCatching { Level.valueOf(child.currentLevel) }.getOrNull(),
            computed = computed.level,
            isFirstReal = shouldComputeFirst
        )

        val record = LevelRecordEntity(
            id = UUID.randomUUID().toString(),
            childId = childId,
            level = finalLevel.name,
            score = computed.score,
            subScoresJson = JSONObject(computed.subScores).toString(),
            isProvisional = false,
            windowStart = windowStart.toString(),
            windowEnd = today.toString(),
            computedAt = effectiveNow().toEpochMilli(),
            reason = if (shouldComputeFirst) "FIRST" else "RECHECK"
        )
        db.childDao().insertLevel(record)
        db.childDao().upsert(
            child.copy(
                currentLevel = finalLevel.name,
                currentScore = computed.score,
                isProvisional = false,
                levelSince = today.toString(),
                nextRecheckAt = today.plusDays(config.level.recheckDays.toLong()).toString(),
                baselineFunMinutes = if (shouldComputeFirst) funMinPerDay.coerceAtLeast(30.0) else child.baselineFunMinutes,
                nightRestOn = false,
                funBudgetOn = false
            )
        )
        record
    }

    data class TopicOption(val code: String, val subject: String, val nameEn: String, val nameHi: String)

    fun loadTopics(): List<TopicOption> = runCatching {
        val text = context.assets.open("content/topics.json").bufferedReader().use { it.readText() }
        val arr = JSONObject(text).getJSONArray("topics")
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    TopicOption(
                        code = obj.getString("code"),
                        subject = obj.getString("subject"),
                        nameEn = obj.getString("nameEn"),
                        nameHi = obj.getString("nameHi")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    /** Flushes active Kid Mode session usage into UsageHourly so reports show fresh real-time app minutes. */
    suspend fun flushActiveSessionUsage() = withContext(Dispatchers.IO) {
        val p = prefs.current()
        if (!p.kidModeActive || p.activeSessionId.isEmpty() || p.activeChildId.isEmpty()) return@withContext
        val session = db.usageDao().getSession(p.activeSessionId) ?: return@withContext
        val nowMs = effectiveNow().toEpochMilli()
        val rules = db.appRuleDao().getAll().associateBy { it.packageName }
        val exempt = config.exemptPackages.toSet()
        val slices = com.example.kidmode.UsageAggregator.readSessionUsageFromSystem(
            context = context,
            childId = session.childId,
            sessionStartMs = session.startAt,
            sessionEndMs = nowMs,
            categoryForPackage = { pkg ->
                when {
                    pkg == context.packageName || pkg in exempt -> "EXEMPT"
                    else -> rules[pkg]?.rule ?: "BLOCKED"
                }
            }
        )
        if (slices.isNotEmpty()) {
            db.usageDao().upsertHourlyAll(slices)
        }
    }

    suspend fun loadChildSummary(childId: String): ChildDailySummary? = withContext(Dispatchers.IO) {
        val child = db.childDao().getById(childId) ?: return@withContext null
        val today = effectiveDate()
        val todayStr = today.toString()
        val startWeek = today.minusDays(6)
        val usageWeek = db.usageDao().getUsageInRange(childId, startWeek.toString(), todayStr)
        val usageToday = usageWeek.filter { it.date == todayStr }
        val ruleLabels = db.appRuleDao().getAll().associateBy({ it.packageName }, { it.label })

        val funToday = usageToday.filter { it.category == "FUN" }.sumOf { it.seconds } / 60
        val learnAppToday = usageToday.filter { it.category == "LEARNING" }.sumOf { it.seconds } / 60

        fun buildBreakdown(rows: List<UsageHourlyEntity>): List<AppUsageRow> {
            return rows
                .filter { it.category == "FUN" || it.category == "LEARNING" }
                .groupBy { it.packageName }
                .map { (pkg, entries) ->
                    val label = ruleLabels[pkg] ?: runCatching {
                        val info = context.packageManager.getApplicationInfo(pkg, 0)
                        context.packageManager.getApplicationLabel(info).toString()
                    }.getOrDefault(pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() })
                    AppUsageRow(
                        packageName = pkg,
                        label = label,
                        category = entries.first().category,
                        seconds = entries.sumOf { it.seconds }
                    )
                }
                .filter { it.seconds > 0 }
                .sortedByDescending { it.seconds }
        }

        val startWeekMs = startWeek.atStartOfDay(baseClock.zone).toInstant().toEpochMilli()
        val endTodayMs = today.plusDays(1).atStartOfDay(baseClock.zone).toInstant().toEpochMilli()
        val breaksWeek = db.learningDao().getBreaksInWindow(childId, startWeekMs, endTodayMs)
            .filter { it.outcome != "DISMISSED" }
        val todayStartMs = today.atStartOfDay(baseClock.zone).toInstant().toEpochMilli()
        val breaksToday = breaksWeek.filter { it.triggeredAt >= todayStartMs }
        fun namoboBreakSeconds(events: List<com.example.data.db.entity.BreakEventEntity>): Int =
            events.sumOf { ev ->
                val completedAt = ev.completedAt
                val durSec = if (completedAt != null) ((completedAt - ev.triggeredAt) / 1000L).toInt() else -1
                if (durSec in 15..600) durSec else 45
            }
        val namoboSecToday = namoboBreakSeconds(breaksToday)
        val namoboLearnMinToday = if (namoboSecToday > 0) ((namoboSecToday + 59) / 60) else 0

        val quizBreaks = breaksWeek.filter { it.source == "BREAK" && it.kind != "READ_ALOUD" }
        val firstTryRate = if (quizBreaks.isNotEmpty()) {
            (quizBreaks.count { it.outcome == "CORRECT" && it.tries == 1 } * 100) / quizBreaks.size
        } else 0

        val raResults = db.learningDao().getReadAloudInWindow(childId, startWeekMs, endTodayMs).filter { it.attemptNo == 1 }
        val raAvg = if (raResults.isNotEmpty()) (raResults.map { it.accuracy }.average() * 100).toInt() else 0

        val weekFun = (0..6).map { offset ->
            val d = startWeek.plusDays(offset.toLong())
            val dStr = d.toString()
            val mins = usageWeek.filter { it.date == dStr && it.category == "FUN" }.sumOf { it.seconds } / 60
            d.dayOfWeek.name.take(3) to mins
        }
        val weekLearn = (0..6).map { offset ->
            val d = startWeek.plusDays(offset.toLong())
            val dStr = d.toString()
            val dayStart = d.atStartOfDay(baseClock.zone).toInstant().toEpochMilli()
            val dayEnd = d.plusDays(1).atStartOfDay(baseClock.zone).toInstant().toEpochMilli()
            val appLearnSec = usageWeek.filter { it.date == dStr && it.category == "LEARNING" }.sumOf { it.seconds }
            val dayBreaks = breaksWeek.filter { it.triggeredAt in dayStart until dayEnd }
            val totalSec = appLearnSec + namoboBreakSeconds(dayBreaks)
            val mins = if (totalSec > 0) ((totalSec + 59) / 60) else 0
            d.dayOfWeek.name.take(3) to mins
        }

        val obsDaysLeft = child.observationStart?.let {
            val elapsed = ChronoUnit.DAYS.between(LocalDate.parse(it), today).toInt()
            (config.observation.days - elapsed).coerceAtLeast(0)
        } ?: config.observation.days

        val inObs = child.isProvisional && !child.observationSkipped && obsDaysLeft > 0

        val budgetMins = if (child.funBudgetOn && !child.isProvisional) {
            val sinceDays = child.levelSince?.let { ChronoUnit.DAYS.between(LocalDate.parse(it), today) } ?: 0L
            val weekIdx = funBudget.weekIndexForDaysSinceFirstLevel(sinceDays)
            val extra = if (child.extraBudgetMinutesDate == todayStr) child.extraBudgetMinutes else 0
            funBudget.minutesFor(child.baselineFunMinutes, weekIdx, extra)
        } else null

        val starsToday = db.learningDao().getStarsForDate(childId, todayStr)
        val allStars = db.learningDao().getBreaksInWindow(childId, 0L, endTodayMs + 86_400_000L).sumOf { it.stars }
        val blocked = db.usageDao().getBlockedCountForDate(childId, todayStr)
        val recheckDue = child.nextRecheckAt?.let { !today.isBefore(runCatching { LocalDate.parse(it) }.getOrDefault(today.plusDays(1))) } ?: false

        ChildDailySummary(
            child = child,
            funMinutesToday = funToday,
            learningAppMinutesToday = learnAppToday,
            namoboLearningMinutesToday = namoboLearnMinToday,
            starsToday = starsToday,
            totalStars = allStars,
            blockedAttemptsToday = blocked,
            firstTryRateWeek = firstTryRate,
            readAloudAvgWeek = raAvg,
            observationDaysLeft = obsDaysLeft,
            isInObservation = inObs,
            baselineFunMinutes = child.baselineFunMinutes.toInt(),
            weekFunMinutes = weekFun,
            weekLearningMinutes = weekLearn,
            todayBudgetMinutes = budgetMins,
            budgetUsedMinutes = funToday,
            recheckDue = recheckDue,
            popupsToday = breaksToday.count { it.source == "BREAK" },
            popupsWeek = breaksWeek.count { it.source == "BREAK" },
            appBreakdownToday = buildBreakdown(usageToday),
            appBreakdownWeek = buildBreakdown(usageWeek)
        )
    }

    suspend fun getSessionSummary(sessionId: String): SessionSummary = withContext(Dispatchers.IO) {
        val s = db.usageDao().getSession(sessionId) ?: return@withContext SessionSummary(0, 0, 0, 0, 0, 0)
        val startMs = s.startAt
        val endMs = s.endAt ?: effectiveNow().toEpochMilli()
        val durationMin = (((endMs - startMs) / 60_000L).toInt()).coerceAtLeast(1)
        val breaks = db.learningDao().getBreaksForSession(sessionId).filter { it.outcome != "DISMISSED" }
        val dateStr = Instant.ofEpochMilli(startMs).atZone(baseClock.zone).toLocalDate().toString()
        val usage = db.usageDao().getUsageInRange(s.childId, dateStr, dateStr)
        val funMin = usage.filter { it.category == "FUN" }.sumOf { it.seconds } / 60
        val learnMin = (usage.filter { it.category == "LEARNING" }.sumOf { it.seconds } / 60) + (breaks.size * 1)
        SessionSummary(
            durationMinutes = durationMin,
            funMinutes = funMin,
            learningMinutes = learnMin,
            correctAnswers = breaks.count { it.outcome == "CORRECT" },
            totalAnswered = breaks.size,
            starsEarned = breaks.sumOf { it.stars }
        )
    }

    suspend fun seedDemoData(childId: String) = withContext(Dispatchers.IO) {
        val child = db.childDao().getById(childId) ?: return@withContext
        val today = effectiveDate()
        val obsStart = today.minusDays(13)
        val usages = mutableListOf<UsageHourlyEntity>()
        for (dOffset in 0..13) {
            val d = obsStart.plusDays(dOffset.toLong())
            val dStr = d.toString()
            val isObsWeek = dOffset < 7
            val funSecs = (if (isObsWeek) 130 + (dOffset * 12) else 95 - ((dOffset - 7) * 5)) * 60
            val learnSecs = (if (isObsWeek) 15 else 35 + (dOffset - 7) * 3) * 60
            usages.add(UsageHourlyEntity(childId, dStr, 17, "com.google.android.youtube", "FUN", funSecs / 2))
            usages.add(UsageHourlyEntity(childId, dStr, 19, "com.google.android.apps.youtube.kids", "FUN", funSecs / 2))
            usages.add(UsageHourlyEntity(childId, dStr, 16, "com.example.learning", "LEARNING", learnSecs))

            val tMs = d.atTime(17, 15).atZone(baseClock.zone).toInstant().toEpochMilli()
            val sid = "demo-sess-$childId-$dStr"
            db.usageDao().insertSession(KidSessionEntity(sid, childId, tMs, tMs + 2400_000L, "PARENT_STOP", isObsWeek))
            val bId = "demo-brk-$childId-$dStr"
            val correct = dOffset % 3 != 0
            val tries = if (correct) (if (dOffset % 2 == 0) 1 else 2) else 3
            val stars = if (tries == 1) 5 else if (tries == 2) 3 else 1
            db.learningDao().upsertBreak(
                BreakEventEntity(
                    id = bId,
                    childId = childId,
                    sessionId = sid,
                    source = "BREAK",
                    kind = "QUIZ",
                    format = "MCQ",
                    itemId = "Q-C${child.classLevel.coerceIn(0, 8)}-MAT-0001",
                    subject = "MATHS",
                    classLevel = child.classLevel.coerceIn(0, 8),
                    difficulty = 2,
                    isReview = false,
                    triggeredAt = tMs + 600_000L,
                    completedAt = tMs + 640_000L,
                    tries = tries,
                    outcome = "CORRECT",
                    stars = stars,
                    mediaNotPaused = false,
                    configVersion = config.configVersion
                )
            )
            db.learningDao().insertStar(StarLedgerEntity("demo-star-$childId-$dStr", childId, dStr, tMs + 640_000L, stars, "BREAK"))
            db.learningDao().insertReadAloudResult(
                ReadAloudResultEntity("demo-ra-$childId-$dStr", bId, "RA-C${child.classLevel.coerceIn(0, 8)}-EN-0001", 1, 0.72 + (dOffset * 0.018).coerceAtMost(0.25), "", "ON_DEVICE")
            )
        }
        db.usageDao().upsertHourlyAll(usages)
        db.childDao().upsert(child.copy(observationStart = obsStart.toString(), baselineFunMinutes = 165.0))
        evaluateObservationAndLevel(childId, forceDemoFinish = true)
    }

    suspend fun deleteAllData() = withContext(Dispatchers.IO) {
        db.clearAllTables()
        prefs.clearAll()
    }
}
