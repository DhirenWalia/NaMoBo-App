package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.NamoboDatabase
import com.example.data.db.entity.*
import com.example.data.prefs.PreferencesStore
import com.example.data.sync.DayTotals
import com.example.data.sync.LinkResult
import com.example.data.sync.WebLink
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class WebLinkTest {
    private val child = ChildProfileEntity("c1", "SecretName", 0, 7, classLevel = 2, learningLanguage = "en", weakSubjectsCsv = "", topicsCsv = "", skillsCsv = "", mainUsesCsv = "", parentCanHelp = true, dailyEstimate = "H1_2", createdAt = 1)
    private fun brk(id: String, outcome: String?, tries: Int) = BreakEventEntity(id, "c1", "s", "BREAK", "QUIZ", "MCQ", "i", "MATHS", 2, 1, false, System.currentTimeMillis(), System.currentTimeMillis(), tries, outcome)
    private val breaks = listOf(brk("a", "CORRECT", 1), brk("b", "CORRECT", 2), brk("c", "FAILED_PAUSED", 2), brk("d", "DISMISSED", 0))
    private fun usage(day: String) = listOf(UsageHourlyEntity("c1", day, 9, "com.secret.video", "FUN", 600), UsageHourlyEntity("c1", day, 10, "com.secret.video", "FUN", 659), UsageHourlyEntity("c1", day, 10, "com.books", "LEARNING", 300))

    @Test
    fun `daily totals are right and carry no names`() {
        val d = DayTotals.of(1, child, "2026-12-25", usage("2026-12-25"), breaks, 4, 9)
        assertEquals(DayTotals(1, 2, "2026-12-25", 20, 5, 4, 3, 1, 9), d)
        val json = d.toJson().toString()
        assertFalse(json.contains("Secret", ignoreCase = true))
        assertEquals(9, d.toJson().length())
    }

    /** Runs against a real backend when WEBLINK_URL and WEBLINK_CODE are set. */
    @Test
    fun `links and syncs with a running backend`() = runBlocking {
        val url = System.getenv("WEBLINK_URL"); val code = System.getenv("WEBLINK_CODE")
        assumeTrue(url != null && code != null)
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        val db = Room.inMemoryDatabaseBuilder(ctx, NamoboDatabase::class.java).build()
        val prefs = PreferencesStore(ctx)
        val link = WebLink(db, prefs, url!!)
        val today = LocalDate.now().toString()
        db.childDao().upsert(child)
        db.usageDao().upsertHourlyAll(usage(today))
        breaks.forEach { db.learningDao().upsertBreak(it) }
        db.learningDao().insertStar(StarLedgerEntity("st", "c1", today, 1, 9, "BREAK"))
        assertEquals(LinkResult.BAD_CODE, link.link("AAAAAAAA"))
        assertEquals(LinkResult.OK, link.link(code!!))
        assertTrue(prefs.current().webSyncedMs > 0)
        assertTrue(prefs.current().popupIntervalOverrideMinutes in 5..30)
        assertTrue(link.sync())
        assertEquals("A code works once", LinkResult.BAD_CODE, WebLink(db, prefs, url).link(code))
        prefs.setDemoMode(true)
        assertFalse("Demo data must stay on the phone", link.sync())
        db.close()
    }
}
