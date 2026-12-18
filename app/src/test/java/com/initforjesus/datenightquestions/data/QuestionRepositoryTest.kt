package com.initforjesus.datenightquestions.data

import com.initforjesus.datenightquestions.data.db.CategoryEntity
import com.initforjesus.datenightquestions.data.db.QuestionDao
import com.initforjesus.datenightquestions.data.db.QuestionEntity
import com.initforjesus.datenightquestions.data.db.SourceEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class QuestionRepositoryTest {

    private val pack = """
        {
          "allowedSources": [{"sourceID": "S1", "sourceName": "Source One"}],
          "allowedCategories": ["General"],
          "data": [{"sourceID": "S1", "categories": [
            {"category": "General", "questions": ["First?", "Second?"]}
          ]}]
        }
    """.trimIndent()

    @Test
    fun seedsStarterQuestionsOnlyOnce() = runTest {
        val dao = FakeQuestionDao()
        var loads = 0
        val repository = QuestionRepository(dao, loadStarterPack = { loads++; pack })

        repository.ensureStarterQuestions()
        repository.ensureStarterQuestions()
        val questions = repository.getAllQuestions()

        assertEquals(1, loads)
        assertEquals(listOf("First?", "Second?"), questions.map { it.text })
        assertEquals("Source One", questions[0].sourceName)
        assertEquals(2, repository.questionCount.first())
    }

    @Test
    fun markAnsweredSavesTheCurrentTime() = runTest {
        val dao = FakeQuestionDao()
        val repository = QuestionRepository(dao, loadStarterPack = { pack }, clock = { 1234L })
        val first = repository.getAllQuestions().first()

        assertEquals(1234L, repository.markAnswered(first))
        assertEquals(1234L, repository.getAllQuestions().first().lastAnsweredAt)
        assertEquals(1, repository.answeredCount.first())
    }
}

/** An in-memory [QuestionDao] that follows the real one's insert-or-ignore rules. */
private class FakeQuestionDao : QuestionDao {
    private val sources = mutableMapOf<String, SourceEntity>()
    private val categories = mutableMapOf<String, CategoryEntity>()
    private val questions = MutableStateFlow<List<QuestionEntity>>(emptyList())

    override fun observeQuestionCount(): Flow<Int> = questions.map { it.size }

    override fun observeAnsweredCount(): Flow<Int> =
        questions.map { rows -> rows.count { it.lastAnsweredAt != null } }

    override suspend fun starterQuestionCount(): Int = questions.value.count { !it.isCustom }

    override suspend fun getAllQuestions(): List<Question> = questions.value.map {
        val source = it.sourceId?.let(sources::get)
        Question(it.id, it.text, it.category, source?.name, source?.url, it.lastAnsweredAt)
    }

    override suspend fun markAnswered(id: Long, answeredAt: Long) {
        questions.value = questions.value.map {
            if (it.id == id) it.copy(lastAnsweredAt = answeredAt, skipCount = 0) else it
        }
    }

    override suspend fun insertSources(sources: List<SourceEntity>) {
        sources.forEach { this.sources.putIfAbsent(it.id, it) }
    }

    override suspend fun insertCategories(categories: List<CategoryEntity>) {
        categories.forEach { this.categories.putIfAbsent(it.name, it) }
    }

    override suspend fun insertQuestions(questions: List<QuestionEntity>) {
        val existing = this.questions.value
        val texts = existing.map { it.text }.toMutableSet()
        var nextId = (existing.maxOfOrNull { it.id } ?: 0) + 1
        val added = questions.filter { texts.add(it.text) }.map { it.copy(id = nextId++) }
        this.questions.value = existing + added
    }
}
