package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.example.data.model.PlaybackHistoryEntity
import com.example.data.model.SessionStatus
import com.example.localization.LocalAppStrings
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonoTimeText
import com.example.utils.Formatters
import java.time.LocalDate
import java.time.ZoneId

private enum class HistoryDateFilter { ALL, TODAY, LAST_7, LAST_30 }

@Composable
fun HistoryScreen(
    history: List<PlaybackHistoryEntity>,
    onDeleteEntry: (String) -> Unit,
    onClearHistory: () -> Unit
) {
    val s = LocalAppStrings.current
    var filter by remember { mutableStateOf(HistoryDateFilter.ALL) }
    var selectedEntry by remember { mutableStateOf<PlaybackHistoryEntity?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val filtered = remember(history, filter) {
        val zone = ZoneId.systemDefault()
        val now = LocalDate.now()
        val cutoffMs = when (filter) {
            HistoryDateFilter.ALL -> 0L
            HistoryDateFilter.TODAY -> now.atStartOfDay(zone).toInstant().toEpochMilli()
            HistoryDateFilter.LAST_7 -> now.minusDays(7).atStartOfDay(zone).toInstant().toEpochMilli()
            HistoryDateFilter.LAST_30 -> now.minusDays(30).atStartOfDay(zone).toInstant().toEpochMilli()
        }
        history.filter { it.startTimeMs >= cutoffMs }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                item { FilterChip(selected = filter == HistoryDateFilter.ALL, onClick = { filter = HistoryDateFilter.ALL }, label = { Text(s.filterAllDates) }) }
                item { FilterChip(selected = filter == HistoryDateFilter.TODAY, onClick = { filter = HistoryDateFilter.TODAY }, label = { Text(s.filterToday) }) }
                item { FilterChip(selected = filter == HistoryDateFilter.LAST_7, onClick = { filter = HistoryDateFilter.LAST_7 }, label = { Text(s.filterLast7Days) }) }
                item { FilterChip(selected = filter == HistoryDateFilter.LAST_30, onClick = { filter = HistoryDateFilter.LAST_30 }, label = { Text(s.filterLast30Days) }) }
            }
            if (history.isNotEmpty()) {
                Spacer(Modifier.width(4.dp))
                IconButton(onClick = { showClearConfirm = true }) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = s.clearHistory, tint = MaterialTheme.colorScheme.error)
                }
            }
        }

        if (filtered.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(16.dp)) {
                EmptyStateCard(
                    icon = Icons.Default.History,
                    title = s.emptyHistoryTitle,
                    body = s.emptyHistoryBody
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { entry ->
                    val status = SessionStatus.fromKey(entry.status)
                    val (statusLabel, badgeColor) = when (status) {
                        SessionStatus.COMPLETED -> s.statusCompleted to MaterialTheme.colorScheme.primaryContainer
                        SessionStatus.INTERRUPTED -> s.statusInterrupted to MaterialTheme.colorScheme.secondaryContainer
                        SessionStatus.STOPPED_BY_USER -> s.statusStoppedUser to MaterialTheme.colorScheme.surfaceContainerHigh
                        SessionStatus.STOPPED_BY_LIMIT -> s.statusStoppedLimit to MaterialTheme.colorScheme.errorContainer
                        SessionStatus.SKIPPED_NIGHT_HOURS -> s.statusSkippedNight to MaterialTheme.colorScheme.tertiaryContainer
                        SessionStatus.ERROR -> s.statusError to MaterialTheme.colorScheme.errorContainer
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { selectedEntry = entry },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(entry.sequenceName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = buildString {
                                        append(Formatters.formatEpochDateTime(entry.startTimeMs))
                                        entry.birdProfileName?.let { append(" • $it") }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = badgeColor) {
                                        Text(statusLabel, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                    }
                                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                                        Text(
                                            text = if (entry.wasScheduled) s.scheduledBadge else s.manualBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    MonoTimeText(Formatters.formatDurationMs(entry.totalDurationMs))
                                }
                            }
                            IconButton(onClick = { onDeleteEntry(entry.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = s.delete, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    selectedEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { selectedEntry = null },
            title = { Text(entry.sequenceName) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    entry.birdProfileName?.let { Text("${s.navProfiles}: $it") }
                    Text("${s.startTime}: ${Formatters.formatEpochDateTime(entry.startTimeMs)}")
                    Text("${s.endTime}: ${Formatters.formatEpochDateTime(entry.endTimeMs)}")
                    Text("${s.durationLabel}: ${Formatters.formatDurationMs(entry.totalDurationMs)}")
                    Text("${s.itemsPlayedLabel}: ${entry.itemsPlayedCount} / ${entry.totalPlannedItems}")
                    if (entry.notes.isNotBlank()) Text(entry.notes)
                }
            },
            confirmButton = {
                OutlinedButton(onClick = { selectedEntry = null }) { Text(s.close) }
            }
        )
    }

    if (showClearConfirm) {
        ConfirmDialog(
            title = s.clearHistory,
            message = s.clearHistoryConfirm,
            confirmLabel = s.delete,
            cancelLabel = s.cancel,
            isDestructive = true,
            onConfirm = onClearHistory,
            onDismiss = { showClearConfirm = false }
        )
    }
}
