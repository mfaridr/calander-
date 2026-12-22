package com.example.backup

import android.content.Context
import android.net.Uri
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
import com.example.data.model.SpeciesEntity
import com.example.data.model.ThemeMode
import com.example.data.repository.BirdSongRepository
import com.example.data.repository.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupSummary(
    val formatVersion: Int,
    val createdAtMs: Long,
    val includesAudio: Boolean,
    val audioCount: Int,
    val sequenceCount: Int,
    val profileCount: Int,
    val scheduleCount: Int,
    val historyCount: Int,
    val categoryCount: Int
)

sealed interface BackupResult {
    data class ExportSuccess(val includedAudioFiles: Int, val mode: BackupMode) : BackupResult
    data class ImportSuccess(val summary: BackupSummary, val restoredAudioFiles: Int) : BackupResult
    data class Failure(val reason: String) : BackupResult
}

class BackupManager(
    private val context: Context,
    private val repository: BirdSongRepository,
    private val settingsStore: SettingsStore
) {
    suspend fun exportBackup(targetUri: Uri, mode: BackupMode): BackupResult = withContext(Dispatchers.IO) {
        try {
            val categories = repository.getAllCategories()
            val species = repository.getAllSpecies()
            val profiles = repository.getAllProfiles()
            val audioItems = repository.getAllAudioItems()
            val sequences = repository.getAllSequences()
            val seqItems = repository.getAllSequenceItems()
            val schedules = repository.getAllSchedules()
            val history = repository.getAllHistory()
            val settings = settingsStore.currentSettings()

            val audioPathMap = mutableMapOf<String, String>()
            var copiedCount = 0

            val outStream = context.contentResolver.openOutputStream(targetUri)
                ?: return@withContext BackupResult.Failure("Unable to open destination file")

            ZipOutputStream(BufferedOutputStream(outStream)).use { zip ->
                if (mode == BackupMode.COMPLETE_WITH_AUDIO) {
                    for (audio in audioItems) {
                        val safeName = audio.originalFilename.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "audio.bin" }
                        val relPath = "audio/${audio.id}_$safeName"
                        val ok = copyUriIntoZip(Uri.parse(audio.contentUri), relPath, zip)
                        if (ok) {
                            audioPathMap[audio.id] = relPath
                            copiedCount++
                        }
                    }
                }

                val rootJson = JSONObject().apply {
                    put("app", "Bird Song Studio")
                    put("formatVersion", BACKUP_VERSION)
                    put("createdAtMs", System.currentTimeMillis())
                    put("includesAudio", mode == BackupMode.COMPLETE_WITH_AUDIO)
                    put("categories", JSONArray(categories.map { it.toJson() }))
                    put("species", JSONArray(species.map { it.toJson() }))
                    put("profiles", JSONArray(profiles.map { it.toJson() }))
                    put("audioItems", JSONArray(audioItems.map { item ->
                        item.toJson().apply {
                            audioPathMap[item.id]?.let { put("archivePath", it) }
                        }
                    }))
                    put("sequences", JSONArray(sequences.map { it.toJson() }))
                    put("sequenceItems", JSONArray(seqItems.map { it.toJson() }))
                    put("schedules", JSONArray(schedules.map { it.toJson() }))
                    put("history", JSONArray(history.map { it.toJson() }))
                    put("settings", settings.toJson())
                }

                val dataBytes = rootJson.toString(2).toByteArray(Charsets.UTF_8)
                zip.putNextEntry(ZipEntry(DATA_ENTRY_NAME))
                zip.write(dataBytes)
                zip.closeEntry()
            }

            BackupResult.ExportSuccess(copiedCount, mode)
        } catch (e: Exception) {
            BackupResult.Failure(e.localizedMessage ?: "Export failed")
        }
    }

    suspend fun inspectBackup(sourceUri: Uri): BackupSummary? = withContext(Dispatchers.IO) {
        try {
            val json = readDataJsonFromZip(sourceUri) ?: return@withContext null
            if (json.optString("app") != "Bird Song Studio") return@withContext null
            BackupSummary(
                formatVersion = json.optInt("formatVersion", 1),
                createdAtMs = json.optLong("createdAtMs", 0L),
                includesAudio = json.optBoolean("includesAudio", false),
                audioCount = json.optJSONArray("audioItems")?.length() ?: 0,
                sequenceCount = json.optJSONArray("sequences")?.length() ?: 0,
                profileCount = json.optJSONArray("profiles")?.length() ?: 0,
                scheduleCount = json.optJSONArray("schedules")?.length() ?: 0,
                historyCount = json.optJSONArray("history")?.length() ?: 0,
                categoryCount = json.optJSONArray("categories")?.length() ?: 0
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun restoreBackup(sourceUri: Uri, replaceExisting: Boolean): BackupResult = withContext(Dispatchers.IO) {
        try {
            val restoredDir = File(context.filesDir, "restored_audio").apply { mkdirs() }
            var jsonObj: JSONObject? = null
            val extractedFiles = mutableMapOf<String, String>()

            val input = context.contentResolver.openInputStream(sourceUri)
                ?: return@withContext BackupResult.Failure("Unable to open backup file")

            ZipInputStream(BufferedInputStream(input)).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    val name = entry.name
                    if (!entry.isDirectory && !name.contains("..")) {
                        if (name == DATA_ENTRY_NAME) {
                            val baos = ByteArrayOutputStream()
                            zip.copyTo(baos)
                            jsonObj = JSONObject(baos.toString(Charsets.UTF_8.name()))
                        } else if (name.startsWith("audio/")) {
                            val safeLeaf = File(name).name
                            val destFile = File(restoredDir, safeLeaf)
                            FileOutputStream(destFile).use { fos ->
                                zip.copyTo(fos)
                            }
                            extractedFiles[name] = Uri.fromFile(destFile).toString()
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }

            val root = jsonObj ?: return@withContext BackupResult.Failure("Invalid backup: missing data.json")
            if (root.optString("app") != "Bird Song Studio") {
                return@withContext BackupResult.Failure("Unrecognized backup format")
            }

            val categories = root.optJSONArray("categories").mapObjects { it.toCategory() }
            val species = root.optJSONArray("species").mapObjects { it.toSpecies() }
            val profiles = root.optJSONArray("profiles").mapObjects { it.toProfile() }
            var restoredAudioCount = 0
            val audioItems = root.optJSONArray("audioItems").mapObjects { obj ->
                val archivePath = obj.optString("archivePath").takeIf { it.isNotBlank() }
                val restoredUri = archivePath?.let { extractedFiles[it] }
                if (restoredUri != null) restoredAudioCount++
                val uriToUse = restoredUri ?: obj.optString("contentUri")
                obj.toAudioItem(uriToUse, repository.isUriReadable(uriToUse))
            }
            val sequences = root.optJSONArray("sequences").mapObjects { it.toSequence() }
            val sequenceItems = root.optJSONArray("sequenceItems").mapObjects { it.toSequenceItem() }
            val schedules = root.optJSONArray("schedules").mapObjects { it.toSchedule() }
            val history = root.optJSONArray("history").mapObjects { it.toHistory() }

            repository.restoreSnapshot(
                categories = categories,
                species = species,
                profiles = profiles,
                audioItems = audioItems,
                sequences = sequences,
                sequenceItems = sequenceItems,
                schedules = schedules,
                history = history,
                replaceExisting = replaceExisting
            )

            root.optJSONObject("settings")?.let { settingsStore.save(it.toSettings()) }

            val summary = BackupSummary(
                formatVersion = root.optInt("formatVersion", 1),
                createdAtMs = root.optLong("createdAtMs", 0L),
                includesAudio = root.optBoolean("includesAudio", false),
                audioCount = audioItems.size,
                sequenceCount = sequences.size,
                profileCount = profiles.size,
                scheduleCount = schedules.size,
                historyCount = history.size,
                categoryCount = categories.size
            )
            BackupResult.ImportSuccess(summary, restoredAudioCount)
        } catch (e: Exception) {
            BackupResult.Failure(e.localizedMessage ?: "Restore failed")
        }
    }

    private fun copyUriIntoZip(uri: Uri, entryName: String, zip: ZipOutputStream): Boolean {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                zip.putNextEntry(ZipEntry(entryName))
                input.copyTo(zip)
                zip.closeEntry()
                true
            } ?: false
        } catch (_: Exception) {
            false
        }
    }

    private fun readDataJsonFromZip(sourceUri: Uri): JSONObject? {
        val input = context.contentResolver.openInputStream(sourceUri) ?: return null
        ZipInputStream(BufferedInputStream(input)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory && entry.name == DATA_ENTRY_NAME) {
                    val baos = ByteArrayOutputStream()
                    zip.copyTo(baos)
                    return JSONObject(baos.toString(Charsets.UTF_8.name()))
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        return null
    }

    private fun <T> JSONArray?.mapObjects(transform: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        val result = ArrayList<T>(length())
        for (i in 0 until length()) {
            optJSONObject(i)?.let { result.add(transform(it)) }
        }
        return result
    }

    private fun CategoryEntity.toJson() = JSONObject().apply {
        put("id", id); put("name", name); put("nameFa", nameFa); put("groupKey", groupKey)
        put("isDefault", isDefault); put("sortOrder", sortOrder)
    }

    private fun JSONObject.toCategory() = CategoryEntity(
        id = getString("id"), name = getString("name"), nameFa = optString("nameFa"),
        groupKey = optString("groupKey", "other"), isDefault = optBoolean("isDefault"),
        sortOrder = optInt("sortOrder")
    )

    private fun SpeciesEntity.toJson() = JSONObject().apply {
        put("id", id); put("name", name); put("nameFa", nameFa); put("isDefault", isDefault)
    }

    private fun JSONObject.toSpecies() = SpeciesEntity(
        id = getString("id"), name = getString("name"), nameFa = optString("nameFa"),
        isDefault = optBoolean("isDefault")
    )

    private fun BirdProfileEntity.toJson() = JSONObject().apply {
        put("id", id); put("name", name); put("species", species); put("ageText", ageText)
        put("notes", notes); put("preferredVolume", preferredVolume.toDouble()); put("createdAt", createdAt)
    }

    private fun JSONObject.toProfile() = BirdProfileEntity(
        id = getString("id"), name = getString("name"), species = optString("species"),
        ageText = optString("ageText"), notes = optString("notes"),
        preferredVolume = optDouble("preferredVolume", 0.7).toFloat(),
        createdAt = optLong("createdAt", System.currentTimeMillis())
    )

    private fun AudioItemEntity.toJson() = JSONObject().apply {
        put("id", id); put("displayName", displayName); put("originalFilename", originalFilename)
        put("contentUri", contentUri); put("categoryId", categoryId ?: JSONObject.NULL)
        put("tagsCsv", tagsCsv); put("durationMs", durationMs); put("description", description)
        put("importDate", importDate); put("isFavorite", isFavorite); put("mimeType", mimeType)
        put("fileSizeBytes", fileSizeBytes)
    }

    private fun JSONObject.toAudioItem(uri: String, accessible: Boolean) = AudioItemEntity(
        id = getString("id"), displayName = optString("displayName"),
        originalFilename = optString("originalFilename"), contentUri = uri,
        categoryId = optString("categoryId").takeIf { it.isNotBlank() && it != "null" },
        tagsCsv = optString("tagsCsv"), durationMs = optLong("durationMs"),
        description = optString("description"), importDate = optLong("importDate", System.currentTimeMillis()),
        isFavorite = optBoolean("isFavorite"), fileAccessible = accessible,
        mimeType = optString("mimeType"), fileSizeBytes = optLong("fileSizeBytes")
    )

    private fun SequenceEntity.toJson() = JSONObject().apply {
        put("id", id); put("name", name); put("description", description)
        put("estimatedDurationMs", estimatedDurationMs); put("createdAt", createdAt)
        put("updatedAt", updatedAt); put("lastPlayedAt", lastPlayedAt ?: JSONObject.NULL)
        put("playCount", playCount); put("defaultBirdProfileId", defaultBirdProfileId ?: JSONObject.NULL)
    }

    private fun JSONObject.toSequence() = SequenceEntity(
        id = getString("id"), name = optString("name"), description = optString("description"),
        estimatedDurationMs = optLong("estimatedDurationMs"),
        createdAt = optLong("createdAt", System.currentTimeMillis()),
        updatedAt = optLong("updatedAt", System.currentTimeMillis()),
        lastPlayedAt = if (isNull("lastPlayedAt")) null else optLong("lastPlayedAt"),
        playCount = optInt("playCount"),
        defaultBirdProfileId = optString("defaultBirdProfileId").takeIf { it.isNotBlank() && it != "null" }
    )

    private fun SequenceItemEntity.toJson() = JSONObject().apply {
        put("id", id); put("sequenceId", sequenceId); put("audioItemId", audioItemId ?: JSONObject.NULL)
        put("isPureSilence", isPureSilence); put("orderIndex", orderIndex); put("labelOverride", labelOverride)
        put("startMs", startMs); put("endMs", endMs ?: JSONObject.NULL)
        put("playbackDurationMs", playbackDurationMs ?: JSONObject.NULL)
        put("speed", speed.toDouble()); put("preservePitch", preservePitch)
        put("repetitionMode", repetitionMode); put("repeatCount", repeatCount)
        put("maxRepeatDurationMs", maxRepeatDurationMs ?: JSONObject.NULL)
        put("silenceAfterMs", silenceAfterMs); put("silencePlacement", silencePlacement)
        put("volume", volume.toDouble()); put("isMuted", isMuted)
        put("fadeInMs", fadeInMs); put("fadeOutMs", fadeOutMs); put("crossfadeEnabled", crossfadeEnabled)
    }

    private fun JSONObject.toSequenceItem() = SequenceItemEntity(
        id = getString("id"), sequenceId = getString("sequenceId"),
        audioItemId = optString("audioItemId").takeIf { it.isNotBlank() && it != "null" },
        isPureSilence = optBoolean("isPureSilence"), orderIndex = optInt("orderIndex"),
        labelOverride = optString("labelOverride"), startMs = optLong("startMs"),
        endMs = if (isNull("endMs")) null else optLong("endMs"),
        playbackDurationMs = if (isNull("playbackDurationMs")) null else optLong("playbackDurationMs"),
        speed = optDouble("speed", 1.0).toFloat(), preservePitch = optBoolean("preservePitch", true),
        repetitionMode = optString("repetitionMode", "once"), repeatCount = optInt("repeatCount", 1),
        maxRepeatDurationMs = if (isNull("maxRepeatDurationMs")) null else optLong("maxRepeatDurationMs"),
        silenceAfterMs = optLong("silenceAfterMs"), silencePlacement = optString("silencePlacement", "after_item"),
        volume = optDouble("volume", 1.0).toFloat(), isMuted = optBoolean("isMuted"),
        fadeInMs = optLong("fadeInMs"), fadeOutMs = optLong("fadeOutMs"),
        crossfadeEnabled = optBoolean("crossfadeEnabled")
    )

    private fun ScheduleEntity.toJson() = JSONObject().apply {
        put("id", id); put("name", name); put("sequenceId", sequenceId)
        put("nextSequenceId", nextSequenceId ?: JSONObject.NULL)
        put("birdProfileId", birdProfileId ?: JSONObject.NULL)
        put("startHour", startHour); put("startMinute", startMinute)
        put("endHour", endHour); put("endMinute", endMinute)
        put("durationMinutes", durationMinutes); put("weekdaysMask", weekdaysMask)
        put("repeatType", repeatType); put("oneTimeDateEpochDay", oneTimeDateEpochDay ?: JSONObject.NULL)
        put("endMode", endMode); put("repeatUntilEnd", repeatUntilEnd)
        put("isEnabled", isEnabled); put("createdAt", createdAt)
    }

    private fun JSONObject.toSchedule() = ScheduleEntity(
        id = getString("id"), name = optString("name"), sequenceId = getString("sequenceId"),
        nextSequenceId = optString("nextSequenceId").takeIf { it.isNotBlank() && it != "null" },
        birdProfileId = optString("birdProfileId").takeIf { it.isNotBlank() && it != "null" },
        startHour = optInt("startHour", 7), startMinute = optInt("startMinute", 0),
        endHour = optInt("endHour", 8), endMinute = optInt("endMinute", 0),
        durationMinutes = optInt("durationMinutes", 60), weekdaysMask = optInt("weekdaysMask", 0b1111111),
        repeatType = optString("repeatType", "daily"),
        oneTimeDateEpochDay = if (isNull("oneTimeDateEpochDay")) null else optLong("oneTimeDateEpochDay"),
        endMode = optString("endMode", "at_fixed_time"), repeatUntilEnd = optBoolean("repeatUntilEnd"),
        isEnabled = optBoolean("isEnabled", true), createdAt = optLong("createdAt", System.currentTimeMillis())
    )

    private fun PlaybackHistoryEntity.toJson() = JSONObject().apply {
        put("id", id); put("sequenceId", sequenceId ?: JSONObject.NULL)
        put("sequenceName", sequenceName); put("birdProfileId", birdProfileId ?: JSONObject.NULL)
        put("birdProfileName", birdProfileName ?: JSONObject.NULL)
        put("startTimeMs", startTimeMs); put("endTimeMs", endTimeMs)
        put("totalDurationMs", totalDurationMs); put("status", status)
        put("itemsPlayedCount", itemsPlayedCount); put("totalPlannedItems", totalPlannedItems)
        put("wasScheduled", wasScheduled); put("notes", notes)
    }

    private fun JSONObject.toHistory() = PlaybackHistoryEntity(
        id = getString("id"),
        sequenceId = optString("sequenceId").takeIf { it.isNotBlank() && it != "null" },
        sequenceName = optString("sequenceName"),
        birdProfileId = optString("birdProfileId").takeIf { it.isNotBlank() && it != "null" },
        birdProfileName = optString("birdProfileName").takeIf { it.isNotBlank() && it != "null" },
        startTimeMs = optLong("startTimeMs"), endTimeMs = optLong("endTimeMs"),
        totalDurationMs = optLong("totalDurationMs"), status = optString("status", "completed"),
        itemsPlayedCount = optInt("itemsPlayedCount"), totalPlannedItems = optInt("totalPlannedItems"),
        wasScheduled = optBoolean("wasScheduled"), notes = optString("notes")
    )

    private fun AppSettings.toJson() = JSONObject().apply {
        put("language", language.code); put("themeMode", themeMode.key)
        put("defaultVolume", defaultVolume.toDouble()); put("defaultSpeed", defaultSpeed.toDouble())
        put("defaultPreservePitch", defaultPreservePitch); put("defaultRepeatCount", defaultRepeatCount)
        put("defaultSilenceMs", defaultSilenceMs); put("defaultFadeInMs", defaultFadeInMs)
        put("defaultFadeOutMs", defaultFadeOutMs); put("notificationsEnabled", notificationsEnabled)
        put("notifyOnScheduleStart", notifyOnScheduleStart)
        put("maxSessionDurationMinutes", maxSessionDurationMinutes)
        put("dailyPlaybackLimitMinutes", dailyPlaybackLimitMinutes)
        put("highVolumeWarningThreshold", highVolumeWarningThreshold.toDouble())
        put("nightRestrictionEnabled", nightRestrictionEnabled)
        put("nightStartHour", nightStartHour); put("nightEndHour", nightEndHour)
        put("welfareNoticeAcknowledged", welfareNoticeAcknowledged)
    }

    private fun JSONObject.toSettings() = AppSettings(
        language = AppLanguage.fromCode(optString("language")),
        themeMode = ThemeMode.fromKey(optString("themeMode")),
        defaultVolume = optDouble("defaultVolume", 0.7).toFloat(),
        defaultSpeed = optDouble("defaultSpeed", 1.0).toFloat(),
        defaultPreservePitch = optBoolean("defaultPreservePitch", true),
        defaultRepeatCount = optInt("defaultRepeatCount", 1),
        defaultSilenceMs = optLong("defaultSilenceMs", 2_000L),
        defaultFadeInMs = optLong("defaultFadeInMs", 300L),
        defaultFadeOutMs = optLong("defaultFadeOutMs", 300L),
        notificationsEnabled = optBoolean("notificationsEnabled", true),
        notifyOnScheduleStart = optBoolean("notifyOnScheduleStart", true),
        maxSessionDurationMinutes = optInt("maxSessionDurationMinutes", 60),
        dailyPlaybackLimitMinutes = optInt("dailyPlaybackLimitMinutes", 120),
        highVolumeWarningThreshold = optDouble("highVolumeWarningThreshold", 0.8).toFloat(),
        nightRestrictionEnabled = optBoolean("nightRestrictionEnabled", true),
        nightStartHour = optInt("nightStartHour", 21),
        nightEndHour = optInt("nightEndHour", 6),
        welfareNoticeAcknowledged = optBoolean("welfareNoticeAcknowledged", false)
    )

    companion object {
        private const val BACKUP_VERSION = 1
        private const val DATA_ENTRY_NAME = "data.json"
    }
}
