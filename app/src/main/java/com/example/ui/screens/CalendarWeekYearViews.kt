package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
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
fun CalendarWeekView(
    selectedDate: JalaliDate,
    today: JalaliDate,
    settings: CalendarSettings,
    getOccasionsForDate: (JalaliDate) -> List<Occasion>,
    getEventsForDate: (JalaliDate) -> List<PersonalEventEntity>,
    onDateSelected: (JalaliDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalExtendedColors.current
    val firstDowIdx = settings.firstDayOfWeek.persianWeekdayIndex
    val weekDates = remember(selectedDate, firstDowIdx) {
        val diff = (selectedDate.persianDayOfWeek() - firstDowIdx + 7) % 7
        val start = selectedDate.plusDays(-diff)
        (0..6).map { start.plusDays(it) }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Horizontal 7-day strip
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                weekDates.forEach { date ->
                    val occasions = getOccasionsForDate(date)
                    val isHoliday = settings.showHolidays && occasions.any { it.isHoliday }
                    val isRed = date.isFriday() || isHoliday
                    val isSelected = date == selectedDate
                    val isToday = date == today

                    val bg = when {
                        isSelected && isRed -> extendedColors.holidayRed
                        isSelected -> MaterialTheme.colorScheme.primary
                        isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        isRed -> extendedColors.holidayRedContainer.copy(alpha = 0.35f)
                        else -> Color.Transparent
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(bg)
                            .clickable { onDateSelected(date) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = PersianCalendarNames.persianWeekdaysShort[date.persianDayOfWeek()],
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White.copy(alpha = 0.9f) else if (isRed) extendedColors.holidayRed else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = NumeralUtils.formatInt(date.day, settings.usePersianNumerals),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else if (isRed) extendedColors.holidayRed else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Daily breakdown cards for the week
        weekDates.forEach { date ->
            val occasions = getOccasionsForDate(date)
            val events = getEventsForDate(date)
            val isHoliday = settings.showHolidays && occasions.any { it.isHoliday }
            val isRed = date.isFriday() || isHoliday
            val isSelected = date == selectedDate

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLowest
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isSelected) {
                            Modifier.border(
                                1.5.dp,
                                MaterialTheme.colorScheme.primary,
                                RoundedCornerShape(16.dp)
                            )
                        } else Modifier
                    )
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onDateSelected(date) }
                    .testTag("week_row_${date.year}_${date.month}_${date.day}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.width(78.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = date.weekdayName(),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isRed) extendedColors.holidayRed else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = NumeralUtils.formatInt(date.day, settings.usePersianNumerals),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isRed) extendedColors.holidayRed else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = date.monthName(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (occasions.isEmpty() && events.isEmpty()) {
                            Text(
                                text = NumeralUtils.formatGregorianMedium(
                                    date.toGregorian(),
                                    settings.usePersianNumerals
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            occasions.forEach { occ ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ColorDot(
                                        color = if (occ.isHoliday) extendedColors.holidayRed else extendedColors.occasionGold,
                                        sizeDp = 8
                                    )
                                    Text(
                                        text = occ.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (occ.isHoliday) extendedColors.holidayRed else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = if (occ.isHoliday) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                            events.forEach { ev ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ColorDot(color = MaterialTheme.colorScheme.primary, sizeDp = 8)
                                    Text(
                                        text = ev.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CalendarYearView(
    year: Int,
    today: JalaliDate,
    selectedDate: JalaliDate,
    settings: CalendarSettings,
    getOccasionsForDate: (JalaliDate) -> List<Occasion>,
    onMonthClick: (month: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalExtendedColors.current
    val firstDowIdx = settings.firstDayOfWeek.persianWeekdayIndex
    val isLeap = PersianCalendarMath.isLeapJalaliYear(year)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (isLeap) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = extendedColors.occasionGoldContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "سال ${NumeralUtils.formatInt(year, settings.usePersianNumerals)} یک سال کبیسه است (اسفند ۳۰ روزه)",
                    style = MaterialTheme.typography.bodySmall,
                    color = extendedColors.occasionGold,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp)
                )
            }
        }

        val rows = (1..12).chunked(2)
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { month ->
                    MiniMonthCard(
                        year = year,
                        month = month,
                        today = today,
                        selectedDate = selectedDate,
                        firstDowIdx = firstDowIdx,
                        settings = settings,
                        getOccasionsForDate = getOccasionsForDate,
                        onClick = { onMonthClick(month) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniMonthCard(
    year: Int,
    month: Int,
    today: JalaliDate,
    selectedDate: JalaliDate,
    firstDowIdx: Int,
    settings: CalendarSettings,
    getOccasionsForDate: (JalaliDate) -> List<Occasion>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalExtendedColors.current
    val monthLength = PersianCalendarMath.jalaliMonthLength(year, month)
    val leading = (JalaliDate(year, month, 1).persianDayOfWeek() - firstDowIdx + 7) % 7
    val totalCells = ((leading + monthLength + 6) / 7) * 7
    val cells = remember(year, month, firstDowIdx) {
        val list = ArrayList<Int?>(totalCells)
        repeat(leading) { list.add(null) }
        for (d in 1..monthLength) list.add(d)
        while (list.size < totalCells) list.add(null)
        list.chunked(7)
    }

    val isCurrentMonth = today.year == year && today.month == month
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = if (isCurrentMonth) 2.dp else 1.dp,
        modifier = modifier
            .then(
                if (isCurrentMonth) {
                    Modifier.border(
                        1.5.dp,
                        MaterialTheme.colorScheme.primary,
                        RoundedCornerShape(16.dp)
                    )
                } else Modifier
            )
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("mini_month_$month")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = PersianCalendarNames.jalaliMonths[month - 1],
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isCurrentMonth) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${NumeralUtils.formatInt(monthLength, settings.usePersianNumerals)} روز",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            cells.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    week.forEach { day ->
                        if (day == null) {
                            Spacer(modifier = Modifier.weight(1f).height(24.dp))
                        } else {
                            val date = JalaliDate(year, month, day)
                            val isToday = date == today
                            val isSel = date == selectedDate
                            val isRed = date.isFriday() || (
                                settings.showHolidays &&
                                    getOccasionsForDate(date).any { it.isHoliday }
                                )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(24.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        when {
                                            isToday -> MaterialTheme.colorScheme.primary
                                            isSel -> MaterialTheme.colorScheme.primaryContainer
                                            else -> Color.Transparent
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = NumeralUtils.formatInt(day, settings.usePersianNumerals),
                                    fontSize = 12.sp,
                                    fontWeight = if (isToday || isRed) FontWeight.Bold else FontWeight.Medium,
                                    color = when {
                                        isToday -> Color.White
                                        isRed -> extendedColors.holidayRed
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
