package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.R
import com.example.core.calendar.JalaliDate
import com.example.core.calendar.PersianCalendarMath
import com.example.data.db.PersonalEventEntity
import com.example.data.db.RecurrenceType
import java.util.Calendar

object ReminderScheduler {

    const val CHANNEL_ID = "persian_calendar_reminders"
    const val EXTRA_EVENT_ID = "extra_event_id"
    const val EXTRA_EVENT_TITLE = "extra_event_title"
    const val EXTRA_EVENT_DESC = "extra_event_desc"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notification_channel_description)
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    /**
     * Computes the next trigger timestamp (in epoch millis) for [event] strictly after [nowMillis],
     * accounting for recurrence (none, daily, weekly, monthly, yearly) and reminder offset.
     */
    fun computeNextTriggerMillis(
        event: PersonalEventEntity,
        nowMillis: Long = System.currentTimeMillis()
    ): Long? {
        if (!event.reminderEnabled) return null

        val recurrence = event.recurrenceType()
        var candidateJalali = event.toJalaliDate()
        var attempts = 0
        val maxAttempts = when (recurrence) {
            RecurrenceType.NONE -> 1
            RecurrenceType.DAILY -> 3660
            RecurrenceType.WEEKLY -> 520
            RecurrenceType.MONTHLY -> 120
            RecurrenceType.YEARLY -> 20
        }

        while (attempts < maxAttempts) {
            val trigger = triggerMillisForDate(event, candidateJalali)
            if (trigger > nowMillis + 1_000L) {
                return trigger
            }
            if (recurrence == RecurrenceType.NONE) return null

            candidateJalali = when (recurrence) {
                RecurrenceType.DAILY -> candidateJalali.plusDays(1)
                RecurrenceType.WEEKLY -> candidateJalali.plusDays(7)
                RecurrenceType.MONTHLY -> {
                    val nextMonthBase = candidateJalali.plusMonths(1)
                    JalaliDate(
                        nextMonthBase.year,
                        nextMonthBase.month,
                        event.jalaliDay.coerceAtMost(nextMonthBase.monthLength())
                    )
                }
                RecurrenceType.YEARLY -> {
                    val nextYear = candidateJalali.year + 1
                    val maxDay = PersianCalendarMath.jalaliMonthLength(nextYear, event.jalaliMonth)
                    JalaliDate(nextYear, event.jalaliMonth, event.jalaliDay.coerceAtMost(maxDay))
                }
                RecurrenceType.NONE -> return null
            }
            attempts++
        }
        return null
    }

    private fun triggerMillisForDate(event: PersonalEventEntity, date: JalaliDate): Long {
        val greg = date.toGregorian()
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, greg.year)
            set(Calendar.MONTH, greg.month - 1)
            set(Calendar.DAY_OF_MONTH, greg.day)
            set(Calendar.HOUR_OF_DAY, if (event.isAllDay) 8 else event.startHour)
            set(Calendar.MINUTE, if (event.isAllDay) 0 else event.startMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val offsetMillis = if (event.isAllDay) 0L else event.reminderMinutesBefore * 60_000L
        return cal.timeInMillis - offsetMillis
    }

    fun schedule(context: Context, event: PersonalEventEntity) {
        if (!event.reminderEnabled || event.id <= 0L) {
            cancel(context, event.id)
            return
        }
        val triggerAt = computeNextTriggerMillis(event) ?: run {
            cancel(context, event.id)
            return
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildPendingIntent(context, event)

        try {
            if (canScheduleExactAlarms(context)) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                pendingIntent
            )
        }
    }

    fun cancel(context: Context, eventId: Long) {
        if (eventId <= 0L) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            eventId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun buildPendingIntent(context: Context, event: PersonalEventEntity): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_EVENT_ID, event.id)
            putExtra(EXTRA_EVENT_TITLE, event.title)
            putExtra(EXTRA_EVENT_DESC, event.description)
        }
        return PendingIntent.getBroadcast(
            context,
            event.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
