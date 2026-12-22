package com.example.scheduling

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.BirdSongApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val validActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED
        )
        if (intent?.action !in validActions) return
        val app = context.applicationContext as? BirdSongApp ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val enabled = app.container.repository.getEnabledSchedules()
                enabled.forEach { schedule ->
                    app.container.scheduler.scheduleSession(schedule)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
