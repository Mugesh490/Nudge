package com.calmtodo.app.presentation.navigation

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.calmtodo.app.BuildConfig
import com.calmtodo.app.R
import com.calmtodo.app.core.datastore.AppSettings
import com.calmtodo.app.core.designsystem.calmFilterChipBorder
import com.calmtodo.app.core.designsystem.calmFilterChipColors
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
import com.calmtodo.app.presentation.pomodoro.FocusFlipClockScreen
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

const val SETTINGS_ROUTE = "settings"

enum class TopTab(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector
) {
    TODAY("today", R.string.nav_today, Icons.Outlined.Today, Icons.Rounded.Today),
    UPCOMING("upcoming", R.string.nav_upcoming, Icons.Outlined.CalendarMonth, Icons.Rounded.CalendarMonth),
    MATRIX("matrix", R.string.nav_matrix, Icons.Outlined.GridView, Icons.Rounded.GridView),
    FOCUS("focus", R.string.nav_focus, Icons.Outlined.Timer, Icons.Rounded.Timer)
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
                                label = { Text(lang.label) },
                                colors = calmFilterChipColors(),
                                border = calmFilterChipBorder(loadedSettings.language == lang)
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
    var isFocusDeskMode by remember { mutableStateOf(false) }
    var showDailyReviewSheet by remember { mutableStateOf(false) }

    val navigateToFocus: () -> Unit = {
        navController.navigate(TopTab.FOCUS.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val navigateToSettings: () -> Unit = {
        isFocusDeskMode = false
        navController.navigate(SETTINGS_ROUTE) {
            launchSingleTop = true
        }
    }

    LaunchedEffect(currentRoute) {
        if (currentRoute != TopTab.FOCUS.route && isFocusDeskMode) {
            isFocusDeskMode = false
        }
    }

    LaunchedEffect(openEveningReviewSignal) {
        if (openEveningReviewSignal) {
            showDailyReviewSheet = true
            onEveningReviewSignalConsumed()
        }
    }

    LaunchedEffect(openPomodoroSignal) {
        if (openPomodoroSignal) {
            navigateToFocus()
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
        navigateToFocus()
    }

    val isDarkTheme = when (settings.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val hideBottomChrome = currentRoute == SETTINGS_ROUTE ||
        (currentRoute == TopTab.FOCUS.route && isFocusDeskMode)
    val showFab = currentRoute != SETTINGS_ROUTE && currentRoute != TopTab.FOCUS.route
    val showPomodoroBanner = pomodoroState.isActive &&
        currentRoute != TopTab.FOCUS.route &&
        currentRoute != SETTINGS_ROUTE

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        val bottomContentPadding = innerPadding.calculateBottomPadding() + 106.dp
        val settingsBottomPadding = innerPadding.calculateBottomPadding() + 28.dp

        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = TopTab.TODAY.route,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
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
                        onRolloverOverdue = { showDailyReviewSheet = true },
                        onOpenSettings = navigateToSettings,
                        bottomContentPadding = bottomContentPadding
                    )
                }
                composable(TopTab.UPCOMING.route) {
                    UpcomingScreen(
                        tasks = tasks,
                        onToggleComplete = viewModel::toggleTaskComplete,
                        onToggleSubtask = viewModel::toggleSubtask,
                        onTaskClick = { selectedTaskForDetail = it },
                        onSwipeLeftAction = { taskForQuickAction = it },
                        onStartPomodoro = onStartPomodoro,
                        onOpenSettings = navigateToSettings,
                        bottomContentPadding = bottomContentPadding
                    )
                }
                composable(TopTab.MATRIX.route) {
                    MatrixScreen(
                        tasks = tasks,
                        themeMode = settings.themeMode,
                        onMoveTaskToQuadrant = viewModel::moveTaskToQuadrant,
                        onToggleTask = viewModel::toggleTaskComplete,
                        onTaskClick = { selectedTaskForDetail = it },
                        onOpenSettings = navigateToSettings,
                        bottomContentPadding = bottomContentPadding
                    )
                }
                composable(TopTab.FOCUS.route) {
                    val activeTasks = remember(tasks) { tasks.filter { !it.isCompleted } }
                    FocusFlipClockScreen(
                        state = pomodoroState,
                        activeTasks = activeTasks,
                        todayFocusSessions = todayFocusSessions.size,
                        todayFocusMinutes = todayFocusSessions.sumOf { it.completedMinutes },
                        isDarkTheme = isDarkTheme,
                        isDeskMode = isFocusDeskMode,
                        onToggleDeskMode = { isFocusDeskMode = !isFocusDeskMode },
                        onOpenSettings = navigateToSettings,
                        onSelectMode = viewModel::selectPomodoroMode,
                        onAttachTask = viewModel::openPomodoroForTask,
                        onStartOrResume = viewModel::startOrResumePomodoro,
                        onPause = viewModel::pausePomodoro,
                        onReset = viewModel::resetPomodoro,
                        onComplete = viewModel::finishPomodoroEarly,
                        bottomContentPadding = bottomContentPadding
                    )
                }
                composable(SETTINGS_ROUTE) {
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
                        bottomContentPadding = settingsBottomPadding,
                        onBack = { navController.popBackStack() },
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

            if (!hideBottomChrome) {
                val scrimBase = MaterialTheme.colorScheme.background
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(innerPadding.calculateBottomPadding() + 124.dp)
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Transparent,
                                    0.45f to scrimBase.copy(alpha = 0.72f),
                                    0.78f to scrimBase.copy(alpha = 0.94f),
                                    1.0f to scrimBase
                                )
                            )
                        )
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )

                if (showFab || showPomodoroBanner) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (showPomodoroBanner) {
                            ActivePomodoroBanner(
                                state = pomodoroState,
                                onOpen = navigateToFocus,
                                onTogglePause = {
                                    if (pomodoroState.isRunning) viewModel.pausePomodoro()
                                    else viewModel.startOrResumePomodoro()
                                }
                            )
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }

                        if (showFab) {
                            FloatingActionButton(
                                onClick = {
                                    quickAddInitialText = ""
                                    showQuickAdd = true
                                },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                elevation = FloatingActionButtonDefaults.elevation(
                                    defaultElevation = 4.dp,
                                    pressedElevation = 6.dp
                                )
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "New task")
                            }
                        }
                    }
                }

                if (!hideBottomChrome) {
                    FloatingPillNavBar(
                        currentRoute = currentRoute,
                        isDarkTheme = isDarkTheme,
                        onSelectTab = { tab ->
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 18.dp)
                    )
                }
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
private fun FloatingPillNavBar(
    currentRoute: String,
    isDarkTheme: Boolean,
    onSelectTab: (TopTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (isDarkTheme) Color(0xFF141418).copy(alpha = 0.96f)
    else Color(0xFFFFFFFF).copy(alpha = 0.96f)
    val borderColor = if (isDarkTheme) Color(0xFF2A2A30) else Color(0xFFE2E2E8)
    val innerPillColor = if (isDarkTheme) Color(0xFF232329) else Color(0xFFECECEF)
    val activeIconColor = if (isDarkTheme) Color.White else Color(0xFF111113)
    val activeTextColor = activeIconColor
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant
    val shadowElevation = if (isDarkTheme) 10.dp else 12.dp
    val shadowColor = if (isDarkTheme) Color.Black else Color.Black.copy(alpha = 0.22f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .shadow(
                elevation = shadowElevation,
                shape = CircleShape,
                ambientColor = shadowColor,
                spotColor = shadowColor
            ),
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            val tabs = TopTab.entries
            val tabWidth = maxWidth / tabs.size
            val selectedIndex = tabs.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "nav_pill_offset"
            )

            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(innerPillColor)
            )

            Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    val iconTint by animateColorAsState(
                        targetValue = if (selected) activeIconColor else inactiveColor,
                        animationSpec = tween(180),
                        label = "nav_icon_tint"
                    )
                    val textColor by animateColorAsState(
                        targetValue = if (selected) activeTextColor else inactiveColor,
                        animationSpec = tween(180),
                        label = "nav_text_color"
                    )
                    val label = stringResource(tab.labelRes)

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSelectTab(tab) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.icon,
                                contentDescription = label,
                                tint = iconTint,
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = textColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class ReviewTimeTarget {
    MORNING,
    EVENING
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(
    settings: AppSettings,
    bottomContentPadding: Dp = 28.dp,
    onBack: () -> Unit,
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
    var activeTimePicker by remember { mutableStateOf<ReviewTimeTarget?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.offset(x = (-10).dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.displaySmall)
            }
            Text(
                stringResource(R.string.settings_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
                            label = { Text(label) },
                            colors = calmFilterChipColors(),
                            border = calmFilterChipBorder(settings.themeMode == mode)
                        )
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
                            label = { Text(lang.label) },
                            colors = calmFilterChipColors(),
                            border = calmFilterChipBorder(settings.language == lang)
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
                            label = { Text(lang.label) },
                            colors = calmFilterChipColors(),
                            border = calmFilterChipBorder(settings.voiceLanguage == lang)
                        )
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(R.string.settings_morning_briefing), style = MaterialTheme.typography.bodyLarge)
                        TimeSettingPill(
                            timeText = DateTimeUtils.formatTime(
                                settings.morningBriefingHour,
                                settings.morningBriefingMinute
                            ),
                            onClick = { activeTimePicker = ReviewTimeTarget.MORNING }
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
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(R.string.settings_evening_rollover), style = MaterialTheme.typography.bodyLarge)
                        TimeSettingPill(
                            timeText = DateTimeUtils.formatTime(
                                settings.eveningReviewHour,
                                settings.eveningReviewMinute
                            ),
                            onClick = { activeTimePicker = ReviewTimeTarget.EVENING }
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
                val accentCoral = MaterialTheme.colorScheme.error
                TextButton(
                    onClick = onOpenDailyReview,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.open_daily_review),
                        color = accentCoral,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = accentCoral,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                PermissionChecklistSection()
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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

    }

    activeTimePicker?.let { target ->
        val initialHour = if (target == ReviewTimeTarget.MORNING) {
            settings.morningBriefingHour
        } else {
            settings.eveningReviewHour
        }
        val initialMinute = if (target == ReviewTimeTarget.MORNING) {
            settings.morningBriefingMinute
        } else {
            settings.eveningReviewMinute
        }
        val pickerState = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = false
        )

        AlertDialog(
            onDismissRequest = { activeTimePicker = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = stringResource(R.string.set_time_title),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(
                        state = pickerState,
                        colors = TimePickerDefaults.colors(
                            clockDialColor = MaterialTheme.colorScheme.surfaceVariant,
                            selectorColor = MaterialTheme.colorScheme.primary,
                            clockDialSelectedContentColor = MaterialTheme.colorScheme.onPrimary,
                            clockDialUnselectedContentColor = MaterialTheme.colorScheme.onSurface,
                            periodSelectorBorderColor = MaterialTheme.colorScheme.outline,
                            periodSelectorSelectedContainerColor = MaterialTheme.colorScheme.primary,
                            periodSelectorUnselectedContainerColor = MaterialTheme.colorScheme.surface,
                            periodSelectorSelectedContentColor = MaterialTheme.colorScheme.onPrimary,
                            periodSelectorUnselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            timeSelectorSelectedContainerColor = MaterialTheme.colorScheme.primary,
                            timeSelectorUnselectedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            timeSelectorSelectedContentColor = MaterialTheme.colorScheme.onPrimary,
                            timeSelectorUnselectedContentColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (target == ReviewTimeTarget.MORNING) {
                            onSetMorningBriefing(
                                settings.morningBriefingEnabled,
                                pickerState.hour,
                                pickerState.minute
                            )
                        } else {
                            onSetEveningReview(
                                settings.eveningReviewEnabled,
                                pickerState.hour,
                                pickerState.minute
                            )
                        }
                        activeTimePicker = null
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { activeTimePicker = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun TimeSettingPill(
    timeText: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = timeText,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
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
