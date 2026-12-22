package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.example.backup.BackupManager
import com.example.data.db.AppDatabase
import com.example.data.repository.BirdSongRepository
import com.example.data.repository.SettingsStore
import com.example.scheduling.SessionScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    val database: AppDatabase = AppDatabase.getInstance(context)
    val repository: BirdSongRepository = BirdSongRepository(context, database)
    val settingsStore: SettingsStore = SettingsStore(context)
    val scheduler: SessionScheduler = SessionScheduler(context)
    val backupManager: BackupManager = BackupManager(context, repository, settingsStore)
}

class BirdSongApp : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        createNotificationChannels()
        appScope.launch {
            container.repository.ensureDefaultsSeeded()
            container.repository.verifyAudioAccessibility()
        }
    }

    private fun createNotificationChannels() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val playbackChannel = NotificationChannel(
            CHANNEL_PLAYBACK,
            getString(R.string.notification_playback_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_playback_channel_desc)
            setShowBadge(false)
        }

        val scheduleChannel = NotificationChannel(
            CHANNEL_SCHEDULES,
            getString(R.string.notification_schedule_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = getString(R.string.notification_schedule_channel_desc)
        }

        nm.createNotificationChannel(playbackChannel)
        nm.createNotificationChannel(scheduleChannel)
    }

    companion object {
        const val CHANNEL_PLAYBACK = "bird_song_playback"
        const val CHANNEL_SCHEDULES = "bird_song_schedules"
    }
}
