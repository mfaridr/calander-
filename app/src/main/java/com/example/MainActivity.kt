package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.calendar.JalaliDate
import com.example.data.db.PersonalEventEntity
import com.example.ui.components.EventEditorSheet
import com.example.ui.navigation.NavDestination
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.ConverterScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.OccasionsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.PersianCalendarTheme
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val clock by viewModel.clockState.collectAsStateWithLifecycle()
            val pendingMessage by viewModel.message.collectAsStateWithLifecycle()

            PersianCalendarTheme(
                themeMode = uiState.settings.themeMode,
                colorTheme = uiState.settings.colorTheme,
                fontScale = uiState.settings.fontScale
            ) {
                PersianCalendarRoot(
                    uiState = uiState,
                    clock = clock,
                    pendingMessage = pendingMessage,
                    viewModel = viewModel
                )
            }
        }
    }
}

@Composable
private fun PersianCalendarRoot(
    uiState: com.example.ui.viewmodel.CalendarUiState,
    clock: com.example.ui.viewmodel.ClockState,
    pendingMessage: String?,
    viewModel: MainViewModel
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: NavDestination.Calendar.route
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var editorInitialDate by remember { mutableStateOf<JalaliDate?>(null) }
    var editingEvent by remember { mutableStateOf<PersonalEventEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        scope.launch {
            snackbarHostState.showSnackbar(
                if (granted) "مجوز اعلان یادآورها فعال شد" else "مجوز اعلان رد شد؛ برای یادآورها می‌توانید بعداً از تنظیمات فعال کنید"
            )
        }
    }

    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(pendingMessage) {
        if (pendingMessage != null) {
            snackbarHostState.showSnackbar(pendingMessage)
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 3.dp
            ) {
                NavDestination.items.forEach { dest ->
                    val selected = currentRoute == dest.route
                    val label = stringResource(dest.labelRes)
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(dest.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = label
                            )
                        },
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.testTag(dest.testTag)
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            NavHost(
                navController = navController,
                startDestination = NavDestination.Calendar.route,
                enterTransition = { fadeIn(tween(180)) },
                exitTransition = { fadeOut(tween(140)) },
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                composable(NavDestination.Calendar.route) {
                    CalendarScreen(
                        uiState = uiState,
                        clock = clock,
                        getOccasionsForDate = { d -> viewModel.getOccasionsForDate(d, uiState) },
                        getEventsForDate = { d -> viewModel.getEventsForDate(d, uiState.events) },
                        onSelectDate = viewModel::selectDate,
                        onGoToToday = viewModel::goToToday,
                        onNavigateMonth = viewModel::navigateMonth,
                        onNavigateYear = viewModel::navigateYear,
                        onJumpToMonthYear = viewModel::jumpToMonthYear,
                        onSetViewMode = viewModel::setViewMode,
                        onAddEventForDate = { date ->
                            editorInitialDate = date
                            editingEvent = null
                            showEditor = true
                        },
                        onEditEvent = { ev ->
                            editorInitialDate = ev.toJalaliDate()
                            editingEvent = ev
                            showEditor = true
                        },
                        onDeleteEvent = viewModel::deleteEvent,
                        onNotifyMessage = { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    )
                }

                composable(NavDestination.Occasions.route) {
                    OccasionsScreen(
                        bundle = uiState.occasionsBundle,
                        usePersianNumerals = uiState.settings.usePersianNumerals,
                        onImportJson = viewModel::importOccasionsJson,
                        onResetToBundled = viewModel::resetOccasionsToBundled,
                        onExportJson = { viewModel.exportOccasionsJson() },
                        onNotifyMessage = { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    )
                }

                composable(NavDestination.Notes.route) {
                    NotesScreen(
                        today = uiState.today,
                        events = uiState.events,
                        usePersianNumerals = uiState.settings.usePersianNumerals,
                        onAddEvent = {
                            editorInitialDate = uiState.selectedDate
                            editingEvent = null
                            showEditor = true
                        },
                        onEditEvent = { ev ->
                            editorInitialDate = ev.toJalaliDate()
                            editingEvent = ev
                            showEditor = true
                        },
                        onDeleteEvent = viewModel::deleteEvent,
                        onJumpToDate = { date ->
                            viewModel.selectDate(date)
                            navController.navigate(NavDestination.Calendar.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }

                composable(NavDestination.Converter.route) {
                    ConverterScreen(
                        today = uiState.today,
                        hijriOffsetDays = uiState.settings.hijriOffsetDays,
                        usePersianNumerals = uiState.settings.usePersianNumerals,
                        onOpenInCalendar = { date ->
                            viewModel.selectDate(date)
                            navController.navigate(NavDestination.Calendar.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onNotifyMessage = { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    )
                }

                composable(NavDestination.Settings.route) {
                    SettingsScreen(
                        settings = uiState.settings,
                        occasionsBundle = uiState.occasionsBundle,
                        onSetDefaultCalendar = viewModel::setDefaultCalendar,
                        onSetUsePersianNumerals = viewModel::setUsePersianNumerals,
                        onSetShowGregorian = viewModel::setShowGregorianInCells,
                        onSetShowIslamic = viewModel::setShowIslamicInCells,
                        onSetShowHolidays = viewModel::setShowHolidays,
                        onSetHijriOffset = viewModel::setHijriOffsetDays,
                        onSetFirstDayOfWeek = viewModel::setFirstDayOfWeek,
                        onSetThemeMode = viewModel::setThemeMode,
                        onSetColorTheme = viewModel::setColorTheme,
                        onSetFontScale = viewModel::setFontScale,
                        onSetNotificationsEnabled = viewModel::setNotificationsEnabled,
                        onRequestNotificationPermission = requestNotificationPermission,
                        onRefreshWidget = viewModel::refreshWidget
                    )
                }
            }
        }
    }

    if (showEditor) {
        EventEditorSheet(
            initialDate = editorInitialDate ?: uiState.selectedDate,
            existingEvent = editingEvent,
            usePersianNumerals = uiState.settings.usePersianNumerals,
            onDismiss = {
                showEditor = false
                editingEvent = null
            },
            onSave = { event ->
                viewModel.saveEvent(event)
                if (event.reminderEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    requestNotificationPermission()
                }
                showEditor = false
                editingEvent = null
            }
        )
    }
}
