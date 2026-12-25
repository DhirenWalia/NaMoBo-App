package com.example

import com.example.engine.breaks.BreakScheduler
import com.example.engine.config.EngineConfig
import com.example.engine.config.ItemKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class PopupPriorityUnitTest {

    private val scheduler = BreakScheduler(EngineConfig())

    @Test
    fun topRankedCategoryGetsFiftyPercentMajorityForEligibleClass() {
        val order = listOf(ItemKind.DRAWING, ItemKind.PUZZLE, ItemKind.READ_ALOUD, ItemKind.QUIZ)
        val picks = (0 until 10).map { i ->
            scheduler.kindFor(
                breakCounter = i,
                micAllowed = true,
                hasReadAloudItems = true,
                classLevel = 2,
                hasDrawingItems = true,
                categoryOrder = order
            )
        }
        assertEquals(5, picks.count { it == ItemKind.DRAWING })
        assertEquals(3, picks.count { it == ItemKind.PUZZLE })
        assertEquals(1, picks.count { it == ItemKind.READ_ALOUD })
        assertEquals(1, picks.count { it == ItemKind.QUIZ })
    }

    @Test
    fun drawingFallsBackToHighestEligibleForOlderClass() {
        val order = listOf(ItemKind.DRAWING, ItemKind.PUZZLE, ItemKind.READ_ALOUD, ItemKind.QUIZ)
        val picks = (0 until 10).map { i ->
            scheduler.kindFor(
                breakCounter = i,
                micAllowed = true,
                hasReadAloudItems = true,
                classLevel = 5,
                hasDrawingItems = true,
                categoryOrder = order
            )
        }
        assertFalse(picks.contains(ItemKind.DRAWING))
        // The 5 drawing slots fall back to PUZZLE (highest ranked eligible) -> 5 + 3 = 8
        assertEquals(8, picks.count { it == ItemKind.PUZZLE })
        assertEquals(1, picks.count { it == ItemKind.READ_ALOUD })
        assertEquals(1, picks.count { it == ItemKind.QUIZ })
    }

    @Test
    fun readAloudFallsBackWhenMicDenied() {
        val order = listOf(ItemKind.READ_ALOUD, ItemKind.QUIZ, ItemKind.PUZZLE, ItemKind.DRAWING)
        val picks = (0 until 10).map { i ->
            scheduler.kindFor(
                breakCounter = i,
                micAllowed = false,
                hasReadAloudItems = true,
                classLevel = 2,
                hasDrawingItems = true,
                categoryOrder = order
            )
        }
        assertFalse(picks.contains(ItemKind.READ_ALOUD))
        assertEquals(8, picks.count { it == ItemKind.QUIZ })
        assertEquals(1, picks.count { it == ItemKind.PUZZLE })
        assertEquals(1, picks.count { it == ItemKind.DRAWING })
    }

    @Test
    fun csvRoundTripNormalizesDuplicatesAndMissingKinds() {
        val csv = BreakScheduler.categoryOrderToCsv(listOf(ItemKind.DRAWING, ItemKind.DRAWING))
        val parsed = BreakScheduler.parseCategoryOrder(csv)
        assertEquals(
            listOf(ItemKind.DRAWING, ItemKind.QUIZ, ItemKind.PUZZLE, ItemKind.READ_ALOUD),
            parsed
        )
        assertEquals(50, BreakScheduler.weightPercentForRank(0))
        assertEquals(30, BreakScheduler.weightPercentForRank(1))
        assertEquals(10, BreakScheduler.weightPercentForRank(2))
        assertEquals(10, BreakScheduler.weightPercentForRank(3))
    }
}
