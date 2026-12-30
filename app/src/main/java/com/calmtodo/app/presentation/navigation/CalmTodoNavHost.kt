package com.calmtodo.app.presentation.navigation

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.foundation.layout.size
import com.calmtodo.app.BuildConfig
import com.calmtodo.app.R
import com.calmtodo.app.core.datastore.AppSettings
import com.calmtodo.app.core.util.DateTimeUtils
import com.calmtodo.app.core.util.LocaleHelper
import com.calmtodo.app.domain.model.AppLanguage
import com.calmtodo.app.domain.model.PomodoroMode
import com.calmtodo.app.domain.model.Task
import com.calmtodo.app.domain.model.ThemeMode
import com.calmtodo.app.presentation.main.MainUiEvent
import com.calmtodo.app.presentation.main.MainViewModel
import com.calmtodo.app.presentation.matrix.MatrixScreen
import com.calmtodo.app.presentation.onboarding.PermissionChecklistSection
import com.calmtodo.app.presentation.pomodoro.ActivePomodoroBanner
import com.calmtodo.app.presentation.pomodoro.PomodoroSheet
import com.calmtodo.app.presentation.quickadd.QuickAddSheet
import com.calmtodo.app.presentation.review.DailyReviewSheet
import com.calmtodo.app.presentation.taskdetail.TaskDetailSheet
import com.calmtodo.app.presentation.today.TaskQuickActionsDialog
import com.calmtodo.app.presentation.today.TodayScreen
import com.calmtodo.app.presentation.upcoming.UpcomingScreen
import com.calmtodo.app.presentation.voice.rememberVoiceCaptureController
import kotlinx.coroutines.launch

/** MS Labs Apps Privacy Policy URL hosted on GitHub Pages. */
const val PRIVACY_POLICY_URL = "https://mugesh490.github.io/mslabs-apps.github.io/Nudge/privacy.html"

enum class TopTab(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector
) {
    TODAY("today", R.string.nav_today, Icons.Outlined.Today, Icons.Rounded.Today),
    UPCOMING("upcoming", R.string.nav_upcoming, Icons.Outlined.CalendarMonth, Icons.Rounded.CalendarMonth),
    MATRIX("matrix", R.string.nav_matrix, Icons.Outlined.GridView, Icons.Rounded.GridView),
    SETTINGS("settings", R.string.nav_settings, Icons.Outlined.Settings, Icons.Rounded.Settings)
}

@Composable
fun CalmTodoNavHost(
    viewModel: MainViewModel = hiltViewModel(),
    openEveningReviewSignal: Boolean = false,
    onEveningReviewSignalConsumed: () -> Unit = {},
    openPomodoroSignal: Boolean = false,
    onPomodoroSignalConsumed: () -> Unit = {},
    openQuickAddSignal: Boolean = false,
    onQuickAddSignalConsumed: () -> Unit = {},
    openVoiceSignal: Boolean = false,
    onVoiceSignalConsumed: () -> Unit = {},
    openTaskIdSignal: Long? = null,
    onTaskIdSignalConsumed: () -> Unit = {}
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: TopTab.TODAY.route

    val tasks by viewModel.tasks.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val settingsLoaded by viewModel.settingsLoaded.collectAsState()
    val selectedFilter by viewModel.selectedFilter.collectAsState()
    val pomodoroState by viewModel.pomodoroState.collectAsState()
    val pomodoroSessions by viewModel.pomodoroSessions.collectAsState()

    val context = LocalContext.current
    val activity = context as? Activity

    val loadedSettings = settingsLoaded
    if (loadedSettings != null && !loadedSettings.onboardingCompleted) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 28.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(stringResource(R.string.welcome_title), style = MaterialTheme.typography.displaySmall)
                    Text(
                        stringResource(R.string.welcome_subtitle),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = loadedSettings.language == lang,
                                onClick = {
                                    viewModel.setLanguage(lang)
                                    LocaleHelper.applyAndPersistLanguage(context, lang, activity)
                                },
                                label = { Text(lang.label) }
                            )
                        }
                    }
                    PermissionChecklistSection(
                        autoPromptRuntimePermissions = true,
                        onAllDoneClick = viewModel::completeOnboarding
                    )
                }
            }
        }
        return
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showQuickAdd by remember { mutableStateOf(false) }
    var quickAddInitialText by remember { mutableStateOf("") }
    var selectedTaskForDetail by remember { mutableStateOf<Task?>(null) }
    var taskForQuickAction by remember { mutableStateOf<Task?>(null) }
    var showPomodoroSheet by remember { mutableStateOf(false) }
    var showDailyReviewSheet by remember { mutableStateOf(false) }

    LaunchedEffect(openEveningReviewSignal) {
        if (openEveningReviewSignal) {
            showDailyReviewSheet = true
            onEveningReviewSignalConsumed()
        }
    }

    LaunchedEffect(openPomodoroSignal) {
        if (openPomodoroSignal) {
            showPomodoroSheet = true
            onPomodoroSignalConsumed()
        }
    }

    LaunchedEffect(openQuickAddSignal) {
        if (openQuickAddSignal) {
            quickAddInitialText = ""
            showQuickAdd = true
            onQuickAddSignalConsumed()
        }
    }

    LaunchedEffect(openTaskIdSignal, tasks) {
        if (openTaskIdSignal != null) {
            val found = tasks.firstOrNull { it.id == openTaskIdSignal }
            if (found != null) {
                selectedTaskForDetail = found
                onTaskIdSignalConsumed()
            }
        }
    }

    val todayFocusSessions = remember(pomodoroSessions) {
        val now = System.currentTimeMillis()
        pomodoroSessions.filter {
            it.mode == PomodoroMode.FOCUS && DateTimeUtils.isToday(it.startedAtMillis, now)
        }
    }

    val effectiveVoiceTag = settings.voiceLanguage.voiceLocaleTag ?: settings.language.voiceLocaleTag
    val voicePromptText = if (effectiveVoiceTag?.startsWith("ta") == true) {
        stringResource(R.string.voice_prompt_tamil)
    } else {
        stringResource(R.string.voice_prompt)
    }
    val voiceUnavailableText = stringResource(R.string.voice_unavailable)
    val micPermissionDeniedText = stringResource(R.string.mic_permission_needed)

    val voiceCommandController = rememberVoiceCaptureController(
        prompt = voicePromptText,
        languageTag = effectiveVoiceTag,
        onResult = { transcript -> viewModel.handleVoiceCommandTranscript(transcript) },
        onPermissionDenied = {
            scope.launch { snackbarHostState.showSnackbar(micPermissionDeniedText) }
        },
        onUnavailable = {
            scope.launch { snackbarHostState.showSnackbar(voiceUnavailableText) }
        }
    )

    val quickAddVoiceController = rememberVoiceCaptureController(
        prompt = voicePromptText,
        languageTag = effectiveVoiceTag,
        onResult = { transcript -> quickAddInitialText = transcript },
        onPermissionDenied = {
            scope.launch { snackbarHostState.showSnackbar(micPermissionDeniedText) }
        },
        onUnavailable = {
            scope.launch { snackbarHostState.showSnackbar(voiceUnavailableText) }
        }
    )

    LaunchedEffect(openVoiceSignal) {
        if (openVoiceSignal) {
            voiceCommandController.launch()
            onVoiceSignalConsumed()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is MainUiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is MainUiEvent.OpenQuickAdd -> {
                    quickAddInitialText = event.initialText
                    showQuickAdd = true
                }
            }
        }
    }

    val onStartPomodoro: (Task) -> Unit = { task ->
        viewModel.openPomodoroForTask(task)
        showPomodoroSheet = true
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            if (currentRoute != TopTab.SETTINGS.route) {
                FloatingActionButton(
                    onClick = {
                        quickAddInitialText = ""
                        showQuickAdd = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "New task")
                }
            }
        },
        bottomBar = {
            Column {
                if (pomodoroState.isActive && !showPomodoroSheet) {
                    ActivePomodoroBanner(
                        state = pomodoroState,
                        onOpen = { showPomodoroSheet = true },
                        onTogglePause = {
                            if (pomodoroState.isRunning) viewModel.pausePomodoro()
                            else viewModel.startOrResumePomodoro()
                        }
                    )
                }
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    TopTab.entries.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.icon,
                                    contentDescription = stringResource(tab.labelRes)
                                )
                            },
                            label = {
                                Text(
                                    stringResource(tab.labelRes),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopTab.TODAY.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(TopTab.TODAY.route) {
                TodayScreen(
                    tasks = tasks,
                    selectedFilter = selectedFilter,
                    onSelectFilter = viewModel::selectFilter,
                    onToggleComplete = viewModel::toggleTaskComplete,
                    onToggleSubtask = viewModel::toggleSubtask,
                    onTaskClick = { selectedTaskForDetail = it },
                    onSwipeLeftAction = { taskForQuickAction = it },
                    onStartPomodoro = onStartPomodoro,
                    onReorder = viewModel::reorderTasks,
                    onVoiceCommand = { voiceCommandController.launch() },
                    onRolloverOverdue = { showDailyReviewSheet = true }
                )
            }
            composable(TopTab.UPCOMING.route) {
                UpcomingScreen(
                    tasks = tasks,
                    onToggleComplete = viewModel::toggleTaskComplete,
                    onToggleSubtask = viewModel::toggleSubtask,
                    onTaskClick = { selectedTaskForDetail = it },
                    onSwipeLeftAction = { taskForQuickAction = it },
                    onStartPomodoro = onStartPomodoro
                )
            }
            composable(TopTab.MATRIX.route) {
                MatrixScreen(
                    tasks = tasks,
                    themeMode = settings.themeMode,
                    onMoveTaskToQuadrant = viewModel::moveTaskToQuadrant,
                    onToggleTask = viewModel::toggleTaskComplete,
                    onTaskClick = { selectedTaskForDetail = it }
                )
            }
            composable(TopTab.SETTINGS.route) {
                val exportJsonLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("application/json")
                ) { uri -> uri?.let(viewModel::exportJsonToUri) }
                val importJsonLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri -> uri?.let(viewModel::importJsonFromUri) }
                val exportCsvLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("text/csv")
                ) { uri -> uri?.let(viewModel::exportCsvToUri) }
                val importCsvLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri -> uri?.let(viewModel::importCsvFromUri) }

                val privacyPolicyFailedText = stringResource(R.string.privacy_policy_open_failed)
                SettingsScreen(
                    settings = settings,
                    onSetThemeMode = viewModel::setThemeMode,
                    onSetLanguage = { lang ->
                        viewModel.setLanguage(lang)
                        LocaleHelper.applyAndPersistLanguage(context, lang, activity)
                    },
                    onSetVoiceLanguage = viewModel::setVoiceLanguage,
                    onSetPomodoroDurations = viewModel::setPomodoroDurations,
                    onSetMorningBriefing = viewModel::setMorningBriefing,
                    onSetEveningReview = viewModel::setEveningReview,
                    onOpenDailyReview = { showDailyReviewSheet = true },
                    onExportJson = { exportJsonLauncher.launch("nudge-backup.json") },
                    onImportJson = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                    onExportCsv = { exportCsvLauncher.launch("nudge-backup.csv") },
                    onImportCsv = { importCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "*/*")) },
                    onOpenPrivacyPolicy = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY_URL))
                            )
                        }.onFailure {
                            scope.launch { snackbarHostState.showSnackbar(privacyPolicyFailedText) }
                        }
                    }
                )
            }
        }
    }

    if (showQuickAdd) {
        QuickAddSheet(
            initialText = quickAddInitialText,
            onDismiss = {
                showQuickAdd = false
                quickAddInitialText = ""
            },
            onVoiceCapture = { quickAddVoiceController.launch() },
            onSave = { task ->
                viewModel.saveTask(task)
                showQuickAdd = false
                quickAddInitialText = ""
            }
        )
    }

    selectedTaskForDetail?.let { task ->
        TaskDetailSheet(
            task = task,
            onDismiss = { selectedTaskForDetail = null },
            onSave = { updated ->
                viewModel.saveTask(updated)
                selectedTaskForDetail = null
            },
            onDelete = { taskId ->
                viewModel.deleteTask(taskId)
                selectedTaskForDetail = null
            },
            onStartPomodoro = { target ->
                selectedTaskForDetail = null
                onStartPomodoro(target)
            }
        )
    }

    taskForQuickAction?.let { task ->
        TaskQuickActionsDialog(
            task = task,
            onDismiss = { taskForQuickAction = null },
            onRescheduleTomorrow = {
                viewModel.rescheduleTaskDaysFromToday(task, 1)
                taskForQuickAction = null
            },
            onRescheduleNextWeek = {
                viewModel.rescheduleTaskDaysFromToday(task, 7)
                taskForQuickAction = null
            },
            onDelete = {
                viewModel.deleteTask(task.id)
                taskForQuickAction = null
            }
        )
    }

    if (showPomodoroSheet) {
        PomodoroSheet(
            state = pomodoroState,
            todayFocusSessions = todayFocusSessions.size,
            todayFocusMinutes = todayFocusSessions.sumOf { it.completedMinutes },
            onSelectMode = viewModel::selectPomodoroMode,
            onStartOrResume = viewModel::startOrResumePomodoro,
            onPause = viewModel::pausePomodoro,
            onReset = viewModel::resetPomodoro,
            onFinishEarly = viewModel::finishPomodoroEarly,
            onDismiss = { showPomodoroSheet = false }
        )
    }

    if (showDailyReviewSheet) {
        DailyReviewSheet(
            tasks = tasks,
            onMarkDone = viewModel::toggleTaskComplete,
            onMoveToToday = { viewModel.rescheduleTaskDaysFromToday(it, 0) },
            onMoveToTomorrow = { viewModel.rescheduleTaskDaysFromToday(it, 1) },
            onRolloverAllOverdue = viewModel::rolloverOverdueToToday,
            onDismiss = { showDailyReviewSheet = false }
        )
    }
}

@Composable
private fun SettingsScreen(
    settings: AppSettings,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetVoiceLanguage: (AppLanguage) -> Unit,
    onSetPomodoroDurations: (Int, Int, Int) -> Unit,
    onSetMorningBriefing: (Boolean, Int, Int) -> Unit,
    onSetEveningReview: (Boolean, Int, Int) -> Unit,
    onOpenDailyReview: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onImportCsv: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.displaySmall)
            Text(
                stringResource(R.string.settings_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                Text(stringResource(R.string.settings_appearance), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        val label = when (mode) {
                            ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
                            ThemeMode.LIGHT -> stringResource(R.string.theme_light)
                            ThemeMode.DARK -> stringResource(R.string.theme_dark)
                        }
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = settings.language == lang,
                            onClick = { onSetLanguage(lang) },
                            label = { Text(lang.label) }
                        )
                    }
                }
                Text(
                    stringResource(R.string.settings_voice_language),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = settings.voiceLanguage == lang,
                            onClick = { onSetVoiceLanguage(lang) },
                            label = { Text(lang.label) }
                        )
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(stringResource(R.string.settings_focus_timer), style = MaterialTheme.typography.titleMedium)
                DurationRow(
                    label = stringResource(R.string.settings_focus),
                    minutes = settings.focusMinutes,
                    onDecrement = {
                        onSetPomodoroDurations(
                            settings.focusMinutes - 5,
                            settings.shortBreakMinutes,
                            settings.longBreakMinutes
                        )
                    },
                    onIncrement = {
                        onSetPomodoroDurations(
                            settings.focusMinutes + 5,
                            settings.shortBreakMinutes,
                            settings.longBreakMinutes
                        )
                    }
                )
                DurationRow(
                    label = stringResource(R.string.settings_short_break),
                    minutes = settings.shortBreakMinutes,
                    onDecrement = {
                        onSetPomodoroDurations(
                            settings.focusMinutes,
                            settings.shortBreakMinutes - 1,
                            settings.longBreakMinutes
                        )
                    },
                    onIncrement = {
                        onSetPomodoroDurations(
                            settings.focusMinutes,
                            settings.shortBreakMinutes + 1,
                            settings.longBreakMinutes
                        )
                    }
                )
                DurationRow(
                    label = stringResource(R.string.settings_long_break),
                    minutes = settings.longBreakMinutes,
                    onDecrement = {
                        onSetPomodoroDurations(
                            settings.focusMinutes,
                            settings.shortBreakMinutes,
                            settings.longBreakMinutes - 5
                        )
                    },
                    onIncrement = {
                        onSetPomodoroDurations(
                            settings.focusMinutes,
                            settings.shortBreakMinutes,
                            settings.longBreakMinutes + 5
                        )
                    }
                )
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(stringResource(R.string.settings_daily_review), style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(stringResource(R.string.settings_morning_briefing), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            DateTimeUtils.formatTime(
                                settings.morningBriefingHour,
                                settings.morningBriefingMinute
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.morningBriefingEnabled,
                        onCheckedChange = { enabled ->
                            onSetMorningBriefing(
                                enabled,
                                settings.morningBriefingHour,
                                settings.morningBriefingMinute
                            )
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(stringResource(R.string.settings_evening_rollover), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            DateTimeUtils.formatTime(
                                settings.eveningReviewHour,
                                settings.eveningReviewMinute
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.eveningReviewEnabled,
                        onCheckedChange = { enabled ->
                            onSetEveningReview(
                                enabled,
                                settings.eveningReviewHour,
                                settings.eveningReviewMinute
                            )
                        }
                    )
                }
                TextButton(onClick = onOpenDailyReview) {
                    Text(stringResource(R.string.open_daily_review))
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(stringResource(R.string.settings_backup), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.settings_backup_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onExportJson,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text(stringResource(R.string.export_json)) }
                    FilledTonalButton(
                        onClick = onImportJson,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text(stringResource(R.string.import_json)) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onExportCsv,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text(stringResource(R.string.export_csv)) }
                    FilledTonalButton(
                        onClick = onImportCsv,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text(stringResource(R.string.import_csv)) }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                PermissionChecklistSection()
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        stringResource(R.string.settings_about_privacy),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        stringResource(R.string.settings_current_version, BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PrivacyTip,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.settings_privacy_policy),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            stringResource(R.string.settings_privacy_policy_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = onOpenPrivacyPolicy,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(stringResource(R.string.open_privacy_policy))
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun DurationRow(
    label: String,
    minutes: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(
                onClick = onDecrement,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
            ) {
                Text("−")
            }
            Text(
                text = stringResource(R.string.minutes_short, minutes),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(64.dp)
            )
            TextButton(
                onClick = onIncrement,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
            ) {
                Text("+")
            }
        }
    }
}
