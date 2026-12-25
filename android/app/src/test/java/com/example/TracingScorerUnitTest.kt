package com.example

import com.example.engine.drawing.TracingScorer
import com.example.engine.drawing.TracingTemplates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TracingScorerUnitTest {

    private val expectedAnswers = listOf(
        "Apple", "Boat", "Book", "Candle", "Carrot", "Cat", "Cloud", "Cup", "Gift Box", "Happy Face",
        "Hat", "Heart", "House", "Lamp", "Leaf", "Mango", "Rainbow", "Star", "Tree", "Umbrella",
        "Ball", "Balloon", "Banana", "Bird", "Butterfly", "Car", "Clock", "Crown", "Fish", "Flower",
        "Ice Cream", "Kite", "Ladder", "Moon", "Orange", "Pencil", "Rocket", "School Bus", "Sun", "Water Glass"
    )

    @Test
    fun all40PackDrawingItemsHaveDedicatedTemplates() {
        expectedAnswers.forEach { answer ->
            val tpl = TracingTemplates.forAnswer(answer)
            assertEquals("Expected exact template for $answer", answer.lowercase(), tpl.key)
            assertTrue("Template $answer must have strokes", tpl.strokes.isNotEmpty())
        }
    }

    @Test
    fun starThresholdsFollowRequestedStandards() {
        assertEquals(0, TracingScorer.starsForAccuracy(95, hasDrawing = false))
        assertEquals(5, TracingScorer.starsForAccuracy(100, hasDrawing = true))
        assertEquals(5, TracingScorer.starsForAccuracy(90, hasDrawing = true))
        assertEquals(4, TracingScorer.starsForAccuracy(89, hasDrawing = true))
        assertEquals(4, TracingScorer.starsForAccuracy(75, hasDrawing = true))
        assertEquals(3, TracingScorer.starsForAccuracy(74, hasDrawing = true))
        assertEquals(3, TracingScorer.starsForAccuracy(55, hasDrawing = true))
        assertEquals(2, TracingScorer.starsForAccuracy(54, hasDrawing = true))
        assertEquals(2, TracingScorer.starsForAccuracy(35, hasDrawing = true))
        assertEquals(1, TracingScorer.starsForAccuracy(34, hasDrawing = true))
        assertEquals(1, TracingScorer.starsForAccuracy(0, hasDrawing = true))
    }

    @Test
    fun emptyDrawingReturnsZero() {
        val tpl = TracingTemplates.forAnswer("Apple")
        val score = TracingScorer.score(tpl, emptyList(), 600f, 600f)
        assertFalse(score.hasDrawing)
        assertEquals(0, score.accuracyPercent)
        assertEquals(0, score.stars)
    }

    @Test
    fun exactTraceScoresOver90AndAwards5Stars() {
        expectedAnswers.forEach { answer ->
            val tpl = TracingTemplates.forAnswer(answer)
            val ideal = TracingScorer.idealStrokes(tpl, 600f, 800f)
            val score = TracingScorer.score(tpl, ideal, 600f, 800f)
            assertTrue("$answer ideal accuracy was ${score.accuracyPercent}", score.accuracyPercent >= 90)
            assertEquals("$answer should earn 5 stars", 5, score.stars)
        }
    }

    @Test
    fun offTargetLineIsScoredLow() {
        val tpl = TracingTemplates.forAnswer("Star")
        // A tiny dot in the top-left corner far from the star outline
        val farStroke = listOf(listOf(10f to 10f, 18f to 10f, 18f to 18f))
        val score = TracingScorer.score(tpl, farStroke, 600f, 600f)
        assertTrue("Expected low accuracy for off-target stroke, got ${score.accuracyPercent}", score.accuracyPercent < 35)
        assertEquals(1, score.stars)
    }

    @Test
    fun fullScreenScribbleCannotEarn5Stars() {
        val tpl = TracingTemplates.forAnswer("Heart")
        // Dense horizontal zig-zag covering the entire canvas
        val scribble = mutableListOf<Pair<Float, Float>>()
        var y = 0f
        var flip = false
        while (y <= 600f) {
            if (!flip) {
                scribble.add(0f to y)
                scribble.add(600f to y)
            } else {
                scribble.add(600f to y)
                scribble.add(0f to y)
            }
            flip = !flip
            y += 25f
        }
        val score = TracingScorer.score(tpl, listOf(scribble), 600f, 600f)
        assertTrue("Scribble precision should be penalized (was ${score.precisionPercent})", score.precisionPercent < 60)
        assertTrue("Scribble must not earn 5 stars (accuracy=${score.accuracyPercent}, stars=${score.stars})", score.stars < 5)
    }

    @Test
    fun partialHouseTraceScoresInMiddleBand() {
        val tpl = TracingTemplates.forAnswer("House")
        val ideal = TracingScorer.idealStrokes(tpl, 600f, 600f)
        // Only trace the roof (first stroke out of 5)
        val partial = listOf(ideal.first())
        val score = TracingScorer.score(tpl, partial, 600f, 600f)
        assertTrue("Partial trace should have high precision (was ${score.precisionPercent})", score.precisionPercent >= 90)
        assertTrue("Partial trace should have lower coverage (was ${score.coveragePercent})", score.coveragePercent < 80)
        assertTrue("Partial trace should score between 2 and 4 stars (got ${score.stars})", score.stars in 2..4)
    }
}
