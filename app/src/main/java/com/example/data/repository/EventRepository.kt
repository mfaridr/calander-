package com.example.data.repository

import com.example.core.calendar.JalaliDate
import com.example.core.calendar.PersianCalendarMath
import com.example.data.db.PersonalEventDao
import com.example.data.db.PersonalEventEntity
import com.example.data.db.RecurrenceType
import kotlinx.coroutines.flow.Flow

class EventRepository(private val dao: PersonalEventDao) {

    val allEvents: Flow<List<PersonalEventEntity>> = dao.getAllEvents()

    fun searchEvents(query: String): Flow<List<PersonalEventEntity>> = dao.searchEvents(query)

    suspend fun getEventById(id: Long): PersonalEventEntity? = dao.getEventById(id)

    suspend fun getEventsWithRemindersOnce(): List<PersonalEventEntity> =
        dao.getEventsWithRemindersOnce()

    suspend fun saveEvent(event: PersonalEventEntity): Long {
        val now = System.currentTimeMillis()
        return if (event.id == 0L) {
            dao.insertEvent(event.copy(createdAtMillis = now, updatedAtMillis = now))
        } else {
            dao.updateEvent(event.copy(updatedAtMillis = now))
            event.id
        }
    }

    suspend fun deleteEvent(event: PersonalEventEntity) = dao.deleteEvent(event)

    suspend fun deleteEventById(id: Long) = dao.deleteEventById(id)

    companion object {
        /**
         * Determines whether [event] occurs on [targetDate], taking into account
         * its recurrence rule (none, daily, weekly, monthly, yearly) and safe
         * Jalali month-length clamping (e.g., 30 Esfand in leap years -> 29 Esfand in common years).
         */
        fun occursOnDate(event: PersonalEventEntity, targetDate: JalaliDate): Boolean {
            val baseDate = event.toJalaliDate()
            if (targetDate < baseDate) return false
            if (targetDate == baseDate) return true

            return when (event.recurrenceType()) {
                RecurrenceType.NONE -> false
                RecurrenceType.DAILY -> true
                RecurrenceType.WEEKLY -> {
                    val diffDays = targetDate.toJulianDay() - baseDate.toJulianDay()
                    diffDays >= 0 && diffDays % 7 == 0
                }
                RecurrenceType.MONTHLY -> {
                    val maxDay = targetDate.monthLength()
                    val expectedDay = baseDate.day.coerceAtMost(maxDay)
                    targetDate.day == expectedDay
                }
                RecurrenceType.YEARLY -> {
                    if (targetDate.month != baseDate.month) return false
                    val maxDay = targetDate.monthLength()
                    val expectedDay = baseDate.day.coerceAtMost(maxDay)
                    targetDate.day == expectedDay
                }
            }
        }

        /**
         * Computes the next occurrence date on or after [fromDate] for [event],
         * or null if the event is non-recurring and already in the past.
         */
        fun nextOccurrenceOnOrAfter(
            event: PersonalEventEntity,
            fromDate: JalaliDate
        ): JalaliDate? {
            val base = event.toJalaliDate()
            if (base >= fromDate) return base

            return when (event.recurrenceType()) {
                RecurrenceType.NONE -> null
                RecurrenceType.DAILY -> fromDate
                RecurrenceType.WEEKLY -> {
                    val diff = fromDate.toJulianDay() - base.toJulianDay()
                    val rem = diff % 7
                    val add = if (rem == 0) 0 else 7 - rem
                    fromDate.plusDays(add)
                }
                RecurrenceType.MONTHLY -> {
                    val candidateDay = base.day.coerceAtMost(fromDate.monthLength())
                    val thisMonth = JalaliDate(fromDate.year, fromDate.month, candidateDay)
                    if (thisMonth >= fromDate) {
                        thisMonth
                    } else {
                        val nextMonthBase = fromDate.plusMonths(1)
                        JalaliDate(
                            nextMonthBase.year,
                            nextMonthBase.month,
                            base.day.coerceAtMost(nextMonthBase.monthLength())
                        )
                    }
                }
                RecurrenceType.YEARLY -> {
                    val thisYearMax = PersianCalendarMath.jalaliMonthLength(fromDate.year, base.month)
                    val thisYear = JalaliDate(fromDate.year, base.month, base.day.coerceAtMost(thisYearMax))
                    if (thisYear >= fromDate) {
                        thisYear
                    } else {
                        val ny = fromDate.year + 1
                        val nyMax = PersianCalendarMath.jalaliMonthLength(ny, base.month)
                        JalaliDate(ny, base.month, base.day.coerceAtMost(nyMax))
                    }
                }
            }
        }
    }
}
