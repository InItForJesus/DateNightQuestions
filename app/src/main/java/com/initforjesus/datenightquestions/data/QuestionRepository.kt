package com.initforjesus.datenightquestions.data

import com.initforjesus.datenightquestions.data.db.QuestionDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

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

    /** Records that [question] was answered now and returns the time it saved. */
    suspend fun markAnswered(question: Question): Long {
        val now = clock()
        dao.markAnswered(question.id, now)
        return now
    }
}
