package com.example.kidmode

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import com.example.data.db.entity.UsageHourlyEntity
import java.time.Instant
import java.time.ZoneId

data class UsageEventSlice(
    val packageName: String,
    val eventType: Int, // 1 = RESUMED, 2 = PAUSED, 23 = STOPPED, 15 = SCREEN_INTERACTIVE, 16 = SCREEN_NON_INTERACTIVE
    val timestampMs: Long
)

object UsageAggregator {

    const val EVENT_ACTIVITY_RESUMED = 1
    const val EVENT_ACTIVITY_PAUSED = 2
    const val EVENT_ACTIVITY_STOPPED = 23
    const val EVENT_SCREEN_INTERACTIVE = 15
    const val EVENT_SCREEN_NON_INTERACTIVE = 16

    /**
     * Pure aggregation logic: pairs RESUMED with next PAUSED/STOPPED per package,
     * removes screen-off intervals, and clamps strictly to [sessionStartMs, sessionEndMs].
     * Never reads usage outside the Kid Mode session window.
     */
    fun aggregateEvents(
        childId: String,
        events: List<UsageEventSlice>,
        sessionStartMs: Long,
        sessionEndMs: Long,
        categoryForPackage: (String) -> String,
        zone: ZoneId = ZoneId.systemDefault()
    ): List<UsageHourlyEntity> {
        if (sessionEndMs <= sessionStartMs || events.isEmpty()) return emptyList()
        val sorted = events.sortedBy { it.timestampMs }

        var screenOn = true
        val activeStart = mutableMapOf<String, Long>()
        val buckets = mutableMapOf<Triple<String, Int, String>, Double>()

        fun addSpan(pkg: String, fromMs: Long, toMs: Long) {
            val clampedStart = maxOf(fromMs, sessionStartMs)
            val clampedEnd = minOf(toMs, sessionEndMs)
            if (clampedEnd <= clampedStart) return
            val cat = categoryForPackage(pkg)
            if (cat == "EXEMPT" || cat == "OTHER") return

            var cursor = clampedStart
            while (cursor < clampedEnd) {
                val zdt = Instant.ofEpochMilli(cursor).atZone(zone)
                val nextHourStart = zdt.toLocalDate().atTime(zdt.hour, 0).plusHours(1).atZone(zone).toInstant().toEpochMilli()
                val sliceEnd = minOf(clampedEnd, nextHourStart)
                val secs = (sliceEnd - cursor) / 1000.0
                val key = Triple(zdt.toLocalDate().toString(), zdt.hour, pkg)
                buckets[key] = (buckets[key] ?: 0.0) + secs
                cursor = sliceEnd
            }
        }

        for (ev in sorted) {
            val ts = ev.timestampMs
            when (ev.eventType) {
                EVENT_SCREEN_NON_INTERACTIVE -> {
                    if (screenOn) {
                        activeStart.forEach { (pkg, start) -> addSpan(pkg, start, ts) }
                        activeStart.clear()
                        screenOn = false
                    }
                }
                EVENT_SCREEN_INTERACTIVE -> {
                    screenOn = true
                }
                EVENT_ACTIVITY_RESUMED -> {
                    if (screenOn && ts <= sessionEndMs) {
                        activeStart[ev.packageName] = ts
                    }
                }
                EVENT_ACTIVITY_PAUSED, EVENT_ACTIVITY_STOPPED -> {
                    val start = activeStart.remove(ev.packageName)
                    if (start != null) {
                        addSpan(ev.packageName, start, ts)
                    }
                }
            }
        }

        // Close any still-foreground package at sessionEndMs
        if (screenOn) {
            activeStart.forEach { (pkg, start) -> addSpan(pkg, start, sessionEndMs) }
        }

        return buckets.map { (key, secs) ->
            UsageHourlyEntity(
                childId = childId,
                date = key.first,
                hour = key.second,
                packageName = key.third,
                category = categoryForPackage(key.third),
                seconds = secs.toInt()
            )
        }.filter { it.seconds > 0 }
    }

    fun readSessionUsageFromSystem(
        context: Context,
        childId: String,
        sessionStartMs: Long,
        sessionEndMs: Long,
        categoryForPackage: (String) -> String,
        zone: ZoneId = ZoneId.systemDefault()
    ): List<UsageHourlyEntity> {
        if (!PermissionHelper.hasUsageAccess(context)) return emptyList()
        return runCatching {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val queryEvents = usm.queryEvents(sessionStartMs, sessionEndMs)
            val ev = UsageEvents.Event()
            val slices = mutableListOf<UsageEventSlice>()
            while (queryEvents.hasNextEvent()) {
                queryEvents.getNextEvent(ev)
                when (ev.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED,
                    UsageEvents.Event.ACTIVITY_PAUSED,
                    UsageEvents.Event.ACTIVITY_STOPPED,
                    UsageEvents.Event.SCREEN_INTERACTIVE,
                    UsageEvents.Event.SCREEN_NON_INTERACTIVE -> {
                        slices.add(UsageEventSlice(ev.packageName.orEmpty(), ev.eventType, ev.timeStamp))
                    }
                }
            }
            aggregateEvents(childId, slices, sessionStartMs, sessionEndMs, categoryForPackage, zone)
        }.getOrDefault(emptyList())
    }
}
