package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.core.calendar.JalaliDate

enum class RecurrenceType(val key: String, val labelFa: String) {
    NONE("none", "بدون تکرار"),
    DAILY("daily", "روزانه"),
    WEEKLY("weekly", "هفتگی"),
    MONTHLY("monthly", "ماهانه"),
    YEARLY("yearly", "سالانه");

    companion object {
        fun fromKey(key: String): RecurrenceType =
            entries.firstOrNull { it.key == key } ?: NONE
    }
}

enum class EventEntryType(val key: String, val labelFa: String) {
    EVENT("event", "رویداد"),
    NOTE("note", "یادداشت"),
    REMINDER("reminder", "یادآور");

    companion object {
        fun fromKey(key: String): EventEntryType =
            entries.firstOrNull { it.key == key } ?: EVENT
    }
}

@Entity(tableName = "personal_events")
data class PersonalEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val description: String = "",
    val jalaliYear: Int,
    val jalaliMonth: Int,
    val jalaliDay: Int,
    val startHour: Int = 9,
    val startMinute: Int = 0,
    val endHour: Int = 10,
    val endMinute: Int = 0,
    val isAllDay: Boolean = false,
    val reminderEnabled: Boolean = false,
    val reminderMinutesBefore: Int = 15,
    val recurrence: String = RecurrenceType.NONE.key,
    val entryType: String = EventEntryType.EVENT.key,
    val colorIndex: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toJalaliDate(): JalaliDate = JalaliDate(jalaliYear, jalaliMonth, jalaliDay)

    fun recurrenceType(): RecurrenceType = RecurrenceType.fromKey(recurrence)

    fun eventEntryType(): EventEntryType = EventEntryType.fromKey(entryType)

    fun dateSortKey(): Int = jalaliYear * 10000 + jalaliMonth * 100 + jalaliDay
}
