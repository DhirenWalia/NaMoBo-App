package com.example.ui

import com.example.Features
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.NamoboApp
import com.example.data.db.entity.*
import com.example.data.prefs.AppPrefs
import com.example.data.repo.ChildDailySummary
import com.example.data.repo.SessionSummary
import com.example.engine.attempts.AttemptOutcome
import com.example.engine.attempts.AttemptState
import com.example.engine.config.DailyEstimate
import com.example.engine.config.ItemKind
import com.example.engine.config.Lang
import com.example.engine.selection.EngineContentItem
import com.example.engine.speech.ReadAloudScore
import com.example.kidmode.DeviceBrand
import com.example.kidmode.KidModeService
import com.example.kidmode.PermissionHelper
import com.example.kidmode.PermissionSnapshot
import com.example.kidmode.UsageAggregator
import com.example.security.PasskeyCheckResult
import com.example.engine.speech.SpokenAnswer
import com.example.speech.Reactions.Moment
import com.example.speech.SpeechResult
import com.example.speech.TtsVoiceStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface AppRoute {
    // Onboarding
    data object Language : AppRoute
    data object Welcome : AppRoute
    data object FamilyCode : AppRoute
    data object Consent : AppRoute
    data object CreatePasskey : AppRoute
    data object AddChild : AppRoute
    data object Checklist : AppRoute
    data class StartingLevel(val childId: String, val level: String, val score: Double) : AppRoute
    data class Permissions(val fromSettings: Boolean = false, val returnToHome: Boolean = false) : AppRoute
    data class AppChoices(val fromSettings: Boolean = false, val returnToHome: Boolean = false) : AppRoute

    // Parent
    data object ParentHome : AppRoute
    data class ChildReport(val childId: String) : AppRoute
    data class ImprovementStats(val childId: String) : AppRoute
    data class LevelDetails(val childId: String) : AppRoute
    data object Settings : AppRoute
    data object Privacy : AppRoute
    data object DemoPanel : AppRoute
    data class SessionSummaryScreen(val summary: SessionSummary) : AppRoute

    // Passkey Gate
    data class VerifyPasskey(val purpose: PasskeyPurpose, val targetChildId: String = "") : AppRoute

    // Kid Mode
    data object KidPicker : AppRoute
    data class KidHome(val childId: String) : AppRoute
    data class LearningBreak(val childId: String, val isPractice: Boolean, val forcedItemId: String? = null) : AppRoute
    data class ReadAloud(val childId: String, val isPractice: Boolean) : AppRoute
}

enum class PasskeyPurpose {
    OPEN_PARENT_HUB,
    END_KID_MODE,
    OPEN_DEMO_PANEL,
    DELETE_ALL_DATA,
    CHANGE_PASSKEY
}

data class PendingChildDraft(
    val nickname: String = "",
    val avatarId: Int = 0,
    val birthYear: Int = 0,
    val birthMonth: Int = 0,
    val classLevel: Int = 1,
    val state: String = "Delhi",
    val learningLanguage: String = "en",
    val weakSubjects: Set<String> = emptySet(),
    val topics: Set<String> = emptySet(),
    val skills: Set<String> = setOf("MATHS_FACTS"),
    val parentCanHelp: Boolean = true
) {
    val parsedAge: Int get() = com.example.ui.components.computeAgeFromBirth(birthYear, birthMonth)
    val hasValidBirth: Boolean get() = birthYear > 0 && birthMonth in 1..12 && parsedAge in 1..18
}

data class BreakUiState(
    val item: EngineContentItem? = null,
    val isReview: Boolean = false,
    val isPractice: Boolean = false,
    val subjectFilter: String? = null, // null = Random (all subjects)
    val classLevel: Int = 5,
    val tryNumber: Int = 0,
    val maxTries: Int = 5,
    val optionsUnlocked: Boolean = false,
    val showHint: Boolean = false,
    val feedbackText: String? = null,
    val wrongShakeTrigger: Int = 0,
    val finished: Boolean = false,
    val revealAnswer: Boolean = false,
    val failedPaused: Boolean = false,
    val starsEarned: Int = 0,
    val pauseSecondsLeft: Int = 0,
    val numberInput: String = "",
    val listening: Boolean = false,
    val heard: String? = null, // the answer the phone thinks the child said
    val startedAtMs: Long = 0L,
    val completedSessionId: String = "",
    val drawingAccuracyPercent: Int? = null,
    val reaction: String? = null, // what Tara says about the answer, also shown on screen
    val reacting: Boolean = false // she is still saying it
)

data class ReadAloudUiState(
    val item: EngineContentItem? = null,
    val selectedLang: String = "en",
    val attemptNo: Int = 0,
    val maxAttempts: Int = 3,
    val listenCount: Int = 0,
    val listening: Boolean = false,
    val processing: Boolean = false,
    val partialText: String = "",
    val score: ReadAloudScore? = null,
    val helpWords: List<String> = emptyList(),
    val feedbackCode: String = "",
    val finished: Boolean = false,
    val struggled: Boolean = false,
    val starsEarned: Int = 0,
    val errorStreak: Int = 0,
    val bestAccuracy: Double = 0.0,
    val breakId: String = UUID.randomUUID().toString()
)

/** Where first-time setup begins. The language choice is skipped while the app is English only. */
private val START: AppRoute = if (Features.HINDI) AppRoute.Language else AppRoute.Welcome

class NamoboViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as NamoboApp
    val repo = app.repository
    val webLink = app.webLink
    val tts = app.ttsManager
    val speechInput = app.speechInput
    val passkey = app.passkeyManager

    private val _prefs = MutableStateFlow(AppPrefs())
    val prefs: StateFlow<AppPrefs> = _prefs.asStateFlow()

    private val _route = MutableStateFlow(START)
    val route: StateFlow<AppRoute> = _route.asStateFlow()

    private val _children = MutableStateFlow<List<ChildProfileEntity>>(emptyList())
    val children: StateFlow<List<ChildProfileEntity>> = _children.asStateFlow()

    private val _summaries = MutableStateFlow<Map<String, ChildDailySummary>>(emptyMap())
    val summaries: StateFlow<Map<String, ChildDailySummary>> = _summaries.asStateFlow()

    private val _appRules = MutableStateFlow<List<AppRuleEntity>>(emptyList())
    val appRules: StateFlow<List<AppRuleEntity>> = _appRules.asStateFlow()

    private val _checkins = MutableStateFlow<List<ParentCheckinEntity>>(emptyList())
    val checkins: StateFlow<List<ParentCheckinEntity>> = _checkins.asStateFlow()

    private val _latestConsent = MutableStateFlow<ConsentRecordEntity?>(null)
    val latestConsent: StateFlow<ConsentRecordEntity?> = _latestConsent.asStateFlow()

    private val _permissions = MutableStateFlow(
        PermissionSnapshot(false, false, false, false, DeviceBrand.OTHER)
    )
    val permissions: StateFlow<PermissionSnapshot> = _permissions.asStateFlow()

    val ttsStatus: StateFlow<TtsVoiceStatus> = tts.status

    private val _childDraft = MutableStateFlow(PendingChildDraft())
    val childDraft: StateFlow<PendingChildDraft> = _childDraft.asStateFlow()

    private val _passkeyError = MutableStateFlow<String?>(null)
    val passkeyError: StateFlow<String?> = _passkeyError.asStateFlow()

    private val _lockoutSeconds = MutableStateFlow(0L)
    val lockoutSeconds: StateFlow<Long> = _lockoutSeconds.asStateFlow()

    private val _breakState = MutableStateFlow(BreakUiState())
    val breakState: StateFlow<BreakUiState> = _breakState.asStateFlow()

    private val _raState = MutableStateFlow(ReadAloudUiState())
    val raState: StateFlow<ReadAloudUiState> = _raState.asStateFlow()

    private val _selectedChildLevels = MutableStateFlow<List<LevelRecordEntity>>(emptyList())
    val selectedChildLevels: StateFlow<List<LevelRecordEntity>> = _selectedChildLevels.asStateFlow()

    val availableTopics: List<com.example.data.repo.NamoboRepository.TopicOption> = repo.loadTopics()

    private var lockoutJob: Job? = null
    private var pauseJob: Job? = null
    private val skippedReadAloudIds = mutableSetOf<String>()
    private val recentShownByChild = mutableMapOf<String, ArrayDeque<String>>()

    private fun recordRecentlyShown(childId: String, itemId: String) {
        val deque = recentShownByChild.getOrPut(childId) { ArrayDeque() }
        deque.remove(itemId)
        deque.addFirst(itemId)
        while (deque.size > 100) {
            deque.removeLast()
        }
    }

    private fun recentShownOrder(childId: String): List<String> =
        recentShownByChild[childId]?.toList().orEmpty()

    /** Picks the first screen when the app opens. */
    private val firstRoute: Job

    init {
        refreshPermissions()
        viewModelScope.launch {
            repo.prefs.prefsFlow.collect { p ->
                _prefs.value = p
            }
        }
        viewModelScope.launch {
            repo.observeChildren().collect { list ->
                _children.value = list
                refreshSummaries()
            }
        }
        viewModelScope.launch {
            repo.observeAppRules().collect { _appRules.value = it }
        }
        viewModelScope.launch {
            repo.observeCheckins().collect { _checkins.value = it }
        }
        viewModelScope.launch {
            repo.observeLatestConsent().collect { _latestConsent.value = it }
        }
        viewModelScope.launch {
            speechInput.processing.collect { proc ->
                _raState.update { it.copy(processing = proc) }
            }
        }
        viewModelScope.launch {
            speechInput.partialText.collect { text ->
                _raState.update { it.copy(partialText = text) }
            }
        }
        firstRoute = viewModelScope.launch {
            val p = repo.prefs.current()
            if (p.kidModeActive && p.activeChildId.isNotEmpty()) {
                _route.value = AppRoute.KidHome(p.activeChildId)
            } else {
                _route.value = when (p.onboardingStep) {
                    "DONE" -> AppRoute.KidPicker
                    "WELCOME" -> AppRoute.Welcome
                    "CODE" -> AppRoute.FamilyCode
                    "CONSENT" -> AppRoute.Consent
                    "PASSKEY" -> AppRoute.CreatePasskey
                    "CHILD" -> AppRoute.AddChild
                    "PERMISSIONS" -> AppRoute.Permissions(false)
                    "APPS" -> AppRoute.AppChoices(false)
                    else -> START
                }
            }
            refreshSummaries()
        }
    }

    fun navigate(target: AppRoute) {
        _passkeyError.value = null
        _route.value = target
        if (target is AppRoute.ParentHome || target is AppRoute.ChildReport || target is AppRoute.ImprovementStats || target is AppRoute.Settings) {
            refreshSummaries()
        }
    }

    fun handleShortcutStartKidMode() {
        val list = _children.value
        if (list.isNotEmpty() && _prefs.value.onboardingStep == "DONE") {
            startKidModeDirect(list.first().id, bothKids = false)
        }
    }

    fun handleIncomingBreakIntent(itemId: String) {
        viewModelScope.launch {
            // Android may have closed the app in the background. Wait for it to load, or the question is lost.
            firstRoute.join()
            val p = repo.prefs.current()
            if (!p.kidModeActive || p.activeChildId.isEmpty()) return@launch
            val forced = repo.getItemById(itemId)
            if (forced?.kind == ItemKind.READ_ALOUD) {
                startReadAloud(p.activeChildId, isPractice = false, forcedItemId = itemId)
            } else {
                startLearningBreak(p.activeChildId, isPractice = false, forcedItemId = itemId)
            }
        }
    }

    fun refreshPermissions() {
        val snap = PermissionHelper.snapshot(app, app.clock)
        _permissions.value = snap
        tts.checkVoices()
        val p = _prefs.value
        if (p.kidModeActive && p.activeChildId.isNotEmpty() && snap.requiredReady && !KidModeService.isRunning) {
            runCatching { KidModeService.start(app) }
        }
    }

    fun refreshSummaries() {
        viewModelScope.launch {
            runCatching { repo.flushActiveSessionUsage() }
            val map = mutableMapOf<String, ChildDailySummary>()
            for (c in _children.value) {
                repo.evaluateObservationAndLevel(c.id)
                repo.loadChildSummary(c.id)?.let { map[c.id] = it }
            }
            _summaries.value = map
            webLink.sync(minGapMs = 60_000L)
        }
    }

    fun goBackOnboarding(step: String, target: AppRoute) {
        viewModelScope.launch {
            repo.prefs.setOnboardingStep(step)
            navigate(target)
        }
    }

    fun setLanguage(lang: String) {
        viewModelScope.launch {
            repo.prefs.setLanguage(lang)
            if (_route.value == AppRoute.Language || _prefs.value.onboardingStep == "LANGUAGE") {
                repo.prefs.setOnboardingStep("WELCOME")
                navigate(AppRoute.Welcome)
            }
        }
    }

    fun finishWelcome() {
        viewModelScope.launch {
            repo.prefs.setOnboardingStep("CODE")
            navigate(AppRoute.FamilyCode)
        }
    }

    fun saveFamilyCode(code: String, demo: Boolean) {
        viewModelScope.launch {
            repo.prefs.setFamilyCode(code, demo)
            repo.prefs.setOnboardingStep("CONSENT")
            navigate(AppRoute.Consent)
        }
    }

    fun saveConsent(parentName: String, relationship: String) {
        viewModelScope.launch {
            repo.saveConsent(parentName, relationship, listOf("guardian", "recording", "pilot"))
            repo.prefs.setOnboardingStep("PASSKEY")
            navigate(AppRoute.CreatePasskey)
        }
    }

    fun createPasskey(pin: String) {
        viewModelScope.launch {
            passkey.setPasskey(pin)
            if (_prefs.value.onboardingStep == "DONE") {
                navigate(AppRoute.Settings)
            } else {
                repo.prefs.setOnboardingStep("CHILD")
                navigate(AppRoute.AddChild)
            }
        }
    }

    fun updateChildDraft(transform: (PendingChildDraft) -> PendingChildDraft) {
        _childDraft.value = transform(_childDraft.value)
    }

    fun submitChildWithChecklist(answers: List<Int>) {
        val d = _childDraft.value
        viewModelScope.launch {
            val (child, level) = repo.addChildWithChecklist(
                nickname = d.nickname.ifBlank { "Child" },
                avatarId = d.avatarId,
                age = d.parsedAge.coerceIn(1, 18),
                birthYear = d.birthYear,
                birthMonth = d.birthMonth,
                classLevel = d.classLevel,
                learningLanguage = d.learningLanguage,
                weakSubjects = d.weakSubjects.ifEmpty { setOf("MATHS") },
                topics = d.topics,
                skills = d.skills,
                mainUses = emptySet(),
                parentCanHelp = d.parentCanHelp,
                dailyEstimate = DailyEstimate.H1_2,
                checklistAnswers = answers
            )
            _childDraft.value = PendingChildDraft()
            if (_prefs.value.onboardingStep == "DONE") {
                navigate(AppRoute.Settings)
            } else {
                repo.prefs.setOnboardingStep("PERMISSIONS")
                navigate(AppRoute.Permissions(false))
            }
        }
    }

    fun updateChildProfile(
        childId: String,
        nickname: String,
        avatarId: Int,
        birthYear: Int,
        birthMonth: Int,
        classLevel: Int,
        weakSubjects: Set<String>,
        topics: Set<String>
    ) {
        val age = com.example.ui.components.computeAgeFromBirth(birthYear, birthMonth).coerceIn(1, 18)
        viewModelScope.launch {
            repo.updateChildProfile(
                childId = childId,
                nickname = nickname,
                avatarId = avatarId,
                birthYear = birthYear,
                birthMonth = birthMonth,
                age = age,
                classLevel = classLevel,
                weakSubjects = weakSubjects.ifEmpty { setOf("MATHS") },
                topics = topics
            )
            refreshSummaries()
        }
    }

    fun continueFromStartingLevel() {
        viewModelScope.launch {
            if (_prefs.value.onboardingStep == "DONE") {
                navigate(AppRoute.ParentHome)
            } else {
                repo.prefs.setOnboardingStep("PERMISSIONS")
                navigate(AppRoute.Permissions(false))
            }
        }
    }

    fun finishPermissionsWizard(fromSettings: Boolean, returnToHome: Boolean = false) {
        viewModelScope.launch {
            if (fromSettings) {
                navigate(if (returnToHome) AppRoute.ParentHome else AppRoute.Settings)
            } else {
                repo.syncInstalledApps()
                repo.prefs.setOnboardingStep("APPS")
                navigate(AppRoute.AppChoices(fromSettings = false))
            }
        }
    }

    fun finishAppChoices(fromSettings: Boolean, returnToHome: Boolean = false, onSetupCompleteClose: (() -> Unit)? = null) {
        viewModelScope.launch {
            if (fromSettings) {
                navigate(if (returnToHome) AppRoute.ParentHome else AppRoute.Settings)
            } else {
                repo.prefs.setOnboardingStep("DONE")
                navigate(AppRoute.KidPicker)
                onSetupCompleteClose?.invoke()
            }
        }
    }

    fun updateAppRule(packageName: String, label: String, rule: String) {
        viewModelScope.launch { repo.updateAppRule(packageName, label, rule) }
    }

    fun refreshApps() {
        viewModelScope.launch { repo.syncInstalledApps() }
    }

    fun openLevelDetails(childId: String) {
        viewModelScope.launch {
            repo.observeLevels(childId).firstOrNull()?.let { _selectedChildLevels.value = it }
        }
        navigate(AppRoute.LevelDetails(childId))
    }

    fun startKidModeDirect(childId: String, bothKids: Boolean = false) {
        refreshPermissions()
        viewModelScope.launch {
            launchKidModeSession(childId, bothKids)
        }
    }

    fun exitKidModeToPicker() {
        viewModelScope.launch {
            endKidMode(navigateToSummary = false)
            navigate(AppRoute.KidPicker)
        }
    }

    fun openPasskeyGate(purpose: PasskeyPurpose, targetChildId: String = "") {
        _passkeyError.value = null
        viewModelScope.launch {
            val rem = passkey.remainingLockoutSeconds()
            if (rem > 0) startLockoutTicker(rem)
            navigate(AppRoute.VerifyPasskey(purpose, targetChildId))
        }
    }

    private fun startLockoutTicker(initialSeconds: Long) {
        lockoutJob?.cancel()
        _lockoutSeconds.value = initialSeconds
        lockoutJob = viewModelScope.launch {
            var left = initialSeconds
            while (left > 0) {
                delay(1000L)
                left--
                _lockoutSeconds.value = left
            }
        }
    }

    fun verifyPasskey(pin: String, purpose: PasskeyPurpose, targetChildId: String) {
        viewModelScope.launch {
            when (val res = passkey.verify(pin)) {
                is PasskeyCheckResult.LockedOut -> {
                    startLockoutTicker(res.remainingSeconds)
                    _passkeyError.value = null
                }
                is PasskeyCheckResult.Wrong -> {
                    _passkeyError.value = "WRONG:${res.attemptsLeftBeforeLock}"
                }
                PasskeyCheckResult.Success -> {
                    _passkeyError.value = null
                    when (purpose) {
                        PasskeyPurpose.OPEN_PARENT_HUB -> navigate(AppRoute.ParentHome)
                        PasskeyPurpose.END_KID_MODE -> endKidMode(navigateToSummary = false)
                        PasskeyPurpose.OPEN_DEMO_PANEL -> navigate(AppRoute.DemoPanel)
                        PasskeyPurpose.DELETE_ALL_DATA -> {
                            KidModeService.stop(app)
                            repo.deleteAllData()
                            navigate(START)
                        }
                        PasskeyPurpose.CHANGE_PASSKEY -> navigate(AppRoute.CreatePasskey)
                    }
                }
            }
        }
    }

    private suspend fun launchKidModeSession(childId: String, bothKids: Boolean = false) {
        val child = repo.db.childDao().getById(childId) ?: return
        val nowMs = repo.effectiveNow().toEpochMilli()
        val todayStr = repo.effectiveDate().toString()
        if (child.observationStart == null) {
            repo.db.childDao().upsert(child.copy(observationStart = todayStr))
        }
        val sessionId = UUID.randomUUID().toString()
        repo.db.usageDao().insertSession(
            KidSessionEntity(sessionId, childId, nowMs, null, null, child.isProvisional)
        )
        repo.prefs.setKidModeSession(active = true, childId = childId, sessionId = sessionId, bothKids = bothKids)
        if (_permissions.value.requiredReady) {
            runCatching { KidModeService.start(app) }
        }
        navigate(AppRoute.KidHome(childId))
    }

    private suspend fun endKidMode(navigateToSummary: Boolean = false) {
        val p = repo.prefs.current()
        val nowMs = repo.effectiveNow().toEpochMilli()
        val session = repo.db.usageDao().getSession(p.activeSessionId)
        if (session != null) {
            val rules = repo.db.appRuleDao().getAll().associateBy { it.packageName }
            val slices = UsageAggregator.readSessionUsageFromSystem(
                context = app,
                childId = session.childId,
                sessionStartMs = session.startAt,
                sessionEndMs = nowMs,
                categoryForPackage = { pkg ->
                    when {
                        pkg == app.packageName || pkg in repo.config.exemptPackages -> "EXEMPT"
                        else -> rules[pkg]?.rule ?: "BLOCKED"
                    }
                }
            )
            if (slices.isNotEmpty()) repo.db.usageDao().upsertHourlyAll(slices)
            repo.db.usageDao().insertSession(session.copy(endAt = nowMs, endReason = "PARENT_STOP"))
        }
        repo.prefs.setKidModeSession(active = false, childId = "", sessionId = "", bothKids = false)
        KidModeService.stop(app)
        refreshSummaries()
        if (navigateToSummary && p.activeSessionId.isNotEmpty()) {
            val summary = repo.getSessionSummary(p.activeSessionId)
            navigate(AppRoute.SessionSummaryScreen(summary))
        } else {
            navigate(AppRoute.KidPicker)
        }
    }

    fun launchAllowedApp(packageName: String) {
        val pm: PackageManager = app.packageManager
        val launchIntent = pm.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (launchIntent != null) {
            runCatching { app.startActivity(launchIntent) }
        }
    }

    // --- Learning Lab / Popup Break ---
    fun startLearningBreak(
        childId: String,
        isPractice: Boolean,
        forcedItemId: String? = null,
        subjectFilter: String? = if (isPractice) _breakState.value.subjectFilter else null
    ) {
        pauseJob?.cancel()
        stopSpokenAnswer()
        viewModelScope.launch {
            val child = repo.db.childDao().getById(childId) ?: return@launch
            val allKids = _children.value
            val avgClassOverride = if (_prefs.value.bothKidsMode && allKids.size >= 2) {
                repo.averageClassLevel(allKids, child.classLevel)
            } else {
                null
            }
            val effClass = (avgClassOverride ?: child.classLevel).coerceIn(0, 8)
            val filterEnum = if (subjectFilter == "DRAWING") null else subjectFilter?.let {
                runCatching { com.example.engine.config.Subject.valueOf(it) }.getOrNull()
            }
            val selected = if (forcedItemId != null) {
                repo.getItemById(forcedItemId)?.let { com.example.engine.selection.SelectedItem(it, false) }
            } else {
                val kind = when {
                    isPractice && subjectFilter == "DRAWING" && effClass <= 3 -> ItemKind.DRAWING
                    isPractice && subjectFilter == null -> {
                        val pool = if (effClass <= 3) {
                            listOf(ItemKind.QUIZ, ItemKind.QUIZ, ItemKind.PUZZLE, ItemKind.DRAWING)
                        } else {
                            listOf(ItemKind.QUIZ, ItemKind.QUIZ, ItemKind.PUZZLE)
                        }
                        pool.random()
                    }
                    isPractice -> ItemKind.QUIZ
                    else -> repo.scheduler.kindFor(
                        child.breakCounter,
                        com.example.Features.READING_LAB && _permissions.value.microphoneGranted,
                        classLevel = effClass,
                        categoryOrder = com.example.engine.breaks.BreakScheduler.parseCategoryOrder(_prefs.value.popupCategoryOrderCsv)
                    )
                }
                repo.selectNextItem(
                    child = child,
                    kind = kind,
                    isPractice = isPractice,
                    subjectFilter = filterEnum,
                    classLevelOverride = avgClassOverride,
                    extraRecentItemOrder = recentShownOrder(childId)
                )
            }
            if (selected == null) {
                navigate(AppRoute.KidHome(childId))
                return@launch
            }
            val item = selected.item
            recordRecentlyShown(childId, item.id)
            val isDrawing = item.kind == ItemKind.DRAWING
            _breakState.value = BreakUiState(
                item = item,
                isReview = selected.isReview,
                isPractice = isPractice,
                subjectFilter = subjectFilter,
                classLevel = effClass,
                maxTries = repo.config.tries.max,
                optionsUnlocked = isDrawing,
                startedAtMs = app.clock.millis(),
                completedSessionId = _prefs.value.activeSessionId
            )
            navigate(AppRoute.LearningBreak(childId, isPractice, forcedItemId))

            val spoken = item.ttsText ?: item.prompt
            if (isDrawing) {
                tts.speak(spoken, item.lang.code)
            } else if (effClass <= 2) {
                tts.speak(spoken, item.lang.code) {
                    _breakState.update { it.copy(optionsUnlocked = true, startedAtMs = app.clock.millis()) }
                }
                // Safety fallback unlock after 5s if TTS engine silent
                delay(5000L)
                _breakState.update { if (!it.optionsUnlocked) it.copy(optionsUnlocked = true, startedAtMs = app.clock.millis()) else it }
            } else {
                delay(repo.config.breaks.optionsUnlockMs)
                _breakState.update { it.copy(optionsUnlocked = true, startedAtMs = app.clock.millis()) }
            }
        }
    }

    fun completeDrawingBreak(childId: String, accuracyPercent: Int = 0, rawStarsInput: Int = 1) {
        val state = _breakState.value
        val item = state.item ?: return
        if (state.finished || item.kind != ItemKind.DRAWING) return
        val clampedStars = rawStarsInput.coerceIn(1, 5)
        val clampedAccuracy = accuracyPercent.coerceIn(0, 100)
        viewModelScope.launch {
            val stars = repo.recordBreakCompletion(
                childId = childId,
                sessionId = state.completedSessionId.ifEmpty { "practice" },
                source = if (state.isPractice) "PRACTICE" else "BREAK",
                item = item,
                isReview = false,
                tries = 1,
                outcome = "CORRECT",
                rawStars = clampedStars
            )
            val today = repo.effectiveDate().toString()
            if (!state.isPractice) {
                repo.prefs.updateFunCounter(0.0, today)
                KidModeService.resetCounterRequested = true
            }
            refreshSummaries()
            val line = reactions.pick(Moment.DRAWING)
            _breakState.update {
                it.copy(
                    reaction = line,
                    reacting = true,
                    tryNumber = 1,
                    finished = true,
                    revealAnswer = false,
                    failedPaused = false,
                    starsEarned = stars,
                    drawingAccuracyPercent = clampedAccuracy
                )
            }
            react(line)
        }
    }

    fun changeLearningLabSubject(childId: String, subject: String?) {
        _breakState.update { it.copy(subjectFilter = subject) }
        startLearningBreak(childId, isPractice = _breakState.value.isPractice, subjectFilter = subject)
    }

    fun speakCurrentBreakPrompt() {
        val item = _breakState.value.item ?: return
        stopSpokenAnswer()
        tts.speak(item.ttsText ?: item.prompt, item.lang.code)
    }

    fun updateNumberInput(value: String) {
        _breakState.update { it.copy(numberInput = value.take(4)) }
    }

    fun submitBreakAnswer(childId: String, givenAnswer: String, spoken: Boolean = false) {
        if (!spoken) stopSpokenAnswer()
        val state = _breakState.value
        val item = state.item ?: return
        if (state.finished) return
        val correct = givenAnswer.trim().equals(item.answer.trim(), ignoreCase = true)
        val responseMs = (app.clock.millis() - state.startedAtMs).coerceAtLeast(0L)
        val p = _prefs.value
        val pauseOverride = if (p.demoPauseOverrideSeconds > 0) 1 else p.pauseMinutes
        val outcome: AttemptOutcome = repo.attemptPolicy.onAnswer(
            AttemptState(tryNumber = state.tryNumber, isPractice = state.isPractice, pauseMinutesOverride = pauseOverride),
            correct = correct,
            responseMs = responseMs
        )

        // Rule: if the child answers wrong 2 times, reveal the correct answer + short easy explanation.
        val revealAfterTwoWrong = !correct && outcome.tryNumber >= 2
        if (outcome.finished || revealAfterTwoWrong) {
            val outcomeCode = if (correct) "CORRECT" else "FAILED_PAUSED"
            viewModelScope.launch {
                val stars = repo.recordBreakCompletion(
                    childId = childId,
                    sessionId = state.completedSessionId.ifEmpty { "practice" },
                    source = if (state.isPractice) "PRACTICE" else "BREAK",
                    item = item,
                    isReview = state.isReview,
                    tries = outcome.tryNumber,
                    outcome = outcomeCode,
                    rawStars = if (correct) outcome.starsEarned.coerceAtLeast(1) else 1
                )
                val today = repo.effectiveDate().toString()
                if (!state.isPractice) {
                    repo.prefs.updateFunCounter(0.0, today)
                    KidModeService.resetCounterRequested = true
                }
                refreshSummaries()
                val line = reactions.pick(if (!correct) Moment.LEARN else if (outcome.tryNumber <= 1) Moment.FIRST else Moment.KEPT)
                _breakState.update {
                    it.copy(
                        reaction = line,
                        reacting = true,
                        tryNumber = outcome.tryNumber,
                        finished = true,
                        revealAnswer = revealAfterTwoWrong,
                        failedPaused = false,
                        starsEarned = stars,
                        showHint = true
                    )
                }
                react(line)
            }
        } else {
            val feedback = if (outcome.rapidGuess) "RAPID" else "ALMOST"
            val line = reactions.pick(if (outcome.rapidGuess) Moment.RAPID else Moment.ALMOST)
            _breakState.update {
                it.copy(
                    tryNumber = outcome.tryNumber,
                    showHint = outcome.showHint,
                    feedbackText = feedback,
                    reaction = line,
                    numberInput = "",
                    wrongShakeTrigger = it.wrongShakeTrigger + 1
                )
            }
            // After a quick guess she reads the question again, unless the child has already moved on.
            react(line) {
                val now = _breakState.value
                if (outcome.rapidGuess && now.item?.id == item.id && !now.finished && now.reaction == line) viewModelScope.launch { tts.speak(item.ttsText ?: item.prompt, item.lang.code) }
            }
        }
    }

    private fun startPauseCountdown(seconds: Int) {
        pauseJob?.cancel()
        pauseJob = viewModelScope.launch {
            var left = seconds
            while (left > 0) {
                delay(1000L)
                left--
                _breakState.update { it.copy(pauseSecondsLeft = left) }
            }
            repo.prefs.setPause(0L)
        }
    }

    private val reactions = com.example.speech.Reactions(app)

    private fun react(line: String, then: () -> Unit = {}) {
        tts.speak(line, "en") {
            _breakState.update { if (it.reaction == line) it.copy(reacting = false) else it }
            then()
        }
    }

    /** The child has left the question, so Tara and the microphone both stop. */
    fun leaveBreak() {
        stopSpokenAnswer()
        tts.stop()
    }

    private val listenSeconds = 8
    private var spokenJob: Job? = null

    /** Stops listening and forgets what was heard, for example when the child taps an answer instead. */
    fun stopSpokenAnswer() {
        spokenJob?.cancel()
        if (_breakState.value.listening) speechInput.stop()
        _breakState.update { it.copy(listening = false, heard = null) }
    }

    /** Listens for the answer. The phone works out the words by itself, and the sound is never saved or sent. */
    fun speakAnswerForBreak(childId: String) {
        val state = _breakState.value
        val item = state.item ?: return
        if (state.listening) { speechInput.finishNow(); return }
        if (state.finished || !state.optionsUnlocked) return
        spokenJob?.cancel()
        tts.stop() // so the phone doesn't hear Tara
        _breakState.update { it.copy(listening = true, feedbackText = null, heard = null) }
        speechInput.startListening(item.lang.code, listenSeconds, item.options) { res ->
            if (_breakState.value.item?.id != item.id || _breakState.value.finished) return@startListening
            val said = (res as? SpeechResult.Success)?.alternatives.orEmpty()
            val answer = if (item.format.name == "NUMBER") SpokenAnswer.number(said)?.toString() else SpokenAnswer.match(said, item.options)
            if (answer == null) {
                val why = if ((res as? SpeechResult.Error)?.messageCode == "NOT_READY") "SPEECH_NOT_READY" else "NO_HEAR"
                _breakState.update { it.copy(listening = false, feedbackText = why) }
                return@startListening
            }
            _breakState.update { it.copy(listening = false, heard = answer, numberInput = if (item.format.name == "NUMBER") answer else it.numberInput) }
            // A moment to see what was heard. Tapping any answer first cancels this.
            spokenJob = viewModelScope.launch {
                delay(1200L)
                submitBreakAnswer(childId, answer, spoken = true)
            }
        }
    }

    // --- Read Aloud (Reading Lab) ---
    fun stopReadAloudAudio() {
        speechInput.stop()
        tts.stop()
        _raState.update { it.copy(listening = false, processing = false, partialText = "") }
    }

    fun skipReadAloud(childId: String, isPractice: Boolean) {
        val skippedId = _raState.value.item?.id
        if (!skippedId.isNullOrBlank()) {
            skippedReadAloudIds.add(skippedId)
        }
        stopReadAloudAudio()
        startReadAloud(childId, isPractice = isPractice, langOverride = _raState.value.selectedLang, forceExcludeId = skippedId)
    }

    private fun extractHelpWords(text: String): List<String> {
        return text.split(Regex("\\s+"))
            .map { it.trim(',', '.', '!', '?', '।', '"', '\'', '“', '”', '—', '-') }
            .filter { it.length >= 2 }
            .distinctBy { it.lowercase() }
            .take(5)
    }

    fun startReadAloud(
        childId: String,
        isPractice: Boolean,
        langOverride: String? = null,
        forceExcludeId: String? = null,
        forcedItemId: String? = null
    ) {
        // Immediately cancel any active mic/TTS so stale callbacks can never auto-score the next line
        speechInput.stop()
        tts.stop()
        val prevItemId = forceExcludeId ?: _raState.value.item?.id
        viewModelScope.launch {
            val child = repo.db.childDao().getById(childId) ?: return@launch
            val selected = if (forcedItemId != null) {
                repo.getItemById(forcedItemId)?.let { com.example.engine.selection.SelectedItem(it, false) }
            } else {
                val chosenLangCode = langOverride ?: _raState.value.selectedLang.ifBlank { child.learningLanguage }
                val chosenLang = Lang.fromCode(chosenLangCode)
                val allKids = _children.value
                val avgClassOverride = if (_prefs.value.bothKidsMode && allKids.size >= 2) {
                    repo.averageClassLevel(allKids, child.classLevel)
                } else {
                    null
                }
                val excludeSet = if (!prevItemId.isNullOrBlank()) {
                    skippedReadAloudIds + prevItemId
                } else {
                    skippedReadAloudIds.toSet()
                }
                var pick = repo.selectNextItem(
                    child = child,
                    kind = ItemKind.READ_ALOUD,
                    isPractice = isPractice,
                    langOverride = chosenLang,
                    classLevelOverride = avgClassOverride,
                    excludeItemIds = excludeSet
                )
                // If every item in this pool has been skipped, reset history while still excluding the current line
                if (pick == null || pick.item.id == prevItemId) {
                    skippedReadAloudIds.clear()
                    val onlyCurrent = if (!prevItemId.isNullOrBlank()) setOf(prevItemId) else emptySet()
                    pick = repo.selectNextItem(
                        child = child,
                        kind = ItemKind.READ_ALOUD,
                        isPractice = isPractice,
                        langOverride = chosenLang,
                        classLevelOverride = avgClassOverride,
                        excludeItemIds = onlyCurrent
                    )
                }
                pick
            }
            if (selected == null) {
                navigate(AppRoute.KidHome(childId))
                return@launch
            }
            _raState.value = ReadAloudUiState(
                item = selected.item,
                selectedLang = selected.item.lang.code,
                maxAttempts = repo.config.readAloud.maxAttempts,
                listenCount = 0,
                listening = false,
                processing = false,
                partialText = "",
                score = null,
                helpWords = emptyList(),
                feedbackCode = "",
                finished = false,
                struggled = false,
                starsEarned = 0,
                errorStreak = 0,
                bestAccuracy = 0.0,
                breakId = UUID.randomUUID().toString()
            )
            navigate(AppRoute.ReadAloud(childId, isPractice))
        }
    }

    fun changeReadAloudLanguage(childId: String, isPractice: Boolean, langCode: String) {
        speechInput.stop()
        tts.stop()
        _raState.update { it.copy(selectedLang = langCode, listening = false, processing = false, partialText = "") }
        startReadAloud(childId, isPractice = isPractice, langOverride = langCode)
    }

    fun listenReadAloudModel() {
        val state = _raState.value
        val item = state.item ?: return
        val text = item.text.orEmpty()
        // Stop mic cleanly without triggering error/skip
        val wasListening = state.listening
        speechInput.stop()
        val nextListenCount = state.listenCount + 1
        val showHelp = wasListening || nextListenCount >= 2 || state.feedbackCode == "NEED_HELP" || state.feedbackCode == "NO_HEAR"
        _raState.update {
            it.copy(
                listening = false,
                processing = false,
                partialText = "",
                listenCount = nextListenCount,
                helpWords = if (showHelp) extractHelpWords(text) else it.helpWords,
                feedbackCode = if (showHelp && !it.finished) "NEED_HELP" else it.feedbackCode
            )
        }
        tts.speak(text, item.lang.code, slowWordTip = showHelp)
    }

    fun speakSlowTipWord(word: String) {
        val item = _raState.value.item ?: return
        speechInput.stop()
        _raState.update { it.copy(listening = false, processing = false) }
        tts.speak(word, item.lang.code, slowWordTip = true)
    }

    fun recordChildReading(childId: String, isPractice: Boolean) {
        val state = _raState.value
        val item = state.item ?: return
        if (state.finished || state.processing) return
        if (!PermissionHelper.hasMicrophonePermission(app)) {
            _raState.update { it.copy(feedbackCode = "NEED_MIC", listening = false) }
            return
        }
        // If already listening, finish & grade what was spoken instead of discarding it!
        if (state.listening) {
            speechInput.finishNow()
            return
        }
        // Always stop TTS before opening the mic so speaker audio is never scored
        tts.stop()
        val activeBreakId = state.breakId
        val activeItemId = item.id
        _raState.update { it.copy(listening = true, processing = false, partialText = "", feedbackCode = "") }
        speechInput.startListening(item.lang.code, repo.config.readAloud.maxListenSeconds) { res ->
            // Guard against stale callbacks from a previous question
            val current = _raState.value
            if (current.breakId != activeBreakId || current.item?.id != activeItemId || current.finished) {
                return@startListening
            }
            _raState.update { it.copy(listening = false, processing = false) }
            when (res) {
                is SpeechResult.Error -> {
                    // Never skip the question — show short pronunciation help so the child can read it
                    _raState.update {
                        it.copy(
                            finished = false,
                            struggled = false,
                            helpWords = extractHelpWords(item.text.orEmpty()),
                            feedbackCode = if (res.messageCode == "ERR_9") "NEED_MIC" else "NEED_HELP",
                            errorStreak = it.errorStreak + 1
                        )
                    }
                }
                is SpeechResult.Success -> {
                    val cleanAlts = res.alternatives.filter { it.isNotBlank() }
                    if (cleanAlts.isEmpty()) {
                        _raState.update {
                            it.copy(
                                finished = false,
                                helpWords = extractHelpWords(item.text.orEmpty()),
                                feedbackCode = "NEED_HELP"
                            )
                        }
                        return@startListening
                    }
                    val scored = repo.readAloudScorer.score(item.text.orEmpty(), cleanAlts, item.lang)
                    val nextAttempt = current.attemptNo + 1
                    val bestAcc = maxOf(current.bestAccuracy, scored.accuracy)
                    val mistakes = scored.missedWords.size
                    val rawStars = when {
                        mistakes == 0 -> 5
                        mistakes <= 2 -> 3
                        else -> 1
                    }
                    val tooHard = scored.accuracy < 0.45
                    val fb = when {
                        mistakes == 0 -> "WONDERFUL"
                        tooHard -> "KEEP_GOING"
                        mistakes <= 2 -> "GOOD"
                        else -> "TRY"
                    }
                    viewModelScope.launch {
                        repo.recordReadAloudAttempt(
                            childId,
                            activeBreakId,
                            activeItemId,
                            nextAttempt,
                            scored.accuracy,
                            scored.missedWords,
                            res.recognizerType
                        )
                        val stars = repo.recordBreakCompletion(
                            childId, _prefs.value.activeSessionId.ifEmpty { "practice" },
                            if (isPractice) "PRACTICE" else "BREAK", item, false,
                            nextAttempt, "CORRECT", rawStars
                        )
                        if (!isPractice) {
                            val today = repo.effectiveDate().toString()
                            repo.prefs.updateFunCounter(0.0, today)
                            KidModeService.resetCounterRequested = true
                        }
                        refreshSummaries()
                        _raState.update {
                            if (it.breakId != activeBreakId) return@update it
                            it.copy(
                                attemptNo = nextAttempt,
                                score = scored,
                                bestAccuracy = bestAcc,
                                helpWords = scored.missedWords.take(2),
                                feedbackCode = fb,
                                finished = true,
                                struggled = tooHard,
                                starsEarned = stars,
                                errorStreak = 0
                            )
                        }
                    }
                }
            }
        }
    }

    // --- Parent actions & Demo tools ---
    fun skipObservation(childId: String) {
        viewModelScope.launch {
            repo.skipObservationAndStartBreaks(childId)
            refreshSummaries()
        }
    }

    fun submitWeeklyCheckin(fights: Int, sleep: Int, outdoorPlay: Int) {
        viewModelScope.launch {
            repo.recordWeeklyCheckin(fights, sleep, outdoorPlay)
            navigate(AppRoute.ParentHome)
        }
    }

    fun updateChildTuning(child: ChildProfileEntity) {
        viewModelScope.launch {
            repo.updateChildSettings(child)
            refreshSummaries()
        }
    }

    fun updatePopupIntervalOverride(minutes: Int) {
        viewModelScope.launch { repo.prefs.setPopupIntervalOverride(minutes) }
    }

    fun toggleMathsLab(show: Boolean) {
        viewModelScope.launch { repo.prefs.setShowMathsLab(show) }
    }

    fun toggleReadingLab(show: Boolean) {
        viewModelScope.launch { repo.prefs.setShowReadingLab(show) }
    }

    fun setSpeakAnswers(on: Boolean) {
        if (on) speechInput.prepare()
        viewModelScope.launch { repo.prefs.setSpeakAnswers(on) }
    }

    fun updatePopupCategoryOrder(order: List<ItemKind>) {
        val csv = com.example.engine.breaks.BreakScheduler.categoryOrderToCsv(order)
        viewModelScope.launch { repo.prefs.setPopupCategoryOrder(csv) }
    }

    fun effectivePopupIntervalMinutes(child: ChildProfileEntity?): Int {
        val override = _prefs.value.popupIntervalOverrideMinutes
        if (override > 0) return override
        val allKids = _children.value
        if (_prefs.value.bothKidsMode && allKids.size >= 2) {
            val avgLevel = repo.averageLevel(allKids)
            return repo.scheduler.gapMinutes(avgLevel, 0, null)
        }
        if (child == null) return 15
        val level = runCatching { com.example.engine.config.Level.valueOf(child.currentLevel) }
            .getOrDefault(com.example.engine.config.Level.YELLOW)
        return repo.scheduler.gapMinutes(level, 0, null)
    }

    fun enableDemoFastTimers() {
        viewModelScope.launch {
            repo.prefs.setDemoMode(true)
            repo.prefs.setDemoOverrides(gapMinutes = 1, pauseSeconds = 0, offsetDays = _prefs.value.demoClockOffsetDays)
        }
    }

    fun advanceDemoClock7Days() {
        viewModelScope.launch {
            repo.prefs.setDemoMode(true)
            val nextOffset = _prefs.value.demoClockOffsetDays + 7
            repo.prefs.setDemoOverrides(_prefs.value.demoGapOverrideMinutes, _prefs.value.demoPauseOverrideSeconds, nextOffset)
            _children.value.forEach { repo.evaluateObservationAndLevel(it.id, forceDemoFinish = true) }
            refreshSummaries()
        }
    }

    fun resetDemoClock() {
        viewModelScope.launch {
            repo.prefs.setDemoOverrides(0, 0, 0)
            refreshSummaries()
        }
    }

    fun seedDemoDataForFirstChild() {
        viewModelScope.launch {
            repo.prefs.setDemoMode(true)
            val target = _children.value.firstOrNull() ?: return@launch
            repo.seedDemoData(target.id)
            refreshSummaries()
        }
    }
}
