package com.example.kidmode

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.view.KeyEvent
import android.telecom.TelecomManager
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.NamoboApp
import com.example.R
import com.example.engine.breaks.BreakState
import com.example.engine.budget.NightWindow
import com.example.engine.config.ItemKind
import com.example.engine.config.Level
import com.example.kidmode.overlay.OverlayController
import com.example.ui.theme.NamoboColors
import com.example.ui.theme.NamoboTheme
import kotlinx.coroutines.*
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import kotlin.math.min

class KidModeService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var overlay: OverlayController
    private var loopJob: Job? = null
    private var screenInteractive = true
    private var lastQueryMs = 0L
    private var lastTickMs = 0L
    private var lastForegroundPkg: String? = null
    private var lastBlockedPkg: String? = null
    private var lastUsageFlushMs = 0L
    private var audioFocusRequest: AudioFocusRequest? = null
    private var hasAudioFocus = false
    private var pausedForBreak = false
    private var cachedLauncherPkg: String? = null
    private var cachedExemptPkgs: Set<String> = emptySet()
    private var powerManager: PowerManager? = null
    private var keyguardManager: KeyguardManager? = null
    private var funSecInMemory: Double = -1.0
    private var funDateInMemory: String = ""
    private var lastCounterFlushMs: Long = 0L
    private var lastPopupTriggerElapsedMs: Long = 0L
    private var lastTickElapsedMs: Long = 0L
    private var lastForegroundEventTs: Long = 0L

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    screenInteractive = false
                    lastTickMs = 0L
                    lastTickElapsedMs = 0L
                    loopJob?.cancel()
                    loopJob = null
                    scope.launch {
                        flushFunCounterIfDirty(force = true)
                        withContext(Dispatchers.Main) { overlay.hide() }
                    }
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    screenInteractive = true
                    lastTickMs = System.currentTimeMillis()
                    lastTickElapsedMs = SystemClock.elapsedRealtime()
                    startPollingLoop()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        overlay = OverlayController(this)
        powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        createNotificationChannel()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        registerReceiver(screenReceiver, filter)
        cachedLauncherPkg = resolveDefaultLauncherPackage()
        cachedExemptPkgs = buildExemptPackages()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as NamoboApp
        scope.launch {
            val prefs = app.repository.prefs.current()
            if (!prefs.kidModeActive) {
                stopSelf()
                return@launch
            }
            val child = app.repository.db.childDao().getById(prefs.activeChildId)
            val nickname = child?.nickname ?: getString(R.string.app_name)
            withContext(Dispatchers.Main) {
                val notification = buildNotification(nickname)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
                } else {
                    startForeground(NOTIF_ID, notification)
                }
            }
            scheduleWatchdog(this@KidModeService)
            startPollingLoop()
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        isRunning = false
        loopJob?.cancel()
        runCatching { unregisterReceiver(screenReceiver) }
        val pendingSec = funSecInMemory
        val pendingDate = funDateInMemory
        if (pendingSec >= 0.0 && pendingDate.isNotEmpty()) {
            val app = application as NamoboApp
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { app.repository.prefs.updateFunCounter(pendingSec, pendingDate) }
            }
        }
        overlay.hide()
        abandonAudioFocus()
        scope.cancel()
        cancelWatchdog(this)
        super.onDestroy()
    }

    private suspend fun flushFunCounterIfDirty(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (funSecInMemory < 0.0 || funDateInMemory.isEmpty()) return
        if (!force && now - lastCounterFlushMs < 3_000L) return
        val app = application as NamoboApp
        app.repository.prefs.updateFunCounter(funSecInMemory, funDateInMemory)
        lastCounterFlushMs = now
    }

    private fun startPollingLoop() {
        if (loopJob?.isActive == true) return
        val app = application as NamoboApp
        lastQueryMs = app.clock.millis() - 5_000L
        lastTickMs = app.clock.millis()
        lastTickElapsedMs = SystemClock.elapsedRealtime()
        lastUsageFlushMs = app.clock.millis()

        loopJob = scope.launch {
            while (isActive && screenInteractive) {
                val nextDelayMs = runCatching { tick(app) }.getOrDefault(IDLE_POLL_MS)
                delay(nextDelayMs)
            }
        }
    }

    /** Returns adaptive polling delay (ms) to keep CPU and battery usage minimal. */
    private suspend fun tick(app: NamoboApp): Long {
        val repo = app.repository
        val prefs = repo.prefs.current()
        if (!prefs.kidModeActive || prefs.activeChildId.isEmpty()) {
            stopSelf()
            return IDLE_POLL_MS
        }
        if (!PermissionHelper.hasUsageAccess(this)) {
            withContext(Dispatchers.Main) { overlay.hide() }
            return IDLE_POLL_MS
        }

        val pm = powerManager
        val km = keyguardManager
        if (!screenInteractive || pm?.isInteractive == false || km?.isKeyguardLocked == true) {
            withContext(Dispatchers.Main) { overlay.hide() }
            return IDLE_POLL_MS
        }

        val now = app.clock.millis()
        val nowElapsed = SystemClock.elapsedRealtime()
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val events = usm.queryEvents((lastQueryMs - 3000L).coerceAtLeast(0L), now)
        val ev = UsageEvents.Event()
        val previousPkg = lastForegroundPkg
        var detectedPkg = lastForegroundPkg
        var newestEventTs = lastForegroundEventTs
        while (events.hasNextEvent()) {
            events.getNextEvent(ev)
            if ((ev.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                ev.eventType == @Suppress("DEPRECATION") UsageEvents.Event.MOVE_TO_FOREGROUND) &&
                ev.timeStamp >= newestEventTs
            ) {
                newestEventTs = ev.timeStamp
                detectedPkg = ev.packageName
            }
        }
        // Fallback when service starts/wakes while an app is already open
        if (detectedPkg == null) {
            val recent = runCatching {
                usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 120_000L, now)
            }.getOrNull().orEmpty()
            detectedPkg = recent.filter { it.lastTimeUsed > now - 120_000L }
                .maxByOrNull { it.lastTimeUsed }?.packageName
        }
        lastQueryMs = now
        lastForegroundEventTs = newestEventTs
        val tickSeconds = if (lastTickElapsedMs > 0L) {
            ((nowElapsed - lastTickElapsedMs) / 1000.0).coerceIn(0.0, 5.0)
        } else 0.0
        lastTickMs = now
        lastTickElapsedMs = nowElapsed
        lastForegroundPkg = detectedPkg
        val appSwitched = previousPkg != null && detectedPkg != previousPkg
        // Reset before any save below, or the old count would be written back.
        if (resetCounterRequested) {
            resetCounterRequested = false
            funSecInMemory = 0.0
            funDateInMemory = repo.effectiveDate().toString()
            lastCounterFlushMs = System.currentTimeMillis()
            lastPopupTriggerElapsedMs = 0L
        }
        if (appSwitched) {
            flushFunCounterIfDirty(force = true)
        }

        // Periodic flush of UsageEvents into UsageHourly strictly for active session (every 2 min)
        if (now - lastUsageFlushMs >= 2 * 60_000L) {
            flushSessionUsage(app, prefs.activeChildId, prefs.activeSessionId, now)
            lastUsageFlushMs = now
            scope.launch { app.webLink.sync(minGapMs = 10 * 60_000L) }
        }

        // Priority 1: In a call or emergency
        if (isInCall(detectedPkg)) {
            withContext(Dispatchers.Main) {
                if (overlay.currentTag == "O01") abandonAudioFocus()
                overlay.hide()
            }
            return IDLE_POLL_MS
        }

        val pkg = detectedPkg ?: return IDLE_POLL_MS
        // Priority 2: Own or exempt package
        if (pkg == packageName || pkg in cachedExemptPkgs || isPermissionAsk(pkg)) {
            lastBlockedPkg = null
            if (pkg == packageName) {
                // Stops a floating video window from playing over NaMoBo. Tara's voice isn't affected by the key.
                if (isMediaPlaying()) pressMediaKey(KeyEvent.KEYCODE_MEDIA_PAUSE)
                if (overlay.currentTag == "O01") abandonAudioFocus()
                if (overlay.currentTag != null) {
                    overlay.hide()
                }
            }
            return IDLE_POLL_MS
        }

        // Priority 3: Default launcher -> bring Kid Home to front
        if (pkg == cachedLauncherPkg) {
            // The child pressed Home during a break, so the home screen was behind it. Reopen the app they were in.
            val resume = interruptedPkg.takeIf { nowElapsed < resumeUntilElapsedMs }
            resumeUntilElapsedMs = 0L
            val launch = resume?.let { packageManager.getLaunchIntentForPackage(it) }
            if (launch == null || runCatching { startActivity(launch) }.isFailure) bringKidHomeToFront()
            return IDLE_POLL_MS
        }

        val ruleEntity = repo.db.appRuleDao().getByPackage(pkg)
        val rule = ruleEntity?.rule ?: "BLOCKED"

        // Priority 4: Not allowed app -> show O04
        if (rule == "BLOCKED") {
            if (lastBlockedPkg != pkg) {
                lastBlockedPkg = pkg
                val todayStr = repo.effectiveDate().toString()
                val existing = repo.db.usageDao().getBlockedAttempt(prefs.activeChildId, todayStr, pkg)
                repo.db.usageDao().upsertBlockedAttempt(
                    com.example.data.db.entity.BlockedAttemptEntity(
                        childId = prefs.activeChildId,
                        date = todayStr,
                        packageName = pkg,
                        count = (existing?.count ?: 0) + 1
                    )
                )
            }
            withContext(Dispatchers.Main) { showNotAllowedOverlay() }
            return ACTIVE_POLL_MS
        }
        lastBlockedPkg = null

        val child = repo.db.childDao().getById(prefs.activeChildId) ?: return IDLE_POLL_MS
        val today = repo.effectiveDate()
        val todayStr = today.toString()

        if (breakEnded && pkg == interruptedPkg) {
            breakEnded = false
            if (pausedForBreak) pressMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY)
            pausedForBreak = false
        }

        // Priority 5: Collective popup timer across ALL added apps (both FUN and LEARNING count together!)
        if (overlay.currentTag == "O04") {
            overlay.hide()
        }
        val baseSec = if (funSecInMemory >= 0.0 && funDateInMemory == todayStr) {
            funSecInMemory
        } else if (prefs.funCounterDate == todayStr) {
            prefs.funSecondsSinceBreak
        } else {
            0.0
        }
        val newFunSec = baseSec + tickSeconds
        funSecInMemory = newFunSec
        funDateInMemory = todayStr
        flushFunCounterIfDirty(force = false)

        val effectiveOverride = when {
            prefs.demoGapOverrideMinutes > 0 -> prefs.demoGapOverrideMinutes
            prefs.popupIntervalOverrideMinutes > 0 -> prefs.popupIntervalOverrideMinutes
            else -> null
        }

        // Average metrics across all children in Both-together mode
        val allChildren = if (prefs.bothKidsMode) repo.db.childDao().getAll() else emptyList()
        val effectiveLevel = if (prefs.bothKidsMode && allChildren.size >= 2) {
            repo.averageLevel(allChildren)
        } else {
            runCatching { Level.valueOf(child.currentLevel) }.getOrDefault(Level.YELLOW)
        }
        val effectiveClassOverride = if (prefs.bothKidsMode && allChildren.size >= 2) {
            repo.averageClassLevel(allChildren, child.classLevel)
        } else {
            null
        }
        val session = repo.db.usageDao().getSession(prefs.activeSessionId)
        val sessionAgeSec = if (session != null) (now - session.startAt) / 1000L else 0L
        // Always enable popups during active Kid Mode so configured timers (e.g. 5 min) fire reliably even in week 1
        val breaksEnabled = true
        val showingBreakOverlay = overlay.currentTag == "O01"
        val due = !showingBreakOverlay && repo.scheduler.isDue(
            BreakState(
                breaksEnabled = breaksEnabled,
                isFunAppForeground = true,
                inCall = false,
                otherOverlayShowing = showingBreakOverlay,
                pauseActive = false,
                nightRestActive = false,
                budgetExhausted = false,
                sessionAgeSeconds = sessionAgeSec,
                funSecondsSinceBreak = newFunSec,
                level = effectiveLevel,
                parentGapAdjust = 0,
                demoGapMinutesOverride = effectiveOverride
            )
        )
        if (due && (nowElapsed - lastPopupTriggerElapsedMs >= 8_000L)) {
            val micAllowed = com.example.Features.READING_LAB && PermissionHelper.hasMicrophonePermission(this)
            val targetClass = effectiveClassOverride ?: child.classLevel
            val categoryOrder = com.example.engine.breaks.BreakScheduler.parseCategoryOrder(prefs.popupCategoryOrderCsv)
            val kind = repo.scheduler.kindFor(
                breakCounter = child.breakCounter,
                micAllowed = micAllowed,
                classLevel = targetClass,
                categoryOrder = categoryOrder
            )
            val selected = repo.selectNextItem(
                child = child,
                kind = kind,
                isPractice = false,
                classLevelOverride = effectiveClassOverride
            )
            if (selected != null) {
                lastPopupTriggerElapsedMs = nowElapsed
                interruptedPkg = pkg
                breakEnded = false
                flushFunCounterIfDirty(force = true)
                // Pause first. A playing video would shrink into a floating window and carry on over the question.
                pausedForBreak = isMediaPlaying()
                if (pausedForBreak) {
                    pressMediaKey(KeyEvent.KEYCODE_MEDIA_PAUSE)
                    delay(500L)
                }
                requestTransientAudioFocus()
                repo.prefs.setPendingBreak("", selected.item.id)
                // Show overlay card cleanly on Main thread so Android 10+ BAL restrictions can never drop the popup
                showBreakReadyOverlay(selected.item.id)
                bringKidHomeToFront(openBreakItemId = selected.item.id)
            }
        }
        return ACTIVE_POLL_MS
    }

    private suspend fun flushSessionUsage(app: NamoboApp, childId: String, sessionId: String, endMs: Long) {
        val repo = app.repository
        val session = repo.db.usageDao().getSession(sessionId) ?: return
        val rules = repo.db.appRuleDao().getAll().associateBy { it.packageName }
        val slices = UsageAggregator.readSessionUsageFromSystem(
            context = this,
            childId = childId,
            sessionStartMs = session.startAt,
            sessionEndMs = endMs,
            categoryForPackage = { pkg ->
                when {
                    pkg == packageName || pkg in cachedExemptPkgs -> "EXEMPT"
                    else -> rules[pkg]?.rule ?: "BLOCKED"
                }
            }
        )
        if (slices.isNotEmpty()) {
            repo.db.usageDao().upsertHourlyAll(slices)
        }
    }

    private fun isInCall(foregroundPkg: String?): Boolean {
        val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val mode = am?.mode ?: AudioManager.MODE_NORMAL
        if (mode == AudioManager.MODE_RINGTONE ||
            mode == AudioManager.MODE_IN_CALL ||
            mode == AudioManager.MODE_IN_COMMUNICATION
        ) return true
        val tm = getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
        val defaultDialer = runCatching { tm?.defaultDialerPackage }.getOrNull()
        return foregroundPkg != null && (foregroundPkg == defaultDialer || foregroundPkg.contains("incallui"))
    }

    private fun isMediaPlaying(): Boolean =
        (getSystemService(Context.AUDIO_SERVICE) as? AudioManager)?.isMusicActive == true

    private fun pressMediaKey(code: Int) {
        val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        runCatching {
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
        }
    }

    private fun requestTransientAudioFocus() {
        abandonAudioFocus()
        val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        runCatching {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                ).build()
            audioFocusRequest = req
            hasAudioFocus = am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    private fun abandonAudioFocus() {
        val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val req = audioFocusRequest
        audioFocusRequest = null
        hasAudioFocus = false
        if (req != null) {
            runCatching { am.abandonAudioFocusRequest(req) }
        }
    }

    private fun bringKidHomeToFront(openBreakItemId: String? = null) {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            if (openBreakItemId != null) {
                putExtra(EXTRA_BREAK_ITEM_ID, openBreakItemId)
            }
        }
        runCatching { startActivity(intent) }
    }

    private fun showBreakReadyOverlay(itemId: String) {
        overlay.show("O01") {
            NamoboTheme {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xF0FFFDF8))
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val isLandscape = maxWidth > maxHeight
                    if (isLandscape) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 640.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(24.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("⭐", fontSize = 48.sp)
                                Text(
                                    text = getString(R.string.overlay_break_title),
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NamoboColors.Ink,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = getString(R.string.overlay_break_subtitle),
                                    fontSize = 15.sp,
                                    color = NamoboColors.InkMuted,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Button(
                                onClick = {
                                    abandonAudioFocus()
                                    overlay.hideDeferred {
                                        bringKidHomeToFront(openBreakItemId = itemId)
                                    }
                                },
                                modifier = Modifier.weight(0.8f).heightIn(min = 58.dp),
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NamoboColors.SuccessGreen)
                            ) {
                                Text(getString(R.string.overlay_break_start), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            Text("⭐", fontSize = 60.sp)
                            Text(
                                text = getString(R.string.overlay_break_title),
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = NamoboColors.Ink,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = getString(R.string.overlay_break_subtitle),
                                fontSize = 16.sp,
                                color = NamoboColors.InkMuted,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = {
                                    abandonAudioFocus()
                                    overlay.hideDeferred {
                                        bringKidHomeToFront(openBreakItemId = itemId)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp),
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NamoboColors.SuccessGreen)
                            ) {
                                Text(getString(R.string.overlay_break_start), fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun showNotAllowedOverlay() {
        overlay.show("O04") {
            NamoboTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(NamoboColors.Cream)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Text("🛡️", fontSize = 52.sp)
                        Text(
                            text = getString(R.string.overlay_not_allowed_title),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = NamoboColors.Ink,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = {
                                overlay.hideDeferred {
                                    bringKidHomeToFront()
                                }
                            },
                            modifier = Modifier.heightIn(min = 56.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NamoboColors.ActionBlue)
                        ) {
                            Text(getString(R.string.overlay_go_to_apps), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    private fun resolveDefaultLauncherPackage(): String? {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return runCatching { packageManager.resolveActivity(intent, 0)?.activityInfo?.packageName }.getOrNull()
    }

    private fun buildExemptPackages(): Set<String> {
        val app = application as NamoboApp
        val set = app.repository.config.exemptPackages.toMutableSet()
        set.add(packageName)
        runCatching {
            val tm = getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            tm.defaultDialerPackage?.let { set.add(it) }
        }
        runCatching {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.enabledInputMethodList.forEach { set.add(it.packageName) }
        }
        return set
    }

    private fun createNotificationChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val ch = NotificationChannel(CHANNEL_ID, getString(R.string.kid_mode_channel_name), NotificationManager.IMPORTANCE_LOW).apply {
            setShowBadge(false)
        }
        nm.createNotificationChannel(ch)
    }

    private fun buildNotification(nickname: String): Notification {
        val tapIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val pending = PendingIntent.getActivity(this, 0, tapIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_namobo)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.kid_mode_notif_text, nickname))
            .setOngoing(true)
            .setContentIntent(pending)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    companion object {
        /** Until when Android's own "Allow?" window may show in Kid Mode. Set only when a parent has just asked for a permission. */
        @Volatile private var permissionAskUntilMs = 0L

        fun permissionAskStarted() { permissionAskUntilMs = SystemClock.elapsedRealtime() + 60_000L }
        fun permissionAskEnded() { permissionAskUntilMs = 0L }

        fun isPermissionAsk(pkg: String): Boolean =
            pkg.endsWith(".permissioncontroller") && SystemClock.elapsedRealtime() < permissionAskUntilMs

        /** The app the last break appeared over. */
        @Volatile
        private var interruptedPkg: String? = null

        @Volatile
        private var resumeUntilElapsedMs = 0L

        @Volatile
        private var breakEnded = false

        /** Call when a break ends, so the child goes back to the app they were using. */
        fun returnToInterruptedApp() {
            resumeUntilElapsedMs = SystemClock.elapsedRealtime() + 5_000L
            breakEnded = true
        }

        const val CHANNEL_ID = "kid_mode"
        const val NOTIF_ID = 1001
        const val WATCHDOG_JOB_ID = 4001
        const val EXTRA_BREAK_ITEM_ID = "extra_break_item_id"
        private const val ACTIVE_POLL_MS = 1000L
        private const val IDLE_POLL_MS = 2500L

        @Volatile
        var isRunning: Boolean = false

        @Volatile
        var resetCounterRequested: Boolean = false

        fun start(context: Context) {
            val intent = Intent(context, KidModeService::class.java)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, KidModeService::class.java))
        }

        fun scheduleWatchdog(context: Context) {
            val js = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            val info = JobInfo.Builder(WATCHDOG_JOB_ID, ComponentName(context, WatchdogJobService::class.java))
                .setPeriodic(15 * 60_000L)
                .setPersisted(true)
                .build()
            runCatching { js.schedule(info) }
        }

        fun cancelWatchdog(context: Context) {
            val js = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            runCatching { js.cancel(WATCHDOG_JOB_ID) }
        }
    }
}
