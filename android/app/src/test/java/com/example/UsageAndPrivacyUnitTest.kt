package com.example

import com.example.data.db.entity.ChildProfileEntity
import com.example.data.db.entity.ConsentRecordEntity
import com.example.data.repo.SyncPayloadBuilder
import com.example.kidmode.UsageAggregator
import com.example.kidmode.UsageEventSlice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class UsageAndPrivacyUnitTest {

    private val ist: ZoneId = ZoneId.of("Asia/Kolkata")

    private fun ms(hour: Int, minute: Int, second: Int = 0): Long {
        return ZonedDateTime.of(2026, 12, 19, hour, minute, second, 0, ist).toInstant().toEpochMilli()
    }

    @Test
    fun usageAggregator_clampsStrictlyToSessionWindow() {
        val events = listOf(
            // Started before session began
            UsageEventSlice("com.fun.video", UsageAggregator.EVENT_ACTIVITY_RESUMED, ms(10, 0)),
            UsageEventSlice("com.fun.video", UsageAggregator.EVENT_ACTIVITY_PAUSED, ms(10, 15)),
            // Inside session: 10 min
            UsageEventSlice("com.learn.app", UsageAggregator.EVENT_ACTIVITY_RESUMED, ms(10, 15)),
            UsageEventSlice("com.learn.app", UsageAggregator.EVENT_ACTIVITY_PAUSED, ms(10, 35))
        )
        val result = UsageAggregator.aggregateEvents(
            childId = "c1",
            events = events,
            sessionStartMs = ms(10, 5),
            sessionEndMs = ms(10, 25),
            categoryForPackage = { if (it.contains("fun")) "FUN" else "LEARNING" },
            zone = ist
        )
        val funSecs = result.filter { it.packageName == "com.fun.video" }.sumOf { it.seconds }
        val learnSecs = result.filter { it.packageName == "com.learn.app" }.sumOf { it.seconds }
        assertEquals(600, funSecs)   // 10:05 -> 10:15
        assertEquals(600, learnSecs) // 10:15 -> 10:25
    }

    @Test
    fun usageAggregator_excludesScreenOffIntervals() {
        val events = listOf(
            UsageEventSlice("com.fun.video", UsageAggregator.EVENT_ACTIVITY_RESUMED, ms(14, 0)),
            UsageEventSlice("", UsageAggregator.EVENT_SCREEN_NON_INTERACTIVE, ms(14, 5)),
            UsageEventSlice("", UsageAggregator.EVENT_SCREEN_INTERACTIVE, ms(14, 20)),
            UsageEventSlice("com.fun.video", UsageAggregator.EVENT_ACTIVITY_RESUMED, ms(14, 20)),
            UsageEventSlice("com.fun.video", UsageAggregator.EVENT_ACTIVITY_STOPPED, ms(14, 25))
        )
        val result = UsageAggregator.aggregateEvents(
            childId = "c1",
            events = events,
            sessionStartMs = ms(14, 0),
            sessionEndMs = ms(14, 30),
            categoryForPackage = { "FUN" },
            zone = ist
        )
        assertEquals(600, result.sumOf { it.seconds }) // 5m + 5m, 15m screen-off excluded
    }

    @Test
    fun usageAggregator_splitsAcrossHourBoundary() {
        val events = listOf(
            UsageEventSlice("com.fun.video", UsageAggregator.EVENT_ACTIVITY_RESUMED, ms(19, 50)),
            UsageEventSlice("com.fun.video", UsageAggregator.EVENT_ACTIVITY_PAUSED, ms(20, 10))
        )
        val result = UsageAggregator.aggregateEvents(
            childId = "c1",
            events = events,
            sessionStartMs = ms(19, 45),
            sessionEndMs = ms(20, 15),
            categoryForPackage = { "FUN" },
            zone = ist
        ).sortedBy { it.hour }

        assertEquals(2, result.size)
        assertEquals(19, result[0].hour)
        assertEquals(600, result[0].seconds)
        assertEquals(20, result[1].hour)
        assertEquals(600, result[1].seconds)
    }

    @Test
    fun usageAggregator_ignoresExemptAndOtherCategories() {
        val events = listOf(
            UsageEventSlice("com.dialer", UsageAggregator.EVENT_ACTIVITY_RESUMED, ms(11, 0)),
            UsageEventSlice("com.dialer", UsageAggregator.EVENT_ACTIVITY_PAUSED, ms(11, 10)),
            UsageEventSlice("com.system.ui", UsageAggregator.EVENT_ACTIVITY_RESUMED, ms(11, 10)),
            UsageEventSlice("com.system.ui", UsageAggregator.EVENT_ACTIVITY_PAUSED, ms(11, 20))
        )
        val result = UsageAggregator.aggregateEvents(
            childId = "c1",
            events = events,
            sessionStartMs = ms(11, 0),
            sessionEndMs = ms(11, 30),
            categoryForPackage = { if (it == "com.dialer") "EXEMPT" else "OTHER" },
            zone = ist
        )
        assertTrue(result.isEmpty())
    }

    @Test
    fun syncPayloadBuilder_omitsAllPersonalIdentifiers() {
        val child = ChildProfileEntity(
            id = "child-uuid",
            nickname = "Aarav",
            avatarId = 3,
            age = 8,
            classLevel = 3,
            learningLanguage = "hi",
            weakSubjectsCsv = "MATHS,HINDI",
            topicsCsv = "fractions",
            skillsCsv = "READING",
            mainUsesCsv = "CARTOONS",
            parentCanHelp = true,
            dailyEstimate = "H1_2",
            currentLevel = "YELLOW",
            currentScore = 45.0,
            isProvisional = true,
            observationStart = "2026-12-19",
            observationSkipped = false,
            baselineFunMinutes = 60.0,
            levelSince = "2026-12-19",
            nextRecheckAt = "2026-12-26",
            parentGapAdjust = 0,
            nightRestOn = true,
            nightStart = "20:00",
            nightEnd = "06:00",
            funBudgetOn = false,
            extraBudgetMinutes = 0,
            extraBudgetMinutesDate = null,
            assent = "YES",
            breakCounter = 0,
            createdAt = 1000L
        )
        val childPayload = SyncPayloadBuilder.buildChildPayload(child)
        assertFalse(childPayload.containsKey("nickname"))
        assertFalse(childPayload.containsKey("avatar"))
        assertFalse(childPayload.containsKey("avatarId"))
        assertFalse(childPayload.containsKey("parentName"))
        assertFalse(childPayload.values.any { it.toString().contains("Aarav") })

        val consent = ConsentRecordEntity(
            id = "c1",
            version = 1,
            parentName = "Priya Sharma",
            relationship = "Mother",
            itemsCsv = "guardian,recording,pilot",
            acceptedAt = 2000L,
            withdrawnAt = null
        )
        val consentPayload = SyncPayloadBuilder.buildConsentPayload(consent)
        assertFalse(consentPayload.containsKey("parentName"))
        assertFalse(consentPayload.containsKey("relationship"))
        assertFalse(consentPayload.values.any { it.toString().contains("Priya") })
    }
}
