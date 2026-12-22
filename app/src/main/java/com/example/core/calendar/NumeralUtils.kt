package com.example.core.calendar

import java.util.Locale

object NumeralUtils {
    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    fun toPersianDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '0'..'9' -> sb.append(persianDigits[ch - '0'])
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toLatinDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '۰'..'۹' -> sb.append(('0' + (ch - '۰')))
                in '٠'..'٩' -> sb.append(('0' + (ch - '٠')))
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatInt(value: Int, usePersianNumerals: Boolean): String {
        val raw = value.toString()
        return if (usePersianNumerals) toPersianDigits(raw) else raw
    }

    fun formatTwoDigits(value: Int, usePersianNumerals: Boolean): String {
        val raw = String.format(Locale.US, "%02d", value)
        return if (usePersianNumerals) toPersianDigits(raw) else raw
    }

    fun formatJalaliShort(date: JalaliDate, usePersianNumerals: Boolean): String {
        val raw = String.format(Locale.US, "%04d/%02d/%02d", date.year, date.month, date.day)
        return if (usePersianNumerals) toPersianDigits(raw) else raw
    }

    fun formatJalaliFull(date: JalaliDate, usePersianNumerals: Boolean): String {
        val d = formatInt(date.day, usePersianNumerals)
        val y = formatInt(date.year, usePersianNumerals)
        return "${date.weekdayName()}، $d ${date.monthName()} $y"
    }

    fun formatJalaliMedium(date: JalaliDate, usePersianNumerals: Boolean): String {
        val d = formatInt(date.day, usePersianNumerals)
        val y = formatInt(date.year, usePersianNumerals)
        return "$d ${date.monthName()} $y"
    }

    fun formatGregorianShort(date: GregorianDate, usePersianNumerals: Boolean): String {
        val raw = String.format(Locale.US, "%04d-%02d-%02d", date.year, date.month, date.day)
        return if (usePersianNumerals) toPersianDigits(raw) else raw
    }

    fun formatGregorianMedium(date: GregorianDate, usePersianNumerals: Boolean): String {
        val d = formatInt(date.day, usePersianNumerals)
        val y = formatInt(date.year, usePersianNumerals)
        return "$d ${date.monthNamePersian()} $y"
    }

    fun formatIslamicMedium(date: IslamicDate, usePersianNumerals: Boolean): String {
        val d = formatInt(date.day, usePersianNumerals)
        val y = formatInt(date.year, usePersianNumerals)
        return "$d ${date.monthName()} $y"
    }

    fun formatTime(hour: Int, minute: Int, usePersianNumerals: Boolean): String {
        val raw = String.format(Locale.US, "%02d:%02d", hour, minute)
        return if (usePersianNumerals) toPersianDigits(raw) else raw
    }

    fun formatClock(hour: Int, minute: Int, second: Int, usePersianNumerals: Boolean): String {
        val raw = String.format(Locale.US, "%02d:%02d:%02d", hour, minute, second)
        return if (usePersianNumerals) toPersianDigits(raw) else raw
    }

    fun buildShareableDateText(
        jalali: JalaliDate,
        hijriOffsetDays: Int,
        usePersianNumerals: Boolean
    ): String {
        val gregorian = jalali.toGregorian()
        val islamic = jalali.toIslamic(hijriOffsetDays)
        return buildString {
            appendLine(formatJalaliFull(jalali, usePersianNumerals))
            appendLine("هجری شمسی: ${formatJalaliShort(jalali, usePersianNumerals)}")
            appendLine("میلادی: ${formatGregorianMedium(gregorian, usePersianNumerals)} (${formatGregorianShort(gregorian, usePersianNumerals)})")
            append("هجری قمری: ${formatIslamicMedium(islamic, usePersianNumerals)}")
        }
    }
}
