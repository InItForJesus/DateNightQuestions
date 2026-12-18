package com.initforjesus.datenightquestions.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Loads the built-in starter questions. A database replaces this in phase 2. */
class QuestionRepository(private val context: Context) {

    suspend fun loadStarterQuestions(): List<Question> = withContext(Dispatchers.IO) {
        val json = context.assets.open(STARTER_PACK).bufferedReader().use { it.readText() }
        parseQuestionPack(json).toQuestions()
    }

    private companion object {
        const val STARTER_PACK = "initialdata.json"
    }
}
