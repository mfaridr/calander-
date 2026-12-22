package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BirdProfileEntity
import com.example.data.model.ScheduleEntity
import com.example.data.model.SequenceEntity
import com.example.data.model.SpeciesEntity
import com.example.localization.LocalAppStrings
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricBadge
import java.util.UUID

@Composable
fun ProfilesScreen(
    profiles: List<BirdProfileEntity>,
    speciesList: List<SpeciesEntity>,
    sequences: List<SequenceEntity>,
    schedules: List<ScheduleEntity>,
    onSaveProfile: (BirdProfileEntity) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onAddSpecies: (String) -> Unit,
    onDeleteSpecies: (SpeciesEntity) -> Unit
) {
    val s = LocalAppStrings.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<BirdProfileEntity?>(null) }
    var deletingProfile by remember { mutableStateOf<BirdProfileEntity?>(null) }
    var showSpeciesManager by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("profiles_add_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = s.newProfile)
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.profileOrgNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = { showSpeciesManager = true }) {
                        Text(s.manageSpecies)
                    }
                }
            }

            if (profiles.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Pets,
                        title = s.emptyProfilesTitle,
                        body = s.emptyProfilesBody,
                        actionLabel = s.newProfile,
                        onAction = { showCreateDialog = true }
                    )
                }
            } else {
                items(profiles, key = { it.id }) { profile ->
                    val seqCount = sequences.count { it.defaultBirdProfileId == profile.id }
                    val schCount = schedules.count { it.birdProfileId == profile.id }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_songbird_emblem_1797944561969),
                                    contentDescription = profile.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(54.dp).clip(CircleShape)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(profile.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = buildString {
                                            append(profile.species)
                                            if (profile.ageText.isNotBlank()) append(" • ${profile.ageText}")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { editingProfile = profile }) {
                                    Icon(Icons.Default.Edit, contentDescription = s.edit)
                                }
                                IconButton(onClick = { deletingProfile = profile }) {
                                    Icon(Icons.Default.Delete, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            if (profile.notes.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = profile.notes,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricBadge(s.associatedSequences, seqCount.toString())
                                MetricBadge(s.associatedSchedules, schCount.toString())
                                MetricBadge(s.preferredVolumeLabel.substringBefore(' '), "${(profile.preferredVolume * 100).toInt()}%")
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showCreateDialog) {
        ProfileEditorDialog(
            initial = BirdProfileEntity(
                id = UUID.randomUUID().toString(),
                name = "",
                species = speciesList.firstOrNull()?.let { s.speciesDisplayName(it) } ?: "Canary"
            ),
            speciesList = speciesList,
            isNew = true,
            onSave = { onSaveProfile(it); showCreateDialog = false },
            onDismiss = { showCreateDialog = false }
        )
    }

    editingProfile?.let { existing ->
        ProfileEditorDialog(
            initial = existing,
            speciesList = speciesList,
            isNew = false,
            onSave = { onSaveProfile(it); editingProfile = null },
            onDismiss = { editingProfile = null }
        )
    }

    deletingProfile?.let { p ->
        ConfirmDialog(
            title = s.delete,
            message = s.deleteProfileConfirm,
            confirmLabel = s.delete,
            cancelLabel = s.cancel,
            isDestructive = true,
            onConfirm = { onDeleteProfile(p.id) },
            onDismiss = { deletingProfile = null }
        )
    }

    if (showSpeciesManager) {
        SpeciesManagerDialog(
            speciesList = speciesList,
            onAddSpecies = onAddSpecies,
            onDeleteSpecies = onDeleteSpecies,
            onDismiss = { showSpeciesManager = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileEditorDialog(
    initial: BirdProfileEntity,
    speciesList: List<SpeciesEntity>,
    isNew: Boolean,
    onSave: (BirdProfileEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    var name by remember { mutableStateOf(initial.name) }
    var species by remember { mutableStateOf(initial.species) }
    var age by remember { mutableStateOf(initial.ageText) }
    var notes by remember { mutableStateOf(initial.notes) }
    var volume by remember { mutableFloatStateOf(initial.preferredVolume) }
    var menuOpen by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) s.newProfile else s.editProfile) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(s.birdName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                )
                ExposedDropdownMenuBox(expanded = menuOpen, onExpandedChange = { menuOpen = it }) {
                    OutlinedTextField(
                        value = species,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(s.speciesLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(menuOpen) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        speciesList.forEach { sp ->
                            val label = s.speciesDisplayName(sp)
                            DropdownMenuItem(text = { Text(label) }, onClick = { species = label; menuOpen = false })
                        }
                    }
                }
                OutlinedTextField(
                    value = age,
                    onValueChange = { age = it },
                    label = { Text(s.ageLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(s.notesLabel) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("${s.preferredVolumeLabel}: ${(volume * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                Slider(value = volume, onValueChange = { volume = it }, valueRange = 0.1f..1f)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            initial.copy(
                                name = name.trim(),
                                species = species.trim(),
                                ageText = age.trim(),
                                notes = notes.trim(),
                                preferredVolume = volume
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("profile_save_button")
            ) { Text(s.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}

@Composable
private fun SpeciesManagerDialog(
    speciesList: List<SpeciesEntity>,
    onAddSpecies: (String) -> Unit,
    onDeleteSpecies: (SpeciesEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    var newName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.manageSpecies) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text(s.speciesNameHint) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        if (newName.isNotBlank()) {
                            onAddSpecies(newName.trim())
                            newName = ""
                        }
                    }) { Text(s.add) }
                }
                LazyColumn(modifier = Modifier.height(200.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(speciesList, key = { it.id }) { sp ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(s.speciesDisplayName(sp), modifier = Modifier.weight(1f))
                            if (!sp.isDefault) {
                                IconButton(onClick = { onDeleteSpecies(sp) }) {
                                    Icon(Icons.Default.Delete, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(s.close) } }
    )
}
