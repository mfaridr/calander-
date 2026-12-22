package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.NowPlayingState
import com.example.audio.PlaybackPhase
import com.example.localization.LocalAppStrings
import com.example.ui.components.MetricBadge
import com.example.ui.components.MonoTimeText
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.utils.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingSheet(
    state: NowPlayingState,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onStop: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(
                        id = if (state.phase is PlaybackPhase.Silence) {
                            R.drawable.img_twilight_perch_1797944562693
                        } else {
                            R.drawable.img_studio_waveform_1797944562341
                        }
                    ),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.phase is PlaybackPhase.Silence) Icons.Default.Spa else Icons.Default.GraphicEq,
                        contentDescription = null,
                        tint = if (state.phase is PlaybackPhase.Silence) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = if (state.isPreviewMode) s.preview else state.sequenceName.ifBlank { s.nowPlayingTitle },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (state.phase is PlaybackPhase.Silence) {
                    s.silenceCountdown(Formatters.formatDurationMs(state.silenceRemainingMs))
                } else {
                    state.currentTitle.ifBlank { s.nothingPlaying }
                },
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (!state.isPreviewMode && state.totalItems > 0) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${state.currentItemIndex + 1} / ${state.totalItems}  •  ${s.repetitionProgress(state.currentRepetition, state.totalRepetitions)}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(18.dp))

            val progress = when {
                state.phase is PlaybackPhase.Silence && state.silenceTotalMs > 0L ->
                    1f - (state.silenceRemainingMs.toFloat() / state.silenceTotalMs).coerceIn(0f, 1f)
                state.itemDurationMs > 0L ->
                    (state.itemElapsedMs.toFloat() / state.itemDurationMs).coerceIn(0f, 1f)
                else -> 0f
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (state.phase is PlaybackPhase.Silence) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MonoTimeText(Formatters.formatDurationMs(state.itemElapsedMs))
                MonoTimeText(
                    if (state.phase is PlaybackPhase.Silence) {
                        Formatters.formatDurationMs(state.silenceRemainingMs)
                    } else {
                        Formatters.formatDurationMs(state.itemDurationMs)
                    }
                )
            }

            Spacer(Modifier.height(16.dp))

            // Metrics grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                MetricBadge(
                    label = s.speedLabel,
                    value = Formatters.formatSpeed(state.currentSpeed),
                    icon = Icons.Default.Speed
                )
                MetricBadge(
                    label = s.volumeLabel.substringBefore(' '),
                    value = if (state.isMuted) "0%" else "${(state.currentVolume * 100).toInt()}%",
                    icon = if (state.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp
                )
            }

            Spacer(Modifier.height(12.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(s.elapsedLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        MonoTimeText(Formatters.formatDurationMs(state.sessionElapsedMs))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(s.remainingLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        MonoTimeText(
                            if (state.isIndefinite) s.indefiniteLabel else Formatters.formatDurationMs(state.sessionRemainingMs)
                        )
                    }
                    state.estimatedEndTimeMs?.let { eta ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(s.etaLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            MonoTimeText(Formatters.formatEpochTime(eta))
                        }
                    }
                    state.nextItemTitle?.let { nxt ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(s.nextItemLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(nxt, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Transport controls
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                if (!state.isPreviewMode) {
                    IconButton(onClick = onPrevious, modifier = Modifier.size(56.dp).testTag("now_playing_prev")) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = s.previous, modifier = Modifier.size(34.dp))
                    }
                }
                FilledIconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.size(72.dp).testTag("now_playing_toggle")
                ) {
                    Icon(
                        imageVector = if (state.isPlayingOrSilence) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (state.isPlayingOrSilence) s.pause else s.play,
                        modifier = Modifier.size(38.dp)
                    )
                }
                if (!state.isPreviewMode) {
                    IconButton(onClick = onNext, modifier = Modifier.size(56.dp).testTag("now_playing_next")) {
                        Icon(Icons.Default.SkipNext, contentDescription = s.next, modifier = Modifier.size(34.dp))
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = {
                    onStop()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().testTag("now_playing_emergency_stop")
            ) {
                Icon(Icons.Default.Stop, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(s.emergencyStop)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
