package com.initforjesus.datenightquestions.reminder

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.initforjesus.datenightquestions.data.ReminderSettings
import java.time.Duration
import java.time.ZonedDateTime

/**
 * Schedules the weekly reminder as a chain of one-time jobs: each one shows the notification and
 * schedules the next, so the reminder keeps to the chosen local time across time zone and
 * daylight saving changes. WorkManager keeps the job across reboots.
 */
class ReminderScheduler(context: Context) {
    private val workManager = WorkManager.getInstance(context.applicationContext)

    /**
     * Brings the scheduled job in line with [settings].
     *
     * @param policy [ExistingWorkPolicy.REPLACE] when the settings changed,
     *   [ExistingWorkPolicy.KEEP] to leave an already scheduled job alone, and
     *   [ExistingWorkPolicy.APPEND_OR_REPLACE] from inside the running job.
     */
    fun sync(settings: ReminderSettings, policy: ExistingWorkPolicy) {
        if (!settings.enabled) {
            workManager.cancelUniqueWork(WORK_NAME)
            return
        }
        val now = ZonedDateTime.now()
        val next = nextReminderTime(now, settings.day, settings.minuteOfDay)
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(Duration.between(now, next))
            .build()
        workManager.enqueueUniqueWork(WORK_NAME, policy, request)
    }

    private companion object {
        const val WORK_NAME = "date_night_reminder"
    }
}
