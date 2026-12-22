package com.example.data.repository

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.db.AppDatabase
import com.example.data.model.AudioItemEntity
import com.example.data.model.BirdProfileEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryGroup
import com.example.data.model.PlaybackHistoryEntity
import com.example.data.model.RepetitionMode
import com.example.data.model.ScheduleEntity
import com.example.data.model.SequenceEntity
import com.example.data.model.SequenceItemEntity
import com.example.data.model.SequenceItemWithAudio
import com.example.data.model.SequenceOverview
import com.example.data.model.SequenceWithItems
import com.example.data.model.SilencePlacement
import com.example.data.model.SpeciesEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

class BirdSongRepository(
    private val context: Context,
    private val db: AppDatabase
) {
    private val categoryDao = db.categoryDao()
    private val audioDao = db.audioItemDao()
    private val sequenceDao = db.sequenceDao()
    private val speciesDao = db.speciesDao()
    private val profileDao = db.birdProfileDao()
    private val scheduleDao = db.scheduleDao()
    private val historyDao = db.historyDao()

    val categories: Flow<List<CategoryEntity>> = categoryDao.observeAll()
    val audioItems: Flow<List<AudioItemEntity>> = audioDao.observeAll()
    val sequences: Flow<List<SequenceEntity>> = sequenceDao.observeAllSequences()
    val recentSequences: Flow<List<SequenceEntity>> = sequenceDao.observeRecentSequences(5)
    val allSequenceItems: Flow<List<SequenceItemEntity>> = sequenceDao.observeAllItems()
    val species: Flow<List<SpeciesEntity>> = speciesDao.observeAll()
    val birdProfiles: Flow<List<BirdProfileEntity>> = profileDao.observeAll()
    val schedules: Flow<List<ScheduleEntity>> = scheduleDao.observeAll()
    val history: Flow<List<PlaybackHistoryEntity>> = historyDao.observeAll()

    fun observeTodayPlayedMs(): Flow<Long> {
        val startOfDay = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        return historyDao.observePlayedDurationSince(startOfDay)
    }

    suspend fun getTodayPlayedMs(): Long = withContext(Dispatchers.IO) {
        val startOfDay = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        historyDao.getPlayedDurationSince(startOfDay)
    }

    fun observeSequenceWithItems(sequenceId: String): Flow<SequenceWithItems?> =
        combine(
            sequenceDao.observeSequenceById(sequenceId),
            sequenceDao.observeItemsForSequence(sequenceId),
            audioDao.observeAll()
        ) { seq, items, audios ->
            if (seq == null) return@combine null
            val audioMap = audios.associateBy { it.id }
            SequenceWithItems(
                sequence = seq,
                items = items.sortedBy { it.orderIndex }.map { item ->
                    SequenceItemWithAudio(
                        item = item,
                        audio = item.audioItemId?.let { audioMap[it] }
                    )
                }
            )
        }

    suspend fun getSequenceWithItems(sequenceId: String): SequenceWithItems? = withContext(Dispatchers.IO) {
        val seq = sequenceDao.getSequenceById(sequenceId) ?: return@withContext null
        val items = sequenceDao.getItemsForSequence(sequenceId)
        val audioMap = audioDao.getAll().associateBy { it.id }
        SequenceWithItems(
            sequence = seq,
            items = items.sortedBy { it.orderIndex }.map { item ->
                SequenceItemWithAudio(
                    item = item,
                    audio = item.audioItemId?.let { audioMap[it] }
                )
            }
        )
    }

    // ---- Default seeding ----
    suspend fun ensureDefaultsSeeded() = withContext(Dispatchers.IO) {
        if (categoryDao.count() == 0) {
            categoryDao.insertAllIgnore(defaultCategories())
        }
        if (speciesDao.count() == 0) {
            speciesDao.insertAllIgnore(defaultSpecies())
        }
    }

    private fun defaultCategories(): List<CategoryEntity> = listOf(
        // Main song
        CategoryEntity("cat_main_song", "Main song", "آواز اصلی", CategoryGroup.MAIN_SONG.key, true, 1),
        CategoryEntity("cat_complete_song", "Complete song", "آواز کامل", CategoryGroup.MAIN_SONG.key, true, 2),
        CategoryEntity("cat_song_phrases", "Song phrases", "جملات آوازی", CategoryGroup.MAIN_SONG.key, true, 3),
        CategoryEntity("cat_juvenile_song", "Juvenile song", "آواز جوجه", CategoryGroup.MAIN_SONG.key, true, 4),
        // Calls
        CategoryEntity("cat_contact_call", "Contact call", "صدای تماس", CategoryGroup.CALLS.key, true, 1),
        CategoryEntity("cat_flight_call", "Flight call", "صدای پرواز", CategoryGroup.CALLS.key, true, 2),
        CategoryEntity("cat_alarm_call", "Alarm call", "صدای هشدار خطر", CategoryGroup.CALLS.key, true, 3),
        CategoryEntity("cat_warning_call", "Warning call", "صدای اخطار", CategoryGroup.CALLS.key, true, 4),
        CategoryEntity("cat_territorial_call", "Territorial call", "صدای قلمرو", CategoryGroup.CALLS.key, true, 5),
        CategoryEntity("cat_feeding_call", "Feeding call", "صدای تغذیه", CategoryGroup.CALLS.key, true, 6),
        CategoryEntity("cat_other_calls", "Other calls", "سایر صداها", CategoryGroup.CALLS.key, true, 7),
        // Other
        CategoryEntity("cat_silence", "Silence", "سکوت", CategoryGroup.OTHER.key, true, 1),
        CategoryEntity("cat_custom_recording", "Custom recording", "ضبط سفارشی", CategoryGroup.OTHER.key, true, 2),
        CategoryEntity("cat_imported_audio", "Imported audio", "صوت واردشده", CategoryGroup.OTHER.key, true, 3),
        CategoryEntity("cat_other", "Other", "سایر", CategoryGroup.OTHER.key, true, 4)
    )

    private fun defaultSpecies(): List<SpeciesEntity> = listOf(
        SpeciesEntity("sp_canary", "Canary", "قناری", true),
        SpeciesEntity("sp_goldfinch", "European goldfinch", "سهره اروپایی", true),
        SpeciesEntity("sp_nightingale", "European nightingale", "بلبل هزاردستان", true),
        SpeciesEntity("sp_serin", "European serin", "سهره زرد اروپایی", true),
        SpeciesEntity("sp_other", "Other", "سایر", true)
    )

    // ---- Categories ----
    suspend fun saveCategory(category: CategoryEntity) = categoryDao.upsert(category)
    suspend fun deleteCategory(category: CategoryEntity) = categoryDao.delete(category)

    // ---- Species ----
    suspend fun addSpecies(name: String, nameFa: String = "") {
        val trimmed = name.trim()
        if (trimmed.isNotEmpty()) {
            speciesDao.upsert(
                SpeciesEntity(
                    id = UUID.randomUUID().toString(),
                    name = trimmed,
                    nameFa = nameFa.trim().ifEmpty { trimmed },
                    isDefault = false
                )
            )
        }
    }

    suspend fun deleteSpecies(species: SpeciesEntity) = speciesDao.delete(species)

    // ---- Audio Library ----
    suspend fun importAudioUris(
        uris: List<Uri>,
        defaultCategoryId: String = "cat_imported_audio"
    ): List<AudioItemEntity> = withContext(Dispatchers.IO) {
        ensureDefaultsSeeded()
        val imported = mutableListOf<AudioItemEntity>()
        val resolver = context.contentResolver
        for (uri in uris) {
            try {
                takePersistableReadPermission(resolver, uri)
                val meta = extractMetadata(resolver, uri)
                val cleanDisplay = meta.filename
                    .substringBeforeLast('.')
                    .replace('_', ' ')
                    .replace('-', ' ')
                    .trim()
                    .ifEmpty { meta.filename.ifEmpty { "Imported audio" } }
                val entity = AudioItemEntity(
                    id = UUID.randomUUID().toString(),
                    displayName = cleanDisplay,
                    originalFilename = meta.filename.ifEmpty { cleanDisplay },
                    contentUri = uri.toString(),
                    categoryId = defaultCategoryId,
                    durationMs = meta.durationMs,
                    importDate = System.currentTimeMillis(),
                    fileAccessible = true,
                    mimeType = meta.mimeType,
                    fileSizeBytes = meta.sizeBytes
                )
                audioDao.upsert(entity)
                imported += entity
            } catch (_: Exception) {
                // Skip unreadable URIs without crashing batch import
            }
        }
        imported
    }

    suspend fun reimportAudioFile(existingId: String, newUri: Uri): Boolean = withContext(Dispatchers.IO) {
        val existing = audioDao.getById(existingId) ?: return@withContext false
        val resolver = context.contentResolver
        return@withContext try {
            takePersistableReadPermission(resolver, newUri)
            val meta = extractMetadata(resolver, newUri)
            audioDao.update(
                existing.copy(
                    originalFilename = meta.filename.ifEmpty { existing.originalFilename },
                    contentUri = newUri.toString(),
                    durationMs = if (meta.durationMs > 0L) meta.durationMs else existing.durationMs,
                    fileAccessible = true,
                    mimeType = meta.mimeType.ifEmpty { existing.mimeType },
                    fileSizeBytes = if (meta.sizeBytes > 0L) meta.sizeBytes else existing.fileSizeBytes
                )
            )
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun verifyAudioAccessibility() = withContext(Dispatchers.IO) {
        val all = audioDao.getAll()
        for (item in all) {
            val ok = isUriReadable(item.contentUri)
            if (ok != item.fileAccessible) {
                audioDao.setAccessible(item.id, ok)
            }
        }
    }

    fun isUriReadable(uriString: String): Boolean {
        if (uriString.isBlank()) return false
        return try {
            val uri = Uri.parse(uriString)
            if (uri.scheme == "file") {
                val path = uri.path ?: return false
                File(path).exists() && File(path).canRead()
            } else {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun takePersistableReadPermission(resolver: ContentResolver, uri: Uri) {
        try {
            resolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: SecurityException) {
            // Some providers do not grant persistable permissions; transient URI still works for session
        } catch (_: IllegalArgumentException) {
            // Non-document URI
        }
    }

    private data class AudioMeta(
        val filename: String,
        val durationMs: Long,
        val mimeType: String,
        val sizeBytes: Long
    )

    private fun extractMetadata(resolver: ContentResolver, uri: Uri): AudioMeta {
        var name = ""
        var size = 0L
        try {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) name = cursor.getString(nameIdx)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                }
            }
        } catch (_: Exception) {
        }
        val mimeType = try {
            resolver.getType(uri).orEmpty()
        } catch (_: Exception) {
            ""
        }
        var duration = 0L
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            duration = durStr?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
        return AudioMeta(name, duration.coerceAtLeast(0L), mimeType, size.coerceAtLeast(0L))
    }

    suspend fun updateAudioItem(item: AudioItemEntity) = audioDao.update(item)
    suspend fun toggleFavorite(item: AudioItemEntity) = audioDao.setFavorite(item.id, !item.isFavorite)
    // Removes only the Room record; never deletes the original file on device storage.
    suspend fun removeAudioEntry(id: String) = audioDao.deleteById(id)

    // ---- Sequences ----
    suspend fun createSequence(
        name: String,
        description: String = "",
        defaultBirdProfileId: String? = null
    ): SequenceEntity {
        val now = System.currentTimeMillis()
        val seq = SequenceEntity(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            description = description.trim(),
            estimatedDurationMs = 0L,
            createdAt = now,
            updatedAt = now,
            defaultBirdProfileId = defaultBirdProfileId
        )
        sequenceDao.upsertSequence(seq)
        return seq
    }

    suspend fun updateSequence(sequence: SequenceEntity) {
        sequenceDao.upsertSequence(sequence.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun duplicateSequence(sourceId: String, copySuffix: String = "Copy"): SequenceEntity? =
        withContext(Dispatchers.IO) {
            val source = sequenceDao.getSequenceById(sourceId) ?: return@withContext null
            val sourceItems = sequenceDao.getItemsForSequence(sourceId)
            val now = System.currentTimeMillis()
            val newSeqId = UUID.randomUUID().toString()
            val duplicated = source.copy(
                id = newSeqId,
                name = "${source.name} ($copySuffix)",
                createdAt = now,
                updatedAt = now,
                lastPlayedAt = null,
                playCount = 0
            )
            sequenceDao.upsertSequence(duplicated)
            val copiedItems = sourceItems.mapIndexed { idx, item ->
                item.copy(
                    id = UUID.randomUUID().toString(),
                    sequenceId = newSeqId,
                    orderIndex = idx
                )
            }
            if (copiedItems.isNotEmpty()) {
                sequenceDao.upsertItems(copiedItems)
            }
            recomputeSequenceDuration(newSeqId)
            duplicated
        }

    suspend fun deleteSequence(id: String) = sequenceDao.deleteSequenceById(id)

    suspend fun saveSequenceItem(item: SequenceItemEntity) {
        sequenceDao.upsertItem(item)
        recomputeSequenceDuration(item.sequenceId)
    }

    suspend fun addAudioToSequence(
        sequenceId: String,
        audio: AudioItemEntity,
        defaultSpeed: Float,
        defaultPreservePitch: Boolean,
        defaultRepeatCount: Int,
        defaultSilenceMs: Long,
        defaultVolume: Float,
        defaultFadeInMs: Long,
        defaultFadeOutMs: Long
    ) = withContext(Dispatchers.IO) {
        val current = sequenceDao.getItemsForSequence(sequenceId)
        val item = SequenceItemEntity(
            id = UUID.randomUUID().toString(),
            sequenceId = sequenceId,
            audioItemId = audio.id,
            isPureSilence = false,
            orderIndex = current.size,
            startMs = 0L,
            endMs = if (audio.durationMs > 0L) audio.durationMs else null,
            speed = defaultSpeed,
            preservePitch = defaultPreservePitch,
            repetitionMode = if (defaultRepeatCount > 1) RepetitionMode.COUNT.key else RepetitionMode.ONCE.key,
            repeatCount = defaultRepeatCount.coerceAtLeast(1),
            silenceAfterMs = defaultSilenceMs,
            silencePlacement = SilencePlacement.AFTER_ITEM.key,
            volume = defaultVolume,
            fadeInMs = defaultFadeInMs,
            fadeOutMs = defaultFadeOutMs
        )
        sequenceDao.upsertItem(item)
        recomputeSequenceDuration(sequenceId)
    }

    suspend fun addSilenceToSequence(sequenceId: String, durationMs: Long = 5_000L) =
        withContext(Dispatchers.IO) {
            val current = sequenceDao.getItemsForSequence(sequenceId)
            val item = SequenceItemEntity(
                id = UUID.randomUUID().toString(),
                sequenceId = sequenceId,
                audioItemId = null,
                isPureSilence = true,
                orderIndex = current.size,
                playbackDurationMs = durationMs.coerceAtLeast(1_000L),
                silenceAfterMs = 0L
            )
            sequenceDao.upsertItem(item)
            recomputeSequenceDuration(sequenceId)
        }

    suspend fun duplicateSequenceItem(item: SequenceItemEntity) = withContext(Dispatchers.IO) {
        val items = sequenceDao.getItemsForSequence(item.sequenceId).sortedBy { it.orderIndex }.toMutableList()
        val insertIdx = (items.indexOfFirst { it.id == item.id } + 1).coerceAtLeast(items.size)
        val copy = item.copy(id = UUID.randomUUID().toString())
        items.add(insertIdx, copy)
        val reindexed = items.mapIndexed { idx, entry -> entry.copy(orderIndex = idx) }
        sequenceDao.upsertItems(reindexed)
        recomputeSequenceDuration(item.sequenceId)
    }

    suspend fun removeSequenceItem(sequenceId: String, itemId: String) = withContext(Dispatchers.IO) {
        sequenceDao.deleteItemById(itemId)
        val remaining = sequenceDao.getItemsForSequence(sequenceId).sortedBy { it.orderIndex }
        if (remaining.isNotEmpty()) {
            sequenceDao.upsertItems(remaining.mapIndexed { idx, entry -> entry.copy(orderIndex = idx) })
        }
        recomputeSequenceDuration(sequenceId)
    }

    suspend fun reorderSequenceItems(sequenceId: String, orderedIds: List<String>) =
        withContext(Dispatchers.IO) {
            val map = sequenceDao.getItemsForSequence(sequenceId).associateBy { it.id }
            val updated = orderedIds.mapIndexedNotNull { idx, id ->
                map[id]?.copy(orderIndex = idx)
            }
            if (updated.isNotEmpty()) {
                sequenceDao.upsertItems(updated)
                recomputeSequenceDuration(sequenceId)
            }
        }

    suspend fun recomputeSequenceDuration(sequenceId: String) = withContext(Dispatchers.IO) {
        val seqWithItems = getSequenceWithItems(sequenceId) ?: return@withContext
        val overview = computeSequenceOverview(seqWithItems.items)
        sequenceDao.updateEstimatedDuration(
            id = sequenceId,
            durationMs = overview.estimatedDurationMs,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun markSequencePlayed(sequenceId: String) =
        sequenceDao.markPlayed(sequenceId, System.currentTimeMillis())

    // ---- Bird Profiles ----
    suspend fun saveBirdProfile(profile: BirdProfileEntity) = profileDao.upsert(profile)
    suspend fun deleteBirdProfile(id: String) = profileDao.deleteById(id)
    suspend fun getBirdProfileById(id: String): BirdProfileEntity? = profileDao.getById(id)

    // ---- Schedules ----
    suspend fun saveSchedule(schedule: ScheduleEntity) = scheduleDao.upsert(schedule)
    suspend fun setScheduleEnabled(id: String, enabled: Boolean) = scheduleDao.setEnabled(id, enabled)
    suspend fun markScheduleTriggered(id: String) = scheduleDao.markTriggered(id, System.currentTimeMillis())
    suspend fun deleteSchedule(id: String) = scheduleDao.deleteById(id)
    suspend fun getScheduleById(id: String): ScheduleEntity? = scheduleDao.getById(id)
    suspend fun getEnabledSchedules(): List<ScheduleEntity> = scheduleDao.getEnabled()

    // ---- History ----
    suspend fun recordHistory(entry: PlaybackHistoryEntity) = historyDao.insert(entry)
    suspend fun deleteHistoryEntry(id: String) = historyDao.deleteById(id)
    suspend fun clearHistory() = historyDao.clearAll()

    // ---- Backup snapshot helpers ----
    suspend fun getAllCategories() = categoryDao.getAll()
    suspend fun getAllAudioItems() = audioDao.getAll()
    suspend fun getAllSequences() = sequenceDao.getAllSequences()
    suspend fun getAllSequenceItems() = sequenceDao.getAllItems()
    suspend fun getAllSpecies() = speciesDao.getAll()
    suspend fun getAllProfiles() = profileDao.getAll()
    suspend fun getAllSchedules() = scheduleDao.getAll()
    suspend fun getAllHistory() = historyDao.getAll()

    suspend fun restoreSnapshot(
        categories: List<CategoryEntity>,
        species: List<SpeciesEntity>,
        profiles: List<BirdProfileEntity>,
        audioItems: List<AudioItemEntity>,
        sequences: List<SequenceEntity>,
        sequenceItems: List<SequenceItemEntity>,
        schedules: List<ScheduleEntity>,
        history: List<PlaybackHistoryEntity>,
        replaceExisting: Boolean
    ) = withContext(Dispatchers.IO) {
        if (replaceExisting) {
            historyDao.clearAll()
            scheduleDao.clearAll()
            sequenceDao.clearAllSequences()
            audioDao.clearAll()
            profileDao.clearAll()
            speciesDao.clearAll()
            categoryDao.clearAll()
        }
        categoryDao.insertAllIgnore(defaultCategories())
        categories.forEach { categoryDao.upsert(it) }
        speciesDao.insertAllIgnore(defaultSpecies())
        species.forEach { speciesDao.upsert(it) }
        if (profiles.isNotEmpty()) profileDao.upsertAll(profiles)
        if (audioItems.isNotEmpty()) audioDao.upsertAll(audioItems)
        if (sequences.isNotEmpty()) sequenceDao.upsertSequences(sequences)
        if (sequenceItems.isNotEmpty()) sequenceDao.upsertItems(sequenceItems)
        if (schedules.isNotEmpty()) scheduleDao.upsertAll(schedules)
        if (history.isNotEmpty()) historyDao.insertAll(history)
    }

    companion object {
        fun computeEffectiveClipDurationMs(item: SequenceItemEntity, audio: AudioItemEntity?): Long {
            if (item.isPureSilence) {
                return (item.playbackDurationMs ?: 5_000L).coerceAtLeast(500L)
            }
            val rawDuration = audio?.durationMs ?: 0L
            val trimStart = item.startMs.coerceAtLeast(0L)
            val trimEnd = item.endMs?.takeIf { it > trimStart } ?: rawDuration.takeIf { it > trimStart }
            val trimmed = if (trimEnd != null) (trimEnd - trimStart) else rawDuration
            val requested = item.playbackDurationMs?.takeIf { it > 0L }
            val baseMs = when {
                requested != null && trimmed > 0L -> minOf(requested, trimmed)
                requested != null -> requested
                else -> trimmed
            }.coerceAtLeast(0L)
            val speed = item.speed.coerceIn(0.5f, 1.5f)
            return if (baseMs > 0L) (baseMs / speed).toLong() else 0L
        }

        fun computeSequenceOverview(items: List<SequenceItemWithAudio>): SequenceOverview {
            var audioCount = 0
            var silenceEntryCount = 0
            var silenceIntervalCount = 0
            var totalReps = 0
            var hasIndefinite = false
            var totalMs = 0L

            for (pair in items) {
                val item = pair.item
                val clipMs = computeEffectiveClipDurationMs(item, pair.audio)
                if (item.isPureSilence) {
                    silenceEntryCount++
                    totalMs += clipMs
                    if (item.silenceAfterMs > 0L) {
                        silenceIntervalCount++
                        totalMs += item.silenceAfterMs
                    }
                    continue
                }
                audioCount++
                val mode = RepetitionMode.fromKey(item.repetitionMode)
                val placement = SilencePlacement.fromKey(item.silencePlacement)
                when (mode) {
                    RepetitionMode.ONCE -> {
                        totalReps += 1
                        totalMs += clipMs
                        if (item.silenceAfterMs > 0L) {
                            silenceIntervalCount++
                            totalMs += item.silenceAfterMs
                        }
                    }
                    RepetitionMode.COUNT -> {
                        val reps = item.repeatCount.coerceAtLeast(1)
                        totalReps += reps
                        totalMs += clipMs * reps
                        if (item.silenceAfterMs > 0L) {
                            if (placement == SilencePlacement.AFTER_EACH_REPETITION) {
                                silenceIntervalCount += reps
                                totalMs += item.silenceAfterMs * reps
                            } else {
                                silenceIntervalCount += 1
                                totalMs += item.silenceAfterMs
                            }
                        }
                    }
                    RepetitionMode.MAX_DURATION -> {
                        val maxMs = (item.maxRepeatDurationMs ?: 60_000L).coerceAtLeast(1_000L)
                        totalMs += maxMs
                        if (clipMs > 0L) {
                            totalReps += (maxMs / clipMs).toInt().coerceAtLeast(1)
                        }
                        if (item.silenceAfterMs > 0L && placement == SilencePlacement.AFTER_ITEM) {
                            silenceIntervalCount++
                            totalMs += item.silenceAfterMs
                        }
                    }
                    RepetitionMode.INDEFINITE -> {
                        hasIndefinite = true
                        totalMs += clipMs
                        if (item.silenceAfterMs > 0L) {
                            silenceIntervalCount++
                            totalMs += item.silenceAfterMs
                        }
                    }
                }
            }

            return SequenceOverview(
                itemCount = items.size,
                audioItemCount = audioCount,
                silenceEntryCount = silenceEntryCount,
                silenceIntervalCount = silenceIntervalCount,
                totalFiniteRepetitions = if (hasIndefinite) null else totalReps,
                hasIndefiniteItem = hasIndefinite,
                estimatedDurationMs = totalMs
            )
        }
    }
}
