package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonalEventDao {

    @Query("SELECT * FROM personal_events ORDER BY jalaliYear ASC, jalaliMonth ASC, jalaliDay ASC, startHour ASC, startMinute ASC")
    fun getAllEvents(): Flow<List<PersonalEventEntity>>

    @Query("SELECT * FROM personal_events WHERE reminderEnabled = 1")
    suspend fun getEventsWithRemindersOnce(): List<PersonalEventEntity>

    @Query("SELECT * FROM personal_events WHERE id = :id LIMIT 1")
    suspend fun getEventById(id: Long): PersonalEventEntity?

    @Query(
        """
        SELECT * FROM personal_events
        WHERE title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%'
        ORDER BY jalaliYear DESC, jalaliMonth DESC, jalaliDay DESC
        """
    )
    fun searchEvents(query: String): Flow<List<PersonalEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: PersonalEventEntity): Long

    @Update
    suspend fun updateEvent(event: PersonalEventEntity)

    @Delete
    suspend fun deleteEvent(event: PersonalEventEntity)

    @Query("DELETE FROM personal_events WHERE id = :id")
    suspend fun deleteEventById(id: Long)
}
