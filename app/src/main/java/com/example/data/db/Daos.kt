package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.AudioItemEntity
import com.example.data.model.BirdProfileEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.PlaybackHistoryEntity
import com.example.data.model.ScheduleEntity
import com.example.data.model.SequenceEntity
import com.example.data.model.SequenceItemEntity
import com.example.data.model.SpeciesEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY groupKey ASC, sortOrder ASC, name ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY groupKey ASC, sortOrder ASC, name ASC")
    suspend fun getAll(): List<CategoryEntity>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(categories: List<CategoryEntity>)

    @Update
    suspend fun update(category: CategoryEntity)

    @Delete
    suspend fun delete(category: CategoryEntity)

    @Query("DELETE FROM categories")
    suspend fun clearAll()
}

@Dao
interface AudioItemDao {
    @Query("SELECT * FROM audio_items ORDER BY importDate DESC")
    fun observeAll(): Flow<List<AudioItemEntity>>

    @Query("SELECT * FROM audio_items ORDER BY displayName ASC")
    suspend fun getAll(): List<AudioItemEntity>

    @Query("SELECT * FROM audio_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AudioItemEntity?

    @Query("SELECT * FROM audio_items WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<AudioItemEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: AudioItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<AudioItemEntity>)

    @Update
    suspend fun update(item: AudioItemEntity)

    @Query("UPDATE audio_items SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("UPDATE audio_items SET fileAccessible = :accessible WHERE id = :id")
    suspend fun setAccessible(id: String, accessible: Boolean)

    @Query("DELETE FROM audio_items WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM audio_items")
    suspend fun clearAll()
}

@Dao
interface SequenceDao {
    @Query("SELECT * FROM sequences ORDER BY updatedAt DESC")
    fun observeAllSequences(): Flow<List<SequenceEntity>>

    @Query("SELECT * FROM sequences ORDER BY COALESCE(lastPlayedAt, updatedAt) DESC LIMIT :limit")
    fun observeRecentSequences(limit: Int = 5): Flow<List<SequenceEntity>>

    @Query("SELECT * FROM sequences ORDER BY updatedAt DESC")
    suspend fun getAllSequences(): List<SequenceEntity>

    @Query("SELECT * FROM sequences WHERE id = :id LIMIT 1")
    suspend fun getSequenceById(id: String): SequenceEntity?

    @Query("SELECT * FROM sequences WHERE id = :id LIMIT 1")
    fun observeSequenceById(id: String): Flow<SequenceEntity?>

    @Query("SELECT * FROM sequence_items WHERE sequenceId = :sequenceId ORDER BY orderIndex ASC")
    fun observeItemsForSequence(sequenceId: String): Flow<List<SequenceItemEntity>>

    @Query("SELECT * FROM sequence_items WHERE sequenceId = :sequenceId ORDER BY orderIndex ASC")
    suspend fun getItemsForSequence(sequenceId: String): List<SequenceItemEntity>

    @Query("SELECT * FROM sequence_items ORDER BY sequenceId ASC, orderIndex ASC")
    fun observeAllItems(): Flow<List<SequenceItemEntity>>

    @Query("SELECT * FROM sequence_items ORDER BY sequenceId ASC, orderIndex ASC")
    suspend fun getAllItems(): List<SequenceItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSequence(sequence: SequenceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSequences(sequences: List<SequenceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: SequenceItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItems(items: List<SequenceItemEntity>)

    @Query("UPDATE sequences SET lastPlayedAt = :playedAt, playCount = playCount + 1 WHERE id = :id")
    suspend fun markPlayed(id: String, playedAt: Long)

    @Query("UPDATE sequences SET estimatedDurationMs = :durationMs, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateEstimatedDuration(id: String, durationMs: Long, updatedAt: Long)

    @Query("DELETE FROM sequence_items WHERE id = :itemId")
    suspend fun deleteItemById(itemId: String)

    @Query("DELETE FROM sequence_items WHERE sequenceId = :sequenceId")
    suspend fun deleteItemsForSequence(sequenceId: String)

    @Query("DELETE FROM sequences WHERE id = :id")
    suspend fun deleteSequenceById(id: String)

    @Query("DELETE FROM sequences")
    suspend fun clearAllSequences()
}

@Dao
interface SpeciesDao {
    @Query("SELECT * FROM species ORDER BY isDefault DESC, name ASC")
    fun observeAll(): Flow<List<SpeciesEntity>>

    @Query("SELECT * FROM species ORDER BY isDefault DESC, name ASC")
    suspend fun getAll(): List<SpeciesEntity>

    @Query("SELECT COUNT(*) FROM species")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(species: List<SpeciesEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(species: SpeciesEntity)

    @Delete
    suspend fun delete(species: SpeciesEntity)

    @Query("DELETE FROM species")
    suspend fun clearAll()
}

@Dao
interface BirdProfileDao {
    @Query("SELECT * FROM bird_profiles ORDER BY name ASC")
    fun observeAll(): Flow<List<BirdProfileEntity>>

    @Query("SELECT * FROM bird_profiles ORDER BY name ASC")
    suspend fun getAll(): List<BirdProfileEntity>

    @Query("SELECT * FROM bird_profiles WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): BirdProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: BirdProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(profiles: List<BirdProfileEntity>)

    @Query("DELETE FROM bird_profiles WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM bird_profiles")
    suspend fun clearAll()
}

@Dao
interface ScheduleDao {
    @Query("SELECT * FROM schedules ORDER BY startHour ASC, startMinute ASC, name ASC")
    fun observeAll(): Flow<List<ScheduleEntity>>

    @Query("SELECT * FROM schedules WHERE isEnabled = 1 ORDER BY startHour ASC, startMinute ASC")
    suspend fun getEnabled(): List<ScheduleEntity>

    @Query("SELECT * FROM schedules ORDER BY startHour ASC, startMinute ASC")
    suspend fun getAll(): List<ScheduleEntity>

    @Query("SELECT * FROM schedules WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ScheduleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(schedule: ScheduleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(schedules: List<ScheduleEntity>)

    @Query("UPDATE schedules SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean)

    @Query("UPDATE schedules SET lastTriggeredAt = :triggeredAt WHERE id = :id")
    suspend fun markTriggered(id: String, triggeredAt: Long)

    @Query("DELETE FROM schedules WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM schedules")
    suspend fun clearAll()
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM playback_history ORDER BY startTimeMs DESC")
    fun observeAll(): Flow<List<PlaybackHistoryEntity>>

    @Query("SELECT * FROM playback_history WHERE startTimeMs >= :sinceMs ORDER BY startTimeMs DESC")
    fun observeSince(sinceMs: Long): Flow<List<PlaybackHistoryEntity>>

    @Query("SELECT COALESCE(SUM(totalDurationMs), 0) FROM playback_history WHERE startTimeMs >= :startOfDayMs")
    suspend fun getPlayedDurationSince(startOfDayMs: Long): Long

    @Query("SELECT COALESCE(SUM(totalDurationMs), 0) FROM playback_history WHERE startTimeMs >= :startOfDayMs")
    fun observePlayedDurationSince(startOfDayMs: Long): Flow<Long>

    @Query("SELECT * FROM playback_history ORDER BY startTimeMs DESC")
    suspend fun getAll(): List<PlaybackHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: PlaybackHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<PlaybackHistoryEntity>)

    @Query("DELETE FROM playback_history WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM playback_history")
    suspend fun clearAll()
}
