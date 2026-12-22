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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.NowPlayingState
import com.example.audio.PlaybackPhase
import com.example.data.model.AppSettings
import com.example.data.model.BirdProfileEntity
import com.example.data.model.PlaybackHistoryEntity
import com.example.data.model.ScheduleEntity
import com.example.data.model.SequenceEntity
import com.example.localization.LocalAppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonoTimeText
import com.example.ui.components.SectionHeader
import com.example.ui.components.WelfareNoticeCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.utils.Formatters
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun DashboardScreen(
    settings: AppSettings,
    nowPlaying: NowPlayingState,
    recentSequences: List<SequenceEntity>,
    audioCount: Int,
    profiles: List<BirdProfileEntity>,
    schedules: List<ScheduleEntity>,
    history: List<PlaybackHistoryEntity>,
    todayPlayedMs: Long,
    nextTriggerLookup: (ScheduleEntity) -> Long?,
    onPlayNow: () -> Unit,
    onPlaySequence: (String) -> Unit,
    onOpenNowPlaying: () -> Unit,
    onEmergencyStop: () -> Unit,
    onCreateSequence: () -> Unit,
    onImportAudio: () -> Unit,
    onOpenScheduler: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenProfiles: () -> Unit,
    onDismissWelfare: () -> Unit
) {
    val s = LocalAppStrings.current

    val nextSchedulePair = remember(schedules) {
        schedules.filter { it.isEnabled }
            .mapNotNull { sch -> nextTriggerLookup(sch)?.let { ts -> sch to ts } }
            .minByOrNull { it.second }
    }

    val todayStartMs = remember {
        LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
    val todaySessions = remember(history, todayStartMs) {
        history.filter { it.startTimeMs >= todayStartMs }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Botanical Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_dawn_forest_1797944560423),
                    contentDescription = s.appName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xE6153328),
                                    Color(0x991A3C30),
                                    Color(0x221A3C30)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = s.appName,
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color(0xFFF7F5EE)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = s.dashboardTagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE6DFCF),
                            maxLines = 2
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        HeroStatPill(s.libraryCountLabel, audioCount.toString())
                        HeroStatPill(s.profilesCountLabel, profiles.size.toString())
                        HeroStatPill(s.navStudio, recentSequences.size.toString())
                    }
                }
            }
        }

        // Welfare Educational Notice (dismissible, always accessible in Settings)
        if (!settings.welfareNoticeAcknowledged) {
            item {
                WelfareNoticeCard(
                    title = s.welfareTitle,
                    body = s.welfareBody,
                    onDismiss = onDismissWelfare,
                    dismissLabel = s.welfareAcknowledge
                )
            }
        }

        // Active Playback or Quick Start
        item {
            if (nowPlaying.isActive) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenNowPlaying)
                        .testTag("dashboard_active_session_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text(s.currentlyPlaying, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                            MonoTimeText(
                                text = Formatters.formatDurationMs(nowPlaying.sessionElapsedMs),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (nowPlaying.phase is PlaybackPhase.Silence) {
                                s.silenceCountdown(Formatters.formatDurationMs(nowPlaying.silenceRemainingMs))
                            } else {
                                nowPlaying.currentTitle
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        if (nowPlaying.sequenceName.isNotBlank()) {
                            Text(
                                text = nowPlaying.sequenceName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = onEmergencyStop,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth().testTag("dashboard_emergency_stop")
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.emergencyStop)
                        }
                    }
                }
            }
        }

        // Prominent 2x2 Quick Actions
        item {
            SectionHeader(title = s.quickActions)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickActionTile(
                        title = s.playNow,
                        icon = Icons.Default.PlayArrow,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        onClick = onPlayNow,
                        modifier = Modifier.weight(1f).testTag("action_play_now")
                    )
                    QuickActionTile(
                        title = s.createSequence,
                        icon = Icons.Default.Add,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = onCreateSequence,
                        modifier = Modifier.weight(1f).testTag("action_create_sequence")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickActionTile(
                        title = s.importAudio,
                        icon = Icons.Default.AudioFile,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        onClick = onImportAudio,
                        modifier = Modifier.weight(1f).testTag("action_import_audio")
                    )
                    QuickActionTile(
                        title = s.scheduleSession,
                        icon = Icons.Default.Schedule,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        onClick = onOpenScheduler,
                        modifier = Modifier.weight(1f).testTag("action_schedule_session")
                    )
                }
            }
        }

        // Daily welfare meter & Next scheduled session
        item {
            val dailyLimitMs = settings.dailyPlaybackLimitMinutes * 60_000L
            val ratio = if (dailyLimitMs > 0L) (todayPlayedMs.toFloat() / dailyLimitMs).coerceIn(0f, 1f) else 0f
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(s.todayPlaybackTime, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${Formatters.formatDurationMs(todayPlayedMs)} / ${settings.dailyPlaybackLimitMinutes} ${s.minutesUnit}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = if (ratio >= 0.9f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = if (ratio >= 0.9f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                }
            }
        }

        // Next Scheduled Session
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenScheduler),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.tertiaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Alarm,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.nextScheduled, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (nextSchedulePair != null) {
                            Text(nextSchedulePair.first.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            MonoTimeText(
                                text = Formatters.formatEpochDateTime(nextSchedulePair.second),
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        } else {
                            Text(s.noUpcomingSchedule, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Recent Sequences
        item {
            SectionHeader(title = s.recentSequences, actionLabel = s.openStudio, onAction = onOpenStudio)
            Spacer(Modifier.height(6.dp))
            if (recentSequences.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.QueueMusic,
                    title = s.emptyStudioTitle,
                    body = s.noSequencesYet,
                    actionLabel = s.createSequence,
                    onAction = onCreateSequence
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    recentSequences.take(4).forEach { seq ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(seq.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    MonoTimeText(
                                        text = Formatters.formatDurationMs(seq.estimatedDurationMs),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FilledTonalButton(onClick = { onPlaySequence(seq.id) }) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(s.play)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bird Profiles Quick Strip
        item {
            SectionHeader(title = s.openProfiles, actionLabel = s.all, onAction = onOpenProfiles)
            Spacer(Modifier.height(6.dp))
            if (profiles.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenProfiles),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Pets, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Text(s.emptyProfilesTitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(profiles, key = { it.id }) { profile ->
                        Surface(
                            modifier = Modifier.clickable(onClick = onOpenProfiles),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_songbird_emblem_1797944561969),
                                    contentDescription = profile.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(36.dp).clip(CircleShape)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(profile.name, style = MaterialTheme.typography.titleSmall)
                                    Text(profile.species, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Today's Training Sessions
        item {
            SectionHeader(title = s.todaySessions, actionLabel = s.openLibrary, onAction = onOpenLibrary)
            Spacer(Modifier.height(6.dp))
            if (todaySessions.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LibraryMusic, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(10.dp))
                        Text(s.emptyHistoryTitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    todaySessions.take(4).forEach { entry ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.sequenceName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = Formatters.formatEpochTime(entry.startTimeMs),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                MonoTimeText(Formatters.formatDurationMs(entry.totalDurationMs))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun HeroStatPill(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0x40FFFFFF)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = Color(0xFFF7F5EE)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFE6DFCF)
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(68.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        color = containerColor,
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(22.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
