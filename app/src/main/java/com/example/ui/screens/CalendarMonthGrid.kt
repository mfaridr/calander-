package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.calendar.JalaliDate
import com.example.core.calendar.NumeralUtils
import com.example.core.calendar.PersianCalendarMath
import com.example.core.calendar.PersianCalendarNames
import com.example.core.holidays.Occasion
import com.example.data.db.PersonalEventEntity
import com.example.data.settings.CalendarSettings
import com.example.ui.components.ColorDot
import com.example.ui.theme.LocalExtendedColors

@Composable
fun CalendarMonthGrid(
    year: Int,
    month: Int,
    today: JalaliDate,
    selectedDate: JalaliDate,
    settings: CalendarSettings,
    getOccasionsForDate: (JalaliDate) -> List<Occasion>,
    getEventsForDate: (JalaliDate) -> List<PersonalEventEntity>,
    onDateSelected: (JalaliDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalExtendedColors.current
    val firstDayOffsetIndex = settings.firstDayOfWeek.persianWeekdayIndex

    val orderedWeekdayHeaders = remember(firstDayOffsetIndex) {
        (0..6).map { i ->
            val actualIdx = (firstDayOffsetIndex + i) % 7
            actualIdx to PersianCalendarNames.persianWeekdaysShort[actualIdx]
        }
    }

    val monthCells = remember(year, month, firstDayOffsetIndex) {
        val monthLength = PersianCalendarMath.jalaliMonthLength(year, month)
        val firstOfMonth = JalaliDate(year, month, 1)
        val firstDow = firstOfMonth.persianDayOfWeek()
        val leadingEmpty = (firstDow - firstDayOffsetIndex + 7) % 7
        val totalCells = ((leadingEmpty + monthLength + 6) / 7) * 7
        val cells = ArrayList<JalaliDate?>(totalCells)
        repeat(leadingEmpty) { cells.add(null) }
        for (d in 1..monthLength) {
            cells.add(JalaliDate(year, month, d))
        }
        while (cells.size < totalCells) {
            cells.add(null)
        }
        cells.chunked(7)
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            // Weekday headers row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                orderedWeekdayHeaders.forEach { (dowIndex, label) ->
                    val isFridayHeader = dowIndex == 6
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isFridayHeader) {
                                extendedColors.holidayRed
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Weeks rows
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                monthCells.forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        week.forEach { date ->
                            if (date == null) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(0.92f)
                                )
                            } else {
                                val occasions = remember(date, settings.hijriOffsetDays, settings.showHolidays) {
                                    getOccasionsForDate(date)
                                }
                                val dayEvents = remember(date, getEventsForDate) {
                                    getEventsForDate(date)
                                }
                                val isHoliday = settings.showHolidays && occasions.any { it.isHoliday }
                                val isFriday = date.isFriday()
                                val isToday = date == today
                                val isSelected = date == selectedDate

                                DayCell(
                                    date = date,
                                    isToday = isToday,
                                    isSelected = isSelected,
                                    isRed = isFriday || isHoliday,
                                    hasOccasion = occasions.isNotEmpty(),
                                    hasEvent = dayEvents.isNotEmpty(),
                                    settings = settings,
                                    onClick = { onDateSelected(date) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: JalaliDate,
    isToday: Boolean,
    isSelected: Boolean,
    isRed: Boolean,
    hasOccasion: Boolean,
    hasEvent: Boolean,
    settings: CalendarSettings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalExtendedColors.current
    val gregorian = remember(date) { date.toGregorian() }
    val islamic = remember(date, settings.hijriOffsetDays) { date.toIslamic(settings.hijriOffsetDays) }

    val targetBg = when {
        isSelected && isRed -> extendedColors.holidayRed
        isSelected -> MaterialTheme.colorScheme.primary
        isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        isRed -> extendedColors.holidayRedContainer.copy(alpha = 0.45f)
        else -> Color.Transparent
    }
    val bgColor by animateColorAsState(
        targetValue = targetBg,
        animationSpec = spring(),
        label = "cell_bg"
    )

    val textColor = when {
        isSelected -> Color.White
        isRed -> extendedColors.holidayRed
        isToday -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    val subTextColor = when {
        isSelected -> Color.White.copy(alpha = 0.85f)
        isRed -> extendedColors.holidayRed.copy(alpha = 0.78f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
    }

    val borderModifier = if (isToday && !isSelected) {
        Modifier.border(
            width = 1.5.dp,
            color = if (isRed) extendedColors.holidayRed else MaterialTheme.colorScheme.primary,
            shape = RoundedCornerShape(14.dp)
        )
    } else {
        Modifier
    }

    val cellDescription = buildString {
        append(NumeralUtils.formatJalaliFull(date, settings.usePersianNumerals))
        if (isToday) append("، امروز")
        if (isRed) append("، تعطیل")
        if (hasEvent) append("، دارای یادداشت")
    }

    Box(
        modifier = modifier
            .aspectRatio(0.92f)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .then(borderModifier)
            .clickable(onClick = onClick)
            .semantics { contentDescription = cellDescription }
            .testTag("day_cell_${date.year}_${date.month}_${date.day}"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(vertical = 2.dp)
        ) {
            Text(
                text = NumeralUtils.formatInt(date.day, settings.usePersianNumerals),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (isToday || isSelected || isRed) FontWeight.Bold else FontWeight.Medium,
                color = textColor,
                lineHeight = 18.sp
            )

            if (settings.showGregorianInCells || settings.showIslamicInCells) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (settings.showGregorianInCells) {
                        Text(
                            text = NumeralUtils.formatInt(gregorian.day, false),
                            fontSize = 9.5.sp,
                            lineHeight = 11.sp,
                            color = subTextColor
                        )
                    }
                    if (settings.showIslamicInCells) {
                        Text(
                            text = NumeralUtils.formatInt(islamic.day, settings.usePersianNumerals),
                            fontSize = 9.5.sp,
                            lineHeight = 11.sp,
                            color = if (isSelected) Color.White.copy(alpha = 0.85f) else extendedColors.occasionGold
                        )
                    }
                }
            }

            // Indicator dots
            if (hasOccasion || hasEvent) {
                Spacer(modifier = Modifier.height(2.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (hasOccasion) {
                        ColorDot(
                            color = if (isSelected) Color.White else extendedColors.occasionGold,
                            sizeDp = 4
                        )
                    }
                    if (hasEvent) {
                        ColorDot(
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.primary,
                            sizeDp = 4
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}
