package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.db.AppDatabase
import com.example.data.settings.SettingsRepository
import com.example.widget.PersianCalendarWidgetProvider
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/**
 * Periodic WorkManager job to keep the home screen widget date accurate across
 * midnight boundaries and re-verify upcoming reminder schedules.
 */
class DailyCalendarWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val settings = SettingsRepository(applicationContext).settingsFlow.first()
        if (settings.notificationsEnabled) {
            val events = AppDatabase.getInstance(applicationContext)
                .personalEventDao()
                .getEventsWithRemindersOnce()
            events.forEach { ReminderScheduler.schedule(applicationContext, it) }
        }
        PersianCalendarWidgetProvider.updateAllWidgets(applicationContext)
        return Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "daily_persian_calendar_refresh"

        fun enqueuePeriodic(context: Context) {
            runCatching {
                val request = PeriodicWorkRequestBuilder<DailyCalendarWorker>(
                    repeatInterval = 4,
                    repeatIntervalTimeUnit = TimeUnit.HOURS
                ).build()
                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    UNIQUE_WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            }
        }
    }
}
