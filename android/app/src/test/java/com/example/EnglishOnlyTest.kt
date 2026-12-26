package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.content.ContentLoader
import com.example.data.db.NamoboDatabase
import com.example.speech.VoiceClips
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class EnglishOnlyTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    /** The same line must give the same file name here and in web/convex/say.ts. */
    @Test
    fun recordingNamesMatchTheWebsite() {
        assertEquals("1o94grjkmbx", VoiceClips.clipId("What is 1 plus 4?"))
        assertEquals("14rjqy783np", VoiceClips.clipId("Which is the odd one out? Apple, Chair, Banana, Mango."))
    }

    @Test
    fun loadsOnlyEnglishQuestionsWithSpokenLines() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, NamoboDatabase::class.java).allowMainThreadQueries().build()
        ContentLoader(context, db.learningDao()).ensurePackLoaded()
        val items = listOf("QUIZ", "PUZZLE", "DRAWING", "READ_ALOUD").flatMap { db.learningDao().getContentByKind(it) }
        assertEquals(2151, items.size)
        assertTrue(items.none { it.lang == "hi" || it.subject == "HINDI" || it.kind == "READ_ALOUD" || it.ttsText.isNullOrBlank() })
        db.close()
    }

    @Test
    fun everyQuestionHasTarasVoice() {
        val clips = VoiceClips(context)
        val items = org.json.JSONObject(context.assets.open("content/pack.json").bufferedReader().use { it.readText() }).getJSONArray("items")
        val missing = (0 until items.length()).map(items::getJSONObject)
            .filter { Features.shows(it.getString("kind"), it.getString("lang")) }
            .map { it.getString("ttsText") }.distinct().filterNot(clips::has)
        assertTrue("${missing.size} lines have no recording, for example: ${missing.take(3)}", missing.isEmpty())
    }

    @Test
    fun taraReactsToEveryKindOfAnswer() {
        val clips = VoiceClips(context); val reactions = com.example.speech.Reactions(context)
        for (moment in com.example.speech.Reactions.Moment.entries) {
            val all = reactions.lines.getValue(moment)
            assertTrue("$moment", all.isNotEmpty() && all.all(clips::has))
            val said = List(30) { reactions.pick(moment) }
            if (all.size > 1) assertTrue("$moment repeats itself", said.zipWithNext().none { (a, b) -> a == b })
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "hi-rIN")
    fun staysEnglishOnAHindiPhone() {
        assertEquals("English", context.getString(R.string.subj_english))
    }

    @Test
    fun spokenAnswersAreOffUntilAParentTurnsThemOn() = runBlocking {
        assertFalse(com.example.data.prefs.PreferencesStore(context).current().speakAnswers)
    }

    /** A child's voice must never go online, so the ordinary recognizer, which may use the internet, is not allowed. */
    @Test
    fun speechStaysOnThePhone() {
        val used = java.io.File("src/main/java").walk().filter { it.extension == "kt" }.filter { "createSpeechRecognizer(" in it.readText() }.toList()
        assertTrue("$used", used.isEmpty())
    }
}
