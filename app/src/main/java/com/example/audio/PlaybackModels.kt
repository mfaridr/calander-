package com.example.audio

sealed interface PlaybackPhase {
    data object Idle : PlaybackPhase
    data object Preparing : PlaybackPhase
    data object Playing : PlaybackPhase
    data object Paused : PlaybackPhase
    data object Silence : PlaybackPhase
    data class Error(val message: String) : PlaybackPhase
}

data class NowPlayingState(
    val phase: PlaybackPhase = PlaybackPhase.Idle,
    val isPreviewMode: Boolean = false,
    val sequenceId: String? = null,
    val sequenceName: String = "",
    val birdProfileId: String? = null,
    val birdProfileName: String? = null,
    val currentItemIndex: Int = 0,
    val totalItems: Int = 0,
    val currentTitle: String = "",
    val currentUri: String = "",
    val nextItemTitle: String? = null,
    val currentRepetition: Int = 1,
    val totalRepetitions: Int? = 1, // null = indefinite or max duration
    val isIndefinite: Boolean = false,
    val currentSpeed: Float = 1.0f,
    val preservePitch: Boolean = true,
    val currentVolume: Float = 1.0f,
    val isMuted: Boolean = false,
    val itemElapsedMs: Long = 0L,
    val itemDurationMs: Long = 0L,
    val sessionElapsedMs: Long = 0L,
    val sessionEstimatedTotalMs: Long = 0L,
    val estimatedEndTimeMs: Long? = null,
    val silenceRemainingMs: Long = 0L,
    val silenceTotalMs: Long = 0L,
    val wasScheduled: Boolean = false,
    val scheduledStopAtMs: Long? = null,
    val errorMessage: String? = null
) {
    val isActive: Boolean
        get() = phase is PlaybackPhase.Playing ||
            phase is PlaybackPhase.Paused ||
            phase is PlaybackPhase.Silence ||
            phase is PlaybackPhase.Preparing

    val isPlayingOrSilence: Boolean
        get() = phase is PlaybackPhase.Playing || phase is PlaybackPhase.Silence

    val sessionRemainingMs: Long
        get() = (sessionEstimatedTotalMs - sessionElapsedMs).coerceAtLeast(0L)
}
