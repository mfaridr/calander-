package com.example.core.calendar

import java.util.Calendar

/**
 * Accurate astronomical/arithmetical calendar conversion engine.
 *
 * - Solar Hijri (Jalali/Shamsi) conversion implements the widely verified
 *   Kazimierz Borkowski / Behdad Esfahbod (jalaali) break-point algorithm,
 *   accurate for years -61 to 3177 without fixed-offset approximations.
 * - Gregorian <-> Julian Day Number uses exact Fliegel-Van Flandern integer math.
 * - Islamic Hijri uses the standard tabular civil Islamic algorithm with an
 *   optional day offset (-2..+2) to match regional lunar sighting announcements.
 */
object PersianCalendarMath {

    /**
     * Years at which the 33-year leap-year cycle pattern shifts in the
     * Iranian Solar Hijri calendar (Borkowski / Birashk / jalaali breaks table).
     */
    private val JALALI_BREAKS = intArrayOf(
        -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181, 1210,
        1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178
    )

    data class JalCalResult(
        val leap: Int, // 0 means leap year; 1..4 years since last leap
        val gy: Int,   // Gregorian year of the beginning of the Jalali year
        val march: Int // Day of March on which 1 Farvardin falls
    )

    /**
     * Computes the Gregorian year and day in March on which 1 Farvardin falls
     * for Jalali year [jy], as well as leap-year status (`leap == 0` is leap).
     */
    fun jalCal(jy: Int): JalCalResult {
        val bl = JALALI_BREAKS.size
        val gy = jy + 621
        var leapJ = -14
        var jp = JALALI_BREAKS[0]
        var jump = 0

        require(jy >= jp && jy < JALALI_BREAKS[bl - 1]) {
            "Jalali year out of supported range: $jy"
        }

        for (i in 1 until bl) {
            val jm = JALALI_BREAKS[i]
            jump = jm - jp
            if (jy < jm) break
            leapJ += (jump / 33) * 8 + ((jump % 33) / 4)
            jp = jm
        }

        var n = jy - jp
        leapJ += (n / 33) * 8 + ((n % 33) + 3) / 4
        if ((jump % 33) == 4 && jump - n == 4) {
            leapJ += 1
        }

        val leapG = (gy / 4) - (((gy / 100) + 1) * 3) / 4 - 150
        val march = 20 + leapJ - leapG

        if (jump - n < 6) {
            n = n - jump + ((jump + 4) / 33) * 33
        }
        var leap = (((n + 1) % 33) - 1) % 4
        if (leap == -1) leap = 4

        return JalCalResult(leap = leap, gy = gy, march = march)
    }

    /**
     * Exact check for whether Jalali year [jy] has 30 Esfand (366 days).
     * Uses the official jalaali-js leap formula: `jalCal(jy).leap == 0`?
     *
     * Note on jalaali-js: For jy = 1403, jalCal(1403) gives leap = 0 -> leap year!
     * For jy = 1404, leap = 1 -> common year (29 Esfand).
     */
    fun isLeapJalaliYear(jy: Int): Boolean {
        return jalCal(jy).leap == 0
    }

    fun jalaliMonthLength(jy: Int, jm: Int): Int = when {
        jm in 1..6 -> 31
        jm in 7..11 -> 30
        jm == 12 -> if (isLeapJalaliYear(jy)) 30 else 29
        else -> throw IllegalArgumentException("Invalid Jalali month: $jm")
    }

    fun isLeapGregorianYear(gy: Int): Boolean {
        return (gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)
    }

    fun gregorianMonthLength(gy: Int, gm: Int): Int = when (gm) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapGregorianYear(gy)) 29 else 28
        else -> throw IllegalArgumentException("Invalid Gregorian month: $gm")
    }

    /**
     * Standard tabular Islamic leap year check (30-year cycle: years
     * 2, 5, 7, 10, 13, 16, 18, 21, 24, 26, 29 are leap).
     */
    fun isLeapIslamicYear(iy: Int): Boolean {
        return ((11 * iy + 14) % 30) < 11
    }

    fun islamicMonthLength(iy: Int, im: Int): Int = when {
        im !in 1..12 -> throw IllegalArgumentException("Invalid Islamic month: $im")
        im % 2 == 1 -> 30
        im == 12 && isLeapIslamicYear(iy) -> 30
        else -> 29
    }

    /** Converts Gregorian date to Julian Day Number (JDN). */
    fun gregorianToJulianDay(gy: Int, gm: Int, gd: Int): Int {
        var d = ((gy + (gm - 8) / 6 + 100100) * 1461) / 4 +
            (153 * ((gm + 9) % 12) + 2) / 5 +
            gd - 34840408
        d -= (((gy + 100100 + (gm - 8) / 6) / 100) * 3) / 4 - 752
        return d
    }

    fun gregorianToJulianDay(date: GregorianDate): Int =
        gregorianToJulianDay(date.year, date.month, date.day)

    /** Converts Julian Day Number (JDN) to Gregorian date. */
    fun julianDayToGregorian(jdn: Int): GregorianDate {
        var j = 4 * jdn + 139361631
        j += ((((4 * jdn + 183187720) / 146097) * 3) / 4) * 4 - 3908
        val i = ((j % 1461) / 4) * 5 + 308
        val gd = (i % 153) / 5 + 1
        val gm = ((i / 153) % 12) + 1
        val gy = j / 1461 - 100100 + (8 - gm) / 6
        return GregorianDate(gy, gm, gd)
    }

    /** Converts Jalali date to Julian Day Number (JDN). */
    fun jalaliToJulianDay(jy: Int, jm: Int, jd: Int): Int {
        val r = jalCal(jy)
        return gregorianToJulianDay(r.gy, 3, r.march) +
            (jm - 1) * 31 -
            (jm / 7) * (jm - 7) +
            jd - 1
    }

    fun jalaliToJulianDay(date: JalaliDate): Int =
        jalaliToJulianDay(date.year, date.month, date.day)

    /** Converts Julian Day Number (JDN) to Jalali date. */
    fun julianDayToJalali(jdn: Int): JalaliDate {
        val gy = julianDayToGregorian(jdn).year
        var jy = gy - 621
        val r = jalCal(jy)
        val jdn1f = gregorianToJulianDay(gy, 3, r.march)
        var k = jdn - jdn1f

        val jm: Int
        val jd: Int
        if (k >= 0) {
            if (k <= 185) {
                jm = 1 + k / 31
                jd = (k % 31) + 1
                return JalaliDate(jy, jm, jd)
            } else {
                k -= 186
            }
        } else {
            jy -= 1
            k += 179
            if (r.leap == 1) k += 1
        }
        jm = 7 + k / 30
        jd = (k % 30) + 1
        return JalaliDate(jy, jm, jd)
    }

    fun gregorianToJalali(gy: Int, gm: Int, gd: Int): JalaliDate =
        julianDayToJalali(gregorianToJulianDay(gy, gm, gd))

    fun gregorianToJalali(date: GregorianDate): JalaliDate =
        gregorianToJalali(date.year, date.month, date.day)

    fun jalaliToGregorian(jy: Int, jm: Int, jd: Int): GregorianDate =
        julianDayToGregorian(jalaliToJulianDay(jy, jm, jd))

    fun jalaliToGregorian(date: JalaliDate): GregorianDate =
        jalaliToGregorian(date.year, date.month, date.day)

    /**
     * Converts Julian Day Number (JDN) to Islamic Hijri (civil tabular) date.
     * [offsetDays] shifts the lunar date by -2..+2 days for regional moon-sighting alignment.
     */
    fun julianDayToIslamic(jdn: Int, offsetDays: Int = 0): IslamicDate {
        val adjustedJdn = jdn + offsetDays
        val l = adjustedJdn - 1948440 + 10632
        val n = (l - 1) / 10631
        val l2 = l - 10631 * n + 354
        val j = ((10985 - l2) / 5316) * ((50 * l2) / 17719) +
            (l2 / 5670) * ((43 * l2) / 15238)
        val l3 = l2 - ((30 - j) / 15) * ((17719 * j) / 50) -
            (j / 16) * ((15238 * j) / 43) + 29
        val im = (24 * l3) / 709
        val id = l3 - (709 * im) / 24
        val iy = 30 * n + j - 30
        return IslamicDate(iy, im, id)
    }

    /**
     * Converts Islamic Hijri date to Julian Day Number (JDN).
     * [offsetDays] reverses the offset applied in [julianDayToIslamic].
     */
    fun islamicToJulianDay(iy: Int, im: Int, id: Int, offsetDays: Int = 0): Int {
        val jdn = ((11 * iy + 3) / 30) +
            354 * iy +
            30 * im -
            ((im - 1) / 2) +
            id +
            1948440 - 385
        return jdn - offsetDays
    }

    fun gregorianToIslamic(date: GregorianDate, offsetDays: Int = 0): IslamicDate =
        julianDayToIslamic(gregorianToJulianDay(date), offsetDays)

    fun jalaliToIslamic(date: JalaliDate, offsetDays: Int = 0): IslamicDate =
        julianDayToIslamic(jalaliToJulianDay(date), offsetDays)

    fun islamicToGregorian(date: IslamicDate, offsetDays: Int = 0): GregorianDate =
        julianDayToGregorian(islamicToJulianDay(date.year, date.month, date.day, offsetDays))

    fun islamicToJalali(date: IslamicDate, offsetDays: Int = 0): JalaliDate =
        julianDayToJalali(islamicToJulianDay(date.year, date.month, date.day, offsetDays))

    /**
     * Returns Persian weekday index for a Julian Day Number:
     * 0 = Saturday (شنبه), 1 = Sunday, 2 = Monday, 3 = Tuesday,
     * 4 = Wednesday, 5 = Thursday, 6 = Friday (جمعه).
     *
     * JDN 0 was Monday, so (jdn + 2) % 7 maps Saturday -> 0.
     */
    fun persianDayOfWeek(jdn: Int): Int {
        val mod = (jdn + 2) % 7
        return if (mod < 0) mod + 7 else mod
    }

    fun todayGregorian(): GregorianDate {
        val cal = Calendar.getInstance()
        return GregorianDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun todayJalali(): JalaliDate = todayGregorian().toJalali()

    fun isValidJalaliDate(jy: Int, jm: Int, jd: Int): Boolean {
        if (jy < -60 || jy > 3177 || jm !in 1..12) return false
        return jd in 1..jalaliMonthLength(jy, jm)
    }

    fun isValidGregorianDate(gy: Int, gm: Int, gd: Int): Boolean {
        if (gy < 562 || gy > 3799 || gm !in 1..12) return false
        return gd in 1..gregorianMonthLength(gy, gm)
    }

    fun isValidIslamicDate(iy: Int, im: Int, id: Int): Boolean {
        if (iy < 1 || iy > 3100 || im !in 1..12) return false
        return id in 1..islamicMonthLength(iy, im)
    }
}
