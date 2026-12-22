package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.AudioItemEntity
import com.example.data.model.BirdProfileEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.PlaybackHistoryEntity
import com.example.data.model.ScheduleEntity
import com.example.data.model.SequenceEntity
import com.example.data.model.SequenceItemEntity
import com.example.data.model.SpeciesEntity

@Database(
    entities = [
        CategoryEntity::class,
        AudioItemEntity::class,
        SpeciesEntity::class,
        BirdProfileEntity::class,
        SequenceEntity::class,
        SequenceItemEntity::class,
        ScheduleEntity::class,
        PlaybackHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun audioItemDao(): AudioItemDao
    abstract fun sequenceDao(): SequenceDao
    abstract fun speciesDao(): SpeciesDao
    abstract fun birdProfileDao(): BirdProfileDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun historyDao(): HistoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "bird_song_studio.db"
                ).build().also { INSTANCE = it }
            }
    }
}
