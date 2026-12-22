package com.example.data.model

enum class AppLanguage(val code: String) {
    ENGLISH("en"),
    PERSIAN("fa");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

enum class ThemeMode(val key: String) {
    LIGHT("light"),
    DARK("dark"),
    SYSTEM("system");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class CategoryGroup(val key: String) {
    MAIN_SONG("main_song"),
    CALLS("calls"),
    OTHER("other");

    companion object {
        fun fromKey(key: String?): CategoryGroup =
            entries.firstOrNull { it.key == key } ?: OTHER
    }
}

enum class RepetitionMode(val key: String) {
    ONCE("once"),
    COUNT("count"),
    INDEFINITE("indefinite"),
    MAX_DURATION("max_duration");

    companion object {
        fun fromKey(key: String?): RepetitionMode =
            entries.firstOrNull { it.key == key } ?: ONCE
    }
}

enum class SilencePlacement(val key: String) {
    AFTER_ITEM("after_item"),
    AFTER_EACH_REPETITION("after_each_repetition");

    companion object {
        fun fromKey(key: String?): SilencePlacement =
            entries.firstOrNull { it.key == key } ?: AFTER_ITEM
    }
}

enum class ScheduleRepeatType(val key: String) {
    ONE_TIME("one_time"),
    DAILY("daily"),
    WEEKLY("weekly"),
    CUSTOM("custom");

    companion object {
        fun fromKey(key: String?): ScheduleRepeatType =
            entries.firstOrNull { it.key == key } ?: DAILY
    }
}

enum class ScheduleEndMode(val key: String) {
    WHEN_SEQUENCE_FINISHES("when_sequence_finishes"),
    AT_FIXED_TIME("at_fixed_time"),
    AFTER_DURATION("after_duration");

    companion object {
        fun fromKey(key: String?): ScheduleEndMode =
            entries.firstOrNull { it.key == key } ?: AT_FIXED_TIME
    }
}

enum class SessionStatus(val key: String) {
    COMPLETED("completed"),
    INTERRUPTED("interrupted"),
    STOPPED_BY_USER("stopped_by_user"),
    STOPPED_BY_LIMIT("stopped_by_limit"),
    SKIPPED_NIGHT_HOURS("skipped_night_hours"),
    ERROR("error");

    companion object {
        fun fromKey(key: String?): SessionStatus =
            entries.firstOrNull { it.key == key } ?: COMPLETED
    }
}

enum class AudioSortOrder {
    NAME_ASC,
    NAME_DESC,
    DATE_NEWEST,
    DATE_OLDEST,
    DURATION_DESC
}

enum class BackupMode {
    METADATA_ONLY,
    COMPLETE_WITH_AUDIO
}
