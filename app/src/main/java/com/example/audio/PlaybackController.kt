package com.example.audio

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object PlaybackController {
    const val ACTION_PLAY_SEQUENCE = "com.example.audio.ACTION_PLAY_SEQUENCE"
    const val ACTION_PLAY_PREVIEW = "com.example.audio.ACTION_PLAY_PREVIEW"
    const val ACTION_PAUSE = "com.example.audio.ACTION_PAUSE"
    const val ACTION_RESUME = "com.example.audio.ACTION_RESUME"
    const val ACTION_TOGGLE_PLAY_PAUSE = "com.example.audio.ACTION_TOGGLE_PLAY_PAUSE"
    const val ACTION_STOP = "com.example.audio.ACTION_STOP"
    const val ACTION_NEXT = "com.example.audio.ACTION_NEXT"
    const val ACTION_PREVIOUS = "com.example.audio.ACTION_PREVIOUS"
    const val ACTION_SKIP = "com.example.audio.ACTION_SKIP"

    const val EXTRA_SEQUENCE_ID = "extra_sequence_id"
    const val EXTRA_BIRD_PROFILE_ID = "extra_bird_profile_id"
    const val EXTRA_WAS_SCHEDULED = "extra_was_scheduled"
    const val EXTRA_SCHEDULE_ID = "extra_schedule_id"
    const val EXTRA_END_AT_EPOCH_MS = "extra_end_at_epoch_ms"
    const val EXTRA_REPEAT_UNTIL_END = "extra_repeat_until_end"
    const val EXTRA_NEXT_SEQUENCE_ID = "extra_next_sequence_id"
    const val EXTRA_START_ITEM_INDEX = "extra_start_item_index"

    const val EXTRA_PREVIEW_URI = "extra_preview_uri"
    const val EXTRA_PREVIEW_TITLE = "extra_preview_title"
    const val EXTRA_PREVIEW_START_MS = "extra_preview_start_ms"
    const val EXTRA_PREVIEW_END_MS = "extra_preview_end_ms"
    const val EXTRA_PREVIEW_SPEED = "extra_preview_speed"
    const val EXTRA_PREVIEW_PRESERVE_PITCH = "extra_preview_preserve_pitch"
    const val EXTRA_PREVIEW_VOLUME = "extra_preview_volume"
    const val EXTRA_PREVIEW_FADE_IN_MS = "extra_preview_fade_in_ms"
    const val EXTRA_PREVIEW_FADE_OUT_MS = "extra_preview_fade_out_ms"

    private val _state = MutableStateFlow(NowPlayingState())
    val state: StateFlow<NowPlayingState> = _state.asStateFlow()

    internal fun updateState(transform: (NowPlayingState) -> NowPlayingState) {
        _state.value = transform(_state.value)
    }

    internal fun setState(newState: NowPlayingState) {
        _state.value = newState
    }

    fun playSequence(
        context: Context,
        sequenceId: String,
        birdProfileId: String? = null,
        startItemIndex: Int = 0,
        wasScheduled: Boolean = false,
        scheduleId: String? = null,
        endAtEpochMs: Long? = null,
        repeatUntilEnd: Boolean = false,
        nextSequenceId: String? = null
    ) {
        val intent = Intent(context, BirdSongPlaybackService::class.java).apply {
            action = ACTION_PLAY_SEQUENCE
            putExtra(EXTRA_SEQUENCE_ID, sequenceId)
            birdProfileId?.let { putExtra(EXTRA_BIRD_PROFILE_ID, it) }
            putExtra(EXTRA_START_ITEM_INDEX, startItemIndex)
            putExtra(EXTRA_WAS_SCHEDULED, wasScheduled)
            scheduleId?.let { putExtra(EXTRA_SCHEDULE_ID, it) }
            endAtEpochMs?.let { putExtra(EXTRA_END_AT_EPOCH_MS, it) }
            putExtra(EXTRA_REPEAT_UNTIL_END, repeatUntilEnd)
            nextSequenceId?.let { putExtra(EXTRA_NEXT_SEQUENCE_ID, it) }
        }
        ContextCompat.startForegroundService(context, intent)
    }

    fun previewAudio(
        context: Context,
        uri: String,
        title: String,
        startMs: Long = 0L,
        endMs: Long? = null,
        speed: Float = 1.0f,
        preservePitch: Boolean = true,
        volume: Float = 0.8f,
        fadeInMs: Long = 0L,
        fadeOutMs: Long = 0L
    ) {
        val intent = Intent(context, BirdSongPlaybackService::class.java).apply {
            action = ACTION_PLAY_PREVIEW
            putExtra(EXTRA_PREVIEW_URI, uri)
            putExtra(EXTRA_PREVIEW_TITLE, title)
            putExtra(EXTRA_PREVIEW_START_MS, startMs)
            endMs?.let { putExtra(EXTRA_PREVIEW_END_MS, it) }
            putExtra(EXTRA_PREVIEW_SPEED, speed)
            putExtra(EXTRA_PREVIEW_PRESERVE_PITCH, preservePitch)
            putExtra(EXTRA_PREVIEW_VOLUME, volume)
            putExtra(EXTRA_PREVIEW_FADE_IN_MS, fadeInMs)
            putExtra(EXTRA_PREVIEW_FADE_OUT_MS, fadeOutMs)
        }
        ContextCompat.startForegroundService(context, intent)
    }

    fun togglePlayPause(context: Context) {
        sendCommand(context, ACTION_TOGGLE_PLAY_PAUSE)
    }

    fun pause(context: Context) = sendCommand(context, ACTION_PAUSE)
    fun resume(context: Context) = sendCommand(context, ACTION_RESUME)
    fun next(context: Context) = sendCommand(context, ACTION_NEXT)
    fun previous(context: Context) = sendCommand(context, ACTION_PREVIOUS)
    fun skip(context: Context) = sendCommand(context, ACTION_SKIP)

    fun stop(context: Context) {
        if (!_state.value.isActive) return
        sendCommand(context, ACTION_STOP)
    }

    private fun sendCommand(context: Context, actionName: String) {
        val intent = Intent(context, BirdSongPlaybackService::class.java).apply {
            action = actionName
        }
        try {
            context.startService(intent)
        } catch (_: Exception) {
            // Service may not be running
            if (actionName == ACTION_STOP) {
                setState(NowPlayingState())
            }
        }
    }
}
