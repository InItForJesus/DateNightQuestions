package com.initforjesus.datenightquestions.data

import com.initforjesus.datenightquestions.data.db.QuestionDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The outcome of saving one of the user's own questions. */
enum class SaveResult { Saved, BlankText, BlankCategory, Duplicate }

/**
 * The app's single source of questions.
 *
 * @param loadStarterPack reads the built-in pack's JSON. It runs once each time the app starts.
 * @param clock the current time in epoch milliseconds.
 */
class QuestionRepository(
    private val dao: QuestionDao,
    private val loadStarterPack: suspend () -> String,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val seedLock = Mutex()
    private var starterPackChecked = false

    val questionCount: Flow<Int> = dao.observeQuestionCount()
    val answeredCount: Flow<Int> = dao.observeAnsweredCount()
    val allQuestions: Flow<List<Question>> = dao.observeAllQuestions()
    val categories: Flow<List<String>> = dao.observeCategories()
    val answeredQuestions: Flow<List<Question>> = dao.observeAnsweredQuestions()

    fun now(): Long = clock()

    /**
     * Adds any built-in questions that aren't in the database yet: all of them on first launch,
     * and the new ones after an app update. Questions already there, including the user's own,
     * keep their text, favorites and history.
     */
    suspend fun ensureStarterQuestions() = seedLock.withLock {
        if (starterPackChecked) return@withLock
        val seed = parseQuestionPack(loadStarterPack()).toSeed()
        val existing = dao.getQuestionTexts().mapTo(mutableSetOf()) { it.lowercase() }
        val missing = seed.questions.filter { it.text.lowercase() !in existing }
        if (missing.isNotEmpty()) dao.insertSeed(seed.copy(questions = missing))
        starterPackChecked = true
    }

    suspend fun getAllQuestions(): List<Question> {
        ensureStarterQuestions()
        return dao.getAllQuestions()
    }

    suspend fun getQuestion(id: Long): Question? = dao.getQuestion(id)

    /** Records that [question] was answered now and returns the time it saved. */
    suspend fun markAnswered(question: Question): Long {
        val now = clock()
        dao.markAnswered(question.id, now)
        return now
    }

    suspend fun skip(question: Question) = dao.incrementSkipCount(question.id)

    suspend fun setFavorite(question: Question, favorite: Boolean) = dao.setFavorite(question.id, favorite)

    suspend fun clearHistory() = dao.clearAnswered()

    /**
     * Adds a question when [id] is null, otherwise changes that question. Only the user's own
     * questions can be changed.
     */
    suspend fun saveCustomQuestion(id: Long?, text: String, category: String): SaveResult {
        val cleanText = text.trim()
        val cleanCategory = category.trim()
        return when {
            cleanText.isEmpty() -> SaveResult.BlankText
            cleanCategory.isEmpty() -> SaveResult.BlankCategory
            dao.countWithText(cleanText, excludeId = id ?: -1) > 0 -> SaveResult.Duplicate
            else -> {
                dao.saveCustomQuestion(id, cleanText, cleanCategory)
                SaveResult.Saved
            }
        }
    }

    suspend fun deleteCustomQuestion(id: Long) = dao.deleteCustomQuestion(id)
}
