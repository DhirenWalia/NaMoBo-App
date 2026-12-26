package com.example

import android.Manifest
import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kidmode.KidModeService
import com.example.ui.AppRoute
import com.example.ui.NamoboViewModel
import com.example.ui.PasskeyPurpose
import com.example.ui.components.PasskeyKeypadScreen
import com.example.ui.components.localizedContext
import com.example.ui.kid.KidHomeScreen
import com.example.ui.kid.KidPickerScreen
import com.example.ui.kid.LearningBreakScreen
import com.example.ui.kid.ReadAloudScreen
import com.example.ui.onboarding.*
import com.example.ui.parent.*
import com.example.ui.theme.NamoboTheme

class MainActivity : ComponentActivity() {

    private var pendingShortcutStart by mutableStateOf(false)
    private var pendingBreakItemId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureIntent(intent)

        setContent {
            val vm: NamoboViewModel = viewModel()
            val prefs by vm.prefs.collectAsStateWithLifecycle()
            val route by vm.route.collectAsStateWithLifecycle()
            val children by vm.children.collectAsStateWithLifecycle()
            val summaries by vm.summaries.collectAsStateWithLifecycle()
            val appRules by vm.appRules.collectAsStateWithLifecycle()
            val latestConsent by vm.latestConsent.collectAsStateWithLifecycle()
            val permissions by vm.permissions.collectAsStateWithLifecycle()
            val ttsStatus by vm.ttsStatus.collectAsStateWithLifecycle()
            val childDraft by vm.childDraft.collectAsStateWithLifecycle()
            val passkeyError by vm.passkeyError.collectAsStateWithLifecycle()
            val lockoutSeconds by vm.lockoutSeconds.collectAsStateWithLifecycle()
            val breakState by vm.breakState.collectAsStateWithLifecycle()
            val raState by vm.raState.collectAsStateWithLifecycle()
            val selectedLevels by vm.selectedChildLevels.collectAsStateWithLifecycle()

            // Track double-back press inside Parent Hub / Settings to exit cleanly back to Kid Mode
            var parentBackCount by remember { mutableIntStateOf(0) }
            var parentLastBackMs by remember { mutableLongStateOf(0L) }

            val handleDoubleBackFromParent: () -> Unit = {
                val now = System.currentTimeMillis()
                parentBackCount = if (now - parentLastBackMs <= 2000L) parentBackCount + 1 else 1
                parentLastBackMs = now
                if (parentBackCount >= 2) {
                    parentBackCount = 0
                    val target = if (prefs.kidModeActive && prefs.activeChildId.isNotEmpty()) {
                        AppRoute.KidHome(prefs.activeChildId)
                    } else {
                        AppRoute.KidPicker
                    }
                    vm.navigate(target)
                }
            }

            // Refresh permissions whenever returning from Android System Settings
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) vm.stopSpokenAnswer() // never listen in the background
                    if (event == Lifecycle.Event.ON_RESUME) {
                        vm.refreshPermissions()
                        vm.refreshSummaries()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            LaunchedEffect(pendingShortcutStart, children, prefs.onboardingStep) {
                if (pendingShortcutStart && prefs.onboardingStep == "DONE" && children.isNotEmpty()) {
                    pendingShortcutStart = false
                    vm.handleShortcutStartKidMode()
                }
            }

            LaunchedEffect(pendingBreakItemId, prefs.kidModeActive) {
                val itemId = pendingBreakItemId
                if (!itemId.isNullOrBlank()) {
                    pendingBreakItemId = null
                    vm.handleIncomingBreakIntent(itemId)
                }
            }

            val baseContext = LocalContext.current
            val localized = remember(baseContext, prefs.appLanguage) {
                localizedContext(baseContext, prefs.appLanguage)
            }

            // Register ActivityResult launchers against the real ComponentActivity before overriding LocalContext.
            val notifLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) {
                KidModeService.permissionAskEnded()
                vm.refreshPermissions()
            }

            val micLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) {
                KidModeService.permissionAskEnded()
                vm.refreshPermissions()
            }

            val deviceCredentialLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult()
            ) { result ->
                if (result.resultCode == Activity.RESULT_OK) {
                    vm.navigate(AppRoute.CreatePasskey)
                }
            }

            CompositionLocalProvider(
                LocalContext provides localized,
                LocalActivityResultRegistryOwner provides this@MainActivity,
                LocalOnBackPressedDispatcherOwner provides this@MainActivity
            ) {
                NamoboTheme(langCode = prefs.appLanguage) {
                    var showForgotDialog by remember { mutableStateOf(false) }

                    val launchForgotPasskey: () -> Unit = {
                        val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                        if (km != null && km.isDeviceSecure) {
                            @Suppress("DEPRECATION")
                            val confirmIntent = km.createConfirmDeviceCredentialIntent(
                                localized.getString(R.string.passkey_forgot),
                                localized.getString(R.string.passkey_create_subtitle)
                            )
                            if (confirmIntent != null) {
                                deviceCredentialLauncher.launch(confirmIntent)
                            } else {
                                showForgotDialog = true
                            }
                        } else {
                            showForgotDialog = true
                        }
                    }

                    if (showForgotDialog) {
                        var codeInput by remember { mutableStateOf("") }
                        var invalid by remember { mutableStateOf(false) }
                        AlertDialog(
                            onDismissRequest = { showForgotDialog = false },
                            title = { Text(stringResource(R.string.passkey_forgot)) },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(stringResource(R.string.code_subtitle))
                                    OutlinedTextField(
                                        value = codeInput,
                                        onValueChange = { raw ->
                                            codeInput = raw.filter { it.isDigit() }.take(4)
                                            invalid = false
                                        },
                                        label = { Text(stringResource(R.string.code_label)) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        isError = invalid,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (invalid) Text(stringResource(R.string.code_error))
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    val expected = prefs.familyCode.uppercase()
                                    if (expected.isNotBlank() && codeInput == expected) {
                                        showForgotDialog = false
                                        vm.navigate(AppRoute.CreatePasskey)
                                    } else {
                                        invalid = true
                                    }
                                }) {
                                    Text(stringResource(R.string.action_continue))
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showForgotDialog = false }) {
                                    Text(stringResource(R.string.action_cancel))
                                }
                            }
                        )
                    }

                    when (val current = route) {
                        AppRoute.Language -> LanguageScreen(onSelect = { vm.setLanguage(it) })
                        AppRoute.Welcome -> WelcomeScreen(
                            onDone = { vm.finishWelcome() },
                            onBack = { if (Features.HINDI) vm.goBackOnboarding("LANGUAGE", AppRoute.Language) else finish() }
                        )
                        AppRoute.FamilyCode -> FamilyCodeScreen(
                            onSubmit = { code, demo -> vm.saveFamilyCode(code, demo) },
                            onBack = { vm.goBackOnboarding("WELCOME", AppRoute.Welcome) }
                        )
                        AppRoute.Consent -> ConsentScreen(
                            onAgree = { name, rel -> vm.saveConsent(name, rel) },
                            onBack = { vm.goBackOnboarding("CODE", AppRoute.FamilyCode) }
                        )

                        AppRoute.CreatePasskey -> CreatePasskeyScreen(
                            onCreated = { vm.createPasskey(it) },
                            onBack = {
                                if (prefs.onboardingStep == "DONE") vm.navigate(AppRoute.Settings)
                                else vm.goBackOnboarding("CONSENT", AppRoute.Consent)
                            }
                        )

                        AppRoute.AddChild -> AddChildScreen(
                            draft = childDraft,
                            availableTopics = vm.availableTopics,
                            appLang = prefs.appLanguage,
                            onUpdate = { vm.updateChildDraft(it) },
                            onNext = { vm.navigate(AppRoute.Checklist) },
                            onBack = {
                                if (prefs.onboardingStep == "DONE") vm.navigate(AppRoute.Settings)
                                else vm.goBackOnboarding("PASSKEY", AppRoute.CreatePasskey)
                            }
                        )

                        AppRoute.Checklist -> {
                            ChecklistScreen(
                                onComplete = { vm.submitChildWithChecklist(it) },
                                onExitBack = { vm.navigate(AppRoute.AddChild) }
                            )
                        }

                        is AppRoute.StartingLevel -> StartingLevelScreen(
                            level = current.level,
                            score = current.score,
                            onContinue = { vm.continueFromStartingLevel() },
                            onBack = { vm.navigate(AppRoute.Checklist) }
                        )

                        is AppRoute.Permissions -> {
                            val backTarget = {
                                if (current.fromSettings) {
                                    vm.navigate(if (current.returnToHome) AppRoute.ParentHome else AppRoute.Settings)
                                } else {
                                    vm.goBackOnboarding("CHILD", AppRoute.AddChild)
                                }
                            }
                            PermissionsWizardScreen(
                                permissions = permissions,
                                ttsStatus = ttsStatus,
                                fromSettings = current.fromSettings,
                                onRequestNotifications = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        KidModeService.permissionAskStarted()
                                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        vm.refreshPermissions()
                                    }
                                },
                                onRequestMicrophone = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                onRefresh = { vm.refreshPermissions() },
                                onContinue = { vm.finishPermissionsWizard(current.fromSettings, current.returnToHome) },
                                onBack = backTarget
                            )
                        }

                        is AppRoute.AppChoices -> {
                            val backTarget = {
                                if (current.fromSettings) {
                                    vm.navigate(if (current.returnToHome) AppRoute.ParentHome else AppRoute.Settings)
                                } else {
                                    vm.goBackOnboarding("PERMISSIONS", AppRoute.Permissions(fromSettings = false))
                                }
                            }
                            AppChoicesScreen(
                                apps = appRules,
                                fromSettings = current.fromSettings,
                                onRuleChange = { pkg, label, rule -> vm.updateAppRule(pkg, label, rule) },
                                onRefresh = { vm.refreshApps() },
                                onDone = {
                                    vm.finishAppChoices(current.fromSettings, current.returnToHome) {
                                        // Minimize app after finishing setup so next tap opens straight into Kid Picker
                                        moveTaskToBack(true)
                                    }
                                },
                                onBack = backTarget,
                                onOpenHome = if (current.fromSettings) ({ vm.navigate(AppRoute.ParentHome) }) else null,
                                onOpenSettings = if (current.fromSettings) ({ vm.navigate(AppRoute.Settings) }) else null
                            )
                        }

                        AppRoute.KidPicker -> KidPickerScreen(
                            children = children,
                            onSelectChild = { childId, both -> vm.startKidModeDirect(childId, both) },
                            onOpenSettings = { vm.openPasskeyGate(PasskeyPurpose.OPEN_PARENT_HUB) }
                        )

                        is AppRoute.KidHome -> {
                            val activeChild = children.firstOrNull { it.id == current.childId }
                            val activeSum = summaries[current.childId]
                            val gapMin = vm.effectivePopupIntervalMinutes(activeChild).coerceAtLeast(1)
                            val gapSec = gapMin * 60f
                            val funSec = prefs.funSecondsSinceBreak.toFloat().coerceAtLeast(0f)
                            val breakProgress = (funSec / gapSec).coerceIn(0f, 1f)
                            val remainingMin = ((gapSec - funSec) / 60f).let { kotlin.math.ceil(it).toInt().coerceAtLeast(0) }
                            KidHomeScreen(
                                child = activeChild,
                                totalStars = activeSum?.totalStars ?: 0,
                                nextBreakMinutes = remainingMin,
                                breakProgress = breakProgress,
                                apps = appRules,
                                showMathsLab = prefs.showMathsLab,
                                showReadingLab = prefs.showReadingLab,
                                onLaunchApp = { vm.launchAllowedApp(it) },
                                onOpenMathsLab = { vm.startLearningBreak(current.childId, isPractice = true) },
                                onOpenReadingLab = { vm.startReadAloud(current.childId, isPractice = true) },
                                onOpenSettings = { vm.openPasskeyGate(PasskeyPurpose.OPEN_PARENT_HUB, current.childId) }
                            )
                        }

                        AppRoute.ParentHome -> {
                            BackHandler { handleDoubleBackFromParent() }
                            ParentHomeScreen(
                                prefs = prefs,
                                children = children,
                                summaries = summaries,
                                permissions = permissions,
                                popupIntervalForChild = { vm.effectivePopupIntervalMinutes(it) },
                                onOpenReport = { vm.navigate(AppRoute.ChildReport(it)) },
                                onOpenPermissions = { vm.navigate(AppRoute.Permissions(fromSettings = true, returnToHome = true)) },
                                onOpenApps = { vm.navigate(AppRoute.AppChoices(fromSettings = true, returnToHome = true)) },
                                onOpenSettings = { vm.navigate(AppRoute.Settings) },
                                onEndKidMode = { vm.exitKidModeToPicker() }
                            )
                        }

                        is AppRoute.ChildReport -> {
                            BackHandler { vm.navigate(AppRoute.ParentHome) }
                            val child = children.firstOrNull { it.id == current.childId }
                            ChildReportScreen(
                                summary = summaries[current.childId],
                                popupIntervalMin = vm.effectivePopupIntervalMinutes(child),
                                onOpenImprovementStats = { vm.navigate(AppRoute.ImprovementStats(current.childId)) },
                                onBack = { vm.navigate(AppRoute.ParentHome) }
                            )
                        }

                        is AppRoute.ImprovementStats -> {
                            BackHandler { vm.navigate(AppRoute.ChildReport(current.childId)) }
                            val child = children.firstOrNull { it.id == current.childId }
                            LaunchedEffect(current.childId) { vm.openLevelDetails(current.childId) }
                            ImprovementStatsScreen(
                                summary = summaries[current.childId],
                                gapMinutes = vm.effectivePopupIntervalMinutes(child),
                                levels = selectedLevels,
                                onBack = { vm.navigate(AppRoute.ChildReport(current.childId)) }
                            )
                        }

                        is AppRoute.LevelDetails -> {
                            BackHandler { vm.navigate(AppRoute.ChildReport(current.childId)) }
                            val child = children.firstOrNull { it.id == current.childId }
                            ImprovementStatsScreen(
                                summary = summaries[current.childId],
                                gapMinutes = vm.effectivePopupIntervalMinutes(child),
                                levels = selectedLevels,
                                onBack = { vm.navigate(AppRoute.ChildReport(current.childId)) }
                            )
                        }

                        AppRoute.Settings -> {
                            BackHandler { vm.navigate(AppRoute.ParentHome) }
                            val primary = children.firstOrNull()
                            SettingsScreen(
                                prefs = prefs,
                                children = children,
                                availableTopics = vm.availableTopics,
                                primaryChild = primary,
                                primarySummary = primary?.let { summaries[it.id] },
                                effectivePopupMin = vm.effectivePopupIntervalMinutes(primary),
                                onLanguage = { vm.setLanguage(it) },
                                onPopupIntervalChange = { vm.updatePopupIntervalOverride(it) },
                                onPopupCategoryOrderChange = { vm.updatePopupCategoryOrder(it) },
                                onToggleMathsLab = { vm.toggleMathsLab(it) },
                                onToggleReadingLab = { vm.toggleReadingLab(it) },
                                micGranted = permissions.microphoneGranted,
                                onToggleSpeakAnswers = { on ->
                                    vm.setSpeakAnswers(on)
                                    if (on && !permissions.microphoneGranted) {
                                        KidModeService.permissionAskStarted()
                                        micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                onAddChild = { vm.navigate(AppRoute.AddChild) },
                                onUpdateChildProfile = { id, name, av, yr, mo, cls, subj, tops ->
                                    vm.updateChildProfile(id, name, av, yr, mo, cls, subj, tops)
                                },
                                onOpenPermissions = { vm.navigate(AppRoute.Permissions(fromSettings = true, returnToHome = false)) },
                                onOpenApps = { vm.navigate(AppRoute.AppChoices(fromSettings = true, returnToHome = false)) },
                                onOpenPrivacy = { vm.navigate(AppRoute.Privacy) },
                                onChangePasskey = { vm.openPasskeyGate(PasskeyPurpose.CHANGE_PASSKEY) },
                                onOpenDemoGate = { vm.openPasskeyGate(PasskeyPurpose.OPEN_DEMO_PANEL) },
                                onOpenHome = { vm.navigate(AppRoute.ParentHome) },
                                webLink = vm.webLink
                            )
                        }

                        AppRoute.Privacy -> {
                            BackHandler { vm.navigate(AppRoute.Settings) }
                            PrivacyScreen(
                                consent = latestConsent,
                                onDeleteAll = { vm.openPasskeyGate(PasskeyPurpose.DELETE_ALL_DATA) },
                                onBack = { vm.navigate(AppRoute.Settings) }
                            )
                        }

                        AppRoute.DemoPanel -> {
                            BackHandler { vm.navigate(AppRoute.Settings) }
                            DemoPanelScreen(
                                onFastGap = { vm.enableDemoFastTimers() },
                                onSeedData = { vm.seedDemoDataForFirstChild() },
                                onAdvance7 = { vm.advanceDemoClock7Days() },
                                onResetClock = { vm.resetDemoClock() },
                                onPreviewBreak = {
                                    children.firstOrNull()?.let { vm.startLearningBreak(it.id, isPractice = true) }
                                },
                                onPreviewReadAloud = {
                                    children.firstOrNull()?.let { vm.startReadAloud(it.id, isPractice = true) }
                                },
                                onBack = { vm.navigate(AppRoute.Settings) }
                            )
                        }

                        is AppRoute.SessionSummaryScreen -> {
                            BackHandler { vm.navigate(AppRoute.KidPicker) }
                            SessionSummaryScreen(
                                summary = current.summary,
                                onDone = { vm.navigate(AppRoute.KidPicker) }
                            )
                        }

                        is AppRoute.VerifyPasskey -> {
                            val returnRoute = when (current.purpose) {
                                PasskeyPurpose.END_KID_MODE -> AppRoute.KidHome(prefs.activeChildId)
                                PasskeyPurpose.OPEN_PARENT_HUB -> {
                                    if (prefs.kidModeActive && prefs.activeChildId.isNotEmpty()) AppRoute.KidHome(prefs.activeChildId)
                                    else AppRoute.KidPicker
                                }
                                PasskeyPurpose.OPEN_DEMO_PANEL,
                                PasskeyPurpose.CHANGE_PASSKEY -> AppRoute.Settings
                                PasskeyPurpose.DELETE_ALL_DATA -> AppRoute.Privacy
                            }
                            BackHandler { vm.navigate(returnRoute) }
                            val formattedError = passkeyError?.let { raw ->
                                if (raw.startsWith("WRONG:")) {
                                    val left = raw.removePrefix("WRONG:").toIntOrNull() ?: 0
                                    stringResource(R.string.passkey_wrong, left)
                                } else raw
                            }
                            PasskeyKeypadScreen(
                                title = stringResource(R.string.passkey_enter_title),
                                subtitle = stringResource(R.string.gate_passkey_subtitle),
                                errorMessage = formattedError,
                                lockoutSeconds = lockoutSeconds,
                                showForgot = current.purpose != PasskeyPurpose.END_KID_MODE,
                                cancelLabel = if (current.purpose == PasskeyPurpose.OPEN_PARENT_HUB || current.purpose == PasskeyPurpose.END_KID_MODE) {
                                    stringResource(R.string.gate_back_to_kid_mode)
                                } else null,
                                onForgot = launchForgotPasskey,
                                onCancel = { vm.navigate(returnRoute) },
                                onBack = { vm.navigate(returnRoute) },
                                onSubmit = { pin -> vm.verifyPasskey(pin, current.purpose, current.targetChildId) }
                            )
                        }

                        is AppRoute.LearningBreak -> LearningBreakScreen(
                            state = breakState,
                            micAllowed = prefs.speakAnswers && permissions.microphoneGranted && com.example.speech.isPrivateSpeechAvailable(this@MainActivity),
                            onSpeakPrompt = { vm.speakCurrentBreakPrompt() },
                            onSpeakAnswer = { vm.speakAnswerForBreak(current.childId) },
                            onSelectAnswer = { vm.submitBreakAnswer(current.childId, it) },
                            onNumberChange = { vm.updateNumberInput(it) },
                            onSubjectFilterChange = { vm.changeLearningLabSubject(current.childId, it) },
                            onCompleteDrawing = { accuracy, stars -> vm.completeDrawingBreak(current.childId, accuracy, stars) },
                            onNextPractice = { vm.startLearningBreak(current.childId, isPractice = true) },
                            onCloseBack = {
                                vm.leaveBreak()
                                if (current.isPractice) {
                                    if (prefs.kidModeActive) vm.navigate(AppRoute.KidHome(current.childId))
                                    else vm.navigate(AppRoute.DemoPanel)
                                } else {
                                    // Return directly to the kid's app (YouTube, Instagram, game, etc.)
                                    vm.navigate(AppRoute.KidHome(current.childId))
                                    KidModeService.returnToInterruptedApp()
                                    moveTaskToBack(true)
                                }
                            }
                        )

                        is AppRoute.ReadAloud -> {
                            BackHandler {
                                vm.stopReadAloudAudio()
                                if (current.isPractice) {
                                    if (prefs.kidModeActive) vm.navigate(AppRoute.KidHome(current.childId))
                                    else vm.navigate(AppRoute.DemoPanel)
                                } else if (raState.finished) {
                                    vm.navigate(AppRoute.KidHome(current.childId))
                                    moveTaskToBack(true)
                                }
                            }
                            ReadAloudScreen(
                                state = raState,
                                onListenModel = { vm.listenReadAloudModel() },
                                onRecord = { vm.recordChildReading(current.childId, current.isPractice) },
                                onSpeakTip = { vm.speakSlowTipWord(it) },
                                onSwitchLanguage = { vm.changeReadAloudLanguage(current.childId, current.isPractice, it) },
                                onRequestMic = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                onSkip = { vm.skipReadAloud(current.childId, current.isPractice) },
                                onNext = {
                                    if (current.isPractice) {
                                        vm.startReadAloud(current.childId, isPractice = true)
                                    } else {
                                        vm.stopReadAloudAudio()
                                        vm.navigate(AppRoute.KidHome(current.childId))
                                        moveTaskToBack(true)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureIntent(intent)
    }

    private fun captureIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == ACTION_START_KID_MODE) {
            pendingShortcutStart = true
        }
        val breakId = intent.getStringExtra(KidModeService.EXTRA_BREAK_ITEM_ID)
        if (!breakId.isNullOrBlank()) {
            pendingBreakItemId = breakId
            intent.removeExtra(KidModeService.EXTRA_BREAK_ITEM_ID)
        }
    }

    companion object {
        const val ACTION_START_KID_MODE = "com.example.action.START_KID_MODE"
    }
}
