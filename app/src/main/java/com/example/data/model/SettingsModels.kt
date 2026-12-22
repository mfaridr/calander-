package com.example.data.model

data class AppSettings(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val defaultVolume: Float = 0.7f,
    val defaultSpeed: Float = 1.0f,
    val defaultPreservePitch: Boolean = true,
    val defaultRepeatCount: Int = 1,
    val defaultSilenceMs: Long = 2_000L,
    val defaultFadeInMs: Long = 300L,
    val defaultFadeOutMs: Long = 300L,
    val notificationsEnabled: Boolean = true,
    val notifyOnScheduleStart: Boolean = true,
    // Animal welfare safeguards
    val maxSessionDurationMinutes: Int = 60,
    val dailyPlaybackLimitMinutes: Int = 120,
    val highVolumeWarningThreshold: Float = 0.8f,
    val nightRestrictionEnabled: Boolean = true,
    val nightStartHour: Int = 21,
    val nightEndHour: Int = 6,
    val welfareNoticeAcknowledged: Boolean = false
)
