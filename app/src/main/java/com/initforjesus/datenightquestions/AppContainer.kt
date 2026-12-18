package com.initforjesus.datenightquestions

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.preferencesDataStore
import com.initforjesus.datenightquestions.data.QuestionRepository
import com.initforjesus.datenightquestions.data.SettingsRepository
import com.initforjesus.datenightquestions.data.db.QuestionDatabase
import com.initforjesus.datenightquestions.reminder.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

/** Creates the app's shared objects once. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val database by lazy { QuestionDatabase.build(appContext) }

    val questionRepository by lazy {
        QuestionRepository(
            dao = database.questionDao(),
            loadStarterPack = {
                withContext(Dispatchers.IO) {
                    appContext.assets.open(STARTER_PACK).bufferedReader().use { it.readText() }
                }
            },
        )
    }

    val settingsRepository by lazy { SettingsRepository(appContext.settingsDataStore) }

    val reminderScheduler by lazy { ReminderScheduler(appContext) }

    /** Reads and writes the files the user picks for importing and exporting question packs. */
    val packFiles: PackFiles by lazy { ContentResolverPackFiles(appContext.contentResolver) }

    private companion object {
        const val STARTER_PACK = "initialdata.json"
    }
}

/** Reads and writes text files picked with the system file picker. */
interface PackFiles {
    suspend fun read(uri: Uri): String
    suspend fun write(uri: Uri, text: String)
}

private class ContentResolverPackFiles(private val resolver: ContentResolver) : PackFiles {
    override suspend fun read(uri: Uri): String = withContext(Dispatchers.IO) {
        val stream = resolver.openInputStream(uri) ?: error("Can't open $uri")
        stream.bufferedReader().use { it.readText() }
    }

    override suspend fun write(uri: Uri, text: String) = withContext(Dispatchers.IO) {
        // "wt" truncates, so a shorter export doesn't leave old bytes at the end of the file.
        val stream = resolver.openOutputStream(uri, "wt") ?: error("Can't open $uri")
        stream.bufferedWriter().use { it.write(text) }
    }
}
