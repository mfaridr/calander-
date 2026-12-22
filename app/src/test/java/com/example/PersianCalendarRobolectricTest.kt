package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.calendar.JalaliDate
import com.example.core.holidays.OccasionCalendarType
import com.example.core.holidays.OccasionRepository
import com.example.data.db.AppDatabase
import com.example.data.db.PersonalEventEntity
import com.example.data.repository.EventRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PersianCalendarRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var eventRepo: EventRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        eventRepo = EventRepository(db.personalEventDao())
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun appName_isPersian() {
        assertEquals("تقویم فارسی", context.getString(R.string.app_name))
    }

    @Test
    fun occasionsAsset_loadsSolarAndLunarSeparatelyAndDetectsOfficialHolidays() = runTest {
        val repo = OccasionRepository(context)
        repo.loadInitial()
        val bundle = repo.bundle.value
        assertTrue(bundle.occasions.isNotEmpty())
        assertTrue(bundle.occasions.any { it.calendarType == OccasionCalendarType.SOLAR })
        assertTrue(bundle.occasions.any { it.calendarType == OccasionCalendarType.LUNAR })

        assertTrue(repo.isHoliday(JalaliDate(1405, 1, 1), hijriOffsetDays = 0))
        assertTrue(repo.isHoliday(JalaliDate(1405, 11, 22), hijriOffsetDays = 0))
        assertTrue(repo.isHoliday(JalaliDate(1405, 12, 29), hijriOffsetDays = 0))
    }

    @Test
    fun occasionsRepository_supportsRuntimeJsonOverrideWithoutAppUpdate() = runTest {
        val repo = OccasionRepository(context)
        val customJson = """
            {
              "version": 99,
              "lastUpdated": "1406-01-01",
              "sourceNote": "تست به‌روزرسانی",
              "occasions": [
                {
                  "id": "custom_1",
                  "title": "مناسبت آزمایشی",
                  "month": 5,
                  "day": 10,
                  "isHoliday": true,
                  "calendar": "solar",
                  "category": "national",
                  "note": ""
                }
              ]
            }
        """.trimIndent()
        val result = repo.importJson(customJson)
        assertTrue(result.isSuccess)
        assertEquals(99, repo.bundle.value.version)
        assertTrue(repo.isHoliday(JalaliDate(1406, 5, 10), hijriOffsetDays = 0))

        // Reset back to bundled asset
        val reset = repo.resetToBundled()
        assertFalse(reset.isCustomOverride)
        assertTrue(reset.occasions.size > 10)
    }

    @Test
    fun roomDatabase_insertsUpdatesSearchesAndDeletesEvents() = runTest {
        val id = eventRepo.saveEvent(
            PersonalEventEntity(
                title = "جلسه برنامه‌ریزی",
                description = "مرور تقویم سالانه",
                jalaliYear = 1405,
                jalaliMonth = 10,
                jalaliDay = 5,
                reminderEnabled = true
            )
        )
        assertTrue(id > 0L)

        val loaded = eventRepo.getEventById(id)
        assertEquals("جلسه برنامه‌ریزی", loaded?.title)

        // Update
        eventRepo.saveEvent(loaded!!.copy(title = "جلسه نهایی"))
        assertEquals("جلسه نهایی", eventRepo.getEventById(id)?.title)

        // Search
        val searched = eventRepo.searchEvents("نهایی").first()
        assertEquals(1, searched.size)

        // Delete
        eventRepo.deleteEventById(id)
        assertTrue(eventRepo.allEvents.first().isEmpty())
    }

    @Test
    fun navDestinations_areAllNonNullAndUnique() {
        val items = com.example.ui.navigation.NavDestination.items
        assertEquals(5, items.size)
        val routes = items.map { it.route }
        assertEquals(5, routes.toSet().size)
        assertTrue(routes.all { it.isNotBlank() })
    }
}
