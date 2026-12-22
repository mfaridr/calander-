package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BirdSongApp
import com.example.audio.NowPlayingState
import com.example.audio.PlaybackController
import com.example.backup.BackupResult
import com.example.backup.BackupSummary
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.AudioItemEntity
import com.example.data.model.BackupMode
import com.example.data.model.BirdProfileEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.PlaybackHistoryEntity
import com.example.data.model.ScheduleEntity
import com.example.data.model.SequenceEntity
import com.example.data.model.SequenceItemEntity
import com.example.data.model.SequenceWithItems
import com.example.data.model.SpeciesEntity
import com.example.data.model.ThemeMode
import com.example.data.repository.BirdSongRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BirdSongViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as BirdSongApp
    val repository: BirdSongRepository = app.container.repository
    private val settingsStore = app.container.settingsStore
    val scheduler = app.container.scheduler
    private val backupManager = app.container.backupManager

    val settings: StateFlow<AppSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val categories: StateFlow<List<CategoryEntity>> = repository.categories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val audioItems: StateFlow<List<AudioItemEntity>> = repository.audioItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sequences: StateFlow<List<SequenceEntity>> = repository.sequences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentSequences: StateFlow<List<SequenceEntity>> = repository.recentSequences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSequenceItems: StateFlow<List<SequenceItemEntity>> = repository.allSequenceItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val speciesList: StateFlow<List<SpeciesEntity>> = repository.species
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val birdProfiles: StateFlow<List<BirdProfileEntity>> = repository.birdProfiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val schedules: StateFlow<List<ScheduleEntity>> = repository.schedules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<PlaybackHistoryEntity>> = repository.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayPlayedMs: StateFlow<Long> = repository.observeTodayPlayedMs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val nowPlaying: StateFlow<NowPlayingState> = PlaybackController.state

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessages = _toastMessages.asSharedFlow()

    fun emitMessage(message: String) {
        _toastMessages.tryEmit(message)
    }

    fun observeSequenceWithItems(sequenceId: String): Flow<SequenceWithItems?> =
        repository.observeSequenceWithItems(sequenceId)

    // ---- Audio Library ----
    fun importAudioUris(uris: List<Uri>, onDone: (Int) -> Unit = {}) {
        viewModelScope.launch {
            val imported = repository.importAudioUris(uris)
            onDone(imported.size)
        }
    }

    fun reimportAudioFile(existingId: String, newUri: Uri, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val ok = repository.reimportAudioFile(existingId, newUri)
            onDone(ok)
        }
    }

    fun verifyFiles() {
        viewModelScope.launch { repository.verifyAudioAccessibility() }
    }

    fun updateAudioItem(item: AudioItemEntity) {
        viewModelScope.launch { repository.updateAudioItem(item) }
    }

    fun toggleFavorite(item: AudioItemEntity) {
        viewModelScope.launch { repository.toggleFavorite(item) }
    }

    fun removeAudioEntry(id: String) {
        viewModelScope.launch { repository.removeAudioEntry(id) }
    }

    fun saveCategory(category: CategoryEntity) {
        viewModelScope.launch { repository.saveCategory(category) }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch { repository.deleteCategory(category) }
    }

    // ---- Sequences ----
    fun createSequence(
        name: String,
        description: String = "",
        birdProfileId: String? = null,
        onCreated: (SequenceEntity) -> Unit = {}
    ) {
        viewModelScope.launch {
            val seq = repository.createSequence(name, description, birdProfileId)
            onCreated(seq)
        }
    }

    fun updateSequence(sequence: SequenceEntity) {
        viewModelScope.launch { repository.updateSequence(sequence) }
    }

    fun duplicateSequence(sourceId: String, copySuffix: String) {
        viewModelScope.launch { repository.duplicateSequence(sourceId, copySuffix) }
    }

    fun deleteSequence(id: String) {
        viewModelScope.launch {
            if (nowPlaying.value.sequenceId == id) {
                PlaybackController.stop(app)
            }
            repository.deleteSequence(id)
        }
    }

    fun addAudioToSequence(sequenceId: String, audio: AudioItemEntity) {
        val s = settings.value
        viewModelScope.launch {
            repository.addAudioToSequence(
                sequenceId = sequenceId,
                audio = audio,
                defaultSpeed = s.defaultSpeed,
                defaultPreservePitch = s.defaultPreservePitch,
                defaultRepeatCount = s.defaultRepeatCount,
                defaultSilenceMs = s.defaultSilenceMs,
                defaultVolume = s.defaultVolume,
                defaultFadeInMs = s.defaultFadeInMs,
                defaultFadeOutMs = s.defaultFadeOutMs
            )
        }
    }

    fun addSilenceToSequence(sequenceId: String, durationMs: Long) {
        viewModelScope.launch { repository.addSilenceToSequence(sequenceId, durationMs) }
    }

    fun saveSequenceItem(item: SequenceItemEntity) {
        viewModelScope.launch { repository.saveSequenceItem(item) }
    }

    fun duplicateSequenceItem(item: SequenceItemEntity) {
        viewModelScope.launch { repository.duplicateSequenceItem(item) }
    }

    fun removeSequenceItem(sequenceId: String, itemId: String) {
        viewModelScope.launch { repository.removeSequenceItem(sequenceId, itemId) }
    }

    fun reorderSequenceItems(sequenceId: String, orderedIds: List<String>) {
        viewModelScope.launch { repository.reorderSequenceItems(sequenceId, orderedIds) }
    }

    // ---- Playback ----
    fun playSequence(sequenceId: String, birdProfileId: String? = null, startIndex: Int = 0) {
        PlaybackController.playSequence(app, sequenceId, birdProfileId, startIndex)
    }

    fun previewAudio(
        uri: String,
        title: String,
        startMs: Long = 0L,
        endMs: Long? = null,
        speed: Float = settings.value.defaultSpeed,
        preservePitch: Boolean = settings.value.defaultPreservePitch,
        volume: Float = settings.value.defaultVolume,
        fadeInMs: Long = settings.value.defaultFadeInMs,
        fadeOutMs: Long = settings.value.defaultFadeOutMs
    ) {
        PlaybackController.previewAudio(
            app, uri, title, startMs, endMs, speed, preservePitch, volume, fadeInMs, fadeOutMs
        )
    }

    fun togglePlayPause() = PlaybackController.togglePlayPause(app)
    fun nextItem() = PlaybackController.next(app)
    fun previousItem() = PlaybackController.previous(app)
    fun skipItem() = PlaybackController.skip(app)
    fun stopPlayback() = PlaybackController.stop(app)

    // ---- Scheduler ----
    fun saveSchedule(schedule: ScheduleEntity) {
        viewModelScope.launch {
            repository.saveSchedule(schedule)
            if (schedule.isEnabled) {
                scheduler.scheduleSession(schedule)
            } else {
                scheduler.cancelSchedule(schedule.id)
            }
        }
    }

    fun toggleScheduleEnabled(schedule: ScheduleEntity, enabled: Boolean) {
        viewModelScope.launch {
            repository.setScheduleEnabled(schedule.id, enabled)
            val updated = schedule.copy(isEnabled = enabled)
            if (enabled) {
                scheduler.scheduleSession(updated)
            } else {
                scheduler.cancelSchedule(schedule.id)
            }
        }
    }

    fun deleteSchedule(id: String) {
        viewModelScope.launch {
            scheduler.cancelSchedule(id)
            repository.deleteSchedule(id)
        }
    }

    fun runScheduleNow(schedule: ScheduleEntity) {
        val stopAt = scheduler.computeStopEpochMs(schedule, System.currentTimeMillis())
        PlaybackController.playSequence(
            context = app,
            sequenceId = schedule.sequenceId,
            birdProfileId = schedule.birdProfileId,
            wasScheduled = true,
            scheduleId = schedule.id,
            endAtEpochMs = stopAt,
            repeatUntilEnd = schedule.repeatUntilEnd,
            nextSequenceId = schedule.nextSequenceId
        )
    }

    fun nextTriggerFor(schedule: ScheduleEntity): Long? {
        if (!schedule.isEnabled) return null
        return scheduler.computeNextTriggerMs(schedule, System.currentTimeMillis())
    }

    // ---- Bird Profiles & Species ----
    fun saveBirdProfile(profile: BirdProfileEntity) {
        viewModelScope.launch { repository.saveBirdProfile(profile) }
    }

    fun deleteBirdProfile(id: String) {
        viewModelScope.launch { repository.deleteBirdProfile(id) }
    }

    fun addSpecies(name: String) {
        viewModelScope.launch { repository.addSpecies(name) }
    }

    fun deleteSpecies(species: SpeciesEntity) {
        viewModelScope.launch { repository.deleteSpecies(species) }
    }

    // ---- History ----
    fun deleteHistoryEntry(id: String) {
        viewModelScope.launch { repository.deleteHistoryEntry(id) }
    }

    fun clearHistory() {
        viewModelScope.launch { repository.clearHistory() }
    }

    // ---- Settings ----
    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { settingsStore.update(transform) }
    }

    fun setLanguage(language: AppLanguage) {
        updateSettings { it.copy(language = language) }
    }

    fun setThemeMode(mode: ThemeMode) {
        updateSettings { it.copy(themeMode = mode) }
    }

    fun acknowledgeWelfareNotice() {
        updateSettings { it.copy(welfareNoticeAcknowledged = true) }
    }

    // ---- Backup & Restore ----
    fun exportBackup(targetUri: Uri, mode: BackupMode, onResult: (BackupResult) -> Unit) {
        viewModelScope.launch {
            onResult(backupManager.exportBackup(targetUri, mode))
        }
    }

    fun inspectBackup(sourceUri: Uri, onResult: (BackupSummary?) -> Unit) {
        viewModelScope.launch {
            onResult(backupManager.inspectBackup(sourceUri))
        }
    }

    fun restoreBackup(sourceUri: Uri, replaceExisting: Boolean, onResult: (BackupResult) -> Unit) {
        viewModelScope.launch {
            val result = backupManager.restoreBackup(sourceUri, replaceExisting)
            if (result is BackupResult.ImportSuccess) {
                // Re-arm enabled schedules after restore
                val enabled = repository.getEnabledSchedules()
                enabled.forEach { scheduler.scheduleSession(it) }
            }
            onResult(result)
        }
    }
}
