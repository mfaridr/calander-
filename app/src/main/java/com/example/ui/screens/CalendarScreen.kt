package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.calendar.JalaliDate
import com.example.core.calendar.NumeralUtils
import com.example.core.calendar.PersianCalendarNames
import com.example.core.holidays.Occasion
import com.example.data.db.PersonalEventEntity
import com.example.data.db.RecurrenceType
import com.example.ui.components.ColorDot
import com.example.ui.components.GoToDateDialog
import com.example.ui.components.MonthYearPickerDialog
import com.example.ui.components.TodayHeroBanner
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.shareText
import com.example.ui.theme.EventTagColors
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.viewmodel.CalendarUiState
import com.example.ui.viewmodel.CalendarViewMode
import com.example.ui.viewmodel.ClockState

@Composable
fun CalendarScreen(
    uiState: CalendarUiState,
    clock: ClockState,
    getOccasionsForDate: (JalaliDate) -> List<Occasion>,
    getEventsForDate: (JalaliDate) -> List<PersonalEventEntity>,
    onSelectDate: (JalaliDate) -> Unit,
    onGoToToday: () -> Unit,
    onNavigateMonth: (Int) -> Unit,
    onNavigateYear: (Int) -> Unit,
    onJumpToMonthYear: (year: Int, month: Int) -> Unit,
    onSetViewMode: (CalendarViewMode) -> Unit,
    onAddEventForDate: (JalaliDate) -> Unit,
    onEditEvent: (PersonalEventEntity) -> Unit,
    onDeleteEvent: (PersonalEventEntity) -> Unit,
    onNotifyMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings = uiState.settings
    val useFa = settings.usePersianNumerals
    val extendedColors = LocalExtendedColors.current

    var showMonthYearPicker by remember { mutableStateOf(false) }
    var showGoToDateDialog by remember { mutableStateOf(false) }

    val selectedOccasions = remember(uiState.selectedDate, settings.hijriOffsetDays, settings.showHolidays, uiState.occasionsBundle) {
        getOccasionsForDate(uiState.selectedDate)
    }
    val selectedEvents = remember(uiState.selectedDate, uiState.events) {
        getEventsForDate(uiState.selectedDate)
    }

    val displayedMonthName = PersianCalendarNames.jalaliMonths[uiState.displayedMonth - 1]
    val monthRangeGreg = remember(uiState.displayedYear, uiState.displayedMonth) {
        val first = JalaliDate(uiState.displayedYear, uiState.displayedMonth, 1).toGregorian()
        val last = JalaliDate(
            uiState.displayedYear,
            uiState.displayedMonth,
            JalaliDate(uiState.displayedYear, uiState.displayedMonth, 1).monthLength()
        ).toGregorian()
        if (first.month == last.month) {
            "${first.monthNamePersian()} ${NumeralUtils.formatInt(first.year, useFa)}"
        } else {
            "${first.monthNamePersian()} – ${last.monthNamePersian()} ${NumeralUtils.formatInt(last.year, useFa)}"
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero banner with live digital clock and today's 3 calendars
        item {
            TodayHeroBanner(
                today = uiState.today,
                clock = clock,
                hijriOffsetDays = settings.hijriOffsetDays,
                usePersianNumerals = useFa,
                onCopy = {
                    val text = NumeralUtils.buildShareableDateText(
                        uiState.today,
                        settings.hijriOffsetDays,
                        useFa
                    )
                    copyTextToClipboard(context, "تاریخ امروز", text)
                    onNotifyMessage("تاریخ امروز در حافظه کپی شد")
                },
                onShare = {
                    val text = NumeralUtils.buildShareableDateText(
                        uiState.today,
                        settings.hijriOffsetDays,
                        useFa
                    )
                    shareText(context, text)
                },
                onJumpToday = onGoToToday
            )
        }

        // View mode switcher + Search + Today button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                    CalendarViewMode.entries.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = idx,
                                count = CalendarViewMode.entries.size
                            ),
                            selected = uiState.viewMode == mode,
                            onClick = { onSetViewMode(mode) },
                            modifier = Modifier.testTag("view_mode_${mode.name.lowercase()}")
                        ) {
                            Text(
                                text = mode.labelFa,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        }
                    }
                }

                IconButton(
                    onClick = { showGoToDateDialog = true },
                    modifier = Modifier.testTag("search_date_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "جستجوی تاریخ",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Month & Year Header bar
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = {
                            if (uiState.viewMode == CalendarViewMode.YEARLY) {
                                onNavigateYear(-1)
                            } else {
                                onNavigateMonth(-1)
                            }
                        },
                        modifier = Modifier.testTag("prev_month_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "ماه قبل"
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showMonthYearPicker = true }
                            .padding(vertical = 4.dp)
                            .testTag("month_year_header_button")
                    ) {
                        Text(
                            text = if (uiState.viewMode == CalendarViewMode.YEARLY) {
                                "سال ${NumeralUtils.formatInt(uiState.displayedYear, useFa)}"
                            } else {
                                "$displayedMonthName ${NumeralUtils.formatInt(uiState.displayedYear, useFa)}"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (uiState.viewMode != CalendarViewMode.YEARLY) {
                            Text(
                                text = monthRangeGreg,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            if (uiState.viewMode == CalendarViewMode.YEARLY) {
                                onNavigateYear(1)
                            } else {
                                onNavigateMonth(1)
                            }
                        },
                        modifier = Modifier.testTag("next_month_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "ماه بعد"
                        )
                    }
                }
            }
        }

        // Quick Today pill when browsing away from today
        if (uiState.displayedYear != uiState.today.year ||
            uiState.displayedMonth != uiState.today.month ||
            uiState.selectedDate != uiState.today
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    AssistChip(
                        onClick = onGoToToday,
                        label = { Text("بازگشت به امروز (${NumeralUtils.formatJalaliMedium(uiState.today, useFa)})") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Today,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            leadingIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("return_to_today_chip")
                    )
                }
            }
        }

        // Calendar view body (Monthly / Weekly / Yearly)
        item {
            AnimatedContent(
                targetState = uiState.viewMode,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(150)) },
                label = "calendar_view_mode"
            ) { mode ->
                when (mode) {
                    CalendarViewMode.MONTHLY -> CalendarMonthGrid(
                        year = uiState.displayedYear,
                        month = uiState.displayedMonth,
                        today = uiState.today,
                        selectedDate = uiState.selectedDate,
                        settings = settings,
                        getOccasionsForDate = getOccasionsForDate,
                        getEventsForDate = getEventsForDate,
                        onDateSelected = onSelectDate
                    )
                    CalendarViewMode.WEEKLY -> CalendarWeekView(
                        selectedDate = uiState.selectedDate,
                        today = uiState.today,
                        settings = settings,
                        getOccasionsForDate = getOccasionsForDate,
                        getEventsForDate = getEventsForDate,
                        onDateSelected = onSelectDate
                    )
                    CalendarViewMode.YEARLY -> CalendarYearView(
                        year = uiState.displayedYear,
                        today = uiState.today,
                        selectedDate = uiState.selectedDate,
                        settings = settings,
                        getOccasionsForDate = getOccasionsForDate,
                        onMonthClick = { m ->
                            onJumpToMonthYear(uiState.displayedYear, m)
                            onSetViewMode(CalendarViewMode.MONTHLY)
                        }
                    )
                }
            }
        }

        // Selected Date Detail Card
        if (uiState.viewMode != CalendarViewMode.YEARLY) {
            item {
                val sel = uiState.selectedDate
                val greg = sel.toGregorian()
                val isl = sel.toIslamic(settings.hijriOffsetDays)
                val isHoliday = settings.showHolidays && selectedOccasions.any { it.isHoliday }
                val isRed = sel.isFriday() || isHoliday

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("selected_day_detail_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = NumeralUtils.formatJalaliFull(sel, useFa),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isRed) extendedColors.holidayRed else MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "میلادی: ${NumeralUtils.formatGregorianMedium(greg, useFa)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "قمری: ${NumeralUtils.formatIslamicMedium(isl, useFa)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        val txt = NumeralUtils.buildShareableDateText(
                                            sel,
                                            settings.hijriOffsetDays,
                                            useFa
                                        )
                                        copyTextToClipboard(context, "تاریخ انتخاب‌شده", txt)
                                        onNotifyMessage("تاریخ انتخاب‌شده کپی شد")
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = "کپی تاریخ انتخاب‌شده",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val txt = NumeralUtils.buildShareableDateText(
                                            sel,
                                            settings.hijriOffsetDays,
                                            useFa
                                        )
                                        shareText(context, txt)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Share,
                                        contentDescription = "اشتراک‌گذاری تاریخ انتخاب‌شده",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        // Occasions list
                        if (selectedOccasions.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                selectedOccasions.forEach { occ ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (occ.isHoliday) {
                                            extendedColors.holidayRedContainer.copy(alpha = 0.65f)
                                        } else {
                                            extendedColors.occasionGoldContainer.copy(alpha = 0.65f)
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Celebration,
                                                contentDescription = null,
                                                tint = if (occ.isHoliday) extendedColors.holidayRed else extendedColors.occasionGold,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = occ.title,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (occ.isHoliday) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (occ.isHoliday) extendedColors.holidayRed else MaterialTheme.colorScheme.onSurface
                                                )
                                                val sub = buildString {
                                                    append(occ.calendarType.labelFa)
                                                    if (occ.isHoliday) append(" • تعطیل رسمی")
                                                    else append(" • ${occ.category.labelFa}")
                                                }
                                                Text(
                                                    text = sub,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Personal events for this day
                        if (selectedEvents.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                selectedEvents.forEach { ev ->
                                    val tagColor = EventTagColors.getOrElse(ev.colorIndex) {
                                        MaterialTheme.colorScheme.primary
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            ColorDot(color = tagColor, sizeDp = 10)
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = ev.title,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                val meta = buildString {
                                                    append(
                                                        if (ev.isAllDay) "تمام‌روز"
                                                        else "${NumeralUtils.formatTime(ev.startHour, ev.startMinute, useFa)} تا ${NumeralUtils.formatTime(ev.endHour, ev.endMinute, useFa)}"
                                                    )
                                                    if (ev.recurrenceType() != RecurrenceType.NONE) {
                                                        append(" • ${ev.recurrenceType().labelFa}")
                                                    }
                                                }
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    if (ev.reminderEnabled) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.NotificationsActive,
                                                            contentDescription = "دارای یادآور",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = meta,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            IconButton(onClick = { onEditEvent(ev) }) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Edit,
                                                    contentDescription = "ویرایش",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            IconButton(onClick = { onDeleteEvent(ev) }) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Delete,
                                                    contentDescription = "حذف",
                                                    tint = extendedColors.holidayRed,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (selectedOccasions.isEmpty()) {
                            Text(
                                text = "مناسبت یا یادداشتی برای این روز ثبت نشده است.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Button(
                            onClick = { onAddEventForDate(sel) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("add_event_selected_day_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("افزودن رویداد یا یادداشت برای این روز")
                        }
                    }
                }
            }
        }

        // Bottom legend
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendItem(color = extendedColors.holidayRed, label = "جمعه / تعطیل")
                LegendItem(color = extendedColors.occasionGold, label = "مناسبت")
                LegendItem(color = MaterialTheme.colorScheme.primary, label = "یادداشت شخصی")
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showMonthYearPicker) {
        MonthYearPickerDialog(
            initialYear = uiState.displayedYear,
            initialMonth = uiState.displayedMonth,
            usePersianNumerals = useFa,
            onDismiss = { showMonthYearPicker = false },
            onConfirm = { y, m ->
                onJumpToMonthYear(y, m)
                showMonthYearPicker = false
            }
        )
    }

    if (showGoToDateDialog) {
        GoToDateDialog(
            initialDate = uiState.selectedDate,
            usePersianNumerals = useFa,
            onDismiss = { showGoToDateDialog = false },
            onSelectDate = { date ->
                onSelectDate(date)
                showGoToDateDialog = false
            }
        )
    }
}

@Composable
private fun LegendItem(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
