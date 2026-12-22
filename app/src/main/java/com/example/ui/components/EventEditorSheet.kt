package com.example.ui.components

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.calendar.JalaliDate
import com.example.core.calendar.NumeralUtils
import com.example.data.db.EventEntryType
import com.example.data.db.PersonalEventEntity
import com.example.data.db.RecurrenceType
import com.example.ui.theme.EventTagColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventEditorSheet(
    initialDate: JalaliDate,
    existingEvent: PersonalEventEntity?,
    usePersianNumerals: Boolean,
    onDismiss: () -> Unit,
    onSave: (PersonalEventEntity) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember { mutableStateOf(existingEvent?.title.orEmpty()) }
    var description by remember { mutableStateOf(existingEvent?.description.orEmpty()) }
    var selectedDate by remember { mutableStateOf(existingEvent?.toJalaliDate() ?: initialDate) }
    var startHour by remember { mutableIntStateOf(existingEvent?.startHour ?: 9) }
    var startMinute by remember { mutableIntStateOf(existingEvent?.startMinute ?: 0) }
    var endHour by remember { mutableIntStateOf(existingEvent?.endHour ?: 10) }
    var endMinute by remember { mutableIntStateOf(existingEvent?.endMinute ?: 0) }
    var isAllDay by remember { mutableStateOf(existingEvent?.isAllDay ?: false) }
    var reminderEnabled by remember { mutableStateOf(existingEvent?.reminderEnabled ?: false) }
    var reminderMinutesBefore by remember { mutableIntStateOf(existingEvent?.reminderMinutesBefore ?: 15) }
    var recurrence by remember { mutableStateOf(existingEvent?.recurrenceType() ?: RecurrenceType.NONE) }
    var entryType by remember { mutableStateOf(existingEvent?.eventEntryType() ?: EventEntryType.EVENT) }
    var colorIndex by remember { mutableIntStateOf(existingEvent?.colorIndex ?: 0) }
    var showDatePicker by remember { mutableStateOf(false) }
    var titleError by remember { mutableStateOf(false) }

    val advanceOptions = listOf(
        0 to "در زمان شروع",
        10 to "${NumeralUtils.formatInt(10, usePersianNumerals)} دقیقه قبل",
        15 to "${NumeralUtils.formatInt(15, usePersianNumerals)} دقیقه قبل",
        30 to "${NumeralUtils.formatInt(30, usePersianNumerals)} دقیقه قبل",
        60 to "${NumeralUtils.formatInt(1, usePersianNumerals)} ساعت قبل",
        1440 to "${NumeralUtils.formatInt(1, usePersianNumerals)} روز قبل"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (existingEvent == null) "افزودن رویداد / یادداشت" else "ویرایش رویداد",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            // Entry Type selector
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EventEntryType.entries.forEach { type ->
                    FilterChip(
                        selected = entryType == type,
                        onClick = { entryType = type },
                        label = { Text(type.labelFa) },
                        modifier = Modifier.testTag("editor_type_${type.key}")
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    titleError = false
                },
                label = { Text("عنوان") },
                isError = titleError,
                supportingText = if (titleError) {
                    { Text("لطفاً عنوان رویداد را وارد کنید") }
                } else null,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("event_title_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("توضیحات / یادداشت (اختیاری)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("event_desc_input")
            )

            // Date selector
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showDatePicker = true }
                    .testTag("event_date_picker_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "تاریخ: ${NumeralUtils.formatJalaliFull(selectedDate, usePersianNumerals)}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // All-day toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("رویداد تمام‌روز", style = MaterialTheme.typography.bodyLarge)
                Switch(
                    checked = isAllDay,
                    onCheckedChange = { isAllDay = it },
                    modifier = Modifier.testTag("event_allday_switch")
                )
            }

            // Start & End Time
            if (!isAllDay) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TimeChipButton(
                        label = "شروع",
                        timeText = NumeralUtils.formatTime(startHour, startMinute, usePersianNumerals),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, h, m ->
                                    startHour = h
                                    startMinute = m
                                    if (endHour < h || (endHour == h && endMinute <= m)) {
                                        endHour = (h + 1).coerceAtMost(23)
                                        endMinute = m
                                    }
                                },
                                startHour,
                                startMinute,
                                true
                            ).show()
                        }
                    )
                    TimeChipButton(
                        label = "پایان",
                        timeText = NumeralUtils.formatTime(endHour, endMinute, usePersianNumerals),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, h, m ->
                                    endHour = h
                                    endMinute = m
                                },
                                endHour,
                                endMinute,
                                true
                            ).show()
                        }
                    )
                }
            }

            // Reminder toggle + advance notice
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text("اعلان یادآور", style = MaterialTheme.typography.bodyLarge)
                    }
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { reminderEnabled = it },
                        modifier = Modifier.testTag("event_reminder_switch")
                    )
                }

                if (reminderEnabled && !isAllDay) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        advanceOptions.forEach { (minutes, label) ->
                            FilterChip(
                                selected = reminderMinutesBefore == minutes,
                                onClick = { reminderMinutesBefore = minutes },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            // Recurrence selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Repeat,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text("تکرار رویداد", style = MaterialTheme.typography.bodyLarge)
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RecurrenceType.entries.forEach { option ->
                        FilterChip(
                            selected = recurrence == option,
                            onClick = { recurrence = option },
                            label = { Text(option.labelFa) },
                            modifier = Modifier.testTag("recurrence_${option.key}")
                        )
                    }
                }
            }

            // Color tag
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("رنگ برچسب", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    EventTagColors.forEachIndexed { idx, color ->
                        val selected = colorIndex == idx
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { colorIndex = idx },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (selected) 2.5.dp else 0.dp,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "انتخاب شده",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Text("انصراف")
                }
                Button(
                    onClick = {
                        if (title.isBlank()) {
                            titleError = true
                            return@Button
                        }
                        onSave(
                            PersonalEventEntity(
                                id = existingEvent?.id ?: 0L,
                                title = title.trim(),
                                description = description.trim(),
                                jalaliYear = selectedDate.year,
                                jalaliMonth = selectedDate.month,
                                jalaliDay = selectedDate.day,
                                startHour = startHour,
                                startMinute = startMinute,
                                endHour = endHour,
                                endMinute = endMinute,
                                isAllDay = isAllDay,
                                reminderEnabled = reminderEnabled,
                                reminderMinutesBefore = reminderMinutesBefore,
                                recurrence = recurrence.key,
                                entryType = entryType.key,
                                colorIndex = colorIndex,
                                createdAtMillis = existingEvent?.createdAtMillis ?: System.currentTimeMillis()
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("save_event_button")
                ) {
                    Text(if (existingEvent == null) "ذخیره رویداد" else "ثبت تغییرات")
                }
            }
        }
    }

    if (showDatePicker) {
        GoToDateDialog(
            initialDate = selectedDate,
            usePersianNumerals = usePersianNumerals,
            onDismiss = { showDatePicker = false },
            onSelectDate = {
                selectedDate = it
                showDatePicker = false
            }
        )
    }
}

@Composable
private fun TimeChipButton(
    label: String,
    timeText: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.AccessTime,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "$label: $timeText",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
