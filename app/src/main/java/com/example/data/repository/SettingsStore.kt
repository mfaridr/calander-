package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.birdSongDataStore: DataStore<Preferences> by preferencesDataStore(name = "bird_song_settings")

class SettingsStore(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_VOLUME = floatPreferencesKey("default_volume")
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        val DEFAULT_PRESERVE_PITCH = booleanPreferencesKey("default_preserve_pitch")
        val DEFAULT_REPEAT_COUNT = intPreferencesKey("default_repeat_count")
        val DEFAULT_SILENCE_MS = longPreferencesKey("default_silence_ms")
        val DEFAULT_FADE_IN_MS = longPreferencesKey("default_fade_in_ms")
        val DEFAULT_FADE_OUT_MS = longPreferencesKey("default_fade_out_ms")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val NOTIFY_ON_SCHEDULE_START = booleanPreferencesKey("notify_on_schedule_start")
        val MAX_SESSION_MINUTES = intPreferencesKey("max_session_minutes")
        val DAILY_LIMIT_MINUTES = intPreferencesKey("daily_limit_minutes")
        val HIGH_VOLUME_THRESHOLD = floatPreferencesKey("high_volume_threshold")
        val NIGHT_RESTRICTION_ENABLED = booleanPreferencesKey("night_restriction_enabled")
        val NIGHT_START_HOUR = intPreferencesKey("night_start_hour")
        val NIGHT_END_HOUR = intPreferencesKey("night_end_hour")
        val WELFARE_NOTICE_ACK = booleanPreferencesKey("welfare_notice_ack")
    }

    val settingsFlow: Flow<AppSettings> = context.birdSongDataStore.data.map { prefs ->
        AppSettings(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            defaultVolume = (prefs[Keys.DEFAULT_VOLUME] ?: 0.7f).coerceIn(0f, 1f),
            defaultSpeed = (prefs[Keys.DEFAULT_SPEED] ?: 1.0f).coerceIn(0.5f, 1.5f),
            defaultPreservePitch = prefs[Keys.DEFAULT_PRESERVE_PITCH] ?: true,
            defaultRepeatCount = (prefs[Keys.DEFAULT_REPEAT_COUNT] ?: 1).coerceIn(1, 50),
            defaultSilenceMs = (prefs[Keys.DEFAULT_SILENCE_MS] ?: 2_000L).coerceIn(0L, 600_000L),
            defaultFadeInMs = (prefs[Keys.DEFAULT_FADE_IN_MS] ?: 300L).coerceIn(0L, 10_000L),
            defaultFadeOutMs = (prefs[Keys.DEFAULT_FADE_OUT_MS] ?: 300L).coerceIn(0L, 10_000L),
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            notifyOnScheduleStart = prefs[Keys.NOTIFY_ON_SCHEDULE_START] ?: true,
            maxSessionDurationMinutes = (prefs[Keys.MAX_SESSION_MINUTES] ?: 60).coerceIn(5, 480),
            dailyPlaybackLimitMinutes = (prefs[Keys.DAILY_LIMIT_MINUTES] ?: 120).coerceIn(10, 720),
            highVolumeWarningThreshold = (prefs[Keys.HIGH_VOLUME_THRESHOLD] ?: 0.8f).coerceIn(0.3f, 1.0f),
            nightRestrictionEnabled = prefs[Keys.NIGHT_RESTRICTION_ENABLED] ?: true,
            nightStartHour = (prefs[Keys.NIGHT_START_HOUR] ?: 21).coerceIn(0, 23),
            nightEndHour = (prefs[Keys.NIGHT_END_HOUR] ?: 6).coerceIn(0, 23),
            welfareNoticeAcknowledged = prefs[Keys.WELFARE_NOTICE_ACK] ?: false
        )
    }

    suspend fun currentSettings(): AppSettings = settingsFlow.first()

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        val updated = transform(currentSettings())
        save(updated)
    }

    suspend fun save(settings: AppSettings) {
        context.birdSongDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = settings.language.code
            prefs[Keys.THEME_MODE] = settings.themeMode.key
            prefs[Keys.DEFAULT_VOLUME] = settings.defaultVolume.coerceIn(0f, 1f)
            prefs[Keys.DEFAULT_SPEED] = settings.defaultSpeed.coerceIn(0.5f, 1.5f)
            prefs[Keys.DEFAULT_PRESERVE_PITCH] = settings.defaultPreservePitch
            prefs[Keys.DEFAULT_REPEAT_COUNT] = settings.defaultRepeatCount.coerceIn(1, 50)
            prefs[Keys.DEFAULT_SILENCE_MS] = settings.defaultSilenceMs.coerceIn(0L, 600_000L)
            prefs[Keys.DEFAULT_FADE_IN_MS] = settings.defaultFadeInMs.coerceIn(0L, 10_000L)
            prefs[Keys.DEFAULT_FADE_OUT_MS] = settings.defaultFadeOutMs.coerceIn(0L, 10_000L)
            prefs[Keys.NOTIFICATIONS_ENABLED] = settings.notificationsEnabled
            prefs[Keys.NOTIFY_ON_SCHEDULE_START] = settings.notifyOnScheduleStart
            prefs[Keys.MAX_SESSION_MINUTES] = settings.maxSessionDurationMinutes.coerceIn(5, 480)
            prefs[Keys.DAILY_LIMIT_MINUTES] = settings.dailyPlaybackLimitMinutes.coerceIn(10, 720)
            prefs[Keys.HIGH_VOLUME_THRESHOLD] = settings.highVolumeWarningThreshold.coerceIn(0.3f, 1.0f)
            prefs[Keys.NIGHT_RESTRICTION_ENABLED] = settings.nightRestrictionEnabled
            prefs[Keys.NIGHT_START_HOUR] = settings.nightStartHour.coerceIn(0, 23)
            prefs[Keys.NIGHT_END_HOUR] = settings.nightEndHour.coerceIn(0, 23)
            prefs[Keys.WELFARE_NOTICE_ACK] = settings.welfareNoticeAcknowledged
        }
    }
}
