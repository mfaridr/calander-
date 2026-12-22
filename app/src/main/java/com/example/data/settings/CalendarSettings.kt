package com.example.data.settings

enum class CalendarSystemType(val key: String, val labelFa: String) {
    JALALI("jalali", "هجری شمسی (جلالی)"),
    GREGORIAN("gregorian", "میلادی"),
    ISLAMIC("islamic", "هجری قمری");

    companion object {
        fun fromKey(key: String): CalendarSystemType =
            entries.firstOrNull { it.key == key } ?: JALALI
    }
}

enum class AppThemeMode(val key: String, val labelFa: String) {
    SYSTEM("system", "مطابق با سیستم"),
    LIGHT("light", "حالت روشن"),
    DARK("dark", "حالت تاریک");

    companion object {
        fun fromKey(key: String): AppThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class AppColorTheme(val key: String, val labelFa: String) {
    TURQUOISE("turquoise", "فیروزه‌ای"),
    POMEGRANATE("pomegranate", "اناری"),
    CYPRESS("cypress", "سرو"),
    LAPIS("lapis", "لاجوردی");

    companion object {
        fun fromKey(key: String): AppColorTheme =
            entries.firstOrNull { it.key == key } ?: TURQUOISE
    }
}

enum class AppFontScale(val key: String, val labelFa: String, val multiplier: Float) {
    SMALL("small", "کوچک", 0.90f),
    NORMAL("normal", "متوسط (پیشنهادی)", 1.00f),
    LARGE("large", "بزرگ", 1.12f),
    EXTRA_LARGE("xl", "خیلی بزرگ", 1.24f);

    companion object {
        fun fromKey(key: String): AppFontScale =
            entries.firstOrNull { it.key == key } ?: NORMAL
    }
}

enum class FirstDayOfWeek(val key: String, val persianWeekdayIndex: Int, val labelFa: String) {
    SATURDAY("saturday", 0, "شنبه (پیش‌فرض ایران)"),
    SUNDAY("sunday", 1, "یکشنبه"),
    MONDAY("monday", 2, "دوشنبه");

    companion object {
        fun fromKey(key: String): FirstDayOfWeek =
            entries.firstOrNull { it.key == key } ?: SATURDAY
    }
}

data class CalendarSettings(
    val defaultCalendar: CalendarSystemType = CalendarSystemType.JALALI,
    val usePersianNumerals: Boolean = true,
    val showGregorianInCells: Boolean = true,
    val showIslamicInCells: Boolean = false,
    val showHolidays: Boolean = true,
    val hijriOffsetDays: Int = 0, // -2..+2
    val firstDayOfWeek: FirstDayOfWeek = FirstDayOfWeek.SATURDAY,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val colorTheme: AppColorTheme = AppColorTheme.TURQUOISE,
    val fontScale: AppFontScale = AppFontScale.NORMAL,
    val notificationsEnabled: Boolean = true
)
