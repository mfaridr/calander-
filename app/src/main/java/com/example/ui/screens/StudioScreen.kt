package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AudioItemEntity
import com.example.data.model.BirdProfileEntity
import com.example.data.model.SequenceEntity
import com.example.data.model.SequenceItemEntity
import com.example.data.model.SequenceItemWithAudio
import com.example.data.repository.BirdSongRepository
import com.example.localization.LocalAppStrings
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricBadge
import com.example.utils.Formatters

@Composable
fun StudioScreen(
    sequences: List<SequenceEntity>,
    allSequenceItems: List<SequenceItemEntity>,
    audioItems: List<AudioItemEntity>,
    profiles: List<BirdProfileEntity>,
    onCreateSequence: (name: String, desc: String, birdProfileId: String?, openAfter: Boolean) -> Unit,
    onUpdateSequence: (SequenceEntity) -> Unit,
    onDuplicateSequence: (String, String) -> Unit,
    onDeleteSequence: (String) -> Unit,
    onOpenEditor: (String) -> Unit,
    onPlaySequence: (String) -> Unit
) {
    val s = LocalAppStrings.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingSeq by remember { mutableStateOf<SequenceEntity?>(null) }
    var deletingSeq by remember { mutableStateOf<SequenceEntity?>(null) }

    val audioMap = remember(audioItems) { audioItems.associateBy { it.id } }
    val itemsBySeq = remember(allSequenceItems) { allSequenceItems.groupBy { it.sequenceId } }
    val profileMap = remember(profiles) { profiles.associateBy { it.id } }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("studio_create_sequence_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = s.createSequence)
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
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_studio_waveform_1797944562341),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xD9112B22), Color(0x66112B22))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(s.studioTitle, style = MaterialTheme.typography.headlineMedium, color = Color(0xFFF7F5EE))
                        Text(
                            s.emptyStudioBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE6DFCF),
                            maxLines = 2
                        )
                    }
                }
            }

            if (sequences.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.QueueMusic,
                        title = s.emptyStudioTitle,
                        body = s.emptyStudioBody,
                        actionLabel = s.createSequence,
                        onAction = { showCreateDialog = true }
                    )
                }
            } else {
                items(sequences, key = { it.id }) { seq ->
                    val paired = remember(itemsBySeq[seq.id], audioMap) {
                        (itemsBySeq[seq.id].orEmpty()).map { item ->
                            SequenceItemWithAudio(item, item.audioItemId?.let { audioMap[it] })
                        }
                    }
                    val overview = remember(paired) {
                        BirdSongRepository.computeSequenceOverview(paired)
                    }
                    var menuOpen by remember { mutableStateOf(false) }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenEditor(seq.id) }
                            .testTag("sequence_card_${seq.id}"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = seq.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val profileName = seq.defaultBirdProfileId?.let { profileMap[it]?.name }
                                    if (seq.description.isNotBlank() || profileName != null) {
                                        Text(
                                            text = listOfNotNull(profileName, seq.description.takeIf { it.isNotBlank() }).joinToString(" • "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onPlaySequence(seq.id) },
                                    enabled = overview.itemCount > 0,
                                    modifier = Modifier.testTag("sequence_play_${seq.id}")
                                ) {
                                    Icon(
                                        Icons.Default.PlayArrow,
                                        contentDescription = s.play,
                                        tint = if (overview.itemCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    )
                                }
                                Box {
                                    IconButton(onClick = { menuOpen = true }) {
                                        Icon(Icons.Default.MoreVert, contentDescription = s.navMore)
                                    }
                                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                        DropdownMenuItem(
                                            text = { Text(s.edit) },
                                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                            onClick = { menuOpen = false; onOpenEditor(seq.id) }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(s.rename) },
                                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                            onClick = { menuOpen = false; editingSeq = seq }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(s.duplicate) },
                                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                                            onClick = { menuOpen = false; onDuplicateSequence(seq.id, s.copySuffix) }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(s.delete, color = MaterialTheme.colorScheme.error) },
                                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                            onClick = { menuOpen = false; deletingSeq = seq }
                                        )
                                    }
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                MetricBadge(s.overviewItems, overview.itemCount.toString())
                                MetricBadge(
                                    s.overviewDuration,
                                    if (overview.hasIndefiniteItem) s.indefiniteLabel else Formatters.formatDurationMs(overview.estimatedDurationMs)
                                )
                                MetricBadge(
                                    s.overviewSilences,
                                    (overview.silenceEntryCount + overview.silenceIntervalCount).toString()
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showCreateDialog) {
        SequenceMetaDialog(
            title = s.createSequence,
            initialName = "",
            initialDescription = "",
            initialProfileId = null,
            profiles = profiles,
            onConfirm = { name, desc, profileId ->
                showCreateDialog = false
                onCreateSequence(name, desc, profileId, true)
            },
            onDismiss = { showCreateDialog = false }
        )
    }

    editingSeq?.let { seq ->
        SequenceMetaDialog(
            title = s.editSequenceInfo,
            initialName = seq.name,
            initialDescription = seq.description,
            initialProfileId = seq.defaultBirdProfileId,
            profiles = profiles,
            onConfirm = { name, desc, profileId ->
                onUpdateSequence(seq.copy(name = name, description = desc, defaultBirdProfileId = profileId))
                editingSeq = null
            },
            onDismiss = { editingSeq = null }
        )
    }

    deletingSeq?.let { seq ->
        ConfirmDialog(
            title = s.delete,
            message = s.deleteSequenceConfirm,
            confirmLabel = s.delete,
            cancelLabel = s.cancel,
            isDestructive = true,
            onConfirm = { onDeleteSequence(seq.id) },
            onDismiss = { deletingSeq = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SequenceMetaDialog(
    title: String,
    initialName: String,
    initialDescription: String,
    initialProfileId: String?,
    profiles: List<BirdProfileEntity>,
    onConfirm: (String, String, String?) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }
    var selectedProfileId by remember { mutableStateOf(initialProfileId) }
    var menuExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(s.sequenceName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("sequence_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(s.description) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (profiles.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = menuExpanded,
                        onExpandedChange = { menuExpanded = it }
                    ) {
                        val currentLabel = profiles.firstOrNull { it.id == selectedProfileId }?.name ?: s.none
                        OutlinedTextField(
                            value = currentLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(s.selectProfileOptional) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(menuExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(text = { Text(s.none) }, onClick = { selectedProfileId = null; menuExpanded = false })
                            profiles.forEach { p ->
                                DropdownMenuItem(text = { Text(p.name) }, onClick = { selectedProfileId = p.id; menuExpanded = false })
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(name.trim(), description.trim(), selectedProfileId) },
                modifier = Modifier.testTag("sequence_save_button")
            ) {
                Text(s.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        }
    )
}
