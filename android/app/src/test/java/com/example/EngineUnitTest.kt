package com.example.engine

import com.example.engine.attempts.AttemptPolicy
import com.example.engine.attempts.AttemptState
import com.example.engine.attempts.BreakOutcome
import com.example.engine.breaks.BreakScheduler
import com.example.engine.breaks.BreakState
import com.example.engine.budget.FunBudget
import com.example.engine.budget.NightWindow
import com.example.engine.config.DailyEstimate
import com.example.engine.config.EngineConfig
import com.example.engine.config.ItemFormat
import com.example.engine.config.ItemKind
import com.example.engine.config.Lang
import com.example.engine.config.Level
import com.example.engine.config.LevelWeights
import com.example.engine.config.Subject
import com.example.engine.difficulty.DifficultyTracker
import com.example.engine.difficulty.SkillProgress
import com.example.engine.level.LevelCalculator
import com.example.engine.level.LevelInputs
import com.example.engine.selection.EngineContentItem
import com.example.engine.selection.ItemSelector
import com.example.engine.selection.ReviewEntry
import com.example.engine.selection.SelectionContext
import com.example.engine.speech.NumberParser
import com.example.engine.speech.ReadAloudScorer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime
import kotlin.random.Random

class EngineUnitTest {

    private val cfg = EngineConfig()
    private val levelCalc = LevelCalculator(cfg)
    private val scheduler = BreakScheduler(cfg)
    private val policy = AttemptPolicy(cfg)
    private val tracker = DifficultyTracker(cfg)
    private val budget = FunBudget(cfg)
    private val scorer = ReadAloudScorer(cfg)

    @Test
    fun e1_orangeLevelAndGap() {
        val res = levelCalc.compute(LevelInputs(200.0, 20.0, 5.0, listOf(2, 2, 2, 2, 2, 2, 2, 2, 1, 1)))
        assertEquals(66.67, res.subScores["fun"]!!, 0.05)
        assertEquals(33.33, res.subScores["night"]!!, 0.05)
        assertEquals(62.5, res.subScores["sessions"]!!, 0.05)
        assertEquals(60.0, res.subScores["checklist"]!!, 0.05)
        assertEquals(57.71, res.score, 0.05)
        assertEquals(Level.ORANGE, res.level)
        assertEquals(15, scheduler.gapMinutes(res.level, 0))
    }

    @Test
    fun e2_greenLevel() {
        val res = levelCalc.compute(LevelInputs(45.0, 0.0, 1.0, listOf(1, 1, 0, 1, 1, 0, 1, 0, 1, 0)))
        assertEquals(18.75, res.subScores["fun"]!!, 0.01)
        assertEquals(0.0, res.subScores["night"]!!, 0.01)
        assertEquals(12.5, res.subScores["sessions"]!!, 0.01)
        assertEquals(20.0, res.subScores["checklist"]!!, 0.01)
        assertEquals(14.375, res.score, 0.01)
        assertEquals(Level.GREEN, res.level)
    }

    @Test
    fun e3_redLevel() {
        val res = levelCalc.compute(LevelInputs(300.0, 75.0, 8.0, listOf(3, 3, 3, 3, 3, 3, 3, 2, 2, 2)))
        assertEquals(87.5, res.subScores["fun"]!!, 0.01)
        assertEquals(81.25, res.subScores["night"]!!, 0.01)
        assertEquals(87.5, res.subScores["sessions"]!!, 0.01)
        assertEquals(90.0, res.subScores["checklist"]!!, 0.01)
        assertEquals(86.875, res.score, 0.01)
        assertEquals(Level.RED, res.level)
    }

    @Test
    fun e4_provisionalOrange() {
        val checklist = listOf(2, 2, 2, 2, 1, 1, 1, 2, 1, 1) // sum 15, Q3 (index 2) = 2
        val res = levelCalc.provisional(DailyEstimate.H2_4, checklist)
        assertEquals(62.5, res.subScores["fun"]!!, 0.01)
        assertEquals(50.0, res.subScores["night"]!!, 0.01)
        assertEquals(25.0, res.subScores["sessions"]!!, 0.01)
        assertEquals(50.0, res.subScores["checklist"]!!, 0.01)
        assertEquals(51.25, res.score, 0.01)
        assertEquals(Level.ORANGE, res.level)
    }

    @Test
    fun e5_levelBandBoundaries() {
        assertEquals(Level.GREEN, levelCalc.levelForScore(24.99))
        assertEquals(Level.YELLOW, levelCalc.levelForScore(25.0))
        assertEquals(Level.ORANGE, levelCalc.levelForScore(74.99))
        assertEquals(Level.RED, levelCalc.levelForScore(75.0))
    }

    @Test
    fun e6_recheckMovesOneStepAtMost() {
        assertEquals(Level.YELLOW, levelCalc.nextLevel(Level.GREEN, Level.RED, isFirstReal = false))
        assertEquals(Level.RED, levelCalc.nextLevel(Level.GREEN, Level.RED, isFirstReal = true))
        assertEquals(Level.ORANGE, levelCalc.nextLevel(Level.RED, Level.GREEN, isFirstReal = false))
    }

    @Test
    fun e7_gapAdjustAndFloor() {
        assertEquals(20, scheduler.gapMinutes(Level.ORANGE, 5))
        assertEquals(8, scheduler.gapMinutes(Level.RED, -5))
        assertEquals(40, scheduler.gapMinutes(Level.GREEN, 10))
    }

    @Test
    fun e8_spacedRepetitionSchedule() {
        val selector = ItemSelector(cfg, Random(42))
        var entry: ReviewEntry? = selector.scheduleNextReview("ITEM-1", firstBreakNo = 5)
        val dues = mutableListOf<Int>()
        while (entry != null) {
            dues.add(entry.nextDueBreakNo)
            entry = selector.advanceReview(entry)
        }
        assertEquals(listOf(8, 11, 14, 17), dues)
    }

    @Test
    fun e9_attemptPolicyStarsAndPause() {
        val try1Wrong = policy.onAnswer(AttemptState(0), correct = false, responseMs = 2000)
        assertFalse(try1Wrong.finished)
        assertFalse(try1Wrong.showHint)

        val try2Correct = policy.onAnswer(AttemptState(1), correct = true, responseMs = 2000)
        assertTrue(try2Correct.finished)
        assertEquals(3, try2Correct.starsEarned)
        assertEquals(0, try2Correct.triggerPauseMinutes)

        // Rapid guess detection
        val rapid = policy.onAnswer(AttemptState(0), correct = false, responseMs = 400)
        assertTrue(rapid.rapidGuess)

        // 5 wrong tries -> hint on try 3+, answer + 2 min pause + 1 star after try 5
        var s = AttemptState(0)
        var lastOutcome = policy.onAnswer(s, false, 2000)
        for (t in 2..5) {
            s = s.copy(tryNumber = lastOutcome.tryNumber)
            lastOutcome = policy.onAnswer(s, false, 2000)
            if (t == 2) assertTrue(lastOutcome.showHint) // entering try 3
        }
        assertTrue(lastOutcome.finished)
        assertEquals(BreakOutcome.FAILED_PAUSED, lastOutcome.breakOutcome)
        assertEquals(1, lastOutcome.starsEarned)
        assertEquals(2, lastOutcome.triggerPauseMinutes)
    }

    @Test
    fun e10_funBudgetWeeklyCut() {
        val budgets = (1..7).map { week -> budget.minutesFor(240.0, week) }
        assertEquals(listOf(192, 154, 123, 98, 79, 63, 60), budgets)
        assertEquals(192 + 15, budget.minutesFor(240.0, 1, extraMinutesToday = 15))
    }

    @Test
    fun e11_nightWindowChecks() {
        val start = LocalTime.of(20, 0)
        val end = LocalTime.of(6, 0)
        assertTrue(NightWindow.contains(LocalTime.of(21, 30), start, end))
        assertTrue(NightWindow.contains(LocalTime.of(5, 59), start, end))
        assertFalse(NightWindow.contains(LocalTime.of(6, 0), start, end))
        assertFalse(NightWindow.contains(LocalTime.of(19, 59), start, end))
    }

    @Test
    fun e12_difficultyTracker() {
        var prog = SkillProgress(difficulty = 2)
        repeat(3) { prog = tracker.recordQuizResult(prog, tries = 1, failed = false, isReview = false) }
        assertEquals(3, prog.difficulty)
        repeat(2) { prog = tracker.recordQuizResult(prog, tries = 4, failed = false, isReview = false) }
        assertEquals(2, prog.difficulty)
        // Review items never change difficulty
        repeat(3) { prog = tracker.recordQuizResult(prog, tries = 1, failed = false, isReview = true) }
        assertEquals(2, prog.difficulty)
    }

    @Test
    fun e13_breakRotationWithMicRefused() {
        val kinds = (0..7).map { scheduler.kindFor(it, micAllowed = false) }
        assertEquals(
            listOf(
                ItemKind.QUIZ, ItemKind.QUIZ, ItemKind.PUZZLE, ItemKind.QUIZ,
                ItemKind.QUIZ, ItemKind.QUIZ, ItemKind.PUZZLE, ItemKind.QUIZ
            ),
            kinds
        )
    }

    @Test
    fun readAloudScorerExamples() {
        val hi = scorer.scoreSingle("आसमान में बादल हैं।", "आसमान में बादल है", Lang.HI)
        assertEquals(1.0, hi.accuracy, 0.01)
        assertTrue(hi.missedWords.isEmpty())

        val en = scorer.scoreSingle("The cat is on the mat", "the cat on the mat", Lang.EN)
        assertEquals(5.0 / 6.0, en.accuracy, 0.01)
        assertEquals(listOf("is"), en.missedWords)

        val empty = scorer.scoreSingle("Hello world", "", Lang.EN)
        assertEquals(0.0, empty.accuracy, 0.001)
    }

    @Test
    fun numberParserEnglishAndHindi() {
        assertEquals(0, NumberParser.parse("0", Lang.EN))
        assertEquals(63, NumberParser.parse("sixty three", Lang.EN))
        assertEquals(63, NumberParser.parse("sixty-three", Lang.EN))
        assertEquals(250, NumberParser.parse("दो सौ पचास", Lang.HI))
        assertEquals(3421, NumberParser.parse("three thousand four hundred twenty one", Lang.EN))
        assertEquals(42, NumberParser.parse("४२", Lang.HI))
        assertEquals(100, NumberParser.parse("सौ", Lang.HI))

        // Verify full 0..100 Hindi table entries
        for ((word, expected) in NumberParser.hindi0To100) {
            assertEquals("Failed Hindi parse for '$word'", expected, NumberParser.parse(word, Lang.HI))
        }
        val coveredHindi = NumberParser.hindi0To100.values.toSet()
        for (n in 0..100) {
            assertTrue("Missing Hindi number $n", n in coveredHindi)
        }
    }

    @Test
    fun numberParserEnglish0To100() {
        val units = arrayOf("", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine",
            "ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen")
        val tens = arrayOf("", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety")
        for (n in 0..100) {
            val words = when {
                n == 0 -> "zero"
                n < 20 -> units[n]
                n < 100 -> tens[n / 10] + if (n % 10 > 0) " ${units[n % 10]}" else ""
                else -> "one hundred"
            }
            assertEquals("Failed English parse for '$words'", n, NumberParser.parse(words, Lang.EN))
        }
    }

    @Test
    fun configValidationAndFallback() {
        assertNull(cfg.validate())
        val bad = cfg.copy(level = cfg.level.copy(weights = LevelWeights(0.5, 0.5, 0.5, 0.5)))
        assertNotNull(bad.validate())
        assertEquals(1, EngineConfig.validatedOrDefault(bad).configVersion)
    }

    @Test
    fun breakDueAndItemSelection() {
        val state = BreakState(
            breaksEnabled = true,
            isFunAppForeground = true,
            inCall = false,
            otherOverlayShowing = false,
            pauseActive = false,
            nightRestActive = false,
            budgetExhausted = false,
            sessionAgeSeconds = 130,
            funSecondsSinceBreak = 15 * 60.0,
            level = Level.ORANGE
        )
        assertTrue(scheduler.isDue(state))
        assertFalse(scheduler.isDue(state.copy(inCall = true)))
        assertFalse(scheduler.isDue(state.copy(sessionAgeSeconds = 60)))

        val catalog = listOf(
            EngineContentItem("MAT-C3-MUL-0001", ItemKind.QUIZ, ItemFormat.MCQ, Subject.MATHS, 3, Lang.EN, "MUL", 2, "7 x 8 = ?", options = listOf("54", "56"), answer = "56"),
            EngineContentItem("EVS-C3-WAT-0001", ItemKind.QUIZ, ItemFormat.MCQ, Subject.EVS, 3, Lang.EN, "WAT", 2, "Water boils at?", options = listOf("90", "100"), answer = "100")
        )
        val selector = ItemSelector(cfg, Random(7))
        val selected = selector.next(
            SelectionContext(
                breakNo = 5,
                kind = ItemKind.QUIZ,
                classLevel = 3,
                learningLanguage = Lang.EN,
                weakSubjects = setOf(Subject.MATHS),
                preferredTopics = setOf("MUL"),
                subjectDifficulties = mapOf(Subject.MATHS to 2),
                readingDifficulty = 2,
                recentItemIds = emptySet(),
                pendingReviews = listOf(ReviewEntry("EVS-C3-WAT-0001", 2, 5, 4)),
                catalog = catalog
            )
        )
        assertNotNull(selected)
        assertTrue(selected!!.isReview)
        assertEquals("EVS-C3-WAT-0001", selected.item.id)
    }
}
