package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.localization.LocalAppStrings
import com.example.ui.components.MiniPlayerBar
import com.example.ui.navigation.AppRoutes
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingSheet
import com.example.ui.screens.ProfilesScreen
import com.example.ui.screens.SchedulerScreen
import com.example.ui.screens.SequenceEditorScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.BirdSongStudioTheme
import com.example.ui.viewmodel.BirdSongViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: BirdSongViewModel = viewModel()
            val settings by vm.settings.collectAsStateWithLifecycle()

            BirdSongStudioTheme(
                language = settings.language,
                themeMode = settings.themeMode
            ) {
                BirdSongStudioAppRoot(vm)
            }
        }
    }
}

private data class NavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BirdSongStudioAppRoot(vm: BirdSongViewModel) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: AppRoutes.DASHBOARD

    val settings by vm.settings.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val audioItems by vm.audioItems.collectAsStateWithLifecycle()
    val sequences by vm.sequences.collectAsStateWithLifecycle()
    val recentSequences by vm.recentSequences.collectAsStateWithLifecycle()
    val allSeqItems by vm.allSequenceItems.collectAsStateWithLifecycle()
    val speciesList by vm.speciesList.collectAsStateWithLifecycle()
    val profiles by vm.birdProfiles.collectAsStateWithLifecycle()
    val schedules by vm.schedules.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val todayPlayedMs by vm.todayPlayedMs.collectAsStateWithLifecycle()
    val nowPlaying by vm.nowPlaying.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showNowPlayingSheet by remember { mutableStateOf(false) }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    fun requestNotificationsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(Unit) {
        vm.toastMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val allNavItems = listOf(
        NavItem(AppRoutes.DASHBOARD, s.navDashboard, Icons.Filled.Home, Icons.Outlined.Home),
        NavItem(AppRoutes.LIBRARY, s.navLibrary, Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic),
        NavItem(AppRoutes.STUDIO, s.navStudio, Icons.Filled.QueueMusic, Icons.Outlined.QueueMusic),
        NavItem(AppRoutes.SCHEDULER, s.navScheduler, Icons.Filled.Schedule, Icons.Outlined.Schedule),
        NavItem(AppRoutes.PROFILES, s.navProfiles, Icons.Filled.Pets, Icons.Outlined.Pets),
        NavItem(AppRoutes.HISTORY, s.navHistory, Icons.Filled.History, Icons.Outlined.History),
        NavItem(AppRoutes.SETTINGS, s.navSettings, Icons.Filled.Settings, Icons.Outlined.Settings)
    )
    val compactBottomItems = allNavItems.take(5)

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(AppRoutes.DASHBOARD) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val isEditorRoute = currentRoute.startsWith("sequence_editor/")
    val screenTitle = when {
        currentRoute == AppRoutes.DASHBOARD -> s.appName
        currentRoute == AppRoutes.LIBRARY -> s.libraryTitle
        currentRoute == AppRoutes.STUDIO -> s.studioTitle
        currentRoute == AppRoutes.SCHEDULER -> s.schedulerTitle
        currentRoute == AppRoutes.PROFILES -> s.profilesTitle
        currentRoute == AppRoutes.HISTORY -> s.historyTitle
        currentRoute == AppRoutes.SETTINGS -> s.settingsTitle
        else -> s.appName
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail && !isEditorRoute) {
                NavigationRail(
                    modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    allNavItems.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTop(item.route) },
                            icon = { Icon(if (selected) item.selectedIcon else item.unselectedIcon, contentDescription = item.label) },
                            label = { Text(item.label, maxLines = 1) }
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    if (!isEditorRoute) {
                        TopAppBar(
                            title = { Text(screenTitle) },
                            actions = {
                                if (!useRail) {
                                    IconButton(onClick = { navigateTop(AppRoutes.HISTORY) }) {
                                        Icon(
                                            imageVector = if (currentRoute == AppRoutes.HISTORY) Icons.Filled.History else Icons.Outlined.History,
                                            contentDescription = s.navHistory,
                                            tint = if (currentRoute == AppRoutes.HISTORY) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    IconButton(onClick = { navigateTop(AppRoutes.SETTINGS) }) {
                                        Icon(
                                            imageVector = if (currentRoute == AppRoutes.SETTINGS) Icons.Filled.Settings else Icons.Outlined.Settings,
                                            contentDescription = s.navSettings,
                                            tint = if (currentRoute == AppRoutes.SETTINGS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        )
                    }
                },
                bottomBar = {
                    Column {
                        MiniPlayerBar(
                            state = nowPlaying,
                            onOpenNowPlaying = { showNowPlayingSheet = true },
                            onTogglePlayPause = { vm.togglePlayPause() },
                            onNext = { vm.nextItem() },
                            onStop = { vm.stopPlayback() }
                        )
                        if (!useRail && !isEditorRoute) {
                            NavigationBar {
                                compactBottomItems.forEach { item ->
                                    val selected = currentRoute == item.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTop(item.route) },
                                        icon = { Icon(if (selected) item.selectedIcon else item.unselectedIcon, contentDescription = item.label) },
                                        label = { Text(item.label, maxLines = 1) }
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = AppRoutes.DASHBOARD
                    ) {
                        composable(AppRoutes.DASHBOARD) {
                            DashboardScreen(
                                settings = settings,
                                nowPlaying = nowPlaying,
                                recentSequences = recentSequences,
                                audioCount = audioItems.size,
                                profiles = profiles,
                                schedules = schedules,
                                history = history,
                                todayPlayedMs = todayPlayedMs,
                                nextTriggerLookup = { vm.nextTriggerFor(it) },
                                onPlayNow = {
                                    requestNotificationsIfNeeded()
                                    val seq = recentSequences.firstOrNull() ?: sequences.firstOrNull()
                                    if (seq != null) {
                                        vm.playSequence(seq.id)
                                        showNowPlayingSheet = true
                                    } else {
                                        scope.launch { snackbarHostState.showSnackbar(s.noSequencesYet) }
                                        navigateTop(AppRoutes.STUDIO)
                                    }
                                },
                                onPlaySequence = { seqId ->
                                    requestNotificationsIfNeeded()
                                    vm.playSequence(seqId)
                                },
                                onOpenNowPlaying = { showNowPlayingSheet = true },
                                onEmergencyStop = { vm.stopPlayback() },
                                onCreateSequence = { navigateTop(AppRoutes.STUDIO) },
                                onImportAudio = { navigateTop(AppRoutes.LIBRARY) },
                                onOpenScheduler = { navigateTop(AppRoutes.SCHEDULER) },
                                onOpenLibrary = { navigateTop(AppRoutes.LIBRARY) },
                                onOpenStudio = { navigateTop(AppRoutes.STUDIO) },
                                onOpenProfiles = { navigateTop(AppRoutes.PROFILES) },
                                onDismissWelfare = { vm.acknowledgeWelfareNotice() }
                            )
                        }

                        composable(AppRoutes.LIBRARY) {
                            LibraryScreen(
                                audioItems = audioItems,
                                categories = categories,
                                onImportUris = { uris ->
                                    vm.importAudioUris(uris) { count ->
                                        vm.emitMessage(s.importedCountFormat(count))
                                    }
                                },
                                onReimportFile = { id, uri ->
                                    vm.reimportAudioFile(id, uri) { ok ->
                                        vm.emitMessage(if (ok) s.reimportSuccess else s.reimportFailed)
                                    }
                                },
                                onVerifyFiles = { vm.verifyFiles() },
                                onPreviewAudio = { item ->
                                    requestNotificationsIfNeeded()
                                    vm.previewAudio(item.contentUri, item.displayName)
                                },
                                onToggleFavorite = { vm.toggleFavorite(it) },
                                onUpdateAudio = { vm.updateAudioItem(it) },
                                onRemoveEntry = { vm.removeAudioEntry(it) },
                                onSaveCategory = { vm.saveCategory(it) },
                                onDeleteCategory = { vm.deleteCategory(it) }
                            )
                        }

                        composable(AppRoutes.STUDIO) {
                            StudioScreen(
                                sequences = sequences,
                                allSequenceItems = allSeqItems,
                                audioItems = audioItems,
                                profiles = profiles,
                                onCreateSequence = { name, desc, profileId, openAfter ->
                                    vm.createSequence(name, desc, profileId) { created ->
                                        if (openAfter) {
                                            navController.navigate(AppRoutes.sequenceEditor(created.id))
                                        }
                                    }
                                },
                                onUpdateSequence = { vm.updateSequence(it) },
                                onDuplicateSequence = { id, suffix -> vm.duplicateSequence(id, suffix) },
                                onDeleteSequence = { vm.deleteSequence(it) },
                                onOpenEditor = { id -> navController.navigate(AppRoutes.sequenceEditor(id)) },
                                onPlaySequence = { id ->
                                    requestNotificationsIfNeeded()
                                    vm.playSequence(id)
                                }
                            )
                        }

                        composable(
                            route = AppRoutes.SEQUENCE_EDITOR,
                            arguments = listOf(navArgument("sequenceId") { type = NavType.StringType })
                        ) { entry ->
                            val seqId = entry.arguments?.getString("sequenceId") ?: return@composable
                            val seqWithItems by vm.observeSequenceWithItems(seqId)
                                .collectAsStateWithLifecycle(initialValue = null)
                            seqWithItems?.let { swi ->
                                SequenceEditorScreen(
                                    sequenceWithItems = swi,
                                    audioLibrary = audioItems,
                                    profiles = profiles,
                                    settings = settings,
                                    onBack = { navController.popBackStack() },
                                    onUpdateSequenceMeta = { vm.updateSequence(it) },
                                    onAddAudio = { audio -> vm.addAudioToSequence(seqId, audio) },
                                    onAddSilence = { ms -> vm.addSilenceToSequence(seqId, ms) },
                                    onSaveItem = { item -> vm.saveSequenceItem(item) },
                                    onDuplicateItem = { item -> vm.duplicateSequenceItem(item) },
                                    onRemoveItem = { itemId -> vm.removeSequenceItem(seqId, itemId) },
                                    onReorder = { ids -> vm.reorderSequenceItems(seqId, ids) },
                                    onPlaySequence = {
                                        requestNotificationsIfNeeded()
                                        vm.playSequence(seqId)
                                        showNowPlayingSheet = true
                                    },
                                    onPreviewItem = { pair ->
                                        val audio = pair.audio ?: return@SequenceEditorScreen
                                        requestNotificationsIfNeeded()
                                        vm.previewAudio(
                                            uri = audio.contentUri,
                                            title = pair.item.labelOverride.ifBlank { audio.displayName },
                                            startMs = pair.item.startMs,
                                            endMs = pair.item.endMs,
                                            speed = pair.item.speed,
                                            preservePitch = pair.item.preservePitch,
                                            volume = if (pair.item.isMuted) 0f else pair.item.volume,
                                            fadeInMs = pair.item.fadeInMs,
                                            fadeOutMs = pair.item.fadeOutMs
                                        )
                                    }
                                )
                            }
                        }

                        composable(AppRoutes.SCHEDULER) {
                            SchedulerScreen(
                                schedules = schedules,
                                sequences = sequences,
                                profiles = profiles,
                                settings = settings,
                                canScheduleExact = vm.scheduler.canScheduleExactAlarms(),
                                nextTriggerLookup = { vm.nextTriggerFor(it) },
                                onSaveSchedule = {
                                    requestNotificationsIfNeeded()
                                    vm.saveSchedule(it)
                                },
                                onToggleEnabled = { sch, enabled ->
                                    if (enabled) requestNotificationsIfNeeded()
                                    vm.toggleScheduleEnabled(sch, enabled)
                                },
                                onDeleteSchedule = { vm.deleteSchedule(it) },
                                onStartNow = { sch ->
                                    requestNotificationsIfNeeded()
                                    vm.runScheduleNow(sch)
                                    showNowPlayingSheet = true
                                },
                                onOpenStudio = { navigateTop(AppRoutes.STUDIO) }
                            )
                        }

                        composable(AppRoutes.PROFILES) {
                            ProfilesScreen(
                                profiles = profiles,
                                speciesList = speciesList,
                                sequences = sequences,
                                schedules = schedules,
                                onSaveProfile = { vm.saveBirdProfile(it) },
                                onDeleteProfile = { vm.deleteBirdProfile(it) },
                                onAddSpecies = { vm.addSpecies(it) },
                                onDeleteSpecies = { vm.deleteSpecies(it) }
                            )
                        }

                        composable(AppRoutes.HISTORY) {
                            HistoryScreen(
                                history = history,
                                onDeleteEntry = { vm.deleteHistoryEntry(it) },
                                onClearHistory = { vm.clearHistory() }
                            )
                        }

                        composable(AppRoutes.SETTINGS) {
                            SettingsScreen(
                                settings = settings,
                                audioCount = audioItems.size,
                                sequenceCount = sequences.size,
                                profileCount = profiles.size,
                                scheduleCount = schedules.size,
                                historyCount = history.size,
                                onLanguageChange = { vm.setLanguage(it) },
                                onThemeChange = { vm.setThemeMode(it) },
                                onUpdateSettings = { vm.updateSettings(it) },
                                onRequestNotificationPermission = { requestNotificationsIfNeeded() },
                                onExportBackup = { uri, mode, cb -> vm.exportBackup(uri, mode, cb) },
                                onInspectBackup = { uri, cb -> vm.inspectBackup(uri, cb) },
                                onRestoreBackup = { uri, replace, cb -> vm.restoreBackup(uri, replace, cb) },
                                onClearHistory = { vm.clearHistory() },
                                onShowMessage = { vm.emitMessage(it) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNowPlayingSheet && nowPlaying.isActive) {
        NowPlayingSheet(
            state = nowPlaying,
            onTogglePlayPause = { vm.togglePlayPause() },
            onPrevious = { vm.previousItem() },
            onNext = { vm.nextItem() },
            onStop = { vm.stopPlayback() },
            onDismiss = { showNowPlayingSheet = false }
        )
    }
}
