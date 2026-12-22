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
    fun seedDropsBlankAndDuplicateQuestions() {
        val seed = parseQuestionPack(sample).toSeed()
        assertEquals(listOf("First?", "Second?", "Third?", "Fourth?"), seed.questions.map { it.text })
        assertEquals("Faith", seed.questions[2].category)
        assertEquals("S1", seed.questions[0].sourceId)
        assertTrue(seed.questions.none { it.isCustom || it.lastAnsweredAt != null })
    }

    @Test
    fun seedCreatesSourcesIncludingUnlistedOnes() {
        val sources = parseQuestionPack(sample).toSeed().sources.associateBy { it.id }
        assertEquals("Source One", sources.getValue("S1").name)
        assertEquals("https://example.com/", sources.getValue("S1").url)
        assertEquals("Unlisted", sources.getValue("Unlisted").name)
        assertNull(sources.getValue("Unlisted").url)
    }

    @Test
    fun seedCreatesEveryCategoryUsed() {
        val pack = parseQuestionPack(sample).copy(categories = listOf("General"))
        assertEquals(listOf("General", "Faith"), pack.toSeed().categories.map { it.name })
    }

    @Test
    fun starterPackLoadsAllCategories() {
        // Unit tests run with the module directory as the working directory.
        val json = File("src/main/assets/initialdata.json").readText()
        val seed = parseQuestionPack(json).toSeed()
        assertEquals(
            mapOf("TheRomanticVineyard" to 94, "DateNightQuestions" to 50),
            seed.questions.groupingBy { it.sourceId }.eachCount(),
        )
        assertEquals(seed.questions.size, seed.questions.distinctBy { it.text.lowercase() }.size)
        assertEquals(
            setOf("General", "Faith", "Childhood", "Intimate"),
            seed.categories.map { it.name }.toSet(),
        )
    }
}
