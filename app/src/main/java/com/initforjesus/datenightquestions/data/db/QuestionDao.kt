package com.initforjesus.datenightquestions.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.initforjesus.datenightquestions.data.PackSeed
import com.initforjesus.datenightquestions.data.Question
import kotlinx.coroutines.flow.Flow

private const val SELECT_QUESTIONS = """
    SELECT q.id, q.text, q.category, s.name AS sourceName, s.url AS sourceUrl,
           q.lastAnsweredAt, q.skipCount, q.isCustom, q.isFavorite, q.sourceId
    FROM questions q LEFT JOIN sources s ON s.id = q.sourceId
"""

@Dao
interface QuestionDao {

    @Query("SELECT COUNT(*) FROM questions")
    fun observeQuestionCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM questions WHERE lastAnsweredAt IS NOT NULL")
    fun observeAnsweredCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM questions")
    suspend fun questionCount(): Int

    @Query("SELECT COUNT(*) FROM questions WHERE isCustom = 0")
    suspend fun starterQuestionCount(): Int

    @Query("$SELECT_QUESTIONS ORDER BY q.id")
    suspend fun getAllQuestions(): List<Question>

    /** Every question, the user's own first, each group in alphabetical order. */
    @Query("$SELECT_QUESTIONS ORDER BY q.isCustom DESC, q.text COLLATE NOCASE")
    fun observeAllQuestions(): Flow<List<Question>>

    /** Answered questions, most recent first. */
    @Query("$SELECT_QUESTIONS WHERE q.lastAnsweredAt IS NOT NULL ORDER BY q.lastAnsweredAt DESC")
    fun observeAnsweredQuestions(): Flow<List<Question>>

    @Query("$SELECT_QUESTIONS WHERE q.id = :id")
    suspend fun getQuestion(id: Long): Question?

    @Query("SELECT name FROM categories ORDER BY name COLLATE NOCASE")
    fun observeCategories(): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM questions WHERE text = :text COLLATE NOCASE AND id != :excludeId")
    suspend fun countWithText(text: String, excludeId: Long): Int

    @Query("UPDATE questions SET lastAnsweredAt = :answeredAt, skipCount = 0 WHERE id = :id")
    suspend fun markAnswered(id: Long, answeredAt: Long)

    /** Forgets every answered date, so all questions count as new again. */
    @Query("UPDATE questions SET lastAnsweredAt = NULL")
    suspend fun clearAnswered()

    @Query("UPDATE questions SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE questions SET skipCount = skipCount + 1 WHERE id = :id")
    suspend fun incrementSkipCount(id: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSources(sources: List<SourceEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertQuestions(questions: List<QuestionEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertQuestion(question: QuestionEntity): Long

    /** Changes one of the user's own questions. Starter questions are left as they are. */
    @Query("UPDATE questions SET text = :text, category = :category WHERE id = :id AND isCustom = 1")
    suspend fun updateCustomQuestion(id: Long, text: String, category: String)

    /** Deletes one of the user's own questions. Starter questions can't be deleted. */
    @Query("DELETE FROM questions WHERE id = :id AND isCustom = 1")
    suspend fun deleteCustomQuestion(id: Long)

    /** Adds a pack's rows in one transaction. Rows that already exist are left as they are. */
    @Transaction
    suspend fun insertSeed(seed: PackSeed) {
        insertSources(seed.sources)
        insertCategories(seed.categories)
        insertQuestions(seed.questions)
    }

    /**
     * Adds an imported pack's questions as the user's own, so they can be edited and deleted.
     * Questions already in the database are skipped.
     */
    @Transaction
    suspend fun insertImported(seed: PackSeed) {
        insertSources(seed.sources)
        insertCategories(seed.categories)
        insertQuestions(seed.questions.map { it.copy(isCustom = true) })
    }

    /** Adds or changes one of the user's own questions, creating its category if needed. */
    @Transaction
    suspend fun saveCustomQuestion(id: Long?, text: String, category: String) {
        insertCategories(listOf(CategoryEntity(category)))
        if (id == null) {
            insertQuestion(
                QuestionEntity(text = text, category = category, sourceId = null, isCustom = true),
            )
        } else {
            updateCustomQuestion(id, text, category)
        }
    }
}
