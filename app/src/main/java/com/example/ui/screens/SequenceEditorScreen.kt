package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.model.AppSettings
import com.example.data.model.AudioItemEntity
import com.example.data.model.BirdProfileEntity
import com.example.data.model.RepetitionMode
import com.example.data.model.SequenceEntity
import com.example.data.model.SequenceItemEntity
import com.example.data.model.SequenceItemWithAudio
import com.example.data.model.SequenceWithItems
import com.example.data.repository.BirdSongRepository
import com.example.localization.LocalAppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricBadge
import com.example.ui.components.MonoTimeText
import com.example.ui.components.WelfareNoticeCard
import com.example.utils.Formatters

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun SequenceEditorScreen(
    sequenceWithItems: SequenceWithItems,
    audioLibrary: List<AudioItemEntity>,
    profiles: List<BirdProfileEntity>,
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateSequenceMeta: (SequenceEntity) -> Unit,
    onAddAudio: (AudioItemEntity) -> Unit,
    onAddSilence: (Long) -> Unit,
    onSaveItem: (SequenceItemEntity) -> Unit,
    onDuplicateItem: (SequenceItemEntity) -> Unit,
    onRemoveItem: (String) -> Unit,
    onReorder: (List<String>) -> Unit,
    onPlaySequence: () -> Unit,
    onPreviewItem: (SequenceItemWithAudio) -> Unit
) {
    val s = LocalAppStrings.current
    val seq = sequenceWithItems.sequence
    val items = sequenceWithItems.items
    val overview = remember(items) { BirdSongRepository.computeSequenceOverview(items) }

    var showAudioPicker by remember { mutableStateOf(false) }
    var showSilenceDialog by remember { mutableStateOf(false) }
    var showMetaDialog by remember { mutableStateOf(false) }
    var editingPair by remember { mutableStateOf<SequenceItemWithAudio?>(null) }

    // Drag & drop tracking
    var draggedItemId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(seq.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (seq.description.isNotBlank()) {
                            Text(seq.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.close)
                    }
                },
                actions = {
                    IconButton(onClick = { showMetaDialog = true }) {
                        Icon(Icons.Default.Edit, contentDescription = s.editSequenceInfo)
                    }
                    IconButton(
                        onClick = onPlaySequence,
                        enabled = items.isNotEmpty(),
                        modifier = Modifier.testTag("editor_play_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = s.play, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Overview summary strip
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MetricBadge(s.overviewItems, overview.itemCount.toString())
                MetricBadge(
                    s.overviewDuration,
                    if (overview.hasIndefiniteItem) s.indefiniteLabel else Formatters.formatDurationMs(overview.estimatedDurationMs)
                )
                MetricBadge(
                    s.overviewReps,
                    overview.totalFiniteRepetitions?.toString() ?: s.indefiniteLabel
                )
                MetricBadge(
                    s.overviewSilences,
                    (overview.silenceEntryCount + overview.silenceIntervalCount).toString()
                )
            }

            if (overview.estimatedDurationMs > settings.maxSessionDurationMinutes * 60_000L) {
                WelfareNoticeCard(
                    title = s.welfareTitle,
                    body = s.sessionLimitWarning,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            // Add Audio / Add Silence buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { showAudioPicker = true },
                    modifier = Modifier.weight(1f).testTag("editor_add_audio")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(s.addAudioItem)
                }
                OutlinedButton(
                    onClick = { showSilenceDialog = true },
                    modifier = Modifier.weight(1f).testTag("editor_add_silence")
                ) {
                    Icon(Icons.Default.Spa, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(s.addSilenceItem)
                }
            }

            if (items.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    EmptyStateCard(
                        icon = Icons.Default.AudioFile,
                        title = s.noItemsInSequence,
                        body = s.addItemsHint,
                        actionLabel = s.addAudioItem,
                        onAction = { showAudioPicker = true }
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(items, key = { _, pair -> pair.item.id }) { idx, pair ->
                        val item = pair.item
                        val audio = pair.audio
                        val isDragging = draggedItemId == item.id
                        val clipDuration = BirdSongRepository.computeEffectiveClipDurationMs(item, audio)
                        val title = when {
                            item.isPureSilence -> s.silenceLabel
                            item.labelOverride.isNotBlank() -> item.labelOverride
                            audio != null -> audio.displayName
                            else -> s.missingFile
                        }
                        val repMode = RepetitionMode.fromKey(item.repetitionMode)
                        val repSummary = when (repMode) {
                            RepetitionMode.ONCE -> "1×"
                            RepetitionMode.COUNT -> "${item.repeatCount}×"
                            RepetitionMode.INDEFINITE -> "∞"
                            RepetitionMode.MAX_DURATION -> "${(item.maxRepeatDurationMs ?: 60_000L) / 1000}${s.secondsUnit}"
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(if (isDragging) 1f else 0f)
                                .graphicsLayer {
                                    if (isDragging) {
                                        translationY = dragOffsetY
                                        scaleX = 1.02f
                                        scaleY = 1.02f
                                    }
                                }
                                .pointerInput(items) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            draggedItemId = item.id
                                            dragOffsetY = 0f
                                        },
                                        onDragEnd = {
                                            draggedItemId = null
                                            dragOffsetY = 0f
                                        },
                                        onDragCancel = {
                                            draggedItemId = null
                                            dragOffsetY = 0f
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragOffsetY += dragAmount.y
                                            val threshold = 110f
                                            val currentIdx = items.indexOfFirst { it.item.id == item.id }
                                            if (dragOffsetY > threshold && currentIdx < items.lastIndex) {
                                                val ids = items.map { it.item.id }.toMutableList()
                                                val moved = ids.removeAt(currentIdx)
                                                ids.add(currentIdx + 1, moved)
                                                onReorder(ids)
                                                dragOffsetY = 0f
                                            } else if (dragOffsetY < -threshold && currentIdx > 0) {
                                                val ids = items.map { it.item.id }.toMutableList()
                                                val moved = ids.removeAt(currentIdx)
                                                ids.add(currentIdx - 1, moved)
                                                onReorder(ids)
                                                dragOffsetY = 0f
                                            }
                                        }
                                    )
                                }
                                .clickable { editingPair = pair },
                            colors = CardDefaults.cardColors(
                                containerColor = if (item.isPureSilence) {
                                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLowest
                                }
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = if (isDragging) 8.dp else 1.dp),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.DragHandle,
                                        contentDescription = s.dragToReorder,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (item.isPureSilence) MaterialTheme.colorScheme.tertiary
                                                else MaterialTheme.colorScheme.primary
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            MonoTimeText(Formatters.formatDurationMs(clipDuration), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            if (!item.isPureSilence) {
                                                Text(
                                                    text = "${Formatters.formatSpeed(item.speed)} • $repSummary • ${if (item.isMuted) "Muted" else "${(item.volume * 100).toInt()}%"}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                    if (!item.isPureSilence && audio != null) {
                                        IconButton(onClick = { onPreviewItem(pair) }) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = s.preview, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    IconButton(onClick = { editingPair = pair }) {
                                        Icon(Icons.Default.Edit, contentDescription = s.edit, modifier = Modifier.size(18.dp))
                                    }
                                }

                                // Secondary row: move up/down, silence tag, duplicate, delete
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (item.silenceAfterMs > 0L) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.tertiaryContainer
                                        ) {
                                            Text(
                                                text = "+ ${item.silenceAfterMs / 1000}${s.secondsUnit} ${s.silenceLabel}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    } else {
                                        Spacer(Modifier.width(1.dp))
                                    }
                                    Row {
                                        IconButton(
                                            onClick = {
                                                if (idx > 0) {
                                                    val ids = items.map { it.item.id }.toMutableList()
                                                    val moved = ids.removeAt(idx)
                                                    ids.add(idx - 1, moved)
                                                    onReorder(ids)
                                                }
                                            },
                                            enabled = idx > 0
                                        ) {
                                            Icon(Icons.Default.ArrowUpward, contentDescription = s.moveUp, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = {
                                                if (idx < items.lastIndex) {
                                                    val ids = items.map { it.item.id }.toMutableList()
                                                    val moved = ids.removeAt(idx)
                                                    ids.add(idx + 1, moved)
                                                    onReorder(ids)
                                                }
                                            },
                                            enabled = idx < items.lastIndex
                                        ) {
                                            Icon(Icons.Default.ArrowDownward, contentDescription = s.moveDown, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDuplicateItem(item) }) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = s.duplicate, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onRemoveItem(item.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = s.delete, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }

    if (showAudioPicker) {
        ModalBottomSheet(onDismissRequest = { showAudioPicker = false }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(s.selectAudioTitle, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                if (audioLibrary.isEmpty()) {
                    Text(s.noAudioInLibraryPrompt, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(24.dp))
                } else {
                    LazyColumn(modifier = Modifier.height(340.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(audioLibrary, key = { it.id }) { audio ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        onAddAudio(audio)
                                        showAudioPicker = false
                                    },
                                color = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.AudioFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(audio.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        MonoTimeText(Formatters.formatDurationMs(audio.durationMs), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Icon(Icons.Default.Add, contentDescription = s.add)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showSilenceDialog) {
        AddSilenceDialog(
            onConfirm = { ms ->
                onAddSilence(ms)
                showSilenceDialog = false
            },
            onDismiss = { showSilenceDialog = false }
        )
    }

    if (showMetaDialog) {
        SequenceMetaDialog(
            title = s.editSequenceInfo,
            initialName = seq.name,
            initialDescription = seq.description,
            initialProfileId = seq.defaultBirdProfileId,
            profiles = profiles,
            onConfirm = { name, desc, profileId ->
                onUpdateSequenceMeta(seq.copy(name = name, description = desc, defaultBirdProfileId = profileId))
                showMetaDialog = false
            },
            onDismiss = { showMetaDialog = false }
        )
    }

    editingPair?.let { pair ->
        SequenceItemEditorSheet(
            pair = pair,
            highVolumeThreshold = settings.highVolumeWarningThreshold,
            onPreviewSection = { updatedItem ->
                pair.audio?.let { audio ->
                    onPreviewItem(SequenceItemWithAudio(updatedItem, audio))
                }
            },
            onSave = { updated ->
                onSaveItem(updated)
                editingPair = null
            },
            onDismiss = { editingPair = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddSilenceDialog(
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val presets = listOf(1, 2, 5, 10, 15, 30, 60)
    var secondsText by remember { mutableStateOf("5") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.addSilenceItem) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { sec ->
                        FilterChip(
                            selected = secondsText == sec.toString(),
                            onClick = { secondsText = sec.toString() },
                            label = { Text("$sec ${s.secondsUnit}") }
                        )
                    }
                }
                OutlinedTextField(
                    value = secondsText,
                    onValueChange = { secondsText = it.filter { c -> c.isDigit() } },
                    label = { Text(s.customSilenceSeconds) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val sec = (secondsText.toLongOrNull() ?: 5L).coerceIn(1L, 3600L)
                onConfirm(sec * 1000L)
            }) { Text(s.add) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        }
    )
}
