package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.core.calendar.NumeralUtils
import com.example.core.calendar.PersianCalendarMath
import com.example.core.holidays.OccasionRepository
import com.example.data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PersianCalendarWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action == ACTION_REFRESH ||
            action == Intent.ACTION_DATE_CHANGED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    updateAllWidgets(context)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.example.widget.ACTION_REFRESH_PERSIAN_CALENDAR"

        suspend fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, PersianCalendarWidgetProvider::class.java)
            )
            if (ids.isNotEmpty()) {
                updateWidgets(context, manager, ids)
            }
        }

        private suspend fun updateWidgets(
            context: Context,
            manager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val settings = SettingsRepository(context).settingsFlow.first()
            val occasionsRepo = OccasionRepository(context)
            occasionsRepo.loadInitial()

            val todayJalali = PersianCalendarMath.todayJalali()
            val todayGreg = todayJalali.toGregorian()
            val todayIslamic = todayJalali.toIslamic(settings.hijriOffsetDays)
            val occasions = occasionsRepo.getOccasionsForDate(
                todayJalali,
                settings.hijriOffsetDays,
                settings.showHolidays
            )
            val isRed = todayJalali.isFriday() || (settings.showHolidays && occasions.any { it.isHoliday })

            val useFa = settings.usePersianNumerals
            val dayText = NumeralUtils.formatInt(todayJalali.day, useFa)
            val monthYearText = "${todayJalali.monthName()} ${NumeralUtils.formatInt(todayJalali.year, useFa)}"
            val weekdayText = todayJalali.weekdayName()
            val secondaryText = buildString {
                append(NumeralUtils.formatGregorianMedium(todayGreg, useFa))
                if (settings.showIslamicInCells || settings.defaultCalendar.key == "islamic") {
                    append("  •  ")
                    append(NumeralUtils.formatIslamicMedium(todayIslamic, useFa))
                }
            }
            val occasionText = occasions.firstOrNull()?.title
                ?: context.getString(R.string.widget_no_occasion)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            for (id in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_persian_calendar).apply {
                    setTextViewText(R.id.widget_day_number, dayText)
                    setTextViewText(R.id.widget_month_year, monthYearText)
                    setTextViewText(R.id.widget_weekday, weekdayText)
                    setTextViewText(R.id.widget_secondary_dates, secondaryText)
                    setTextViewText(R.id.widget_occasion, occasionText)

                    val accentColor = if (isRed) Color.parseColor("#FFFFB4AB") else Color.WHITE
                    setTextColor(R.id.widget_day_number, accentColor)
                    setTextColor(R.id.widget_weekday, accentColor)
                    setOnClickPendingIntent(R.id.widget_root, pendingIntent)
                }
                manager.updateAppWidget(id, views)
            }
        }
    }
}
