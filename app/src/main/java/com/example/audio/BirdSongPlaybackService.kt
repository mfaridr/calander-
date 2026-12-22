package com.example.audio

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.BirdSongApp
import com.example.MainActivity
import com.example.R
import com.example.data.model.AppSettings
import com.example.data.model.PlaybackHistoryEntity
import com.example.data.model.RepetitionMode
import com.example.data.model.SequenceItemWithAudio
import com.example.data.model.SequenceWithItems
import com.example.data.model.SessionStatus
import com.example.data.model.SilencePlacement
import com.example.data.repository.BirdSongRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

class BirdSongPlaybackService : MediaSessionService() {

    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null
    private var silenceJob: Job? = null

    private var activeSequence: SequenceWithItems? = null
    private var activeSettings: AppSettings = AppSettings()
    private var currentItemIndex: Int = 0
    private var currentRepetition: Int = 1
    private var itemRepeatStartedAtMs: Long = 0L
    private var currentClipStartedAtMs: Long = 0L
    private var currentTargetDurationMs: Long? = null
    private var sessionStartedAtMs: Long = 0L
    private var totalItemsPlayedCount: Int = 0
    private var baseTodayPlayedMs: Long = 0L
    private var birdProfileId: String? = null
    private var birdProfileName: String? = null
    private var birdPreferredVolume: Float? = null
    private var wasScheduled: Boolean = false
    private var scheduledStopAtMs: Long? = null
    private var repeatUntilEnd: Boolean = false
    private var nextSequenceId: String? = null
    private var isPreviewMode: Boolean = false
    private var historyRecorded: Boolean = true
    private var inSilencePhase: Boolean = false
    private var pendingAfterSilenceAction: (() -> Unit)? = null
    private var currentBaseVolume: Float = 1.0f
    private var currentFadeInMs: Long = 0L
    private var currentFadeOutMs: Long = 0L
    private var currentClipEffectiveDurationMs: Long = 0L
    private var isPausedManually: Boolean = false
    private var pausedSilenceRemainingMs: Long = 0L
    private var pausedSilenceTotalMs: Long = 0L

    private val repo get() = (application as BirdSongApp).container.repository
    private val settingsStore get() = (application as BirdSongApp).container.settingsStore

    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val exo = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        exo.addListener(playerListener)
        player = exo

        val sessionActivityIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaSession = MediaSession.Builder(this, exo)
            .setSessionActivity(sessionActivityIntent)
            .build()

        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "BirdSongStudio:PlaybackWakeLock")
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        val action = intent?.action ?: return START_NOT_STICKY
        when (action) {
            PlaybackController.ACTION_PLAY_SEQUENCE -> {
                val seqId = intent.getStringExtra(PlaybackController.EXTRA_SEQUENCE_ID) ?: return START_NOT_STICKY
                val profileId = intent.getStringExtra(PlaybackController.EXTRA_BIRD_PROFILE_ID)
                val startIdx = intent.getIntExtra(PlaybackController.EXTRA_START_ITEM_INDEX, 0)
                val scheduled = intent.getBooleanExtra(PlaybackController.EXTRA_WAS_SCHEDULED, false)
                val endAt = if (intent.hasExtra(PlaybackController.EXTRA_END_AT_EPOCH_MS)) {
                    intent.getLongExtra(PlaybackController.EXTRA_END_AT_EPOCH_MS, 0L).takeIf { it > 0L }
                } else null
                val repeat = intent.getBooleanExtra(PlaybackController.EXTRA_REPEAT_UNTIL_END, false)
                val nextSeq = intent.getStringExtra(PlaybackController.EXTRA_NEXT_SEQUENCE_ID)

                // Immediately promote to foreground to satisfy Android 8+/14+ FGS requirements
                promoteForeground(getString(R.string.notif_playing_default), "", false)

                serviceScope.launch {
                    startSequencePlayback(
                        sequenceId = seqId,
                        profileId = profileId,
                        startIndex = startIdx,
                        scheduled = scheduled,
                        endAtEpochMs = endAt,
                        repeatUntilStop = repeat,
                        chainNextSeqId = nextSeq
                    )
                }
            }

            PlaybackController.ACTION_PLAY_PREVIEW -> {
                val uri = intent.getStringExtra(PlaybackController.EXTRA_PREVIEW_URI) ?: return START_NOT_STICKY
                val title = intent.getStringExtra(PlaybackController.EXTRA_PREVIEW_TITLE).orEmpty()
                val startMs = intent.getLongExtra(PlaybackController.EXTRA_PREVIEW_START_MS, 0L)
                val endMs = if (intent.hasExtra(PlaybackController.EXTRA_PREVIEW_END_MS)) {
                    intent.getLongExtra(PlaybackController.EXTRA_PREVIEW_END_MS, 0L).takeIf { it > startMs }
                } else null
                val speed = intent.getFloatExtra(PlaybackController.EXTRA_PREVIEW_SPEED, 1.0f)
                val preservePitch = intent.getBooleanExtra(PlaybackController.EXTRA_PREVIEW_PRESERVE_PITCH, true)
                val volume = intent.getFloatExtra(PlaybackController.EXTRA_PREVIEW_VOLUME, 0.8f)
                val fadeIn = intent.getLongExtra(PlaybackController.EXTRA_PREVIEW_FADE_IN_MS, 0L)
                val fadeOut = intent.getLongExtra(PlaybackController.EXTRA_PREVIEW_FADE_OUT_MS, 0L)

                promoteForeground(title.ifEmpty { getString(R.string.notif_playing_default) }, "", true)
                startPreviewPlayback(uri, title, startMs, endMs, speed, preservePitch, volume, fadeIn, fadeOut)
            }

            PlaybackController.ACTION_TOGGLE_PLAY_PAUSE -> {
                if (inSilencePhase) {
                    if (isPausedManually) resumeSilence() else pausePlayback()
                } else if (player?.isPlaying == true) {
                    pausePlayback()
                } else {
                    resumePlayback()
                }
            }

            PlaybackController.ACTION_PAUSE -> pausePlayback()
            PlaybackController.ACTION_RESUME -> {
                if (inSilencePhase) resumeSilence() else resumePlayback()
            }

            PlaybackController.ACTION_NEXT, PlaybackController.ACTION_SKIP -> skipToNextItem()
            PlaybackController.ACTION_PREVIOUS -> skipToPreviousItem()
            PlaybackController.ACTION_STOP -> stopSession(SessionStatus.STOPPED_BY_USER)
        }
        return START_NOT_STICKY
    }

    private suspend fun startSequencePlayback(
        sequenceId: String,
        profileId: String?,
        startIndex: Int,
        scheduled: Boolean,
        endAtEpochMs: Long?,
        repeatUntilStop: Boolean,
        chainNextSeqId: String?
    ) {
        if (!historyRecorded && !isPreviewMode && activeSequence != null) {
            finalizeHistory(SessionStatus.INTERRUPTED)
        }
        cancelBackgroundJobs()
        isPreviewMode = false
        inSilencePhase = false
        isPausedManually = false

        activeSettings = settingsStore.currentSettings()
        baseTodayPlayedMs = repo.getTodayPlayedMs()

        // Enforce daily welfare limit
        val dailyLimitMs = activeSettings.dailyPlaybackLimitMinutes * 60_000L
        if (dailyLimitMs > 0L && baseTodayPlayedMs >= dailyLimitMs) {
            notifyWelfareLimit(getString(R.string.notif_welfare_limit_reached))
            PlaybackController.setState(
                NowPlayingState(
                    phase = PlaybackPhase.Error(getString(R.string.notif_welfare_limit_reached)),
                    errorMessage = getString(R.string.notif_welfare_limit_reached)
                )
            )
            stopSelfAndForeground()
            return
        }

        val seqWithItems = repo.getSequenceWithItems(sequenceId)
        if (seqWithItems == null || seqWithItems.items.isEmpty()) {
            PlaybackController.setState(
                NowPlayingState(
                    phase = PlaybackPhase.Error("Sequence is empty"),
                    errorMessage = "Sequence is empty"
                )
            )
            stopSelfAndForeground()
            return
        }

        val resolvedProfileId = profileId ?: seqWithItems.sequence.defaultBirdProfileId
        val profile = resolvedProfileId?.let { repo.getBirdProfileById(it) }
        birdProfileId = profile?.id
        birdProfileName = profile?.name
        birdPreferredVolume = profile?.preferredVolume

        activeSequence = seqWithItems
        currentItemIndex = startIndex.coerceIn(0, seqWithItems.items.lastIndex)
        currentRepetition = 1
        sessionStartedAtMs = System.currentTimeMillis()
        totalItemsPlayedCount = 0
        wasScheduled = scheduled
        scheduledStopAtMs = endAtEpochMs
        repeatUntilEnd = repeatUntilStop
        nextSequenceId = chainNextSeqId
        historyRecorded = false

        acquireWakeLock()
        repo.markSequencePlayed(sequenceId)
        startTicker()
        playCurrentItem(resetRepetition = true)
    }

    private fun startPreviewPlayback(
        uriString: String,
        title: String,
        startMs: Long,
        endMs: Long?,
        speed: Float,
        preservePitch: Boolean,
        volume: Float,
        fadeInMs: Long,
        fadeOutMs: Long
    ) {
        if (!historyRecorded && !isPreviewMode && activeSequence != null) {
            finalizeHistory(SessionStatus.INTERRUPTED)
        }
        cancelBackgroundJobs()
        isPreviewMode = true
        historyRecorded = true
        activeSequence = null
        inSilencePhase = false
        isPausedManually = false
        sessionStartedAtMs = System.currentTimeMillis()

        val exo = player ?: return
        val safeSpeed = speed.coerceIn(0.5f, 1.5f)
        val pitch = if (preservePitch) 1.0f else safeSpeed
        exo.playbackParameters = PlaybackParameters(safeSpeed, pitch)

        currentBaseVolume = volume.coerceIn(0f, 1f)
        currentFadeInMs = fadeInMs
        currentFadeOutMs = fadeOutMs
        currentClipStartedAtMs = System.currentTimeMillis()
        currentTargetDurationMs = endMs?.let { (it - startMs).coerceAtLeast(250L) }
        currentClipEffectiveDurationMs = currentTargetDurationMs ?: 0L

        val mediaItemBuilder = MediaItem.Builder()
            .setUri(Uri.parse(uriString))
            .setMediaMetadata(MediaMetadata.Builder().setTitle(title).build())
        if (startMs > 0L || endMs != null) {
            mediaItemBuilder.setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(startMs.coerceAtLeast(0L))
                    .apply { if (endMs != null && endMs > startMs) setEndPositionMs(endMs) }
                    .build()
            )
        }

        exo.volume = if (currentFadeInMs > 0L) 0f else currentBaseVolume
        exo.setMediaItem(mediaItemBuilder.build())
        exo.prepare()
        exo.play()

        PlaybackController.setState(
            NowPlayingState(
                phase = PlaybackPhase.Playing,
                isPreviewMode = true,
                currentTitle = title,
                currentUri = uriString,
                currentItemIndex = 0,
                totalItems = 1,
                currentRepetition = 1,
                totalRepetitions = 1,
                currentSpeed = safeSpeed,
                preservePitch = preservePitch,
                currentVolume = currentBaseVolume,
                itemDurationMs = currentClipEffectiveDurationMs,
                sessionEstimatedTotalMs = currentClipEffectiveDurationMs
            )
        )
        acquireWakeLock()
        startTicker()
        updateNotification()
    }

    private fun playCurrentItem(resetRepetition: Boolean) {
        val seq = activeSequence ?: return
        val items = seq.items
        if (currentItemIndex !in items.indices) {
            handleEndOfSequence()
            return
        }
        val pair = items[currentItemIndex]
        val item = pair.item
        val audio = pair.audio
        val overview = BirdSongRepository.computeSequenceOverview(items)

        if (resetRepetition) {
            currentRepetition = 1
            itemRepeatStartedAtMs = System.currentTimeMillis()
        }

        val nextTitle = items.getOrNull(currentItemIndex + 1)?.let { next ->
            when {
                next.item.isPureSilence -> getString(R.string.notif_silence_interval)
                next.item.labelOverride.isNotBlank() -> next.item.labelOverride
                next.audio != null -> next.audio.displayName
                else -> getString(R.string.notif_silence_interval)
            }
        }

        val title = when {
            item.isPureSilence -> getString(R.string.notif_silence_interval)
            item.labelOverride.isNotBlank() -> item.labelOverride
            audio != null -> audio.displayName
            else -> getString(R.string.notif_silence_interval)
        }

        val repMode = RepetitionMode.fromKey(item.repetitionMode)
        val totalReps = when (repMode) {
            RepetitionMode.ONCE -> 1
            RepetitionMode.COUNT -> item.repeatCount.coerceAtLeast(1)
            RepetitionMode.INDEFINITE, RepetitionMode.MAX_DURATION -> null
        }

        val estEnd = if (scheduledStopAtMs != null) {
            scheduledStopAtMs
        } else if (!overview.hasIndefiniteItem && overview.estimatedDurationMs > 0L) {
            sessionStartedAtMs + overview.estimatedDurationMs
        } else null

        if (item.isPureSilence || audio == null || !repo.isUriReadable(audio.contentUri)) {
            val silenceMs = if (item.isPureSilence) {
                (item.playbackDurationMs ?: 5_000L).coerceAtLeast(500L)
            } else {
                // Gracefully skip missing/unreadable audio with brief pause
                1_500L
            }
            totalItemsPlayedCount++
            PlaybackController.updateState {
                it.copy(
                    phase = PlaybackPhase.Silence,
                    isPreviewMode = false,
                    sequenceId = seq.sequence.id,
                    sequenceName = seq.sequence.name,
                    birdProfileId = birdProfileId,
                    birdProfileName = birdProfileName,
                    currentItemIndex = currentItemIndex,
                    totalItems = items.size,
                    currentTitle = if (item.isPureSilence) title else "$title (unavailable)",
                    currentUri = audio?.contentUri.orEmpty(),
                    nextItemTitle = nextTitle,
                    currentRepetition = currentRepetition,
                    totalRepetitions = totalReps,
                    isIndefinite = repMode == RepetitionMode.INDEFINITE,
                    currentSpeed = item.speed,
                    preservePitch = item.preservePitch,
                    currentVolume = 0f,
                    isMuted = item.isMuted,
                    itemElapsedMs = 0L,
                    itemDurationMs = silenceMs,
                    sessionEstimatedTotalMs = overview.estimatedDurationMs,
                    estimatedEndTimeMs = estEnd,
                    wasScheduled = wasScheduled,
                    scheduledStopAtMs = scheduledStopAtMs,
                    errorMessage = if (!item.isPureSilence && audio != null) "Audio file unavailable" else null
                )
            }
            startSilence(silenceMs) {
                currentItemIndex++
                playCurrentItem(resetRepetition = true)
            }
            return
        }

        // Real audio clip via ExoPlayer
        inSilencePhase = false
        val exo = player ?: return
        val safeSpeed = item.speed.coerceIn(0.5f, 1.5f)
        val pitch = if (item.preservePitch) 1.0f else safeSpeed
        exo.playbackParameters = PlaybackParameters(safeSpeed, pitch)

        val profileVol = birdPreferredVolume ?: 1.0f
        currentBaseVolume = if (item.isMuted) 0f else (item.volume.coerceIn(0f, 1f) * profileVol).coerceIn(0f, 1f)
        currentFadeInMs = item.fadeInMs.coerceIn(0L, 10_000L)
        currentFadeOutMs = item.fadeOutMs.coerceIn(0L, 10_000L)

        val trimStart = item.startMs.coerceAtLeast(0L)
        val trimEnd = item.endMs?.takeIf { it > trimStart }
        val clipDuration = BirdSongRepository.computeEffectiveClipDurationMs(item, audio)
        currentClipEffectiveDurationMs = clipDuration
        currentTargetDurationMs = item.playbackDurationMs?.takeIf { it > 0L }
        currentClipStartedAtMs = System.currentTimeMillis()

        val mediaItemBuilder = MediaItem.Builder()
            .setUri(Uri.parse(audio.contentUri))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(seq.sequence.name)
                    .build()
            )
        if (trimStart > 0L || trimEnd != null) {
            mediaItemBuilder.setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(trimStart)
                    .apply { if (trimEnd != null) setEndPositionMs(trimEnd) }
                    .build()
            )
        }

        exo.volume = if (currentFadeInMs > 0L && currentBaseVolume > 0f) 0f else currentBaseVolume
        exo.setMediaItem(mediaItemBuilder.build())
        exo.prepare()
        exo.play()
        totalItemsPlayedCount++

        PlaybackController.setState(
            NowPlayingState(
                phase = PlaybackPhase.Playing,
                isPreviewMode = false,
                sequenceId = seq.sequence.id,
                sequenceName = seq.sequence.name,
                birdProfileId = birdProfileId,
                birdProfileName = birdProfileName,
                currentItemIndex = currentItemIndex,
                totalItems = items.size,
                currentTitle = title,
                currentUri = audio.contentUri,
                nextItemTitle = nextTitle,
                currentRepetition = currentRepetition,
                totalRepetitions = totalReps,
                isIndefinite = repMode == RepetitionMode.INDEFINITE,
                currentSpeed = safeSpeed,
                preservePitch = item.preservePitch,
                currentVolume = currentBaseVolume,
                isMuted = item.isMuted,
                itemElapsedMs = 0L,
                itemDurationMs = clipDuration,
                sessionElapsedMs = (System.currentTimeMillis() - sessionStartedAtMs).coerceAtLeast(0L),
                sessionEstimatedTotalMs = overview.estimatedDurationMs,
                estimatedEndTimeMs = estEnd,
                wasScheduled = wasScheduled,
                scheduledStopAtMs = scheduledStopAtMs
            )
        )
        updateNotification()
    }

    private fun handleClipFinished() {
        if (isPreviewMode) {
            stopSelfAndForeground()
            PlaybackController.setState(NowPlayingState())
            return
        }
        val seq = activeSequence ?: return
        val pair = seq.items.getOrNull(currentItemIndex) ?: run {
            handleEndOfSequence()
            return
        }
        val item = pair.item
        val repMode = RepetitionMode.fromKey(item.repetitionMode)
        val placement = SilencePlacement.fromKey(item.silencePlacement)
        val now = System.currentTimeMillis()

        val shouldRepeat = when (repMode) {
            RepetitionMode.ONCE -> false
            RepetitionMode.COUNT -> currentRepetition < item.repeatCount.coerceAtLeast(1)
            RepetitionMode.INDEFINITE -> true
            RepetitionMode.MAX_DURATION -> {
                val maxMs = (item.maxRepeatDurationMs ?: 60_000L).coerceAtLeast(1_000L)
                (now - itemRepeatStartedAtMs) < maxMs
            }
        }

        if (shouldRepeat) {
            val proceedRepeat: () -> Unit = {
                currentRepetition++
                playCurrentItem(resetRepetition = false)
            }
            if (item.silenceAfterMs > 0L && placement == SilencePlacement.AFTER_EACH_REPETITION) {
                startSilence(item.silenceAfterMs, proceedRepeat)
            } else {
                proceedRepeat()
            }
        } else {
            val proceedNext: () -> Unit = {
                currentItemIndex++
                playCurrentItem(resetRepetition = true)
            }
            if (item.silenceAfterMs > 0L) {
                startSilence(item.silenceAfterMs, proceedNext)
            } else {
                proceedNext()
            }
        }
    }

    private fun handleEndOfSequence() {
        val now = System.currentTimeMillis()
        if (repeatUntilEnd && scheduledStopAtMs != null && now < scheduledStopAtMs!!) {
            currentItemIndex = 0
            currentRepetition = 1
            playCurrentItem(resetRepetition = true)
            return
        }
        val chainId = nextSequenceId
        if (!chainId.isNullOrBlank()) {
            nextSequenceId = null
            finalizeHistory(SessionStatus.COMPLETED)
            serviceScope.launch {
                startSequencePlayback(
                    sequenceId = chainId,
                    profileId = birdProfileId,
                    startIndex = 0,
                    scheduled = wasScheduled,
                    endAtEpochMs = scheduledStopAtMs,
                    repeatUntilStop = false,
                    chainNextSeqId = null
                )
            }
            return
        }
        stopSession(SessionStatus.COMPLETED)
    }

    private fun startSilence(durationMs: Long, onDone: () -> Unit) {
        player?.pause()
        silenceJob?.cancel()
        inSilencePhase = true
        pendingAfterSilenceAction = onDone
        pausedSilenceTotalMs = durationMs
        pausedSilenceRemainingMs = durationMs
        PlaybackController.updateState {
            it.copy(
                phase = PlaybackPhase.Silence,
                silenceRemainingMs = durationMs,
                silenceTotalMs = durationMs,
                itemElapsedMs = 0L
            )
        }
        updateNotification()
        silenceJob = serviceScope.launch {
            var remaining = durationMs
            while (remaining > 0L && isActive) {
                val step = minOf(200L, remaining)
                delay(step)
                remaining -= step
                pausedSilenceRemainingMs = remaining
                PlaybackController.updateState {
                    it.copy(
                        silenceRemainingMs = remaining.coerceAtLeast(0L),
                        sessionElapsedMs = (System.currentTimeMillis() - sessionStartedAtMs).coerceAtLeast(0L)
                    )
                }
            }
            inSilencePhase = false
            pendingAfterSilenceAction = null
            if (isActive) onDone()
        }
    }

    private fun resumeSilence() {
        val next = pendingAfterSilenceAction ?: return
        isPausedManually = false
        startSilence(pausedSilenceRemainingMs.coerceAtLeast(200L), next)
    }

    private fun pausePlayback() {
        isPausedManually = true
        if (inSilencePhase) {
            silenceJob?.cancel()
        } else {
            player?.pause()
        }
        PlaybackController.updateState { it.copy(phase = PlaybackPhase.Paused) }
        updateNotification()
    }

    private fun resumePlayback() {
        isPausedManually = false
        player?.play()
        PlaybackController.updateState { it.copy(phase = PlaybackPhase.Playing) }
        updateNotification()
    }

    private fun skipToNextItem() {
        if (isPreviewMode) {
            stopSession(SessionStatus.STOPPED_BY_USER)
            return
        }
        silenceJob?.cancel()
        inSilencePhase = false
        pendingAfterSilenceAction = null
        currentItemIndex++
        playCurrentItem(resetRepetition = true)
    }

    private fun skipToPreviousItem() {
        if (isPreviewMode) {
            player?.seekTo(0L)
            return
        }
        silenceJob?.cancel()
        inSilencePhase = false
        pendingAfterSilenceAction = null
        currentItemIndex = (currentItemIndex - 1).coerceAtLeast(0)
        playCurrentItem(resetRepetition = true)
    }

    private fun stopSession(status: SessionStatus) {
        cancelBackgroundJobs()
        player?.stop()
        player?.clearMediaItems()
        if (!isPreviewMode && !historyRecorded && activeSequence != null) {
            finalizeHistory(status)
        }
        activeSequence = null
        inSilencePhase = false
        isPausedManually = false
        pendingAfterSilenceAction = null
        PlaybackController.setState(NowPlayingState())
        releaseWakeLock()
        stopSelfAndForeground()
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = serviceScope.launch {
            while (isActive) {
                delay(150L)
                val now = System.currentTimeMillis()
                val sessionElapsed = (now - sessionStartedAtMs).coerceAtLeast(0L)

                if (!isPreviewMode) {
                    // Check scheduled stop time
                    val stopAt = scheduledStopAtMs
                    if (stopAt != null && now >= stopAt) {
                        stopSession(SessionStatus.COMPLETED)
                        return@launch
                    }
                    // Check animal welfare limits
                    val maxSessionMs = activeSettings.maxSessionDurationMinutes * 60_000L
                    if (maxSessionMs > 0L && sessionElapsed >= maxSessionMs) {
                        notifyWelfareLimit(getString(R.string.notif_welfare_limit_reached))
                        stopSession(SessionStatus.STOPPED_BY_LIMIT)
                        return@launch
                    }
                    val dailyLimitMs = activeSettings.dailyPlaybackLimitMinutes * 60_000L
                    if (dailyLimitMs > 0L && (baseTodayPlayedMs + sessionElapsed) >= dailyLimitMs) {
                        notifyWelfareLimit(getString(R.string.notif_welfare_limit_reached))
                        stopSession(SessionStatus.STOPPED_BY_LIMIT)
                        return@launch
                    }
                }

                if (!inSilencePhase && !isPausedManually) {
                    val exo = player ?: continue
                    if (exo.isPlaying) {
                        val posMs = exo.currentPosition.coerceAtLeast(0L)
                        val durMs = exo.duration.takeIf { it > 0L && it != C.TIME_UNSET }
                            ?: currentClipEffectiveDurationMs
                        val speed = exo.playbackParameters.speed.coerceAtLeast(0.5f)

                        // Enforce explicit playback duration limit if configured
                        val targetDur = currentTargetDurationMs
                        if (targetDur != null && posMs >= targetDur) {
                            handleClipFinished()
                            continue
                        }

                        // Apply smooth fade-in / fade-out envelope
                        val realRemainingMs = if (durMs > posMs) ((durMs - posMs) / speed).toLong() else Long.MAX_VALUE
                        val realElapsedMs = (posMs / speed).toLong()
                        val factorIn = if (currentFadeInMs > 0L && realElapsedMs < currentFadeInMs) {
                            (realElapsedMs.toFloat() / currentFadeInMs).coerceIn(0f, 1f)
                        } else 1f
                        val factorOut = if (currentFadeOutMs > 0L && realRemainingMs < currentFadeOutMs) {
                            (realRemainingMs.toFloat() / currentFadeOutMs).coerceIn(0f, 1f)
                        } else 1f
                        exo.volume = (currentBaseVolume * minOf(factorIn, factorOut)).coerceIn(0f, 1f)

                        PlaybackController.updateState {
                            it.copy(
                                itemElapsedMs = posMs,
                                itemDurationMs = if (durMs > 0L) durMs else it.itemDurationMs,
                                sessionElapsedMs = sessionElapsed
                            )
                        }
                    }
                }
            }
        }
    }

    private fun finalizeHistory(status: SessionStatus) {
        val seq = activeSequence ?: return
        historyRecorded = true
        val endMs = System.currentTimeMillis()
        val entry = PlaybackHistoryEntity(
            id = UUID.randomUUID().toString(),
            sequenceId = seq.sequence.id,
            sequenceName = seq.sequence.name,
            birdProfileId = birdProfileId,
            birdProfileName = birdProfileName,
            startTimeMs = sessionStartedAtMs,
            endTimeMs = endMs,
            totalDurationMs = (endMs - sessionStartedAtMs).coerceAtLeast(0L),
            status = status.key,
            itemsPlayedCount = totalItemsPlayedCount,
            totalPlannedItems = seq.items.size,
            wasScheduled = wasScheduled
        )
        CoroutineScope(Dispatchers.IO).launch {
            repo.recordHistory(entry)
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED && !inSilencePhase) {
                handleClipFinished()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            if (isPreviewMode) {
                PlaybackController.setState(
                    NowPlayingState(
                        phase = PlaybackPhase.Error(error.localizedMessage ?: "Playback error"),
                        errorMessage = error.localizedMessage ?: "Playback error"
                    )
                )
                stopSelfAndForeground()
            } else {
                // Gracefully skip corrupt/missing items inside a sequence
                skipToNextItem()
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (!inSilencePhase && !isPausedManually && PlaybackController.state.value.isActive) {
                PlaybackController.updateState {
                    it.copy(phase = if (isPlaying) PlaybackPhase.Playing else PlaybackPhase.Paused)
                }
                updateNotification()
            }
        }
    }

    private fun promoteForeground(title: String, subtitle: String, isPreview: Boolean) {
        val notif = buildNotification(title, subtitle, isPlaying = true, isPreview = isPreview)
        startForeground(NOTIFICATION_ID, notif)
    }

    private fun updateNotification() {
        val s = PlaybackController.state.value
        val title = if (s.phase is PlaybackPhase.Silence) {
            getString(R.string.notif_silence_interval)
        } else {
            s.currentTitle.ifEmpty { getString(R.string.notif_playing_default) }
        }
        val subtitle = if (s.isPreviewMode) {
            "Preview"
        } else {
            buildString {
                if (s.sequenceName.isNotEmpty()) append(s.sequenceName)
                if (s.totalItems > 0) {
                    if (isNotEmpty()) append(" • ")
                    append("${s.currentItemIndex + 1}/${s.totalItems}")
                }
            }
        }
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(title, subtitle, s.isPlayingOrSilence, s.isPreviewMode))
    }

    private fun buildNotification(
        title: String,
        subtitle: String,
        isPlaying: Boolean,
        isPreview: Boolean
    ): Notification {
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        fun actionPending(action: String, reqCode: Int): PendingIntent =
            PendingIntent.getService(
                this,
                reqCode,
                Intent(this, BirdSongPlaybackService::class.java).setAction(action),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

        val builder = NotificationCompat.Builder(this, BirdSongApp.CHANNEL_PLAYBACK)
            .setSmallIcon(R.drawable.ic_stat_bird_song)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setContentIntent(contentIntent)
            .setOngoing(isPlaying)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

        if (!isPreview) {
            builder.addAction(
                android.R.drawable.ic_media_previous,
                getString(R.string.notif_action_prev),
                actionPending(PlaybackController.ACTION_PREVIOUS, 101)
            )
        }
        builder.addAction(
            if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
            getString(if (isPlaying) R.string.notif_action_pause else R.string.notif_action_play),
            actionPending(PlaybackController.ACTION_TOGGLE_PLAY_PAUSE, 102)
        )
        if (!isPreview) {
            builder.addAction(
                android.R.drawable.ic_media_next,
                getString(R.string.notif_action_next),
                actionPending(PlaybackController.ACTION_NEXT, 103)
            )
        }
        builder.addAction(
            android.R.drawable.ic_menu_close_clear_cancel,
            getString(R.string.notif_action_stop),
            actionPending(PlaybackController.ACTION_STOP, 104)
        )
        return builder.build()
    }

    private fun notifyWelfareLimit(text: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notif = NotificationCompat.Builder(this, BirdSongApp.CHANNEL_SCHEDULES)
            .setSmallIcon(R.drawable.ic_stat_bird_song)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(text)
            .setAutoCancel(true)
            .build()
        nm.notify(WELFARE_NOTIFICATION_ID, notif)
    }

    private fun acquireWakeLock() {
        try {
            if (wakeLock?.isHeld == false) {
                wakeLock?.acquire(4 * 60 * 60 * 1000L) // safety cap 4h
            }
        } catch (_: Exception) {
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {
        }
    }

    private fun cancelBackgroundJobs() {
        tickerJob?.cancel()
        tickerJob = null
        silenceJob?.cancel()
        silenceJob = null
    }

    private fun stopSelfAndForeground() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        cancelBackgroundJobs()
        if (!isPreviewMode && !historyRecorded && activeSequence != null) {
            finalizeHistory(SessionStatus.INTERRUPTED)
        }
        releaseWakeLock()
        mediaSession?.release()
        mediaSession = null
        player?.removeListener(playerListener)
        player?.release()
        player = null
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val NOTIFICATION_ID = 2001
        private const val WELFARE_NOTIFICATION_ID = 2002
    }
}
