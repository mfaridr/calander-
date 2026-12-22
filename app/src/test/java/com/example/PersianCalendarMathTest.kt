package com.example

import com.example.core.calendar.GregorianDate
import com.example.core.calendar.JalaliDate
import com.example.core.calendar.NumeralUtils
import com.example.core.calendar.PersianCalendarMath
import com.example.data.db.PersonalEventEntity
import com.example.data.db.RecurrenceType
import com.example.data.repository.EventRepository
import com.example.notifications.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PersianCalendarMathTest {

    @Test
    fun knownDates_gregorianToJalaliAndBack() {
        val pairs = listOf(
            GregorianDate(2021, 3, 20) to JalaliDate(1399, 12, 30), // 1399 leap
            GregorianDate(2021, 3, 21) to JalaliDate(1400, 1, 1),
            GregorianDate(2024, 3, 19) to JalaliDate(1402, 12, 29),
            GregorianDate(2024, 3, 20) to JalaliDate(1403, 1, 1),   // 2024 Gregorian leap
            GregorianDate(2025, 3, 20) to JalaliDate(1403, 12, 30), // 1403 Jalali leap!
            GregorianDate(2025, 3, 21) to JalaliDate(1404, 1, 1),
            GregorianDate(2026, 3, 20) to JalaliDate(1404, 12, 29), // 1404 common
            GregorianDate(2026, 3, 21) to JalaliDate(1405, 1, 1),
            GregorianDate(2026, 12, 21) to JalaliDate(1405, 9, 30), // Yalda night
            GregorianDate(2026, 12, 22) to JalaliDate(1405, 10, 1), // First of Dey
            GregorianDate(2030, 3, 20) to JalaliDate(1408, 12, 30), // 1408 leap!
            GregorianDate(2030, 3, 21) to JalaliDate(1409, 1, 1)
        )

        for ((greg, expectedJalali) in pairs) {
            assertEquals("Gregorian->Jalali mismatch for $greg", expectedJalali, greg.toJalali())
            assertEquals("Jalali->Gregorian mismatch for $expectedJalali", greg, expectedJalali.toGregorian())
        }
    }

    @Test
    fun leapYears_esfandLengthsAreExact() {
        val leapYears = listOf(1375, 1379, 1383, 1387, 1391, 1395, 1399, 1403, 1408, 1412)
        val commonYears = listOf(1396, 1397, 1398, 1400, 1401, 1402, 1404, 1405, 1406, 1407, 1409)

        for (y in leapYears) {
            assertTrue("Expected $y to be leap", PersianCalendarMath.isLeapJalaliYear(y))
            assertEquals("Expected 30 Esfand in $y", 30, PersianCalendarMath.jalaliMonthLength(y, 12))
        }
        for (y in commonYears) {
            assertFalse("Expected $y to be common", PersianCalendarMath.isLeapJalaliYear(y))
            assertEquals("Expected 29 Esfand in $y", 29, PersianCalendarMath.jalaliMonthLength(y, 12))
        }
    }

    @Test
    fun esfandToFarvardinTransition_roundTripsCleanly() {
        // Leap year 1403: 1403/12/29 -> 1403/12/30 -> 1404/01/01
        assertEquals(JalaliDate(1403, 12, 30), JalaliDate(1403, 12, 29).plusDays(1))
        assertEquals(JalaliDate(1404, 1, 1), JalaliDate(1403, 12, 30).plusDays(1))
        assertEquals(JalaliDate(1403, 12, 30), JalaliDate(1404, 1, 1).plusDays(-1))

        // Common year 1404: 1404/12/29 -> 1405/01/01
        assertEquals(JalaliDate(1405, 1, 1), JalaliDate(1404, 12, 29).plusDays(1))
        assertEquals(JalaliDate(1404, 12, 29), JalaliDate(1405, 1, 1).plusDays(-1))
    }

    @Test
    fun fullCenturyDailyRoundTrip_zeroDrift() {
        val startJdn = PersianCalendarMath.jalaliToJulianDay(1350, 1, 1)
        val endJdn = PersianCalendarMath.jalaliToJulianDay(1450, 12, 29)
        for (jdn in startJdn..endJdn) {
            val j = PersianCalendarMath.julianDayToJalali(jdn)
            assertEquals("JDN round-trip failed for $j", jdn, j.toJulianDay())
            val g = PersianCalendarMath.julianDayToGregorian(jdn)
            assertEquals("Gregorian round-trip failed for $g", j, g.toJalali())
        }
    }

    @Test
    fun weekdaysAndFridays_areAccurate() {
        // 2026-12-21 is Monday (دوشنبه -> index 2)
        assertEquals(2, GregorianDate(2026, 12, 21).toJalali().persianDayOfWeek())
        // 2026-12-25 is Friday (جمعه -> index 6)
        assertTrue(GregorianDate(2026, 12, 25).toJalali().isFriday())
        // 2026-12-26 is Saturday (شنبه -> index 0)
        assertEquals(0, GregorianDate(2026, 12, 26).toJalali().persianDayOfWeek())
    }

    @Test
    fun islamicConversion_roundTripsWithOffset() {
        val date = JalaliDate(1405, 9, 30)
        for (offset in -2..2) {
            val isl = date.toIslamic(offset)
            val back = isl.toJalali(offset)
            assertEquals("Islamic round-trip mismatch with offset=$offset", date, back)
        }

        val startJdn = PersianCalendarMath.jalaliToJulianDay(1350, 1, 1)
        val endJdn = PersianCalendarMath.jalaliToJulianDay(1450, 12, 29)
        for (jdn in startJdn..endJdn) {
            val isl = PersianCalendarMath.julianDayToIslamic(jdn)
            val backJdn = PersianCalendarMath.islamicToJulianDay(isl.year, isl.month, isl.day)
            assertEquals("Islamic JDN round-trip failed for $isl", jdn, backJdn)
        }
    }

    @Test
    fun recurrence_clampsLeapYearEsfand30ToEsfand29InCommonYears() {
        val event = PersonalEventEntity(
            id = 1L,
            title = "سالگرد پایان سال",
            jalaliYear = 1403,
            jalaliMonth = 12,
            jalaliDay = 30,
            recurrence = RecurrenceType.YEARLY.key
        )
        assertTrue(EventRepository.occursOnDate(event, JalaliDate(1403, 12, 30)))
        assertTrue(EventRepository.occursOnDate(event, JalaliDate(1404, 12, 29)))
        assertFalse(EventRepository.occursOnDate(event, JalaliDate(1404, 12, 28)))
        assertTrue(EventRepository.occursOnDate(event, JalaliDate(1408, 12, 30)))
    }

    @Test
    fun reminderNextTrigger_findsFutureOccurrenceForRecurringEvent() {
        val event = PersonalEventEntity(
            id = 7L,
            title = "یادآور روزانه",
            jalaliYear = 1405,
            jalaliMonth = 1,
            jalaliDay = 1,
            startHour = 10,
            startMinute = 30,
            reminderEnabled = true,
            reminderMinutesBefore = 15,
            recurrence = RecurrenceType.DAILY.key
        )
        val now = System.currentTimeMillis()
        val trigger = ReminderScheduler.computeNextTriggerMillis(event, now)
        assertNotNull(trigger)
        assertTrue(trigger!! > now)
    }

    @Test
    fun persianNumerals_convertProperly() {
        assertEquals("۱۴۰۵/۰۹/۳۰", NumeralUtils.formatJalaliShort(JalaliDate(1405, 9, 30), true))
        assertEquals("1405/09/30", NumeralUtils.formatJalaliShort(JalaliDate(1405, 9, 30), false))
        assertEquals("1405", NumeralUtils.toLatinDigits("۱۴۰۵"))
    }
}
