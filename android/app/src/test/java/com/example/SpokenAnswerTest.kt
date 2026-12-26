package com.example

import com.example.engine.speech.SpokenAnswer.match
import com.example.engine.speech.SpokenAnswer.number
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SpokenAnswerTest {
    private val nums = listOf("21", "20", "24", "23")

    @Test fun hearsNumbers() {
        for (s in listOf("21", "twenty one", "twenty-one", "it's 21", "um the answer is twenty one")) assertEquals(s, "21", match(listOf(s), nums))
        assertEquals("105", match(listOf("one hundred and five"), listOf("105", "100", "5", "15")))
        assertEquals("4", match(listOf("for"), listOf("4", "5", "2", "3")))
        assertEquals("2", match(listOf("too"), listOf("4", "5", "2", "3")))
        assertEquals("-3", match(listOf("minus three"), listOf("3", "-3", "0", "-1")))
        assertEquals("3", match(listOf("three"), listOf("3", "-3", "0", "-1")))
        assertEquals("1000", match(listOf("one thousand"), listOf("1000", "100", "10", "1")))
    }

    @Test fun neverGuessesANearbyNumber() {
        assertNull(match(listOf("22"), nums))
        assertNull(match(listOf("120"), listOf("121", "122", "123", "124")))
        assertNull(match(listOf("20 or 21"), nums))
        assertNull(match(listOf("twenty twenty one"), nums))
    }

    @Test fun hearsWordsAndKeepsSimilarOnesApart() {
        val rhymes = listOf("Dog", "Hat", "Car", "Cat")
        assertEquals("Hat", match(listOf("hat"), rhymes))
        assertEquals("Cat", match(listOf("a cat", "hat"), rhymes))
        assertNull(match(listOf("bat"), rhymes))
        assertEquals("Dr. A.P.J. Abdul Kalam", match(listOf("dr apj abdul kalam"), listOf("Dr. A.P.J. Abdul Kalam", "C.V. Raman")))
        assertEquals("Elephant", match(listOf("elefant"), listOf("Elephant", "Tiger", "Lion", "Zebra")))
        assertEquals("Dark red", match(listOf("dark red"), listOf("Red", "Dark red", "Blue", "Green")))
        assertEquals("15 August", match(listOf("fifteen august"), listOf("15 August", "26 January", "2 October", "14 November")))
        assertNull(match(listOf("fourteen august"), listOf("15 August", "26 January", "2 October", "14 November")))
        assertNull(match(listOf("hello there"), rhymes))
        assertNull(match(emptyList(), rhymes))
    }

    @Test fun readsATypedNumber() {
        assertEquals(12, number(listOf("twelve")))
        assertEquals(348, number(listOf("three hundred forty eight")))
        assertEquals(12, number(listOf("is it 12")))
        assertNull(number(listOf("2 or 3")))
        assertNull(number(listOf("banana")))
    }

    /** Saying any answer in the pack exactly as written must pick that answer and no other. */
    @Test fun worksForEveryQuestionInTheApp() {
        val items = JSONObject(File("src/main/assets/content/pack.json").readText()).getJSONArray("items")
        val bad = mutableListOf<String>(); var checked = 0
        for (i in 0 until items.length()) {
            val q = items.getJSONObject(i)
            if (!Features.shows(q.getString("kind"), q.getString("lang")) || !q.optBoolean("speakable")) continue
            val options = q.optJSONArray("options")?.let { a -> List(a.length()) { a.getString(it) } }.orEmpty()
            for (o in options) { checked++; if (match(listOf(o), options) != o) bad += "${q.getString("prompt")} / $o / $options" }
        }
        println("spoken answers checked: $checked")
        assertEquals(bad.size.toString() + bad.take(8), 0, bad.size)
    }
}
