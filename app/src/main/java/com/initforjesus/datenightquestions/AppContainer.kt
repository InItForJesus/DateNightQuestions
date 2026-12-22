package com.initforjesus.datenightquestions

import android.content.Context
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

    private companion object {
        const val STARTER_PACK = "initialdata.json"
    }
}
