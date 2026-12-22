package com.example

import android.app.Application
import com.example.core.holidays.OccasionRepository
import com.example.data.db.AppDatabase
import com.example.data.repository.EventRepository
import com.example.data.settings.SettingsRepository
import com.example.notifications.DailyCalendarWorker
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PersianCalendarApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: AppDatabase
        private set
    lateinit var eventRepository: EventRepository
        private set
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var occasionRepository: OccasionRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getInstance(this)
        eventRepository = EventRepository(database.personalEventDao())
        settingsRepository = SettingsRepository(this)
        occasionRepository = OccasionRepository(this)

        ReminderScheduler.ensureNotificationChannel(this)
        DailyCalendarWorker.enqueuePeriodic(this)

        appScope.launch {
            occasionRepository.loadInitial()
        }
    }
}
