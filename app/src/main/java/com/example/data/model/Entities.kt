package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "categories",
    indices = [Index(value = ["groupKey"]), Index(value = ["name"])]
)
data class CategoryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val nameFa: String = "",
    val groupKey: String = CategoryGroup.OTHER.key,
    val isDefault: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "audio_items",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["categoryId"]),
        Index(value = ["displayName"]),
        Index(value = ["importDate"]),
        Index(value = ["isFavorite"])
    ]
)
data class AudioItemEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val displayName: String,
    val originalFilename: String,
    val contentUri: String,
    val categoryId: String? = null,
    val tagsCsv: String = "",
    val durationMs: Long = 0L,
    val description: String = "",
    val importDate: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val fileAccessible: Boolean = true,
    val mimeType: String = "",
    val fileSizeBytes: Long = 0L
)

@Entity(
    tableName = "species",
    indices = [Index(value = ["name"], unique = true)]
)
data class SpeciesEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val nameFa: String = "",
    val isDefault: Boolean = false
)

@Entity(
    tableName = "bird_profiles",
    indices = [Index(value = ["name"])]
)
data class BirdProfileEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val species: String,
    val ageText: String = "",
    val notes: String = "",
    val preferredVolume: Float = 0.7f,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sequences",
    foreignKeys = [
        ForeignKey(
            entity = BirdProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["defaultBirdProfileId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["defaultBirdProfileId"]), Index(value = ["updatedAt"])]
)
data class SequenceEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val estimatedDurationMs: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val lastPlayedAt: Long? = null,
    val playCount: Int = 0,
    val defaultBirdProfileId: String? = null
)

@Entity(
    tableName = "sequence_items",
    foreignKeys = [
        ForeignKey(
            entity = SequenceEntity::class,
            parentColumns = ["id"],
            childColumns = ["sequenceId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = AudioItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["audioItemId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["sequenceId", "orderIndex"]),
        Index(value = ["audioItemId"])
    ]
)
data class SequenceItemEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val sequenceId: String,
    val audioItemId: String? = null,
    val isPureSilence: Boolean = false,
    val orderIndex: Int = 0,
    val labelOverride: String = "",
    // Trimming & duration (ms)
    val startMs: Long = 0L,
    val endMs: Long? = null,
    val playbackDurationMs: Long? = null,
    // Speed & pitch
    val speed: Float = 1.0f,
    val preservePitch: Boolean = true,
    // Repetition
    val repetitionMode: String = RepetitionMode.ONCE.key,
    val repeatCount: Int = 1,
    val maxRepeatDurationMs: Long? = null,
    // Silence interval
    val silenceAfterMs: Long = 0L,
    val silencePlacement: String = SilencePlacement.AFTER_ITEM.key,
    // Volume & transitions
    val volume: Float = 1.0f,
    val isMuted: Boolean = false,
    val fadeInMs: Long = 0L,
    val fadeOutMs: Long = 0L,
    val crossfadeEnabled: Boolean = false
)

@Entity(
    tableName = "schedules",
    foreignKeys = [
        ForeignKey(
            entity = SequenceEntity::class,
            parentColumns = ["id"],
            childColumns = ["sequenceId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = BirdProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["birdProfileId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["sequenceId"]), Index(value = ["birdProfileId"]), Index(value = ["isEnabled"])]
)
data class ScheduleEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val sequenceId: String,
    val nextSequenceId: String? = null,
    val birdProfileId: String? = null,
    val startHour: Int = 7,
    val startMinute: Int = 0,
    val endHour: Int = 8,
    val endMinute: Int = 0,
    val durationMinutes: Int = 60,
    // Bitmask: bit 0 = Monday .. bit 6 = Sunday (java.time.DayOfWeek.value - 1)
    val weekdaysMask: Int = 0b1111111,
    val repeatType: String = ScheduleRepeatType.DAILY.key,
    val oneTimeDateEpochDay: Long? = null,
    val endMode: String = ScheduleEndMode.AT_FIXED_TIME.key,
    val repeatUntilEnd: Boolean = false,
    val isEnabled: Boolean = true,
    val lastTriggeredAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playback_history",
    foreignKeys = [
        ForeignKey(
            entity = BirdProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["birdProfileId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["startTimeMs"]), Index(value = ["birdProfileId"])]
)
data class PlaybackHistoryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val sequenceId: String? = null,
    val sequenceName: String,
    val birdProfileId: String? = null,
    val birdProfileName: String? = null,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val totalDurationMs: Long,
    val status: String = SessionStatus.COMPLETED.key,
    val itemsPlayedCount: Int = 0,
    val totalPlannedItems: Int = 0,
    val wasScheduled: Boolean = false,
    val notes: String = ""
)

data class SequenceWithItems(
    val sequence: SequenceEntity,
    val items: List<SequenceItemWithAudio>
)

data class SequenceItemWithAudio(
    val item: SequenceItemEntity,
    val audio: AudioItemEntity?
)

data class SequenceOverview(
    val itemCount: Int,
    val audioItemCount: Int,
    val silenceEntryCount: Int,
    val silenceIntervalCount: Int,
    val totalFiniteRepetitions: Int?,
    val hasIndefiniteItem: Boolean,
    val estimatedDurationMs: Long
)
