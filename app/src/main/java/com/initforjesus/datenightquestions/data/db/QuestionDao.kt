package com.initforjesus.datenightquestions.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.initforjesus.datenightquestions.data.PackSeed
import com.initforjesus.datenightquestions.data.Question
import kotlinx.coroutines.flow.Flow

@Dao
interface QuestionDao {

    @Query("SELECT COUNT(*) FROM questions")
    fun observeQuestionCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM questions WHERE lastAnsweredAt IS NOT NULL")
    fun observeAnsweredCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM questions WHERE isCustom = 0")
    suspend fun starterQuestionCount(): Int

    @Query(
        """
        SELECT q.id, q.text, q.category, s.name AS sourceName, s.url AS sourceUrl, q.lastAnsweredAt
        FROM questions q LEFT JOIN sources s ON s.id = q.sourceId
        ORDER BY q.id
        """,
    )
    suspend fun getAllQuestions(): List<Question>

    @Query("UPDATE questions SET lastAnsweredAt = :answeredAt, skipCount = 0 WHERE id = :id")
    suspend fun markAnswered(id: Long, answeredAt: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSources(sources: List<SourceEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertQuestions(questions: List<QuestionEntity>)

    /** Adds a pack's rows in one transaction. Rows that already exist are left as they are. */
    @Transaction
    suspend fun insertSeed(seed: PackSeed) {
        insertSources(seed.sources)
        insertCategories(seed.categories)
        insertQuestions(seed.questions)
    }
}
