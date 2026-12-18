package com.initforjesus.datenightquestions

import android.app.Application
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.work.ExistingWorkPolicy
import com.initforjesus.datenightquestions.reminder.ReminderWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class DateNightApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        ReminderWorker.createChannel(this)
        keepReminderInSync()
    }

    /**
     * Schedules or cancels the weekly reminder whenever its settings change. The first value only
     * fills in a missing job, so a reminder that is about to run isn't replaced at startup.
     */
    private fun keepReminderInSync() {
        appScope.launch {
            var first = true
            container.settingsRepository.settings
                .map { it.reminder }
                .distinctUntilChanged()
                .collect { reminder ->
                    val policy = if (first) ExistingWorkPolicy.KEEP else ExistingWorkPolicy.REPLACE
                    container.reminderScheduler.sync(reminder, policy)
                    first = false
                }
        }
    }
}

/** The app's [AppContainer], for use inside a view model factory. */
val CreationExtras.appContainer: AppContainer
    get() = (this[APPLICATION_KEY] as DateNightApplication).container
