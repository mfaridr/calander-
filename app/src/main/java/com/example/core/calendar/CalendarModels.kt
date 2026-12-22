package com.example.core.calendar

/**
 * Immutable representation of a Persian Solar Hijri (Jalali / Shamsi) date.
 */
data class JalaliDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
) : Comparable<JalaliDate> {
    override fun compareTo(other: JalaliDate): Int =
        compareValuesBy(this, other, { it.year }, { it.month }, { it.day })

    fun toSortKey(): Int = year * 10000 + month * 100 + day

    fun toGregorian(): GregorianDate = PersianCalendarMath.jalaliToGregorian(this)

    fun toIslamic(offsetDays: Int = 0): IslamicDate =
        PersianCalendarMath.jalaliToIslamic(this, offsetDays)

    fun toJulianDay(): Int = PersianCalendarMath.jalaliToJulianDay(this)

    /** 0 = Saturday, 1 = Sunday, ..., 6 = Friday */
    fun persianDayOfWeek(): Int = PersianCalendarMath.persianDayOfWeek(toJulianDay())

    fun isFriday(): Boolean = persianDayOfWeek() == 6

    fun isLeapYear(): Boolean = PersianCalendarMath.isLeapJalaliYear(year)

    fun monthLength(): Int = PersianCalendarMath.jalaliMonthLength(year, month)

    fun dayOfYear(): Int {
        var total = 0
        for (m in 1 until month) {
            total += PersianCalendarMath.jalaliMonthLength(year, m)
        }
        return total + day
    }

    fun daysRemainingInYear(): Int {
        val totalDays = if (isLeapYear()) 366 else 365
        return totalDays - dayOfYear()
    }

    fun seasonName(): String = when (month) {
        in 1..3 -> "بهار"
        in 4..6 -> "تابستان"
        in 7..9 -> "پاییز"
        else -> "زمستان"
    }

    fun plusDays(days: Int): JalaliDate =
        PersianCalendarMath.julianDayToJalali(toJulianDay() + days)

    fun plusMonths(months: Int): JalaliDate {
        val totalMonths = (year * 12) + (month - 1) + months
        val newYear = Math.floorDiv(totalMonths, 12)
        val newMonth = Math.floorMod(totalMonths, 12) + 1
        val maxDay = PersianCalendarMath.jalaliMonthLength(newYear, newMonth)
        return JalaliDate(newYear, newMonth, day.coerceAtMost(maxDay))
    }

    fun plusYears(years: Int): JalaliDate {
        val newYear = year + years
        val maxDay = PersianCalendarMath.jalaliMonthLength(newYear, month)
        return JalaliDate(newYear, month, day.coerceAtMost(maxDay))
    }

    fun monthName(): String = PersianCalendarNames.jalaliMonths[month - 1]

    fun weekdayName(): String = PersianCalendarNames.persianWeekdays[persianDayOfWeek()]
}

/**
 * Immutable representation of a Gregorian calendar date.
 */
data class GregorianDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
) : Comparable<GregorianDate> {
    override fun compareTo(other: GregorianDate): Int =
        compareValuesBy(this, other, { it.year }, { it.month }, { it.day })

    fun toJalali(): JalaliDate = PersianCalendarMath.gregorianToJalali(this)

    fun toIslamic(offsetDays: Int = 0): IslamicDate =
        PersianCalendarMath.gregorianToIslamic(this, offsetDays)

    fun toJulianDay(): Int = PersianCalendarMath.gregorianToJulianDay(this)

    fun isLeapYear(): Boolean = PersianCalendarMath.isLeapGregorianYear(year)

    fun monthLength(): Int = PersianCalendarMath.gregorianMonthLength(year, month)

    fun monthNamePersian(): String = PersianCalendarNames.gregorianMonthsPersian[month - 1]

    fun monthNameEnglish(): String = PersianCalendarNames.gregorianMonthsEnglish[month - 1]
}

/**
 * Immutable representation of an Islamic Hijri (Lunar) date.
 */
data class IslamicDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..30
) : Comparable<IslamicDate> {
    override fun compareTo(other: IslamicDate): Int =
        compareValuesBy(this, other, { it.year }, { it.month }, { it.day })

    fun toJalali(offsetDays: Int = 0): JalaliDate =
        PersianCalendarMath.islamicToJalali(this, offsetDays)

    fun toGregorian(offsetDays: Int = 0): GregorianDate =
        PersianCalendarMath.islamicToGregorian(this, offsetDays)

    fun monthName(): String = PersianCalendarNames.islamicMonths[month - 1]

    fun monthLength(): Int = PersianCalendarMath.islamicMonthLength(year, month)
}

object PersianCalendarNames {
    val jalaliMonths = listOf(
        "فروردین", "اردیبهشت", "خرداد",
        "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر",
        "دی", "بهمن", "اسفند"
    )

    val gregorianMonthsPersian = listOf(
        "ژانویه", "فوریه", "مارس",
        "آوریل", "مه", "ژوئن",
        "ژوئیه", "اوت", "سپتامبر",
        "اکتبر", "نوامبر", "دسامبر"
    )

    val gregorianMonthsEnglish = listOf(
        "January", "February", "March",
        "April", "May", "June",
        "July", "August", "September",
        "October", "November", "December"
    )

    val islamicMonths = listOf(
        "محرم", "صفر", "ربیع‌الاول",
        "ربیع‌الثانی", "جمادی‌الاول", "جمادی‌الثانی",
        "رجب", "شعبان", "رمضان",
        "شوال", "ذی‌قعده", "ذی‌حجه"
    )

    /** Index 0 = Saturday, 6 = Friday */
    val persianWeekdays = listOf(
        "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه"
    )

    /** Short single/double letter headers for compact monthly grid */
    val persianWeekdaysShort = listOf(
        "ش", "ی", "د", "س", "چ", "پ", "ج"
    )

    /** Ancient Iranian month constellation/emblem names for converter insights */
    val jalaliAnimalOrEmblem = listOf(
        "بره (حمل)", "گاو (ثور)", "دوپیکر (جوزا)",
        "خرچنگ (سرطان)", "شیر (اسد)", "خوشه (سنبله)",
        "ترازو (میزان)", "کژدم (عقرب)", "کماندار (قوس)",
        "بزغاله (جدی)", "آبریز (دلو)", "ماهی (حوت)"
    )
}
