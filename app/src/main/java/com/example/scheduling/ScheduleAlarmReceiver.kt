package com.example.scheduling

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.BirdSongApp
import com.example.R
import com.example.audio.PlaybackController
import com.example.data.model.PlaybackHistoryEntity
import com.example.data.model.ScheduleRepeatType
import com.example.data.model.SessionStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.UUID

class ScheduleAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val scheduleId = intent.getStringExtra(SessionScheduler.EXTRA_SCHEDULE_ID) ?: return
        val app = context.applicationContext as? BirdSongApp ?: return
        val container = app.container

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    SessionScheduler.ACTION_START_SCHEDULE -> {
                        val schedule = container.repository.getScheduleById(scheduleId)
                        if (schedule == null || !schedule.isEnabled) {
                            return@launch
                        }
                        val settings = container.settingsStore.currentSettings()
                        val nowMs = System.currentTimeMillis()

                        // Prevent duplicate triggers within 45 seconds
                        val lastTriggered = schedule.lastTriggeredAt
                        if (lastTriggered != null && (nowMs - lastTriggered) < 45_000L) {
                            return@launch
                        }

                        // Animal welfare night-hour restriction
                        if (SessionScheduler.isWithinNightHours(settings)) {
                            container.repository.recordHistory(
                                PlaybackHistoryEntity(
                                    id = UUID.randomUUID().toString(),
                                    sequenceId = schedule.sequenceId,
                                    sequenceName = schedule.name,
                                    birdProfileId = schedule.birdProfileId,
                                    startTimeMs = nowMs,
                                    endTimeMs = nowMs,
                                    totalDurationMs = 0L,
                                    status = SessionStatus.SKIPPED_NIGHT_HOURS.key,
                                    wasScheduled = true
                                )
                            )
                            if (settings.notificationsEnabled) {
                                postAlert(context, context.getString(R.string.notif_welfare_night_skipped), schedule.name, scheduleId.hashCode())
                            }
                        } else {
                            val stopAt = container.scheduler.computeStopEpochMs(schedule, nowMs)
                            container.repository.markScheduleTriggered(scheduleId)
                            PlaybackController.playSequence(
                                context = context,
                                sequenceId = schedule.sequenceId,
                                birdProfileId = schedule.birdProfileId,
                                wasScheduled = true,
                                scheduleId = scheduleId,
                                endAtEpochMs = stopAt,
                                repeatUntilEnd = schedule.repeatUntilEnd,
                                nextSequenceId = schedule.nextSequenceId
                            )
                            if (stopAt != null) {
                                container.scheduler.scheduleStopAlarm(scheduleId, stopAt)
                            }
                            if (settings.notificationsEnabled && settings.notifyOnScheduleStart) {
                                postAlert(context, context.getString(R.string.notif_schedule_started_title), schedule.name, scheduleId.hashCode())
                            }
                        }

                        // Re-schedule recurring or disable one-time
                        val repeatType = ScheduleRepeatType.fromKey(schedule.repeatType)
                        if (repeatType == ScheduleRepeatType.ONE_TIME) {
                            container.repository.setScheduleEnabled(scheduleId, false)
                        } else {
                            container.scheduler.scheduleSession(schedule)
                        }
                    }

                    SessionScheduler.ACTION_STOP_SCHEDULE -> {
                        val settings = container.settingsStore.currentSettings()
                        val schedule = container.repository.getScheduleById(scheduleId)
                        PlaybackController.stop(context)
                        if (settings.notificationsEnabled && schedule != null) {
                            postAlert(context, context.getString(R.string.notif_schedule_stopped_title), schedule.name, scheduleId.hashCode() + 1)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun postAlert(context: Context, title: String, body: String, notifId: Int) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notif = NotificationCompat.Builder(context, BirdSongApp.CHANNEL_SCHEDULES)
            .setSmallIcon(R.drawable.ic_stat_bird_song)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .build()
        nm.notify(notifId, notif)
    }
}
