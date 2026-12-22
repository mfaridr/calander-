package com.example.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.calendarDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "persian_calendar_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val DEFAULT_CALENDAR = stringPreferencesKey("default_calendar")
        val USE_PERSIAN_NUMERALS = booleanPreferencesKey("use_persian_numerals")
        val SHOW_GREGORIAN_IN_CELLS = booleanPreferencesKey("show_gregorian_in_cells")
        val SHOW_ISLAMIC_IN_CELLS = booleanPreferencesKey("show_islamic_in_cells")
        val SHOW_HOLIDAYS = booleanPreferencesKey("show_holidays")
        val HIJRI_OFFSET_DAYS = intPreferencesKey("hijri_offset_days")
        val FIRST_DAY_OF_WEEK = stringPreferencesKey("first_day_of_week")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val COLOR_THEME = stringPreferencesKey("color_theme")
        val FONT_SCALE = stringPreferencesKey("font_scale")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    }

    val settingsFlow: Flow<CalendarSettings> = context.calendarDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            CalendarSettings(
                defaultCalendar = CalendarSystemType.fromKey(prefs[Keys.DEFAULT_CALENDAR] ?: "jalali"),
                usePersianNumerals = prefs[Keys.USE_PERSIAN_NUMERALS] ?: true,
                showGregorianInCells = prefs[Keys.SHOW_GREGORIAN_IN_CELLS] ?: true,
                showIslamicInCells = prefs[Keys.SHOW_ISLAMIC_IN_CELLS] ?: false,
                showHolidays = prefs[Keys.SHOW_HOLIDAYS] ?: true,
                hijriOffsetDays = (prefs[Keys.HIJRI_OFFSET_DAYS] ?: 0).coerceIn(-2, 2),
                firstDayOfWeek = FirstDayOfWeek.fromKey(prefs[Keys.FIRST_DAY_OF_WEEK] ?: "saturday"),
                themeMode = AppThemeMode.fromKey(prefs[Keys.THEME_MODE] ?: "system"),
                colorTheme = AppColorTheme.fromKey(prefs[Keys.COLOR_THEME] ?: "turquoise"),
                fontScale = AppFontScale.fromKey(prefs[Keys.FONT_SCALE] ?: "normal"),
                notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true
            )
        }

    suspend fun setDefaultCalendar(type: CalendarSystemType) {
        context.calendarDataStore.edit { it[Keys.DEFAULT_CALENDAR] = type.key }
    }

    suspend fun setUsePersianNumerals(enabled: Boolean) {
        context.calendarDataStore.edit { it[Keys.USE_PERSIAN_NUMERALS] = enabled }
    }

    suspend fun setShowGregorianInCells(enabled: Boolean) {
        context.calendarDataStore.edit { it[Keys.SHOW_GREGORIAN_IN_CELLS] = enabled }
    }

    suspend fun setShowIslamicInCells(enabled: Boolean) {
        context.calendarDataStore.edit { it[Keys.SHOW_ISLAMIC_IN_CELLS] = enabled }
    }

    suspend fun setShowHolidays(enabled: Boolean) {
        context.calendarDataStore.edit { it[Keys.SHOW_HOLIDAYS] = enabled }
    }

    suspend fun setHijriOffsetDays(offset: Int) {
        context.calendarDataStore.edit { it[Keys.HIJRI_OFFSET_DAYS] = offset.coerceIn(-2, 2) }
    }

    suspend fun setFirstDayOfWeek(firstDay: FirstDayOfWeek) {
        context.calendarDataStore.edit { it[Keys.FIRST_DAY_OF_WEEK] = firstDay.key }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.calendarDataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setColorTheme(theme: AppColorTheme) {
        context.calendarDataStore.edit { it[Keys.COLOR_THEME] = theme.key }
    }

    suspend fun setFontScale(scale: AppFontScale) {
        context.calendarDataStore.edit { it[Keys.FONT_SCALE] = scale.key }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.calendarDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }
}
