package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.BirdProfileEntity
import com.example.data.model.ScheduleEndMode
import com.example.data.model.ScheduleEntity
import com.example.data.model.ScheduleRepeatType
import com.example.data.model.SequenceEntity
import com.example.localization.LocalAppStrings
import com.example.scheduling.SessionScheduler
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonoTimeText
import com.example.ui.components.SimpleTimePickerDialog
import com.example.ui.components.WelfareNoticeCard
import com.example.utils.Formatters
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SchedulerScreen(
    schedules: List<ScheduleEntity>,
    sequences: List<SequenceEntity>,
    profiles: List<BirdProfileEntity>,
    settings: AppSettings,
    canScheduleExact: Boolean,
    nextTriggerLookup: (ScheduleEntity) -> Long?,
    onSaveSchedule: (ScheduleEntity) -> Unit,
    onToggleEnabled: (ScheduleEntity, Boolean) -> Unit,
    onDeleteSchedule: (String) -> Unit,
    onStartNow: (ScheduleEntity) -> Unit,
    onOpenStudio: () -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    var editingSchedule by remember { mutableStateOf<ScheduleEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var deletingSchedule by remember { mutableStateOf<ScheduleEntity?>(null) }

    val seqMap = remember(sequences) { sequences.associateBy { it.id } }
    val profileMap = remember(profiles) { profiles.associateBy { it.id } }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("scheduler_add_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = s.newSchedule)
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Exact Alarm status & guidance
            item {
                if (canScheduleExact) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(s.exactAlarmGranted, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                } else {
                    WelfareNoticeCard(
                        title = s.exactAlarmMissingTitle,
                        body = s.exactAlarmMissingBody,
                        dismissLabel = s.openExactAlarmSettings,
                        onDismiss = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                        }
                                    )
                                }
                            }
                        }
                    )
                }
            }

            // Battery optimization guidance
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.BatteryChargingFull, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.batteryGuidanceTitle, style = MaterialTheme.typography.titleSmall)
                            Text(s.batteryGuidanceBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                            }
                        }) {
                            Text(s.openBatterySettings)
                        }
                    }
                }
            }

            if (settings.nightRestrictionEnabled) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${s.nightQuietHoursActive}: ${Formatters.formatTime(settings.nightStartHour, 0)} – ${Formatters.formatTime(settings.nightEndHour, 0)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            if (schedules.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Schedule,
                        title = s.emptySchedulerTitle,
                        body = if (sequences.isEmpty()) s.needSequenceFirst else s.emptySchedulerBody,
                        actionLabel = if (sequences.isEmpty()) s.openStudio else s.newSchedule,
                        onAction = {
                            if (sequences.isEmpty()) onOpenStudio() else showCreateDialog = true
                        }
                    )
                }
            } else {
                items(schedules, key = { it.id }) { sch ->
                    val seqName = seqMap[sch.sequenceId]?.name ?: s.unknown
                    val profileName = sch.birdProfileId?.let { profileMap[it]?.name }
                    val nextMs = nextTriggerLookup(sch)
                    val endMode = ScheduleEndMode.fromKey(sch.endMode)
                    val repeatType = ScheduleRepeatType.fromKey(sch.repeatType)

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sch.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = listOfNotNull(seqName, profileName).joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = sch.isEnabled,
                                    onCheckedChange = { onToggleEnabled(sch, it) },
                                    modifier = Modifier.testTag("schedule_toggle_${sch.id}")
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                val timeRange = when (endMode) {
                                    ScheduleEndMode.AT_FIXED_TIME ->
                                        "${Formatters.formatTime(sch.startHour, sch.startMinute)} – ${Formatters.formatTime(sch.endHour, sch.endMinute)}"
                                    ScheduleEndMode.AFTER_DURATION ->
                                        "${Formatters.formatTime(sch.startHour, sch.startMinute)} (+${sch.durationMinutes} ${s.minutesUnit})"
                                    ScheduleEndMode.WHEN_SEQUENCE_FINISHES ->
                                        Formatters.formatTime(sch.startHour, sch.startMinute)
                                }
                                MonoTimeText(timeRange, color = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = when (repeatType) {
                                        ScheduleRepeatType.ONE_TIME -> s.repeatOneTime
                                        ScheduleRepeatType.DAILY -> s.repeatDaily
                                        ScheduleRepeatType.WEEKLY -> s.repeatWeekly
                                        ScheduleRepeatType.CUSTOM -> s.repeatCustom
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (repeatType == ScheduleRepeatType.WEEKLY || repeatType == ScheduleRepeatType.CUSTOM) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    DayOfWeek.entries.forEach { day ->
                                        val selected = SessionScheduler.isDaySelected(sch.weekdaysMask, day)
                                        if (selected) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    text = s.shortDays[day].orEmpty(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            nextMs?.let {
                                Text(
                                    text = "${s.nextScheduled}: ${Formatters.formatEpochDateTime(it)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(onClick = { onStartNow(sch) }) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(s.startNow)
                                }
                                Row {
                                    IconButton(onClick = { editingSchedule = sch }) {
                                        Icon(Icons.Default.Edit, contentDescription = s.edit)
                                    }
                                    IconButton(onClick = { deletingSchedule = sch }) {
                                        Icon(Icons.Default.Delete, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showCreateDialog) {
        if (sequences.isEmpty()) {
            AlertDialog(
                onDismissRequest = { showCreateDialog = false },
                title = { Text(s.schedulerTitle) },
                text = { Text(s.needSequenceFirst) },
                confirmButton = {
                    Button(onClick = { showCreateDialog = false; onOpenStudio() }) { Text(s.openStudio) }
                },
                dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text(s.cancel) } }
            )
        } else {
            ScheduleEditorDialog(
                initial = ScheduleEntity(
                    id = UUID.randomUUID().toString(),
                    name = "",
                    sequenceId = sequences.first().id
                ),
                sequences = sequences,
                profiles = profiles,
                isNew = true,
                onSave = {
                    onSaveSchedule(it)
                    showCreateDialog = false
                },
                onDismiss = { showCreateDialog = false }
            )
        }
    }

    editingSchedule?.let { existing ->
        ScheduleEditorDialog(
            initial = existing,
            sequences = sequences,
            profiles = profiles,
            isNew = false,
            onSave = {
                onSaveSchedule(it)
                editingSchedule = null
            },
            onDismiss = { editingSchedule = null }
        )
    }

    deletingSchedule?.let { sch ->
        ConfirmDialog(
            title = s.delete,
            message = s.deleteScheduleConfirm,
            confirmLabel = s.delete,
            cancelLabel = s.cancel,
            isDestructive = true,
            onConfirm = { onDeleteSchedule(sch.id) },
            onDismiss = { deletingSchedule = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ScheduleEditorDialog(
    initial: ScheduleEntity,
    sequences: List<SequenceEntity>,
    profiles: List<BirdProfileEntity>,
    isNew: Boolean,
    onSave: (ScheduleEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    var name by remember { mutableStateOf(initial.name) }
    var sequenceId by remember { mutableStateOf(initial.sequenceId) }
    var nextSequenceId by remember { mutableStateOf(initial.nextSequenceId) }
    var profileId by remember { mutableStateOf(initial.birdProfileId) }
    var startHour by remember { mutableIntStateOf(initial.startHour) }
    var startMinute by remember { mutableIntStateOf(initial.startMinute) }
    var endHour by remember { mutableIntStateOf(initial.endHour) }
    var endMinute by remember { mutableIntStateOf(initial.endMinute) }
    var durationMinText by remember { mutableStateOf(initial.durationMinutes.toString()) }
    var weekdaysMask by remember { mutableIntStateOf(initial.weekdaysMask) }
    var repeatType by remember { mutableStateOf(ScheduleRepeatType.fromKey(initial.repeatType)) }
    var endMode by remember { mutableStateOf(ScheduleEndMode.fromKey(initial.endMode)) }
    var repeatUntilEnd by remember { mutableStateOf(initial.repeatUntilEnd) }

    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    var seqMenuOpen by remember { mutableStateOf(false) }
    var nextSeqMenuOpen by remember { mutableStateOf(false) }
    var profMenuOpen by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) s.newSchedule else s.editSchedule) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(s.scheduleName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("schedule_name_input")
                )
                // Primary Sequence
                ExposedDropdownMenuBox(expanded = seqMenuOpen, onExpandedChange = { seqMenuOpen = it }) {
                    val label = sequences.firstOrNull { it.id == sequenceId }?.name.orEmpty()
                    OutlinedTextField(
                        value = label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(s.selectSequence) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(seqMenuOpen) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = seqMenuOpen, onDismissRequest = { seqMenuOpen = false }) {
                        sequences.forEach { seq ->
                            DropdownMenuItem(text = { Text(seq.name) }, onClick = { sequenceId = seq.id; seqMenuOpen = false })
                        }
                    }
                }
                // Optional Follow-up sequence
                ExposedDropdownMenuBox(expanded = nextSeqMenuOpen, onExpandedChange = { nextSeqMenuOpen = it }) {
                    val label = sequences.firstOrNull { it.id == nextSequenceId }?.name ?: s.none
                    OutlinedTextField(
                        value = label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(s.nextSequenceOptional) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(nextSeqMenuOpen) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = nextSeqMenuOpen, onDismissRequest = { nextSeqMenuOpen = false }) {
                        DropdownMenuItem(text = { Text(s.none) }, onClick = { nextSequenceId = null; nextSeqMenuOpen = false })
                        sequences.forEach { seq ->
                            DropdownMenuItem(text = { Text(seq.name) }, onClick = { nextSequenceId = seq.id; nextSeqMenuOpen = false })
                        }
                    }
                }
                // Optional Bird profile
                if (profiles.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = profMenuOpen, onExpandedChange = { profMenuOpen = it }) {
                        val label = profiles.firstOrNull { it.id == profileId }?.name ?: s.none
                        OutlinedTextField(
                            value = label,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(s.selectProfileOptional) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(profMenuOpen) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = profMenuOpen, onDismissRequest = { profMenuOpen = false }) {
                            DropdownMenuItem(text = { Text(s.none) }, onClick = { profileId = null; profMenuOpen = false })
                            profiles.forEach { p ->
                                DropdownMenuItem(text = { Text(p.name) }, onClick = { profileId = p.id; profMenuOpen = false })
                            }
                        }
                    }
                }
                // Times
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showStartPicker = true }, modifier = Modifier.weight(1f)) {
                        Text("${s.startTime}: ${Formatters.formatTime(startHour, startMinute)}")
                    }
                    if (endMode == ScheduleEndMode.AT_FIXED_TIME) {
                        OutlinedButton(onClick = { showEndPicker = true }, modifier = Modifier.weight(1f)) {
                            Text("${s.endTime}: ${Formatters.formatTime(endHour, endMinute)}")
                        }
                    }
                }
                // End mode
                Text(s.endModeLabel, style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        ScheduleEndMode.AT_FIXED_TIME to s.endAtFixedTime,
                        ScheduleEndMode.AFTER_DURATION to s.endAfterDuration,
                        ScheduleEndMode.WHEN_SEQUENCE_FINISHES to s.endWhenFinishes
                    ).forEach { (mode, label) ->
                        FilterChip(selected = endMode == mode, onClick = { endMode = mode }, label = { Text(label) })
                    }
                }
                if (endMode == ScheduleEndMode.AFTER_DURATION) {
                    OutlinedTextField(
                        value = durationMinText,
                        onValueChange = { durationMinText = it.filter { c -> c.isDigit() } },
                        label = { Text(s.sessionDurationMin) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (endMode != ScheduleEndMode.WHEN_SEQUENCE_FINISHES) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(s.repeatUntilEnd, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(checked = repeatUntilEnd, onCheckedChange = { repeatUntilEnd = it })
                    }
                }
                // Repeat type
                Text(s.repeatTypeLabel, style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        ScheduleRepeatType.ONE_TIME to s.repeatOneTime,
                        ScheduleRepeatType.DAILY to s.repeatDaily,
                        ScheduleRepeatType.WEEKLY to s.repeatWeekly,
                        ScheduleRepeatType.CUSTOM to s.repeatCustom
                    ).forEach { (type, label) ->
                        FilterChip(selected = repeatType == type, onClick = { repeatType = type }, label = { Text(label) })
                    }
                }
                if (repeatType == ScheduleRepeatType.WEEKLY || repeatType == ScheduleRepeatType.CUSTOM) {
                    Text(s.weekdaysLabel, style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DayOfWeek.entries.forEach { day ->
                            val selected = SessionScheduler.isDaySelected(weekdaysMask, day)
                            FilterChip(
                                selected = selected,
                                onClick = { weekdaysMask = SessionScheduler.toggleDayBit(weekdaysMask, day) },
                                label = { Text(s.shortDays[day].orEmpty()) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val seqNameFallback = sequences.firstOrNull { it.id == sequenceId }?.name ?: "Session"
                    onSave(
                        initial.copy(
                            name = name.trim().ifEmpty { seqNameFallback },
                            sequenceId = sequenceId,
                            nextSequenceId = nextSequenceId,
                            birdProfileId = profileId,
                            startHour = startHour,
                            startMinute = startMinute,
                            endHour = endHour,
                            endMinute = endMinute,
                            durationMinutes = (durationMinText.toIntOrNull() ?: 60).coerceIn(1, 720),
                            weekdaysMask = if (weekdaysMask == 0) 0b1111111 else weekdaysMask,
                            repeatType = repeatType.key,
                            oneTimeDateEpochDay = if (repeatType == ScheduleRepeatType.ONE_TIME) {
                                LocalDate.now().toEpochDay()
                            } else null,
                            endMode = endMode.key,
                            repeatUntilEnd = repeatUntilEnd && endMode != ScheduleEndMode.WHEN_SEQUENCE_FINISHES,
                            isEnabled = true
                        )
                    )
                },
                modifier = Modifier.testTag("schedule_save_button")
            ) {
                Text(s.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        }
    )

    if (showStartPicker) {
        SimpleTimePickerDialog(
            title = s.startTime,
            initialHour = startHour,
            initialMinute = startMinute,
            confirmLabel = s.ok,
            cancelLabel = s.cancel,
            onConfirm = { h, m -> startHour = h; startMinute = m },
            onDismiss = { showStartPicker = false }
        )
    }

    if (showEndPicker) {
        SimpleTimePickerDialog(
            title = s.endTime,
            initialHour = endHour,
            initialMinute = endMinute,
            confirmLabel = s.ok,
            cancelLabel = s.cancel,
            onConfirm = { h, m -> endHour = h; endMinute = m },
            onDismiss = { showEndPicker = false }
        )
    }
}
