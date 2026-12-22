package com.example.core.holidays

enum class OccasionCalendarType(val jsonKey: String, val labelFa: String) {
    SOLAR("solar", "شمسی (ثابت)"),
    LUNAR("lunar", "قمری (متغیر)");

    companion object {
        fun fromJson(key: String): OccasionCalendarType =
            entries.firstOrNull { it.jsonKey.equals(key, ignoreCase = true) } ?: SOLAR
    }
}

enum class OccasionCategory(val jsonKey: String, val labelFa: String) {
    OFFICIAL_HOLIDAY("holiday", "تعطیل رسمی"),
    NATIONAL("national", "ملی"),
    RELIGIOUS("religious", "مذهبی"),
    HISTORICAL("historical", "تاریخی"),
    CULTURAL("cultural", "فرهنگی و باستانی"),
    INTERNATIONAL("international", "جهانی");

    companion object {
        fun fromJson(key: String): OccasionCategory =
            entries.firstOrNull { it.jsonKey.equals(key, ignoreCase = true) } ?: CULTURAL
    }
}

data class Occasion(
    val id: String,
    val title: String,
    val month: Int,
    val day: Int,
    val isHoliday: Boolean,
    val calendarType: OccasionCalendarType,
    val category: OccasionCategory,
    val note: String = ""
)

data class OccasionsBundle(
    val version: Int,
    val lastUpdated: String,
    val sourceNote: String,
    val isCustomOverride: Boolean = false,
    val occasions: List<Occasion>
)
