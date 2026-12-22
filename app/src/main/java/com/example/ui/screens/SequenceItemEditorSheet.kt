package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.model.RepetitionMode
import com.example.data.model.SequenceItemEntity
import com.example.data.model.SequenceItemWithAudio
import com.example.data.model.SilencePlacement
import com.example.localization.LocalAppStrings
import com.example.ui.components.VolumeWarningBadge
import com.example.utils.Formatters

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SequenceItemEditorSheet(
    pair: SequenceItemWithAudio,
    highVolumeThreshold: Float,
    onPreviewSection: (SequenceItemEntity) -> Unit,
    onSave: (SequenceItemEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val item = pair.item
    val audio = pair.audio
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var labelOverride by remember { mutableStateOf(item.labelOverride) }
    var startSecText by remember { mutableStateOf((item.startMs / 1000.0).let { if (it == 0.0) "0" else it.toString() }) }
    var endSecText by remember { mutableStateOf(item.endMs?.let { (it / 1000.0).toString() }.orEmpty()) }
    var customDurSecText by remember { mutableStateOf(item.playbackDurationMs?.let { (it / 1000.0).toString() }.orEmpty()) }

    var speed by remember { mutableFloatStateOf(item.speed.coerceIn(0.5f, 1.5f)) }
    var preservePitch by remember { mutableStateOf(item.preservePitch) }

    var repMode by remember { mutableStateOf(RepetitionMode.fromKey(item.repetitionMode)) }
    var repeatCountText by remember { mutableStateOf(item.repeatCount.toString()) }
    var maxRepeatSecText by remember { mutableStateOf(((item.maxRepeatDurationMs ?: 60_000L) / 1000L).toString()) }

    var silenceSecText by remember { mutableStateOf((item.silenceAfterMs / 1000L).toString()) }
    var silencePlacement by remember { mutableStateOf(SilencePlacement.fromKey(item.silencePlacement)) }

    var volume by remember { mutableFloatStateOf(item.volume.coerceIn(0f, 1f)) }
    var isMuted by remember { mutableStateOf(item.isMuted) }
    var fadeInText by remember { mutableStateOf(item.fadeInMs.toString()) }
    var fadeOutText by remember { mutableStateOf(item.fadeOutMs.toString()) }
    var crossfade by remember { mutableStateOf(item.crossfadeEnabled) }

    fun buildUpdated(): SequenceItemEntity {
        val startMs = ((startSecText.toDoubleOrNull() ?: 0.0) * 1000).toLong().coerceAtLeast(0L)
        val endMs = endSecText.toDoubleOrNull()?.let { (it * 1000).toLong() }?.takeIf { it > startMs }
        val durMs = customDurSecText.toDoubleOrNull()?.let { (it * 1000).toLong() }?.takeIf { it > 0L }
        val repeatCount = (repeatCountText.toIntOrNull() ?: 1).coerceIn(1, 500)
        val maxRepMs = (maxRepeatSecText.toLongOrNull() ?: 60L).coerceAtLeast(1L) * 1000L
        val silenceMs = (silenceSecText.toLongOrNull() ?: 0L).coerceAtLeast(0L) * 1000L
        val fadeIn = (fadeInText.toLongOrNull() ?: 0L).coerceIn(0L, 10_000L)
        val fadeOut = (fadeOutText.toLongOrNull() ?: 0L).coerceIn(0L, 10_000L)

        return item.copy(
            labelOverride = labelOverride.trim(),
            startMs = if (item.isPureSilence) 0L else startMs,
            endMs = if (item.isPureSilence) null else endMs,
            playbackDurationMs = if (item.isPureSilence) (durMs ?: 5_000L) else durMs,
            speed = speed.coerceIn(0.5f, 1.5f),
            preservePitch = preservePitch,
            repetitionMode = repMode.key,
            repeatCount = repeatCount,
            maxRepeatDurationMs = if (repMode == RepetitionMode.MAX_DURATION) maxRepMs else null,
            silenceAfterMs = silenceMs,
            silencePlacement = silencePlacement.key,
            volume = volume.coerceIn(0f, 1f),
            isMuted = isMuted,
            fadeInMs = fadeIn,
            fadeOutMs = fadeOut,
            crossfadeEnabled = crossfade
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(s.itemSettingsTitle, style = MaterialTheme.typography.headlineMedium)

            OutlinedTextField(
                value = labelOverride,
                onValueChange = { labelOverride = it },
                label = { Text(s.labelOverride) },
                placeholder = { Text(if (item.isPureSilence) s.silenceLabel else audio?.displayName.orEmpty()) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (item.isPureSilence) {
                Text(s.silenceSection, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                val presets = listOf(1, 2, 5, 10, 15, 30, 60)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { sec ->
                        FilterChip(
                            selected = customDurSecText == sec.toString() || customDurSecText == "$sec.0",
                            onClick = { customDurSecText = sec.toString() },
                            label = { Text("$sec${s.secondsUnit}") }
                        )
                    }
                }
                OutlinedTextField(
                    value = customDurSecText,
                    onValueChange = { customDurSecText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text(s.customSilenceSeconds) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                // Trimming & Duration
                HorizontalDivider()
                Text(s.trimmingSection, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startSecText,
                        onValueChange = { startSecText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text(s.startPosMs) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endSecText,
                        onValueChange = { endSecText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text(s.endPosMs) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = customDurSecText,
                    onValueChange = { customDurSecText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text(s.customDurationMs) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        startSecText = "0"
                        endSecText = audio?.durationMs?.takeIf { it > 0L }?.let { (it / 1000.0).toString() }.orEmpty()
                        customDurSecText = ""
                    }) { Text(s.playCompleteFile) }
                    if (audio != null) {
                        OutlinedButton(onClick = { onPreviewSection(buildUpdated()) }) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(s.previewSection)
                        }
                    }
                }

                // Speed & Pitch
                HorizontalDivider()
                Text(s.speedSection, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                val speedPresets = listOf(0.5f, 0.6f, 0.7f, 0.8f, 0.9f, 1.0f, 1.1f, 1.2f, 1.3f, 1.4f, 1.5f)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    speedPresets.forEach { sp ->
                        FilterChip(
                            selected = kotlin.math.abs(speed - sp) < 0.02f,
                            onClick = { speed = sp },
                            label = { Text(Formatters.formatSpeed(sp)) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${s.customSpeedLabel}: ${Formatters.formatSpeed(speed)}", modifier = Modifier.width(120.dp))
                    Slider(
                        value = speed,
                        onValueChange = { speed = it },
                        valueRange = 0.5f..1.5f,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.preservePitch, style = MaterialTheme.typography.bodyMedium)
                        Text(s.preservePitchDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = preservePitch, onCheckedChange = { preservePitch = it })
                }

                // Repetition
                HorizontalDivider()
                Text(s.repetitionSection, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        RepetitionMode.ONCE to s.repOnce,
                        RepetitionMode.COUNT to s.repCount,
                        RepetitionMode.INDEFINITE to s.repIndefinite,
                        RepetitionMode.MAX_DURATION to s.repMaxDuration
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = repMode == mode,
                            onClick = { repMode = mode },
                            label = { Text(label) }
                        )
                    }
                }
                if (repMode == RepetitionMode.COUNT) {
                    OutlinedTextField(
                        value = repeatCountText,
                        onValueChange = { repeatCountText = it.filter { c -> c.isDigit() } },
                        label = { Text(s.repeatTimesLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (repMode == RepetitionMode.MAX_DURATION) {
                    OutlinedTextField(
                        value = maxRepeatSecText,
                        onValueChange = { maxRepeatSecText = it.filter { c -> c.isDigit() } },
                        label = { Text(s.maxRepeatSecondsLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Silence Interval
                HorizontalDivider()
                Text(s.silenceSection, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                val silencePresets = listOf(0, 1, 2, 5, 10, 15, 30, 60)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    silencePresets.forEach { sec ->
                        FilterChip(
                            selected = silenceSecText == sec.toString(),
                            onClick = { silenceSecText = sec.toString() },
                            label = { Text(if (sec == 0) s.noSilence else "$sec${s.secondsUnit}") }
                        )
                    }
                }
                OutlinedTextField(
                    value = silenceSecText,
                    onValueChange = { silenceSecText = it.filter { c -> c.isDigit() } },
                    label = { Text(s.customSilenceSeconds) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = silencePlacement == SilencePlacement.AFTER_ITEM,
                        onClick = { silencePlacement = SilencePlacement.AFTER_ITEM },
                        label = { Text(s.silenceAfterItem) }
                    )
                    FilterChip(
                        selected = silencePlacement == SilencePlacement.AFTER_EACH_REPETITION,
                        onClick = { silencePlacement = SilencePlacement.AFTER_EACH_REPETITION },
                        label = { Text(s.silenceAfterEachRep) }
                    )
                }

                // Volume & Transitions
                HorizontalDivider()
                Text(s.volumeSection, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${s.volumeLabel}: ${(volume * 100).toInt()}%", modifier = Modifier.weight(1f))
                    Text(s.muteItem, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.width(6.dp))
                    Switch(checked = isMuted, onCheckedChange = { isMuted = it })
                }
                Slider(
                    value = volume,
                    onValueChange = { volume = it },
                    valueRange = 0f..1f,
                    enabled = !isMuted
                )
                if (!isMuted && volume >= highVolumeThreshold) {
                    VolumeWarningBadge(s.highVolumeWarning)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fadeInText,
                        onValueChange = { fadeInText = it.filter { c -> c.isDigit() } },
                        label = { Text(s.fadeInMsLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fadeOutText,
                        onValueChange = { fadeOutText = it.filter { c -> c.isDigit() } },
                        label = { Text(s.fadeOutMsLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.crossfadeLabel, style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = crossfade, onCheckedChange = { crossfade = it })
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text(s.cancel) }
                Button(onClick = { onSave(buildUpdated()) }, modifier = Modifier.weight(1f)) { Text(s.save) }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
