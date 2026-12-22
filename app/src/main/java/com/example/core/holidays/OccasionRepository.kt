package com.example.core.holidays

import android.content.Context
import com.example.core.calendar.JalaliDate
import com.example.core.calendar.PersianCalendarMath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Maintainable, updatable repository for official Iranian holidays and occasions.
 *
 * Loads from internal override file (`filesDir/occasions_override.json`) if the user
 * imported an updated JSON bundle, otherwise falls back to the bundled
 * `assets/occasions_ir.json`. Solar (fixed) and Lunar (variable Islamic) entries are
 * indexed separately so moon-sighting adjustments never shift fixed solar dates.
 */
class OccasionRepository(private val context: Context) {

    private val overrideFile: File
        get() = File(context.filesDir, OVERRIDE_FILE_NAME)

    private val _bundle = MutableStateFlow(
        OccasionsBundle(version = 0, lastUpdated = "", sourceNote = "", occasions = emptyList())
    )
    val bundle: StateFlow<OccasionsBundle> = _bundle.asStateFlow()

    @Volatile
    private var solarByMonthDay: Map<Pair<Int, Int>, List<Occasion>> = emptyMap()

    @Volatile
    private var lunarByMonthDay: Map<Pair<Int, Int>, List<Occasion>> = emptyMap()

    suspend fun loadInitial() {
        withContext(Dispatchers.IO) {
            val loaded = if (overrideFile.exists()) {
                runCatching {
                    parseBundle(overrideFile.readText(), isCustomOverride = true)
                }.getOrNull() ?: loadFromAssets()
            } else {
                loadFromAssets()
            }
            applyBundle(loaded)
        }
    }

    private fun loadFromAssets(): OccasionsBundle {
        return runCatching {
            val raw = context.assets.open(ASSET_FILE_NAME).bufferedReader().use { it.readText() }
            parseBundle(raw, isCustomOverride = false)
        }.getOrElse {
            OccasionsBundle(
                version = 0,
                lastUpdated = "",
                sourceNote = "خطا در خواندن فایل مناسبت‌ها",
                occasions = emptyList()
            )
        }
    }

    /**
     * Validates and persists a user-supplied or remotely fetched JSON occasions file
     * without requiring an app update.
     */
    suspend fun importJson(jsonString: String): Result<OccasionsBundle> = withContext(Dispatchers.IO) {
        runCatching {
            val parsed = parseBundle(jsonString, isCustomOverride = true)
            require(parsed.occasions.isNotEmpty()) { "لیست مناسبت‌ها در فایل JSON خالی است" }
            overrideFile.writeText(jsonString)
            applyBundle(parsed)
            parsed
        }
    }

    suspend fun resetToBundled(): OccasionsBundle = withContext(Dispatchers.IO) {
        if (overrideFile.exists()) {
            overrideFile.delete()
        }
        val bundled = loadFromAssets()
        applyBundle(bundled)
        bundled
    }

    suspend fun exportCurrentJson(): String = withContext(Dispatchers.IO) {
        if (overrideFile.exists()) {
            overrideFile.readText()
        } else {
            context.assets.open(ASSET_FILE_NAME).bufferedReader().use { it.readText() }
        }
    }

    private fun applyBundle(newBundle: OccasionsBundle) {
        val solar = mutableMapOf<Pair<Int, Int>, MutableList<Occasion>>()
        val lunar = mutableMapOf<Pair<Int, Int>, MutableList<Occasion>>()
        for (item in newBundle.occasions) {
            val key = item.month to item.day
            when (item.calendarType) {
                OccasionCalendarType.SOLAR -> solar.getOrPut(key) { mutableListOf() }.add(item)
                OccasionCalendarType.LUNAR -> lunar.getOrPut(key) { mutableListOf() }.add(item)
            }
        }
        solarByMonthDay = solar
        lunarByMonthDay = lunar
        _bundle.value = newBundle
    }

    /**
     * Returns all occasions occurring on [jalaliDate], combining fixed Solar occasions
     * and Lunar occasions mapped via [hijriOffsetDays]. Handles 29/30 Safar adjustment
     * when Safar has 29 days in a tabular year.
     */
    fun getOccasionsForDate(
        jalaliDate: JalaliDate,
        hijriOffsetDays: Int,
        includeHolidays: Boolean = true
    ): List<Occasion> {
        val result = mutableListOf<Occasion>()
        solarByMonthDay[jalaliDate.month to jalaliDate.day]?.let { result.addAll(it) }

        val islamic = jalaliDate.toIslamic(hijriOffsetDays)
        lunarByMonthDay[islamic.month to islamic.day]?.let { result.addAll(it) }

        // If Safar is 29 days long, 30 Safar occasion (Imam Reza) is observed on 29 Safar.
        if (islamic.month == 2 && islamic.day == 29 &&
            PersianCalendarMath.islamicMonthLength(islamic.year, 2) == 29
        ) {
            lunarByMonthDay[2 to 30]?.let { result.addAll(it) }
        }

        return if (includeHolidays) result else result.filterNot { it.isHoliday }
    }

    fun isHoliday(jalaliDate: JalaliDate, hijriOffsetDays: Int): Boolean {
        return getOccasionsForDate(jalaliDate, hijriOffsetDays, includeHolidays = true)
            .any { it.isHoliday }
    }

    companion object {
        const val ASSET_FILE_NAME = "occasions_ir.json"
        private const val OVERRIDE_FILE_NAME = "occasions_override.json"

        fun parseBundle(rawJson: String, isCustomOverride: Boolean): OccasionsBundle {
            val root = JSONObject(rawJson)
            val version = root.optInt("version", 1)
            val lastUpdated = root.optString("lastUpdated", "")
            val sourceNote = root.optString("sourceNote", "")
            val array: JSONArray = root.getJSONArray("occasions")
            val list = ArrayList<Occasion>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val month = obj.getInt("month")
                val day = obj.getInt("day")
                if (month !in 1..12 || day !in 1..31) continue
                list.add(
                    Occasion(
                        id = obj.optString("id", "occ_$i"),
                        title = obj.getString("title"),
                        month = month,
                        day = day,
                        isHoliday = obj.optBoolean("isHoliday", false),
                        calendarType = OccasionCalendarType.fromJson(obj.optString("calendar", "solar")),
                        category = OccasionCategory.fromJson(obj.optString("category", "cultural")),
                        note = obj.optString("note", "")
                    )
                )
            }
            return OccasionsBundle(
                version = version,
                lastUpdated = lastUpdated,
                sourceNote = sourceNote,
                isCustomOverride = isCustomOverride,
                occasions = list
            )
        }
    }
}
