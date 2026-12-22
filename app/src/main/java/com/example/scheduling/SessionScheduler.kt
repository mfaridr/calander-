package com.example.scheduling

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.model.AppSettings
import com.example.data.model.ScheduleEndMode
import com.example.data.model.ScheduleEntity
import com.example.data.model.ScheduleRepeatType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs

class SessionScheduler(private val context: Context) {

    private val alarmManager: AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleSession(schedule: ScheduleEntity): Long? {
        cancelSchedule(schedule.id)
        if (!schedule.isEnabled) return null

        val triggerAtMs = computeNextTriggerMs(schedule, System.currentTimeMillis()) ?: return null
        val startPending = buildStartPendingIntent(schedule.id)

        try {
            if (canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMs,
                    startPending
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMs,
                    startPending
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMs,
                startPending
            )
        }
        return triggerAtMs
    }

    fun scheduleStopAlarm(scheduleId: String, stopAtEpochMs: Long) {
        if (stopAtEpochMs <= System.currentTimeMillis()) return
        val stopPending = buildStopPendingIntent(scheduleId)
        try {
            if (canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    stopAtEpochMs,
                    stopPending
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    stopAtEpochMs,
                    stopPending
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                stopAtEpochMs,
                stopPending
            )
        }
    }

    fun cancelSchedule(scheduleId: String) {
        alarmManager.cancel(buildStartPendingIntent(scheduleId))
        alarmManager.cancel(buildStopPendingIntent(scheduleId))
    }

    fun computeStopEpochMs(schedule: ScheduleEntity, startEpochMs: Long): Long? {
        val zone = ZoneId.systemDefault()
        val endMode = ScheduleEndMode.fromKey(schedule.endMode)
        return when (endMode) {
            ScheduleEndMode.WHEN_SEQUENCE_FINISHES -> null
            ScheduleEndMode.AFTER_DURATION -> startEpochMs + schedule.durationMinutes.coerceAtLeast(1) * 60_000L
            ScheduleEndMode.AT_FIXED_TIME -> {
                val startDt = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(startEpochMs), zone)
                var endDt = startDt.toLocalDate().atTime(schedule.endHour.coerceIn(0, 23), schedule.endMinute.coerceIn(0, 59))
                if (!endDt.isAfter(startDt)) {
                    endDt = endDt.plusDays(1)
                }
                endDt.atZone(zone).toInstant().toEpochMilli()
            }
        }
    }

    fun computeNextTriggerMs(schedule: ScheduleEntity, nowMs: Long): Long? {
        val zone = ZoneId.systemDefault()
        val now = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(nowMs), zone)
        val time = LocalTime.of(schedule.startHour.coerceIn(0, 23), schedule.startMinute.coerceIn(0, 59))
        val repeatType = ScheduleRepeatType.fromKey(schedule.repeatType)

        return when (repeatType) {
            ScheduleRepeatType.ONE_TIME -> {
                val targetDate = schedule.oneTimeDateEpochDay?.let { LocalDate.ofEpochDay(it) } ?: now.toLocalDate()
                val candidate = targetDate.atTime(time)
                val finalDt = if (candidate.isAfter(now)) {
                    candidate
                } else if (schedule.oneTimeDateEpochDay == null) {
                    candidate.plusDays(1)
                } else {
                    return null
                }
                finalDt.atZone(zone).toInstant().toEpochMilli()
            }

            ScheduleRepeatType.DAILY -> {
                var candidate = now.toLocalDate().atTime(time)
                if (!candidate.isAfter(now)) candidate = candidate.plusDays(1)
                candidate.atZone(zone).toInstant().toEpochMilli()
            }

            ScheduleRepeatType.WEEKLY, ScheduleRepeatType.CUSTOM -> {
                val mask = schedule.weekdaysMask
                if (mask == 0) return null
                for (dayOffset in 0..7) {
                    val date = now.toLocalDate().plusDays(dayOffset.toLong())
                    if (isDaySelected(mask, date.dayOfWeek)) {
                        val candidate = date.atTime(time)
                        if (candidate.isAfter(now)) {
                            return candidate.atZone(zone).toInstant().toEpochMilli()
                        }
                    }
                }
                null
            }
        }
    }

    private fun buildStartPendingIntent(scheduleId: String): PendingIntent {
        val intent = Intent(context, ScheduleAlarmReceiver::class.java).apply {
            action = ACTION_START_SCHEDULE
            putExtra(EXTRA_SCHEDULE_ID, scheduleId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCodeFor(scheduleId, isStop = false),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun buildStopPendingIntent(scheduleId: String): PendingIntent {
        val intent = Intent(context, ScheduleAlarmReceiver::class.java).apply {
            action = ACTION_STOP_SCHEDULE
            putExtra(EXTRA_SCHEDULE_ID, scheduleId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCodeFor(scheduleId, isStop = true),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    companion object {
        const val ACTION_START_SCHEDULE = "com.example.scheduling.ACTION_START_SCHEDULE"
        const val ACTION_STOP_SCHEDULE = "com.example.scheduling.ACTION_STOP_SCHEDULE"
        const val EXTRA_SCHEDULE_ID = "extra_schedule_id"

        fun requestCodeFor(scheduleId: String, isStop: Boolean): Int {
            val base = abs(scheduleId.hashCode() % 100_000)
            return if (isStop) base + 200_000 else base + 100_000
        }

        fun isDaySelected(mask: Int, dayOfWeek: DayOfWeek): Boolean {
            val bit = 1 shl (dayOfWeek.value - 1) // Monday=0 .. Sunday=6
            return (mask and bit) != 0
        }

        fun toggleDayBit(mask: Int, dayOfWeek: DayOfWeek): Int {
            val bit = 1 shl (dayOfWeek.value - 1)
            return mask xor bit
        }

        fun isWithinNightHours(settings: AppSettings, nowTime: LocalTime = LocalTime.now()): Boolean {
            if (!settings.nightRestrictionEnabled) return false
            val hour = nowTime.hour
            val start = settings.nightStartHour.coerceIn(0, 23)
            val end = settings.nightEndHour.coerceIn(0, 23)
            return if (start == end) {
                false
            } else if (start < end) {
                hour in start until end
            } else {
                hour >= start || hour < end
            }
        }
    }
}
