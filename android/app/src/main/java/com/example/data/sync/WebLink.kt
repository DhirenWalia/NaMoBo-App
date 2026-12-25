package com.example.data.sync

import com.example.data.db.NamoboDatabase
import com.example.data.db.entity.BreakEventEntity
import com.example.data.db.entity.ChildProfileEntity
import com.example.data.db.entity.UsageHourlyEntity
import com.example.data.prefs.PreferencesStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.SecureRandom
import java.time.LocalDate
import java.time.ZoneId

/** One child's totals for one day. This is everything that leaves the phone: no names, no app names, no answers. */
data class DayTotals(
    val slot: Int,
    val classLevel: Int,
    val day: String,
    val funMinutes: Int,
    val learningMinutes: Int,
    val blockedAttempts: Int,
    val breaksDone: Int,
    val firstTryCorrect: Int,
    val stars: Int
) {
    val isEmpty get() = funMinutes + learningMinutes + blockedAttempts + breaksDone + stars == 0

    fun toJson(): JSONObject = JSONObject()
        .put("slot", slot).put("classLevel", classLevel).put("day", day)
        .put("funMinutes", funMinutes).put("learningMinutes", learningMinutes)
        .put("blockedAttempts", blockedAttempts).put("breaksDone", breaksDone)
        .put("firstTryCorrect", firstTryCorrect).put("stars", stars)

    companion object {
        private const val MAX = 5000 // The server refuses anything higher.

        fun of(
            slot: Int, child: ChildProfileEntity, day: String,
            usage: List<UsageHourlyEntity>, breaks: List<BreakEventEntity>, blocked: Int, stars: Int
        ): DayTotals {
            fun minutes(category: String) = (usage.filter { it.category == category }.sumOf { it.seconds } / 60).coerceIn(0, MAX)
            val done = breaks.filter { it.completedAt != null && (it.outcome == "CORRECT" || it.outcome == "FAILED_PAUSED") }
            return DayTotals(
                slot = slot, classLevel = child.classLevel, day = day,
                funMinutes = minutes("FUN"), learningMinutes = minutes("LEARNING"),
                blockedAttempts = blocked.coerceIn(0, MAX),
                breaksDone = done.size.coerceAtMost(MAX),
                firstTryCorrect = done.count { it.outcome == "CORRECT" && it.tries <= 1 }.coerceAtMost(MAX),
                stars = stars.coerceIn(0, MAX)
            )
        }
    }
}

enum class LinkResult { OK, BAD_CODE, OFFLINE }

/** Links this phone to the parent page on the web and sends daily totals to it. Does nothing until a parent links it. */
class WebLink(
    private val db: NamoboDatabase,
    private val prefs: PreferencesStore,
    private val siteUrl: String,
    private val zone: ZoneId = ZoneId.systemDefault()
) {
    val available get() = siteUrl.isNotBlank()
    private val lock = Mutex()
    private var lastTryMs = 0L

    suspend fun link(typedCode: String): LinkResult = withContext(Dispatchers.IO) {
        val code = typedCode.uppercase().filter { it.isLetterOrDigit() }
        if (!available || code.length != CODE_LENGTH) return@withContext LinkResult.BAD_CODE
        val token = ByteArray(32).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
        try {
            val (status, body) = post("/phone/pair", JSONObject().put("code", code).put("deviceToken", token), null)
            if (status != 200) return@withContext if (status in 400..499) LinkResult.BAD_CODE else LinkResult.OFFLINE
            prefs.setWebToken(token)
            applyGap(body)
        } catch (e: IOException) {
            return@withContext LinkResult.OFFLINE
        }
        sync()
        LinkResult.OK
    }

    suspend fun unlink() = prefs.setWebToken("")

    /** Sends the last 7 days. Sending the same day twice is safe: the server replaces it. */
    suspend fun sync(minGapMs: Long = 0L): Boolean = withContext(Dispatchers.IO) {
        lock.withLock {
            val p = prefs.current()
            val now = System.currentTimeMillis()
            // Demo data and shifted demo dates must never reach a real parent page.
            if (!available || p.webToken.isEmpty() || p.demoMode || p.demoClockOffsetDays != 0) return@withLock false
            if (now - lastTryMs < minGapMs) return@withLock false
            lastTryMs = now
            try {
                val days = JSONArray()
                collect().forEach { days.put(it.toJson()) }
                val (status, body) = post("/phone/sync", JSONObject().put("days", days), p.webToken)
                when (status) {
                    200 -> { applyGap(body); prefs.setWebSyncedMs(now); true }
                    401 -> { prefs.setWebToken(""); false } // The parent unlinked this phone or deleted their data.
                    else -> false
                }
            } catch (e: IOException) {
                false
            }
        }
    }

    private suspend fun collect(): List<DayTotals> {
        val today = LocalDate.now(zone)
        return db.childDao().getAll().take(MAX_CHILDREN).flatMapIndexed { i, child ->
            (0L..6L).map { today.minusDays(it) }.map { d ->
                val day = d.toString()
                val from = d.atStartOfDay(zone).toInstant().toEpochMilli()
                val to = d.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
                DayTotals.of(
                    slot = i + 1, child = child, day = day,
                    usage = db.usageDao().getUsageInRange(child.id, day, day),
                    breaks = db.learningDao().getBreaksInWindow(child.id, from, to),
                    blocked = db.usageDao().getBlockedCountForDate(child.id, day),
                    stars = db.learningDao().getStarsForDate(child.id, day)
                )
            }.filterNot { it.isEmpty }
        }
    }

    /** Uses the break gap from the parent page, but only when it changed there, so a change made on the phone stays. */
    private suspend fun applyGap(body: JSONObject) {
        val gap = body.optInt("gapMinutes", 0)
        if (gap in 1..60 && gap != prefs.current().webGapMinutes) {
            prefs.setWebGapMinutes(gap)
            prefs.setPopupIntervalOverride(gap)
        }
    }

    private fun post(path: String, body: JSONObject, token: String?): Pair<Int, JSONObject> {
        val c = URL(siteUrl.trimEnd('/') + path).openConnection() as HttpURLConnection
        try {
            c.requestMethod = "POST"
            c.connectTimeout = 10_000
            c.readTimeout = 15_000
            c.doOutput = true
            c.instanceFollowRedirects = false
            c.setRequestProperty("Content-Type", "application/json")
            if (token != null) c.setRequestProperty("Authorization", "Bearer $token")
            c.outputStream.use { it.write(body.toString().toByteArray()) }
            val status = c.responseCode
            val text = (if (status < 400) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            return status to (runCatching { JSONObject(text) }.getOrNull() ?: JSONObject())
        } finally {
            c.disconnect()
        }
    }

    companion object {
        const val CODE_LENGTH = 8
        private const val MAX_CHILDREN = 3
    }
}
