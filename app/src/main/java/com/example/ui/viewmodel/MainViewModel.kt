package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.PersianCalendarApp
import com.example.core.calendar.JalaliDate
import com.example.core.calendar.PersianCalendarMath
import com.example.core.holidays.Occasion
import com.example.core.holidays.OccasionsBundle
import com.example.data.db.PersonalEventEntity
import com.example.data.repository.EventRepository
import com.example.data.settings.AppColorTheme
import com.example.data.settings.AppFontScale
import com.example.data.settings.AppThemeMode
import com.example.data.settings.CalendarSettings
import com.example.data.settings.CalendarSystemType
import com.example.data.settings.FirstDayOfWeek
import com.example.notifications.ReminderScheduler
import com.example.widget.PersianCalendarWidgetProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class CalendarViewMode(val labelFa: String) {
    MONTHLY("ماهانه"),
    WEEKLY("هفتگی"),
    YEARLY("سالانه")
}

data class ClockState(
    val hour: Int = 0,
    val minute: Int = 0,
    val second: Int = 0
)

data class CalendarUiState(
    val today: JalaliDate = PersianCalendarMath.todayJalali(),
    val selectedDate: JalaliDate = PersianCalendarMath.todayJalali(),
    val displayedYear: Int = PersianCalendarMath.todayJalali().year,
    val displayedMonth: Int = PersianCalendarMath.todayJalali().month,
    val viewMode: CalendarViewMode = CalendarViewMode.MONTHLY,
    val settings: CalendarSettings = CalendarSettings(),
    val events: List<PersonalEventEntity> = emptyList(),
    val occasionsBundle: OccasionsBundle = OccasionsBundle(0, "", "", occasions = emptyList())
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as PersianCalendarApp
    private val eventRepo = app.eventRepository
    private val settingsRepo = app.settingsRepository
    private val occasionRepo = app.occasionRepository

    private val _today = MutableStateFlow(PersianCalendarMath.todayJalali())
    private val _selectedDate = MutableStateFlow(_today.value)
    private val _displayedYear = MutableStateFlow(_today.value.year)
    private val _displayedMonth = MutableStateFlow(_today.value.month)
    private val _viewMode = MutableStateFlow(CalendarViewMode.MONTHLY)
    private val _clockState = MutableStateFlow(currentClock())
    val clockState: StateFlow<ClockState> = _clockState.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val settings: StateFlow<CalendarSettings> = settingsRepo.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CalendarSettings()
        )

    val events: StateFlow<List<PersonalEventEntity>> = eventRepo.allEvents
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val occasionsBundle: StateFlow<OccasionsBundle> = occasionRepo.bundle

    private val dateNavigationState = combine(
        _today,
        _selectedDate,
        _displayedYear,
        _displayedMonth,
        _viewMode
    ) { today, selected, year, month, mode ->
        DateNavTuple(today, selected, year, month, mode)
    }

    val uiState: StateFlow<CalendarUiState> = combine(
        dateNavigationState,
        settings,
        events,
        occasionsBundle
    ) { nav, settings, allEvents, bundle ->
        CalendarUiState(
            today = nav.today,
            selectedDate = nav.selected,
            displayedYear = nav.year,
            displayedMonth = nav.month,
            viewMode = nav.mode,
            settings = settings,
            events = allEvents,
            occasionsBundle = bundle
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalendarUiState()
    )

    init {
        viewModelScope.launch {
            while (true) {
                _clockState.value = currentClock()
                val actualToday = PersianCalendarMath.todayJalali()
                if (actualToday != _today.value) {
                    _today.value = actualToday
                    PersianCalendarWidgetProvider.updateAllWidgets(app)
                }
                delay(1_000L)
            }
        }
    }

    private fun currentClock(): ClockState {
        val cal = Calendar.getInstance()
        return ClockState(
            hour = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE),
            second = cal.get(Calendar.SECOND)
        )
    }

    fun selectDate(date: JalaliDate) {
        _selectedDate.value = date
        _displayedYear.value = date.year
        _displayedMonth.value = date.month
    }

    fun goToToday() {
        val t = PersianCalendarMath.todayJalali()
        _today.value = t
        _selectedDate.value = t
        _displayedYear.value = t.year
        _displayedMonth.value = t.month
    }

    fun navigateMonth(delta: Int) {
        val shifted = JalaliDate(_displayedYear.value, _displayedMonth.value, 1).plusMonths(delta)
        _displayedYear.value = shifted.year.coerceIn(1200, 1600)
        _displayedMonth.value = shifted.month
    }

    fun navigateYear(delta: Int) {
        _displayedYear.value = (_displayedYear.value + delta).coerceIn(1200, 1600)
    }

    fun jumpToMonthYear(year: Int, month: Int) {
        _displayedYear.value = year.coerceIn(1200, 1600)
        _displayedMonth.value = month.coerceIn(1, 12)
    }

    fun setViewMode(mode: CalendarViewMode) {
        _viewMode.value = mode
    }

    fun getOccasionsForDate(date: JalaliDate, state: CalendarUiState): List<Occasion> {
        return occasionRepo.getOccasionsForDate(
            jalaliDate = date,
            hijriOffsetDays = state.settings.hijriOffsetDays,
            includeHolidays = state.settings.showHolidays
        )
    }

    fun getEventsForDate(date: JalaliDate, allEvents: List<PersonalEventEntity>): List<PersonalEventEntity> {
        return allEvents.filter { EventRepository.occursOnDate(it, date) }
    }

    fun saveEvent(event: PersonalEventEntity) {
        viewModelScope.launch {
            val savedId = eventRepo.saveEvent(event)
            val saved = event.copy(id = savedId)
            if (saved.reminderEnabled && settings.value.notificationsEnabled) {
                ReminderScheduler.schedule(app, saved)
            } else {
                ReminderScheduler.cancel(app, savedId)
            }
            _message.value = if (event.id == 0L) "رویداد با موفقیت ذخیره شد" else "رویداد به‌روزرسانی شد"
        }
    }

    fun deleteEvent(event: PersonalEventEntity) {
        viewModelScope.launch {
            ReminderScheduler.cancel(app, event.id)
            eventRepo.deleteEvent(event)
            _message.value = "رویداد حذف شد"
        }
    }

    fun importOccasionsJson(rawJson: String) {
        viewModelScope.launch {
            val result = occasionRepo.importJson(rawJson)
            result.onSuccess {
                PersianCalendarWidgetProvider.updateAllWidgets(app)
                _message.value = "پایگاه مناسبت‌ها با موفقیت به‌روزرسانی شد (${it.occasions.size} مورد)"
            }.onFailure {
                _message.value = "خطا در فرمت فایل JSON: ${it.message ?: "نامعتبر"}"
            }
        }
    }

    fun resetOccasionsToBundled() {
        viewModelScope.launch {
            val bundle = occasionRepo.resetToBundled()
            PersianCalendarWidgetProvider.updateAllWidgets(app)
            _message.value = "مناسبت‌ها به نسخه پیش‌فرض برنامه بازگردانده شد (${bundle.occasions.size} مورد)"
        }
    }

    suspend fun exportOccasionsJson(): String = occasionRepo.exportCurrentJson()

    fun refreshWidget() {
        viewModelScope.launch {
            PersianCalendarWidgetProvider.updateAllWidgets(app)
            _message.value = "ویجت صفحه اصلی به‌روزرسانی شد"
        }
    }

    fun consumeMessage() {
        _message.value = null
    }

    // --- Settings updates ---
    fun setDefaultCalendar(type: CalendarSystemType) = viewModelScope.launch {
        settingsRepo.setDefaultCalendar(type)
        PersianCalendarWidgetProvider.updateAllWidgets(app)
    }

    fun setUsePersianNumerals(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setUsePersianNumerals(enabled)
        PersianCalendarWidgetProvider.updateAllWidgets(app)
    }

    fun setShowGregorianInCells(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setShowGregorianInCells(enabled)
    }

    fun setShowIslamicInCells(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setShowIslamicInCells(enabled)
        PersianCalendarWidgetProvider.updateAllWidgets(app)
    }

    fun setShowHolidays(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setShowHolidays(enabled)
        PersianCalendarWidgetProvider.updateAllWidgets(app)
    }

    fun setHijriOffsetDays(offset: Int) = viewModelScope.launch {
        settingsRepo.setHijriOffsetDays(offset)
        PersianCalendarWidgetProvider.updateAllWidgets(app)
    }

    fun setFirstDayOfWeek(firstDay: FirstDayOfWeek) = viewModelScope.launch {
        settingsRepo.setFirstDayOfWeek(firstDay)
    }

    fun setThemeMode(mode: AppThemeMode) = viewModelScope.launch {
        settingsRepo.setThemeMode(mode)
    }

    fun setColorTheme(theme: AppColorTheme) = viewModelScope.launch {
        settingsRepo.setColorTheme(theme)
    }

    fun setFontScale(scale: AppFontScale) = viewModelScope.launch {
        settingsRepo.setFontScale(scale)
    }

    fun setNotificationsEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setNotificationsEnabled(enabled)
        val activeEvents = eventRepo.getEventsWithRemindersOnce()
        if (enabled) {
            activeEvents.forEach { ReminderScheduler.schedule(app, it) }
        } else {
            activeEvents.forEach { ReminderScheduler.cancel(app, it.id) }
        }
    }

    private data class DateNavTuple(
        val today: JalaliDate,
        val selected: JalaliDate,
        val year: Int,
        val month: Int,
        val mode: CalendarViewMode
    )
}
