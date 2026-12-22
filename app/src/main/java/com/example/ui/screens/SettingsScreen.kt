package com.example.ui.screens

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.backup.BackupResult
import com.example.backup.BackupSummary
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.BackupMode
import com.example.data.model.ThemeMode
import com.example.localization.LocalAppStrings
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.SimpleTimePickerDialog
import com.example.utils.Formatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    audioCount: Int,
    sequenceCount: Int,
    profileCount: Int,
    scheduleCount: Int,
    historyCount: Int,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onExportBackup: (Uri, BackupMode, (BackupResult) -> Unit) -> Unit,
    onInspectBackup: (Uri, (BackupSummary?) -> Unit) -> Unit,
    onRestoreBackup: (Uri, Boolean, (BackupResult) -> Unit) -> Unit,
    onClearHistory: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val s = LocalAppStrings.current
    var pendingExportMode by remember { mutableStateOf(BackupMode.METADATA_ONLY) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var pendingRestoreSummary by remember { mutableStateOf<BackupSummary?>(null) }
    var showClearHistoryConfirm by remember { mutableStateOf(false) }
    var showNightStartPicker by remember { mutableStateOf(false) }
    var showNightEndPicker by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            onExportBackup(uri, pendingExportMode) { result ->
                when (result) {
                    is BackupResult.ExportSuccess -> onShowMessage(s.backupSuccessExport(result.includedAudioFiles))
                    is BackupResult.Failure -> onShowMessage(result.reason)
                    else -> Unit
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onInspectBackup(uri) { summary ->
                if (summary != null) {
                    pendingRestoreUri = uri
                    pendingRestoreSummary = summary
                } else {
                    onShowMessage(s.backupInvalidError)
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Language & Theme
        item {
            SettingsCard(title = "${s.languageLabel} & ${s.themeLabel}") {
                Text(s.languageLabel, style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = settings.language == AppLanguage.ENGLISH,
                        onClick = { onLanguageChange(AppLanguage.ENGLISH) },
                        label = { Text("English") },
                        modifier = Modifier.testTag("lang_en_chip")
                    )
                    FilterChip(
                        selected = settings.language == AppLanguage.PERSIAN,
                        onClick = { onLanguageChange(AppLanguage.PERSIAN) },
                        label = { Text("فارسی (Persian)") },
                        modifier = Modifier.testTag("lang_fa_chip")
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(s.themeLabel, style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = settings.themeMode == ThemeMode.LIGHT, onClick = { onThemeChange(ThemeMode.LIGHT) }, label = { Text(s.themeLight) })
                    FilterChip(selected = settings.themeMode == ThemeMode.DARK, onClick = { onThemeChange(ThemeMode.DARK) }, label = { Text(s.themeDark) })
                    FilterChip(selected = settings.themeMode == ThemeMode.SYSTEM, onClick = { onThemeChange(ThemeMode.SYSTEM) }, label = { Text(s.themeSystem) })
                }
            }
        }

        // Default Playback Parameters
        item {
            SettingsCard(title = s.defaultsSection) {
                Text("${s.volumeLabel}: ${(settings.defaultVolume * 100).toInt()}%")
                Slider(
                    value = settings.defaultVolume,
                    onValueChange = { v -> onUpdateSettings { it.copy(defaultVolume = v) } },
                    valueRange = 0.05f..1f
                )
                Text("${s.speedLabel}: ${Formatters.formatSpeed(settings.defaultSpeed)}")
                Slider(
                    value = settings.defaultSpeed,
                    onValueChange = { v -> onUpdateSettings { it.copy(defaultSpeed = v) } },
                    valueRange = 0.5f..1.5f
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(s.preservePitch, modifier = Modifier.weight(1f))
                    Switch(
                        checked = settings.defaultPreservePitch,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(defaultPreservePitch = c) } }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = settings.defaultRepeatCount.toString(),
                        onValueChange = { t -> t.toIntOrNull()?.let { n -> onUpdateSettings { it.copy(defaultRepeatCount = n.coerceIn(1, 50)) } } },
                        label = { Text(s.repeatTimesLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = (settings.defaultSilenceMs / 1000L).toString(),
                        onValueChange = { t -> t.toLongOrNull()?.let { n -> onUpdateSettings { it.copy(defaultSilenceMs = n.coerceIn(0L, 600L) * 1000L) } } },
                        label = { Text(s.customSilenceSeconds) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = settings.defaultFadeInMs.toString(),
                        onValueChange = { t -> t.toLongOrNull()?.let { n -> onUpdateSettings { it.copy(defaultFadeInMs = n.coerceIn(0L, 10_000L)) } } },
                        label = { Text(s.fadeInMsLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = settings.defaultFadeOutMs.toString(),
                        onValueChange = { t -> t.toLongOrNull()?.let { n -> onUpdateSettings { it.copy(defaultFadeOutMs = n.coerceIn(0L, 10_000L)) } } },
                        label = { Text(s.fadeOutMsLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Animal Welfare Safeguards
        item {
            SettingsCard(title = s.welfareSection) {
                Image(
                    painter = painterResource(id = R.drawable.img_twilight_perch_1797944562693),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(14.dp))
                )
                Text(s.welfareBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = settings.maxSessionDurationMinutes.toString(),
                        onValueChange = { t -> t.toIntOrNull()?.let { n -> onUpdateSettings { it.copy(maxSessionDurationMinutes = n.coerceIn(5, 480)) } } },
                        label = { Text(s.maxSessionDurationLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = settings.dailyPlaybackLimitMinutes.toString(),
                        onValueChange = { t -> t.toIntOrNull()?.let { n -> onUpdateSettings { it.copy(dailyPlaybackLimitMinutes = n.coerceIn(10, 720)) } } },
                        label = { Text(s.dailyPlaybackLimitLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("${s.highVolumeThresholdLabel}: ${(settings.highVolumeWarningThreshold * 100).toInt()}%")
                Slider(
                    value = settings.highVolumeWarningThreshold,
                    onValueChange = { v -> onUpdateSettings { it.copy(highVolumeWarningThreshold = v) } },
                    valueRange = 0.3f..1f
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(s.nightRestrictionLabel, modifier = Modifier.weight(1f))
                    Switch(
                        checked = settings.nightRestrictionEnabled,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(nightRestrictionEnabled = c) } }
                    )
                }
                if (settings.nightRestrictionEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showNightStartPicker = true }, modifier = Modifier.weight(1f)) {
                            Text("${s.nightStartHourLabel}: ${Formatters.formatTime(settings.nightStartHour, 0)}")
                        }
                        OutlinedButton(onClick = { showNightEndPicker = true }, modifier = Modifier.weight(1f)) {
                            Text("${s.nightEndHourLabel}: ${Formatters.formatTime(settings.nightEndHour, 0)}")
                        }
                    }
                }
            }
        }

        // Notifications
        item {
            SettingsCard(title = s.notificationsSection) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(s.enableNotifications, modifier = Modifier.weight(1f))
                    Switch(
                        checked = settings.notificationsEnabled,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(notificationsEnabled = c) } }
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(s.notifyOnScheduleStart, modifier = Modifier.weight(1f))
                    Switch(
                        checked = settings.notifyOnScheduleStart,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(notifyOnScheduleStart = c) } }
                    )
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    OutlinedButton(onClick = onRequestNotificationPermission) {
                        Icon(Icons.Default.Notifications, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(s.notificationPermissionButton)
                    }
                }
            }
        }

        // Backup & Restore
        item {
            SettingsCard(title = s.backupSection) {
                Button(
                    onClick = {
                        pendingExportMode = BackupMode.METADATA_ONLY
                        exportLauncher.launch("bird_song_studio_metadata.zip")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(s.exportMetadataBackup)
                }
                OutlinedButton(
                    onClick = {
                        pendingExportMode = BackupMode.COMPLETE_WITH_AUDIO
                        exportLauncher.launch("bird_song_studio_complete.zip")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(s.exportCompleteBackup)
                }
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/zip", "application/octet-stream")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(s.importBackup)
                }
            }
        }

        // Storage & History
        item {
            SettingsCard(title = s.storageSection) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("${s.navLibrary}: $audioCount • ${s.navStudio}: $sequenceCount • ${s.navProfiles}: $profileCount • ${s.navScheduler}: $scheduleCount • ${s.navHistory}: $historyCount", style = MaterialTheme.typography.bodySmall)
                }
                OutlinedButton(onClick = { showClearHistoryConfirm = true }) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(6.dp))
                    Text(s.clearHistory, color = MaterialTheme.colorScheme.error)
                }
            }
        }

        // About
        item {
            SettingsCard(title = s.aboutSection) {
                Text("${s.appName} — ${s.appVersionLabel}", style = MaterialTheme.typography.titleSmall)
                HorizontalDivider()
                Text(s.offlineNotice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    pendingRestoreSummary?.let { summary ->
        val uri = pendingRestoreUri
        AlertDialog(
            onDismissRequest = { pendingRestoreSummary = null; pendingRestoreUri = null },
            title = { Text(s.restoreConfirmTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${s.navLibrary}: ${summary.audioCount}")
                    Text("${s.navStudio}: ${summary.sequenceCount}")
                    Text("${s.navProfiles}: ${summary.profileCount}")
                    Text("${s.navScheduler}: ${summary.scheduleCount}")
                    Text("${s.navHistory}: ${summary.historyCount}")
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (uri != null) {
                                onRestoreBackup(uri, false) { res ->
                                    when (res) {
                                        is BackupResult.ImportSuccess -> onShowMessage(s.backupSuccessImport(res.summary.sequenceCount, res.restoredAudioFiles))
                                        is BackupResult.Failure -> onShowMessage(res.reason)
                                        else -> Unit
                                    }
                                }
                            }
                            pendingRestoreSummary = null
                            pendingRestoreUri = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(s.restoreMergeOption) }
                    OutlinedButton(
                        onClick = {
                            if (uri != null) {
                                onRestoreBackup(uri, true) { res ->
                                    when (res) {
                                        is BackupResult.ImportSuccess -> onShowMessage(s.backupSuccessImport(res.summary.sequenceCount, res.restoredAudioFiles))
                                        is BackupResult.Failure -> onShowMessage(res.reason)
                                        else -> Unit
                                    }
                                }
                            }
                            pendingRestoreSummary = null
                            pendingRestoreUri = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(s.restoreReplaceOption, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = { pendingRestoreSummary = null; pendingRestoreUri = null }) { Text(s.cancel) }
            }
        )
    }

    if (showClearHistoryConfirm) {
        ConfirmDialog(
            title = s.clearHistory,
            message = s.clearHistoryConfirm,
            confirmLabel = s.delete,
            cancelLabel = s.cancel,
            isDestructive = true,
            onConfirm = onClearHistory,
            onDismiss = { showClearHistoryConfirm = false }
        )
    }

    if (showNightStartPicker) {
        SimpleTimePickerDialog(
            title = s.nightStartHourLabel,
            initialHour = settings.nightStartHour,
            initialMinute = 0,
            confirmLabel = s.ok,
            cancelLabel = s.cancel,
            onConfirm = { h, _ -> onUpdateSettings { it.copy(nightStartHour = h) } },
            onDismiss = { showNightStartPicker = false }
        )
    }

    if (showNightEndPicker) {
        SimpleTimePickerDialog(
            title = s.nightEndHourLabel,
            initialHour = settings.nightEndHour,
            initialMinute = 0,
            confirmLabel = s.ok,
            cancelLabel = s.cancel,
            onConfirm = { h, _ -> onUpdateSettings { it.copy(nightEndHour = h) } },
            onDismiss = { showNightEndPicker = false }
        )
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}
