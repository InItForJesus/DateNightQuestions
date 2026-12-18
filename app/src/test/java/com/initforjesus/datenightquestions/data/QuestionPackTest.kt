package com.initforjesus.datenightquestions.data

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestionPackTest {

    private val sample = """
        {
          "allowedSources": [
            {"sourceID": "S1", "sourceName": "Source One", "sourceURL": "https://example.com/"}
          ],
          "allowedCategories": ["General", "Faith"],
          "data": [
            {"sourceID": "S1", "categories": [
              {"category": "General", "questions": ["First?", "  ", "Second?", "First?"]},
              {"category": "Faith", "questions": ["Third?"]}
            ]},
            {"sourceID": "Unlisted", "categories": [
              {"category": "General", "questions": ["Fourth?"]}
            ]}
          ],
          "futureField": true
        }
    """.trimIndent()

    @Test
    fun flattensQuestionsAndDropsBlanksAndDuplicates() {
        val questions = parseQuestionPack(sample).toQuestions()
        assertEquals(listOf("First?", "Second?", "Third?", "Fourth?"), questions.map { it.text })
        assertEquals("Faith", questions[2].category)
        assertEquals("Source One", questions[0].sourceName)
        assertEquals("https://example.com/", questions[0].sourceUrl)
    }

    @Test
    fun unlistedSourceFallsBackToItsId() {
        val fourth = parseQuestionPack(sample).toQuestions().last()
        assertEquals("Unlisted", fourth.sourceName)
        assertNull(fourth.sourceUrl)
    }

    @Test
    fun starterPackLoadsAllCategories() {
        // Unit tests run with the module directory as the working directory.
        val json = File("src/main/assets/initialdata.json").readText()
        val questions = parseQuestionPack(json).toQuestions()
        assertTrue("expected the starter questions, got ${questions.size}", questions.size >= 90)
        assertEquals(
            setOf("General", "Faith", "Childhood", "Intimate"),
            questions.map { it.category }.toSet(),
        )
    }
}
