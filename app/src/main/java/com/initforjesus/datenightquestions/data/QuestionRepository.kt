package com.initforjesus.datenightquestions.data

import com.initforjesus.datenightquestions.data.db.QuestionDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The outcome of importing a question pack. */
sealed interface ImportResult {
    data class Imported(val added: Int, val alreadyThere: Int) : ImportResult
    /** The file isn't a question pack. */
    data object Invalid : ImportResult
}

/** The outcome of saving one of the user's own questions. */
enum class SaveResult { Saved, BlankText, BlankCategory, Duplicate }

/**
 * The app's single source of questions.
 *
 * @param loadStarterPack reads the built-in pack's JSON. It runs only on first launch, or if
 *   every starter question has been removed.
 * @param clock the current time in epoch milliseconds.
 */
class QuestionRepository(
    private val dao: QuestionDao,
    private val loadStarterPack: suspend () -> String,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val seedLock = Mutex()

    val questionCount: Flow<Int> = dao.observeQuestionCount()
    val answeredCount: Flow<Int> = dao.observeAnsweredCount()
    val allQuestions: Flow<List<Question>> = dao.observeAllQuestions()
    val categories: Flow<List<String>> = dao.observeCategories()
    val answeredQuestions: Flow<List<Question>> = dao.observeAnsweredQuestions()

    fun now(): Long = clock()

    /** Loads the starter questions into the database if they aren't there yet. */
    suspend fun ensureStarterQuestions() = seedLock.withLock {
        if (dao.starterQuestionCount() == 0) {
            dao.insertSeed(parseQuestionPack(loadStarterPack()).toSeed())
        }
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

    /** Every question as a pack, in the same format as the starter pack. */
    suspend fun exportPack(): String = encodeQuestionPack(getAllQuestions().toPack())

    /** Adds the questions in [json] as the user's own. Questions already there are skipped. */
    suspend fun importPack(json: String): ImportResult {
        val seed = try {
            parseQuestionPack(json).toSeed()
        } catch (e: IllegalArgumentException) {
            // kotlinx.serialization reports bad JSON and wrong shapes this way.
            return ImportResult.Invalid
        }
        if (seed.questions.isEmpty()) return ImportResult.Invalid
        val before = dao.questionCount()
        dao.insertImported(seed)
        val added = dao.questionCount() - before
        return ImportResult.Imported(added = added, alreadyThere = seed.questions.size - added)
    }
}
