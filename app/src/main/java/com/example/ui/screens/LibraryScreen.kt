package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AudioItemEntity
import com.example.data.model.AudioSortOrder
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryGroup
import com.example.localization.LocalAppStrings
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonoTimeText
import com.example.utils.Formatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(
    audioItems: List<AudioItemEntity>,
    categories: List<CategoryEntity>,
    onImportUris: (List<Uri>) -> Unit,
    onReimportFile: (String, Uri) -> Unit,
    onVerifyFiles: () -> Unit,
    onPreviewAudio: (AudioItemEntity) -> Unit,
    onToggleFavorite: (AudioItemEntity) -> Unit,
    onUpdateAudio: (AudioItemEntity) -> Unit,
    onRemoveEntry: (String) -> Unit,
    onSaveCategory: (CategoryEntity) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit
) {
    val s = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var sortOrder by remember { mutableStateOf(AudioSortOrder.DATE_NEWEST) }
    var showSortMenu by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<AudioItemEntity?>(null) }
    var deletingItem by remember { mutableStateOf<AudioItemEntity?>(null) }
    var showCategoryManager by remember { mutableStateOf(false) }
    var reimportTargetId by remember { mutableStateOf<String?>(null) }

    val multiAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) onImportUris(uris)
    }

    val singleAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val target = reimportTargetId
        if (uri != null) {
            if (target != null) {
                onReimportFile(target, uri)
                reimportTargetId = null
            } else {
                onImportUris(listOf(uri))
            }
        } else {
            reimportTargetId = null
        }
    }

    val audioMimeTypes = remember {
        arrayOf("audio/*", "application/ogg", "audio/flac", "audio/mp4", "audio/wav", "audio/mpeg", "audio/aac")
    }

    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    val filteredItems = remember(audioItems, searchQuery, selectedCategoryId, favoritesOnly, sortOrder) {
        val q = searchQuery.trim().lowercase()
        audioItems
            .filter { item ->
                (!favoritesOnly || item.isFavorite) &&
                    (selectedCategoryId == null || item.categoryId == selectedCategoryId) &&
                    (q.isEmpty() || item.displayName.lowercase().contains(q) ||
                        item.tagsCsv.lowercase().contains(q) ||
                        item.originalFilename.lowercase().contains(q))
            }
            .let { list ->
                when (sortOrder) {
                    AudioSortOrder.NAME_ASC -> list.sortedBy { it.displayName.lowercase() }
                    AudioSortOrder.NAME_DESC -> list.sortedByDescending { it.displayName.lowercase() }
                    AudioSortOrder.DATE_NEWEST -> list.sortedByDescending { it.importDate }
                    AudioSortOrder.DATE_OLDEST -> list.sortedBy { it.importDate }
                    AudioSortOrder.DURATION_DESC -> list.sortedByDescending { it.durationMs }
                }
            }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Action toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { multiAudioPicker.launch(audioMimeTypes) },
                modifier = Modifier.weight(1f).testTag("library_import_multiple")
            ) {
                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(s.importMultiple, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = { showCategoryManager = true },
                modifier = Modifier.testTag("library_manage_categories")
            ) {
                Icon(Icons.Default.Category, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(s.manageCategories, maxLines = 1)
            }
            IconButton(onClick = onVerifyFiles, modifier = Modifier.testTag("library_verify_files")) {
                Icon(Icons.Default.Refresh, contentDescription = s.verifyFiles)
            }
        }

        // Search & Sort row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(s.search) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).testTag("library_search_input")
            )
            Box {
                IconButton(onClick = { showSortMenu = true }, modifier = Modifier.testTag("library_sort_button")) {
                    Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = s.sortNameAsc)
                }
                DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                    DropdownMenuItem(text = { Text(s.sortDateNewest) }, onClick = { sortOrder = AudioSortOrder.DATE_NEWEST; showSortMenu = false })
                    DropdownMenuItem(text = { Text(s.sortDateOldest) }, onClick = { sortOrder = AudioSortOrder.DATE_OLDEST; showSortMenu = false })
                    DropdownMenuItem(text = { Text(s.sortNameAsc) }, onClick = { sortOrder = AudioSortOrder.NAME_ASC; showSortMenu = false })
                    DropdownMenuItem(text = { Text(s.sortNameDesc) }, onClick = { sortOrder = AudioSortOrder.NAME_DESC; showSortMenu = false })
                    DropdownMenuItem(text = { Text(s.sortDuration) }, onClick = { sortOrder = AudioSortOrder.DURATION_DESC; showSortMenu = false })
                }
            }
        }

        // Category Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedCategoryId == null && !favoritesOnly,
                    onClick = { selectedCategoryId = null; favoritesOnly = false },
                    label = { Text(s.all) }
                )
            }
            item {
                FilterChip(
                    selected = favoritesOnly,
                    onClick = { favoritesOnly = !favoritesOnly },
                    label = { Text(s.favorites) },
                    leadingIcon = {
                        Icon(
                            if (favoritesOnly) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }
            items(categories, key = { it.id }) { cat ->
                FilterChip(
                    selected = selectedCategoryId == cat.id,
                    onClick = { selectedCategoryId = if (selectedCategoryId == cat.id) null else cat.id },
                    label = { Text(s.categoryDisplayName(cat)) }
                )
            }
        }

        if (filteredItems.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                EmptyStateCard(
                    icon = Icons.Default.AudioFile,
                    title = s.emptyLibraryTitle,
                    body = s.emptyLibraryBody,
                    actionLabel = s.importMultiple,
                    onAction = { multiAudioPicker.launch(audioMimeTypes) }
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredItems, key = { it.id }) { item ->
                    val catName = s.categoryDisplayName(item.categoryId?.let { categoryMap[it] })
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { editingItem = item },
                        colors = CardDefaults.cardColors(
                            containerColor = if (item.fileAccessible) {
                                MaterialTheme.colorScheme.surfaceContainerLowest
                            } else {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
                            }
                        ),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (item.fileAccessible) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.errorContainer
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (item.fileAccessible) Icons.Default.AudioFile else Icons.Default.ErrorOutline,
                                        contentDescription = null,
                                        tint = if (item.fileAccessible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = catName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        MonoTimeText(
                                            text = Formatters.formatDurationMs(item.durationMs),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onToggleFavorite(item) },
                                    modifier = Modifier.testTag("audio_fav_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = if (item.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = s.favorites,
                                        tint = if (item.isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onPreviewAudio(item) },
                                    enabled = item.fileAccessible,
                                    modifier = Modifier.testTag("audio_preview_${item.id}")
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = s.preview)
                                }
                            }
                            if (item.tagsCsv.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    item.tagsCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() }.take(5).forEach { tag ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                                        ) {
                                            Text(
                                                text = "#$tag",
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (!item.fileAccessible) {
                                Spacer(Modifier.height(8.dp))
                                Text(s.fileUnavailableBanner, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                TextButton(onClick = {
                                    reimportTargetId = item.id
                                    singleAudioPicker.launch(audioMimeTypes)
                                }) {
                                    Text(s.reimportFile)
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    editingItem?.let { item ->
        AudioItemEditDialog(
            item = item,
            categories = categories,
            onSave = { updated ->
                onUpdateAudio(updated)
                editingItem = null
            },
            onReimport = {
                reimportTargetId = item.id
                editingItem = null
                singleAudioPicker.launch(audioMimeTypes)
            },
            onRemoveRequest = {
                editingItem = null
                deletingItem = item
            },
            onDismiss = { editingItem = null }
        )
    }

    deletingItem?.let { item ->
        ConfirmDialog(
            title = s.removeEntry,
            message = s.removeEntryWarning,
            confirmLabel = s.delete,
            cancelLabel = s.cancel,
            isDestructive = true,
            onConfirm = { onRemoveEntry(item.id) },
            onDismiss = { deletingItem = null }
        )
    }

    if (showCategoryManager) {
        CategoryManagerDialog(
            categories = categories,
            onSaveCategory = onSaveCategory,
            onDeleteCategory = onDeleteCategory,
            onDismiss = { showCategoryManager = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AudioItemEditDialog(
    item: AudioItemEntity,
    categories: List<CategoryEntity>,
    onSave: (AudioItemEntity) -> Unit,
    onReimport: () -> Unit,
    onRemoveRequest: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    var displayName by remember { mutableStateOf(item.displayName) }
    var description by remember { mutableStateOf(item.description) }
    var tags by remember { mutableStateOf(item.tagsCsv) }
    var selectedCatId by remember { mutableStateOf(item.categoryId) }
    var catMenuExpanded by remember { mutableStateOf(false) }

    val currentCategory = categories.firstOrNull { it.id == selectedCatId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.edit) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text(s.displayName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenuBox(
                    expanded = catMenuExpanded,
                    onExpandedChange = { catMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = s.categoryDisplayName(currentCategory),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(s.category) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catMenuExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = catMenuExpanded,
                        onDismissRequest = { catMenuExpanded = false }
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text("${s.categoryDisplayName(cat)} (${s.groupDisplayName(cat.groupKey)})") },
                                onClick = {
                                    selectedCatId = cat.id
                                    catMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(s.description) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text(s.tagsHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "${s.originalFilename}: ${item.originalFilename} • ${Formatters.formatBytes(item.fileSizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onReimport) { Text(s.reimportFile) }
                    TextButton(onClick = onRemoveRequest) {
                        Text(s.delete, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (displayName.isNotBlank()) {
                        onSave(
                            item.copy(
                                displayName = displayName.trim(),
                                description = description.trim(),
                                tagsCsv = tags.trim(),
                                categoryId = selectedCatId
                            )
                        )
                    }
                }
            ) { Text(s.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryManagerDialog(
    categories: List<CategoryEntity>,
    onSaveCategory: (CategoryEntity) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    var newName by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf(CategoryGroup.MAIN_SONG) }
    var editingCat by remember { mutableStateOf<CategoryEntity?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.manageCategories) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text(s.categoryName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CategoryGroup.entries.forEach { grp ->
                        FilterChip(
                            selected = selectedGroup == grp,
                            onClick = { selectedGroup = grp },
                            label = { Text(s.groupDisplayName(grp.key), maxLines = 1) }
                        )
                    }
                }
                Button(
                    onClick = {
                        val trimmed = newName.trim()
                        if (trimmed.isNotEmpty()) {
                            val existing = editingCat
                            if (existing != null) {
                                onSaveCategory(existing.copy(name = trimmed, nameFa = trimmed, groupKey = selectedGroup.key))
                                editingCat = null
                            } else {
                                onSaveCategory(CategoryEntity(name = trimmed, nameFa = trimmed, groupKey = selectedGroup.key, isDefault = false))
                            }
                            newName = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (editingCat != null) s.save else s.newCategory)
                }
                LazyColumn(modifier = Modifier.height(220.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(categories, key = { it.id }) { cat ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.categoryDisplayName(cat), style = MaterialTheme.typography.bodyMedium)
                                Text(s.groupDisplayName(cat.groupKey), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = {
                                editingCat = cat
                                newName = s.categoryDisplayName(cat)
                                selectedGroup = CategoryGroup.fromKey(cat.groupKey)
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = s.edit, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteCategory(cat) }) {
                                Icon(Icons.Default.Delete, contentDescription = s.delete, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(s.close) }
        }
    )
}
