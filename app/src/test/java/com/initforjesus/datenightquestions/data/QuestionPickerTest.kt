package com.initforjesus.datenightquestions.data

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuestionPickerTest {

    private fun q(text: String) = Question(text, "General", "Source", null)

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
            val next = pickQuestion(questions, previous, random)
            assertNotEquals(previous, next)
            previous = next
        }
    }
}
