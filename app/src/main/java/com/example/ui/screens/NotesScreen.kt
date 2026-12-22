package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.calendar.JalaliDate
import com.example.core.calendar.NumeralUtils
import com.example.data.db.PersonalEventEntity
import com.example.data.db.RecurrenceType
import com.example.data.repository.EventRepository
import com.example.ui.components.ColorDot
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.EventTagColors
import com.example.ui.theme.LocalExtendedColors

private enum class NotesFilter(val labelFa: String) {
    UPCOMING("پیش‌رو"),
    ALL("همه"),
    REMINDERS("دارای یادآور")
}

@Composable
fun NotesScreen(
    today: JalaliDate,
    events: List<PersonalEventEntity>,
    usePersianNumerals: Boolean,
    onAddEvent: () -> Unit,
    onEditEvent: (PersonalEventEntity) -> Unit,
    onDeleteEvent: (PersonalEventEntity) -> Unit,
    onJumpToDate: (JalaliDate) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(NotesFilter.UPCOMING) }
    var pendingDelete by remember { mutableStateOf<PersonalEventEntity?>(null) }

    val displayed = remember(events, searchQuery, filter, today) {
        val q = searchQuery.trim()
        events
            .filter { ev ->
                if (q.isBlank()) true
                else ev.title.contains(q, ignoreCase = true) || ev.description.contains(q, ignoreCase = true)
            }
            .mapNotNull { ev ->
                val nextDate = EventRepository.nextOccurrenceOnOrAfter(ev, today)
                when (filter) {
                    NotesFilter.UPCOMING -> nextDate?.let { ev to it }
                    NotesFilter.ALL -> ev to (nextDate ?: ev.toJalaliDate())
                    NotesFilter.REMINDERS -> if (ev.reminderEnabled) ev to (nextDate ?: ev.toJalaliDate()) else null
                }
            }
            .sortedBy { it.second.toSortKey() * 10000 + it.first.startHour * 60 + it.first.startMinute }
    }

    androidx.compose.foundation.layout.Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "یادداشت‌ها و رویدادهای شخصی",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${NumeralUtils.formatInt(events.size, usePersianNumerals)} مورد ذخیره‌شده روی دستگاه (پایگاه داده محلی Room)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("جستجو در عنوان یا توضیحات...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "پاک کردن جستجو")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("notes_search_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NotesFilter.entries.forEach { f ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text(f.labelFa) },
                        modifier = Modifier.testTag("notes_filter_${f.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (displayed.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Outlined.EditNote,
                    title = if (events.isEmpty()) "هنوز یادداشتی ثبت نشده است" else "موردی مطابق فیلتر یافت نشد",
                    subtitle = "رویدادها، قرارها و یادآورهای روزانه، هفتگی، ماهانه یا سالانه خود را اضافه کنید.",
                    actionLabel = "افزودن اولین رویداد",
                    onAction = onAddEvent
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(displayed, key = { it.first.id }) { (ev, displayDate) ->
                        PersonalEventCard(
                            event = ev,
                            displayDate = displayDate,
                            today = today,
                            usePersianNumerals = usePersianNumerals,
                            onCardClick = { onJumpToDate(displayDate) },
                            onEdit = { onEditEvent(ev) },
                            onDelete = { pendingDelete = ev }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddEvent,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("notes_add_fab")
        ) {
            Icon(Icons.Filled.Add, contentDescription = "افزودن رویداد جدید")
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("حذف رویداد", fontWeight = FontWeight.Bold) },
            text = { Text("آیا از حذف «${target.title}» مطمئن هستید؟ این عملیات قابل بازگشت نیست.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteEvent(target)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.testTag("confirm_delete_event_button")
                ) {
                    Text("حذف")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("انصراف")
                }
            }
        )
    }
}

@Composable
private fun PersonalEventCard(
    event: PersonalEventEntity,
    displayDate: JalaliDate,
    today: JalaliDate,
    usePersianNumerals: Boolean,
    onCardClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val extendedColors = LocalExtendedColors.current
    val tagColor = EventTagColors.getOrElse(event.colorIndex) { MaterialTheme.colorScheme.primary }
    val diffDays = displayDate.toJulianDay() - today.toJulianDay()
    val relativeLabel = when {
        diffDays == 0 -> "امروز"
        diffDays == 1 -> "فردا"
        diffDays > 1 -> "${NumeralUtils.formatInt(diffDays, usePersianNumerals)} روز دیگر"
        else -> "${NumeralUtils.formatInt(-diffDays, usePersianNumerals)} روز پیش"
    }

    Surface(
        onClick = onCardClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("personal_event_card_${event.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ColorDot(color = tagColor, sizeDp = 10)
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${NumeralUtils.formatJalaliMedium(displayDate, usePersianNumerals)}  •  $relativeLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "ویرایش رویداد",
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "حذف رویداد",
                        tint = extendedColors.holidayRed,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            if (event.description.isNotBlank()) {
                Text(
                    text = event.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (event.isAllDay) {
                        "تمام‌روز"
                    } else {
                        "${NumeralUtils.formatTime(event.startHour, event.startMinute, usePersianNumerals)} – ${
                            NumeralUtils.formatTime(event.endHour, event.endMinute, usePersianNumerals)
                        }"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (event.reminderEnabled) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "یادآور فعال",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (event.recurrenceType() != RecurrenceType.NONE) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Repeat,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = event.recurrenceType().labelFa,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }
}
