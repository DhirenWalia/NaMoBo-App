package com.example

import com.example.engine.config.EngineConfig
import com.example.engine.config.ItemFormat
import com.example.engine.config.ItemKind
import com.example.engine.config.Lang
import com.example.engine.config.Subject
import com.example.engine.selection.EngineContentItem
import com.example.engine.selection.ItemSelector
import com.example.engine.selection.ReviewEntry
import com.example.engine.selection.SelectionContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class NoRepeatSelectorUnitTest {

    private fun makeItem(
        id: String,
        kind: ItemKind = ItemKind.QUIZ,
        format: ItemFormat = ItemFormat.MCQ,
        subject: Subject = Subject.MATHS,
        classLevel: Int = 3,
        lang: Lang = Lang.EN,
        difficulty: Int = 3,
        prompt: String = "What is $id?",
        options: List<String> = listOf("1", "2", "3", "4")
    ) = EngineContentItem(
        id = id,
        kind = kind,
        format = format,
        subject = subject,
        classLevel = classLevel,
        lang = lang,
        topic = "general",
        difficulty = difficulty,
        prompt = prompt,
        options = options,
        answer = options.firstOrNull().orEmpty()
    )

    @Test
    fun hundredSelectionsHaveNoDuplicateIdsOrTexts() {
        val selector = ItemSelector(EngineConfig(), Random(42))
        val catalog = (1..120).map { i ->
            makeItem(
                id = "Q-$i",
                classLevel = i % 9,
                prompt = "Question number $i"
            )
        }
        val recentIds = ArrayDeque<String>()
        val recentTexts = mutableSetOf<String>()
        val seenIds = mutableSetOf<String>()
        val seenTexts = mutableSetOf<String>()

        repeat(100) { step ->
            val picked = selector.next(
                SelectionContext(
                    breakNo = step + 1,
                    kind = ItemKind.QUIZ,
                    classLevel = 3,
                    learningLanguage = Lang.EN,
                    weakSubjects = emptySet(),
                    preferredTopics = emptySet(),
                    subjectDifficulties = emptyMap(),
                    readingDifficulty = 3,
                    recentItemIds = recentIds.toSet(),
                    pendingReviews = emptyList(),
                    catalog = catalog,
                    recentTexts = recentTexts.toSet(),
                    recentItemOrder = recentIds.toList()
                )
            )
            assertNotNull("Expected item at step $step", picked)
            val item = picked!!.item
            val sig = ItemSelector.questionSignature(item)
            assertTrue("Duplicate ID ${item.id} at step $step", seenIds.add(item.id))
            assertTrue("Duplicate text '$sig' at step $step", seenTexts.add(sig))

            recentIds.addFirst(item.id)
            if (recentIds.size > 100) recentIds.removeLast()
            recentTexts.add(sig)
        }
    }

    @Test
    fun blocksDuplicatePromptWithDifferentId() {
        val selector = ItemSelector(EngineConfig(), Random(7))
        val dupA = makeItem(id = "Q-1", prompt = "  What is   2 + 2? ")
        val dupB = makeItem(id = "Q-2", prompt = "what is 2 + 2?")
        val unique = makeItem(id = "Q-3", prompt = "What is 3 + 3?")

        val picked = selector.next(
            SelectionContext(
                breakNo = 2,
                kind = ItemKind.QUIZ,
                classLevel = 3,
                learningLanguage = Lang.EN,
                weakSubjects = emptySet(),
                preferredTopics = emptySet(),
                subjectDifficulties = emptyMap(),
                readingDifficulty = 3,
                recentItemIds = setOf(dupA.id),
                pendingReviews = emptyList(),
                catalog = listOf(dupA, dupB, unique),
                recentTexts = setOf(ItemSelector.questionSignature(dupA)),
                recentItemOrder = listOf(dupA.id)
            )
        )
        assertNotNull(picked)
        assertEquals("Q-3", picked!!.item.id)
    }

    @Test
    fun blocksDueReviewWhenInsideRecentWindow() {
        val selector = ItemSelector(EngineConfig(), Random(9))
        val dueRecent = makeItem(id = "R-1", prompt = "Due review question")
        val fresh = makeItem(id = "F-1", prompt = "Fresh question")

        val picked = selector.next(
            SelectionContext(
                breakNo = 5,
                kind = ItemKind.QUIZ,
                classLevel = 3,
                learningLanguage = Lang.EN,
                weakSubjects = emptySet(),
                preferredTopics = emptySet(),
                subjectDifficulties = emptyMap(),
                readingDifficulty = 3,
                recentItemIds = setOf(dueRecent.id),
                pendingReviews = listOf(
                    ReviewEntry(itemId = dueRecent.id, firstBreakNo = 1, nextDueBreakNo = 4, remaining = 2)
                ),
                catalog = listOf(dueRecent, fresh),
                recentTexts = setOf(ItemSelector.questionSignature(dueRecent)),
                recentItemOrder = listOf(dueRecent.id)
            )
        )
        assertNotNull(picked)
        assertEquals("F-1", picked!!.item.id)
        assertEquals(false, picked.isReview)
    }

    @Test
    fun widensToOtherClassesBeforeRepeating() {
        val selector = ItemSelector(EngineConfig(), Random(3))
        val seenLocal = makeItem(id = "L-3", classLevel = 3, prompt = "Local seen")
        val freshFar = makeItem(id = "F-7", classLevel = 7, prompt = "Far fresh")

        val picked = selector.next(
            SelectionContext(
                breakNo = 2,
                kind = ItemKind.QUIZ,
                classLevel = 3,
                learningLanguage = Lang.EN,
                weakSubjects = emptySet(),
                preferredTopics = emptySet(),
                subjectDifficulties = emptyMap(),
                readingDifficulty = 3,
                recentItemIds = setOf(seenLocal.id),
                pendingReviews = emptyList(),
                catalog = listOf(seenLocal, freshFar),
                recentTexts = setOf(ItemSelector.questionSignature(seenLocal)),
                recentItemOrder = listOf(seenLocal.id)
            )
        )
        assertNotNull(picked)
        assertEquals("F-7", picked!!.item.id)
    }

    @Test
    fun oddOneOutSignatureDistinguishesByOptions() {
        val a = makeItem(
            id = "P-1",
            kind = ItemKind.PUZZLE,
            format = ItemFormat.ODD_ONE_OUT,
            prompt = "Which one does not belong?",
            options = listOf("Cat", "Dog", "Car", "Cow")
        )
        val b = makeItem(
            id = "P-2",
            kind = ItemKind.PUZZLE,
            format = ItemFormat.ODD_ONE_OUT,
            prompt = "Which one does not belong?",
            options = listOf("Apple", "Banana", "Chair", "Mango")
        )
        assertTrue(ItemSelector.questionSignature(a) != ItemSelector.questionSignature(b))
    }

    @Test
    fun leastRecentlySeenFallbackMaximizesGapWhenPoolSmallerThanWindow() {
        val selector = ItemSelector(EngineConfig(), Random(11))
        val items = listOf(
            makeItem(id = "D-1", prompt = "Outline 1"),
            makeItem(id = "D-2", prompt = "Outline 2"),
            makeItem(id = "D-3", prompt = "Outline 3")
        )
        // D-2 is most recent (index 0), D-3 middle (index 1), D-1 oldest (index 2)
        val recentOrder = listOf("D-2", "D-3", "D-1")
        val picked = selector.next(
            SelectionContext(
                breakNo = 4,
                kind = ItemKind.QUIZ,
                classLevel = 3,
                learningLanguage = Lang.EN,
                weakSubjects = emptySet(),
                preferredTopics = emptySet(),
                subjectDifficulties = emptyMap(),
                readingDifficulty = 3,
                recentItemIds = recentOrder.toSet(),
                pendingReviews = emptyList(),
                catalog = items,
                recentTexts = items.map { ItemSelector.questionSignature(it) }.toSet(),
                recentItemOrder = recentOrder
            )
        )
        assertNotNull(picked)
        assertEquals("D-1", picked!!.item.id)
    }
}
