package com.example.data.prefs

import com.example.Features
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.namoboDataStore: DataStore<Preferences> by preferencesDataStore(name = "namobo_prefs")

data class AppPrefs(
    val appLanguage: String = "en",
    val familyCode: String = "",
    val demoMode: Boolean = false,
    val onboardingStep: String = "LANGUAGE", // LANGUAGE, WELCOME, CODE, CONSENT, PASSKEY, CHILD, PERMISSIONS, APPS, DONE
    val passkeyHash: String = "",
    val passkeySalt: String = "",
    val failedPasskeyTries: Int = 0,
    val lockoutUntilMs: Long = 0L,
    val lockoutStage: Int = 0,
    val kidModeActive: Boolean = false,
    val activeChildId: String = "",
    val activeSessionId: String = "",
    val funSecondsSinceBreak: Double = 0.0,
    val funCounterDate: String = "",
    val pauseUntilMs: Long = 0L,
    val pauseExplanation: String = "",
    val pauseAnswer: String = "",
    val pendingBreakItemId: String = "",
    val pendingBreakId: String = "",
    val pauseMinutes: Int = 2,
    val popupIntervalOverrideMinutes: Int = 0, // 0 = auto (model decides)
    val showMathsLab: Boolean = true,
    val showReadingLab: Boolean = true,
    val speakAnswers: Boolean = false,
    val popupCategoryOrderCsv: String = "QUIZ,PUZZLE,READ_ALOUD,DRAWING",
    val bothKidsMode: Boolean = false,
    val demoGapOverrideMinutes: Int = 0,
    val demoPauseOverrideSeconds: Int = 0,
    val demoClockOffsetDays: Int = 0,
    val configVersion: Int = 1,
    val lastSyncMs: Long = 0L,
    val webToken: String = "", // Empty until a parent links this phone to the web page
    val webGapMinutes: Int = 0,
    val webSyncedMs: Long = 0L
)

class PreferencesStore(private val context: Context) {

    private object Keys {
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val FAMILY_CODE = stringPreferencesKey("family_code")
        val DEMO_MODE = booleanPreferencesKey("demo_mode")
        val ONBOARDING_STEP = stringPreferencesKey("onboarding_step")
        val PASSKEY_HASH = stringPreferencesKey("passkey_hash")
        val PASSKEY_SALT = stringPreferencesKey("passkey_salt")
        val FAILED_TRIES = intPreferencesKey("failed_passkey_tries")
        val LOCKOUT_UNTIL = longPreferencesKey("lockout_until_ms")
        val LOCKOUT_STAGE = intPreferencesKey("lockout_stage")
        val KID_MODE_ACTIVE = booleanPreferencesKey("kid_mode_active")
        val ACTIVE_CHILD_ID = stringPreferencesKey("active_child_id")
        val ACTIVE_SESSION_ID = stringPreferencesKey("active_session_id")
        val FUN_SECONDS_SINCE_BREAK = doublePreferencesKey("fun_seconds_since_break")
        val FUN_COUNTER_DATE = stringPreferencesKey("fun_counter_date")
        val PAUSE_UNTIL = longPreferencesKey("pause_until_ms")
        val PAUSE_EXPLANATION = stringPreferencesKey("pause_explanation")
        val PAUSE_ANSWER = stringPreferencesKey("pause_answer")
        val PENDING_BREAK_ITEM_ID = stringPreferencesKey("pending_break_item_id")
        val PENDING_BREAK_ID = stringPreferencesKey("pending_break_id")
        val PAUSE_MINUTES = intPreferencesKey("pause_minutes")
        val POPUP_INTERVAL_OVERRIDE = intPreferencesKey("popup_interval_override_minutes")
        val SHOW_MATHS_LAB = booleanPreferencesKey("show_maths_lab")
        val SHOW_READING_LAB = booleanPreferencesKey("show_reading_lab")
        val SPEAK_ANSWERS = booleanPreferencesKey("speak_answers")
        val POPUP_CATEGORY_ORDER = stringPreferencesKey("popup_category_order_csv")
        val BOTH_KIDS_MODE = booleanPreferencesKey("both_kids_mode")
        val DEMO_GAP_OVERRIDE = intPreferencesKey("demo_gap_override")
        val DEMO_PAUSE_OVERRIDE = intPreferencesKey("demo_pause_override")
        val DEMO_CLOCK_OFFSET_DAYS = intPreferencesKey("demo_clock_offset_days")
        val CONFIG_VERSION = intPreferencesKey("config_version")
        val LAST_SYNC_MS = longPreferencesKey("last_sync_ms")
        val WEB_TOKEN = stringPreferencesKey("web_token")
        val WEB_GAP = intPreferencesKey("web_gap_minutes")
        val WEB_SYNCED = longPreferencesKey("web_synced_ms")
    }

    val prefsFlow: Flow<AppPrefs> = context.namoboDataStore.data.map { p ->
        AppPrefs(
            appLanguage = if (Features.HINDI) p[Keys.APP_LANGUAGE] ?: "en" else "en",
            familyCode = p[Keys.FAMILY_CODE] ?: "",
            demoMode = p[Keys.DEMO_MODE] ?: false,
            onboardingStep = p[Keys.ONBOARDING_STEP] ?: "LANGUAGE",
            passkeyHash = p[Keys.PASSKEY_HASH] ?: "",
            passkeySalt = p[Keys.PASSKEY_SALT] ?: "",
            failedPasskeyTries = p[Keys.FAILED_TRIES] ?: 0,
            lockoutUntilMs = p[Keys.LOCKOUT_UNTIL] ?: 0L,
            lockoutStage = p[Keys.LOCKOUT_STAGE] ?: 0,
            kidModeActive = p[Keys.KID_MODE_ACTIVE] ?: false,
            activeChildId = p[Keys.ACTIVE_CHILD_ID] ?: "",
            activeSessionId = p[Keys.ACTIVE_SESSION_ID] ?: "",
            funSecondsSinceBreak = p[Keys.FUN_SECONDS_SINCE_BREAK] ?: 0.0,
            funCounterDate = p[Keys.FUN_COUNTER_DATE] ?: "",
            pauseUntilMs = p[Keys.PAUSE_UNTIL] ?: 0L,
            pauseExplanation = p[Keys.PAUSE_EXPLANATION] ?: "",
            pauseAnswer = p[Keys.PAUSE_ANSWER] ?: "",
            pendingBreakItemId = p[Keys.PENDING_BREAK_ITEM_ID] ?: "",
            pendingBreakId = p[Keys.PENDING_BREAK_ID] ?: "",
            pauseMinutes = p[Keys.PAUSE_MINUTES] ?: 2,
            popupIntervalOverrideMinutes = p[Keys.POPUP_INTERVAL_OVERRIDE] ?: 0,
            showMathsLab = p[Keys.SHOW_MATHS_LAB] ?: true,
            speakAnswers = p[Keys.SPEAK_ANSWERS] ?: false,
            showReadingLab = Features.READING_LAB && p[Keys.SHOW_READING_LAB] ?: true,
            popupCategoryOrderCsv = p[Keys.POPUP_CATEGORY_ORDER] ?: "QUIZ,PUZZLE,READ_ALOUD,DRAWING",
            bothKidsMode = p[Keys.BOTH_KIDS_MODE] ?: false,
            demoGapOverrideMinutes = p[Keys.DEMO_GAP_OVERRIDE] ?: 0,
            demoPauseOverrideSeconds = p[Keys.DEMO_PAUSE_OVERRIDE] ?: 0,
            demoClockOffsetDays = p[Keys.DEMO_CLOCK_OFFSET_DAYS] ?: 0,
            configVersion = p[Keys.CONFIG_VERSION] ?: 1,
            lastSyncMs = p[Keys.LAST_SYNC_MS] ?: 0L,
            webToken = p[Keys.WEB_TOKEN] ?: "",
            webGapMinutes = p[Keys.WEB_GAP] ?: 0,
            webSyncedMs = p[Keys.WEB_SYNCED] ?: 0L
        )
    }

    suspend fun current(): AppPrefs = prefsFlow.first()

    suspend fun setLanguage(lang: String) {
        context.namoboDataStore.edit { it[Keys.APP_LANGUAGE] = lang }
    }

    suspend fun setFamilyCode(code: String, demo: Boolean) {
        context.namoboDataStore.edit {
            it[Keys.FAMILY_CODE] = code
            it[Keys.DEMO_MODE] = demo
        }
    }

    suspend fun setOnboardingStep(step: String) {
        context.namoboDataStore.edit { it[Keys.ONBOARDING_STEP] = step }
    }

    suspend fun setPasskey(hash: String, salt: String) {
        context.namoboDataStore.edit {
            it[Keys.PASSKEY_HASH] = hash
            it[Keys.PASSKEY_SALT] = salt
            it[Keys.FAILED_TRIES] = 0
            it[Keys.LOCKOUT_UNTIL] = 0L
            it[Keys.LOCKOUT_STAGE] = 0
        }
    }

    suspend fun updateLockout(failedTries: Int, lockoutUntilMs: Long, lockoutStage: Int) {
        context.namoboDataStore.edit {
            it[Keys.FAILED_TRIES] = failedTries
            it[Keys.LOCKOUT_UNTIL] = lockoutUntilMs
            it[Keys.LOCKOUT_STAGE] = lockoutStage
        }
    }

    suspend fun setKidModeSession(active: Boolean, childId: String, sessionId: String, bothKids: Boolean = false) {
        context.namoboDataStore.edit {
            it[Keys.KID_MODE_ACTIVE] = active
            it[Keys.ACTIVE_CHILD_ID] = childId
            it[Keys.ACTIVE_SESSION_ID] = sessionId
            it[Keys.BOTH_KIDS_MODE] = bothKids
        }
    }

    suspend fun updateFunCounter(seconds: Double, date: String) {
        context.namoboDataStore.edit {
            it[Keys.FUN_SECONDS_SINCE_BREAK] = seconds
            it[Keys.FUN_COUNTER_DATE] = date
        }
    }

    suspend fun setPause(untilMs: Long, answer: String = "", explanation: String = "") {
        context.namoboDataStore.edit {
            it[Keys.PAUSE_UNTIL] = untilMs
            it[Keys.PAUSE_ANSWER] = answer
            it[Keys.PAUSE_EXPLANATION] = explanation
        }
    }

    suspend fun setPendingBreak(breakId: String, itemId: String) {
        context.namoboDataStore.edit {
            it[Keys.PENDING_BREAK_ID] = breakId
            it[Keys.PENDING_BREAK_ITEM_ID] = itemId
        }
    }

    suspend fun setPauseMinutes(minutes: Int) {
        context.namoboDataStore.edit { it[Keys.PAUSE_MINUTES] = minutes.coerceIn(2, 5) }
    }

    suspend fun setPopupIntervalOverride(minutes: Int) {
        context.namoboDataStore.edit { it[Keys.POPUP_INTERVAL_OVERRIDE] = minutes.coerceAtLeast(0) }
    }

    suspend fun setShowMathsLab(show: Boolean) {
        context.namoboDataStore.edit { it[Keys.SHOW_MATHS_LAB] = show }
    }

    suspend fun setSpeakAnswers(on: Boolean) {
        context.namoboDataStore.edit { it[Keys.SPEAK_ANSWERS] = on }
    }

    suspend fun setShowReadingLab(show: Boolean) {
        context.namoboDataStore.edit { it[Keys.SHOW_READING_LAB] = show }
    }

    suspend fun setPopupCategoryOrder(csv: String) {
        context.namoboDataStore.edit { it[Keys.POPUP_CATEGORY_ORDER] = csv }
    }

    suspend fun setDemoOverrides(gapMinutes: Int, pauseSeconds: Int, offsetDays: Int) {
        context.namoboDataStore.edit {
            it[Keys.DEMO_GAP_OVERRIDE] = gapMinutes
            it[Keys.DEMO_PAUSE_OVERRIDE] = pauseSeconds
            it[Keys.DEMO_CLOCK_OFFSET_DAYS] = offsetDays
        }
    }

    /** Links with a new token, or unlinks with an empty one. */
    suspend fun setWebToken(token: String) {
        context.namoboDataStore.edit {
            it[Keys.WEB_TOKEN] = token
            it[Keys.WEB_GAP] = 0
            it[Keys.WEB_SYNCED] = 0L
        }
    }

    suspend fun setWebGapMinutes(minutes: Int) {
        context.namoboDataStore.edit { it[Keys.WEB_GAP] = minutes }
    }

    suspend fun setWebSyncedMs(ms: Long) {
        context.namoboDataStore.edit { it[Keys.WEB_SYNCED] = ms }
    }

    suspend fun setDemoMode(enabled: Boolean) {
        context.namoboDataStore.edit { it[Keys.DEMO_MODE] = enabled }
    }

    suspend fun clearAll() {
        context.namoboDataStore.edit { it.clear() }
    }
}
