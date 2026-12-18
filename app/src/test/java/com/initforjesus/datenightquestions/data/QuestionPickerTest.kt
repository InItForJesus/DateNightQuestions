package com.initforjesus.datenightquestions.data

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestionPickerTest {

    private val day = 24L * 60 * 60 * 1000
    private val now = 1_000 * day
    private var nextId = 1L

    private fun q(
        text: String,
        answeredDaysAgo: Int? = null,
        skips: Int = 0,
        category: String = "General",
        favorite: Boolean = false,
    ) = Question(
        id = nextId++,
        text = text,
        category = category,
        sourceName = "Source",
        sourceUrl = null,
        lastAnsweredAt = answeredDaysAgo?.let { now - it * day },
        skipCount = skips,
        isFavorite = favorite,
    )

    private fun pickMany(
        questions: List<Question>,
        rules: PickRules = PickRules(),
        times: Int = 2_000,
    ): Map<String, Int> {
        val random = Random(7)
        return List(times) { pickQuestion(questions, rules = rules, now = now, random = random)!!.text }
            .groupingBy { it }.eachCount()
    }

    @Test
    fun emptyListGivesNull() {
        assertNull(pickQuestion(emptyList()))
    }

    @Test
    fun singleQuestionIsReturnedEvenIfJustShown() {
        val only = q("Only?")
        assertEquals(only, pickQuestion(listOf(only), previous = only))
    }

    @Test
    fun neverRepeatsThePreviousQuestion() {
        val questions = listOf(q("A?"), q("B?"), q("C?"))
        val random = Random(42)
        var previous: Question? = null
        repeat(200) {
            val next = pickQuestion(questions, previous, random = random)
            assertNotEquals(previous?.id, next?.id)
            previous = next
        }
    }

    @Test
    fun answeredQuestionsWaitUntilAllAreUsed() {
        val counts = pickMany(listOf(q("New?"), q("Answered?", answeredDaysAgo = 400)))
        assertEquals(mapOf("New?" to 2_000), counts)
    }

    @Test
    fun everythingComesBackOnceAllAreAnswered() {
        val counts = pickMany(listOf(q("A?", answeredDaysAgo = 1), q("B?", answeredDaysAgo = 2)))
        assertEquals(setOf("A?", "B?"), counts.keys)
    }

    @Test
    fun answeredQuestionsReturnAfterTheirDays() {
        val questions = listOf(
            q("New?"),
            q("Recent?", answeredDaysAgo = 10),
            q("Old?", answeredDaysAgo = 45),
        )
        val counts = pickMany(questions, PickRules(repeatAfterDays = 30))
        assertEquals(setOf("New?", "Old?"), counts.keys)
    }

    @Test
    fun skippedQuestionsComeUpLessOften() {
        val questions = listOf(q("Never skipped?"), q("Skipped three times?", skips = 3))
        val counts = pickMany(questions)
        // Weights are 1 and 1/4, so about 80% and 20%.
        val share = counts.getValue("Never skipped?") / 2_000.0
        assertTrue("share was $share", share in 0.75..0.85)
    }

    @Test
    fun skipsAreIgnoredWhenTheSettingIsOff() {
        val questions = listOf(q("Never skipped?"), q("Skipped three times?", skips = 3))
        val share = pickMany(questions, PickRules(fewerSkipped = false)).getValue("Never skipped?") / 2_000.0
        assertTrue("share was $share", share in 0.45..0.55)
    }

    @Test
    fun filterHidesCategoriesAndKeepsFavorites() {
        val questions = listOf(
            q("General?"),
            q("Faith?", category = "Faith", favorite = true),
            q("Intimate?", category = "Intimate"),
        )
        assertEquals(
            listOf("General?", "Faith?"),
            questions.matching(QuestionFilter(hiddenCategories = setOf("Intimate"))).map { it.text },
        )
        assertEquals(listOf("Faith?"), questions.matching(QuestionFilter(favoritesOnly = true)).map { it.text })
        assertTrue(questions.matching(QuestionFilter(setOf("Faith"), favoritesOnly = true)).isEmpty())
    }

    @Test
    fun noFilterIsInactiveAndMatchesEverything() {
        val questions = listOf(q("A?"), q("B?", category = "Faith"))
        assertEquals(false, QuestionFilter().isActive)
        assertEquals(questions, questions.matching(QuestionFilter()))
    }
}
