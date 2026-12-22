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
    fun readsTheStarterPackOnlyOnce() = runTest {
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

    @Test
    fun skipCountsUntilAnswered() = runTest {
        val dao = FakeQuestionDao()
        val repository = QuestionRepository(dao, loadStarterPack = { pack })
        val first = repository.getAllQuestions().first()

        repository.skip(first)
        repository.skip(first)
        assertEquals(2, repository.getQuestion(first.id)?.skipCount)

        repository.markAnswered(first)
        assertEquals(0, repository.getQuestion(first.id)?.skipCount)
    }

    @Test
    fun customQuestionsAreValidatedAndSaved() = runTest {
        val dao = FakeQuestionDao()
        val repository = QuestionRepository(dao, loadStarterPack = { pack })
        repository.ensureStarterQuestions()

        assertEquals(SaveResult.BlankText, repository.saveCustomQuestion(null, "   ", "General"))
        assertEquals(SaveResult.BlankCategory, repository.saveCustomQuestion(null, "Mine?", " "))
        assertEquals(SaveResult.Duplicate, repository.saveCustomQuestion(null, "first?", "General"))
        assertEquals(SaveResult.Saved, repository.saveCustomQuestion(null, "  Mine?  ", " Travel "))

        val mine = repository.allQuestions.first().single { it.isCustom }
        assertEquals("Mine?", mine.text)
        assertEquals("Travel", mine.category)
        assertEquals(listOf("General", "Travel"), repository.categories.first())

        // Saving the same text on the same question isn't a duplicate.
        assertEquals(SaveResult.Saved, repository.saveCustomQuestion(mine.id, "Mine?", "General"))
        assertEquals("General", repository.getQuestion(mine.id)?.category)
    }

    @Test
    fun onlyCustomQuestionsCanBeChangedOrDeleted() = runTest {
        val dao = FakeQuestionDao()
        val repository = QuestionRepository(dao, loadStarterPack = { pack })
        val starter = repository.getAllQuestions().first()
        repository.saveCustomQuestion(null, "Mine?", "General")
        val mine = repository.allQuestions.first().single { it.isCustom }

        repository.saveCustomQuestion(starter.id, "Changed?", "General")
        repository.deleteCustomQuestion(starter.id)
        repository.deleteCustomQuestion(mine.id)

        assertEquals(listOf("First?", "Second?"), repository.getAllQuestions().map { it.text })
    }

    @Test
    fun favoritesAndHistory() = runTest {
        val dao = FakeQuestionDao()
        val repository = QuestionRepository(dao, loadStarterPack = { pack }, clock = { 5_000L })
        val (first, second) = repository.getAllQuestions()

        repository.setFavorite(first, true)
        repository.markAnswered(first)
        repository.markAnswered(second)
        assertEquals(true, repository.getQuestion(first.id)?.isFavorite)
        assertEquals(2, repository.answeredQuestions.first().size)

        repository.clearHistory()
        assertEquals(0, repository.answeredQuestions.first().size)
        assertEquals(true, repository.getQuestion(first.id)?.isFavorite)
    }

    @Test
    fun appUpdateAddsNewStarterQuestionsAndKeepsEverythingElse() = runTest {
        val dao = FakeQuestionDao()
        val before = QuestionRepository(dao, loadStarterPack = { pack }, clock = { 5_000L })
        val (first, second) = before.getAllQuestions()
        before.markAnswered(first)
        before.setFavorite(first, true)
        before.skip(second)
        before.saveCustomQuestion(null, "third?", "Travel")
        val kept = before.getAllQuestions()

        val biggerPack = """
            {
              "allowedSources": [{"sourceID": "S1", "sourceName": "Source One"}, {"sourceID": "S2", "sourceName": "New"}],
              "data": [
                {"sourceID": "S1", "categories": [
                  {"category": "General", "questions": ["First?", "Second?"]}
                ]},
                {"sourceID": "S2", "categories": [
                  {"category": "Dreams", "questions": ["Third?", "Fourth?"]}
                ]}
              ]
            }
        """.trimIndent()
        val after = QuestionRepository(dao, loadStarterPack = { biggerPack })
        val questions = after.getAllQuestions()

        // "Third?" is left out because the user already wrote it, in different case.
        assertEquals(kept, questions.dropLast(1))
        val added = questions.last()
        assertEquals("Fourth?", added.text)
        assertEquals("Dreams", added.category)
        assertEquals("New", added.sourceName)
        assertEquals(false, added.isCustom)
        assertEquals(null, added.lastAnsweredAt)
        assertEquals(listOf("Dreams", "General", "Travel"), after.categories.first())
    }
}

/** An in-memory [QuestionDao] that follows the real one's insert-or-ignore rules. */
private class FakeQuestionDao : QuestionDao {
    private val sources = mutableMapOf<String, SourceEntity>()
    private val categories = MutableStateFlow<Map<String, CategoryEntity>>(emptyMap())
    private val questions = MutableStateFlow<List<QuestionEntity>>(emptyList())

    private fun QuestionEntity.toQuestion(): Question {
        val source = sourceId?.let(sources::get)
        return Question(
            id, text, category, source?.name, source?.url, lastAnsweredAt, skipCount, isCustom, isFavorite,
        )
    }

    override fun observeQuestionCount(): Flow<Int> = questions.map { it.size }

    override fun observeAnsweredCount(): Flow<Int> =
        questions.map { rows -> rows.count { it.lastAnsweredAt != null } }

    override suspend fun getQuestionTexts(): List<String> = questions.value.map { it.text }

    override suspend fun getAllQuestions(): List<Question> = questions.value.map { it.toQuestion() }

    override fun observeAllQuestions(): Flow<List<Question>> = questions.map { rows ->
        rows.sortedWith(compareBy<QuestionEntity> { !it.isCustom }.thenBy { it.text.lowercase() })
            .map { it.toQuestion() }
    }

    override fun observeAnsweredQuestions(): Flow<List<Question>> = questions.map { rows ->
        rows.filter { it.lastAnsweredAt != null }.sortedByDescending { it.lastAnsweredAt }.map { it.toQuestion() }
    }

    override suspend fun clearAnswered() {
        questions.value = questions.value.map { it.copy(lastAnsweredAt = null) }
    }

    override suspend fun setFavorite(id: Long, favorite: Boolean) {
        questions.value = questions.value.map { if (it.id == id) it.copy(isFavorite = favorite) else it }
    }

    override suspend fun getQuestion(id: Long): Question? =
        questions.value.firstOrNull { it.id == id }?.toQuestion()

    override fun observeCategories(): Flow<List<String>> =
        categories.map { it.keys.sortedBy(String::lowercase) }

    override suspend fun countWithText(text: String, excludeId: Long): Int =
        questions.value.count { it.text.equals(text, ignoreCase = true) && it.id != excludeId }

    override suspend fun incrementSkipCount(id: Long) {
        questions.value = questions.value.map { if (it.id == id) it.copy(skipCount = it.skipCount + 1) else it }
    }

    override suspend fun insertQuestion(question: QuestionEntity): Long {
        check(questions.value.none { it.text == question.text }) { "UNIQUE constraint failed" }
        val id = (questions.value.maxOfOrNull { it.id } ?: 0) + 1
        questions.value = questions.value + question.copy(id = id)
        return id
    }

    override suspend fun updateCustomQuestion(id: Long, text: String, category: String) {
        questions.value = questions.value.map {
            if (it.id == id && it.isCustom) it.copy(text = text, category = category) else it
        }
    }

    override suspend fun deleteCustomQuestion(id: Long) {
        questions.value = questions.value.filterNot { it.id == id && it.isCustom }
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
        this.categories.value = categories.fold(this.categories.value) { map, row ->
            if (row.name in map) map else map + (row.name to row)
        }
    }

    override suspend fun insertQuestions(questions: List<QuestionEntity>) {
        val existing = this.questions.value
        val texts = existing.map { it.text }.toMutableSet()
        var nextId = (existing.maxOfOrNull { it.id } ?: 0) + 1
        val added = questions.filter { texts.add(it.text) }.map { it.copy(id = nextId++) }
        this.questions.value = existing + added
    }
}
