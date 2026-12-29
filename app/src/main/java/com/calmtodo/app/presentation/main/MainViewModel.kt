package com.calmtodo.app.presentation.main

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.calmtodo.app.BuildConfig
import com.calmtodo.app.R
import com.calmtodo.app.core.datastore.AppPreferencesRepository
import com.calmtodo.app.core.datastore.AppSettings
import com.calmtodo.app.core.util.DateTimeUtils
import com.calmtodo.app.data.scheduler.DailyReviewScheduler
import com.calmtodo.app.data.updater.AppUpdateManager
import com.calmtodo.app.data.updater.UpdateCheckResult
import com.calmtodo.app.data.updater.UpdateDownloadEvent
import com.calmtodo.app.domain.model.AppLanguage
import com.calmtodo.app.domain.model.EisenhowerQuadrant
import com.calmtodo.app.domain.model.PomodoroMode
import com.calmtodo.app.domain.model.PomodoroSession
import com.calmtodo.app.domain.model.Task
import com.calmtodo.app.domain.model.ThemeMode
import com.calmtodo.app.domain.pomodoro.PomodoroTimerState
import com.calmtodo.app.domain.repository.BackupRepository
import com.calmtodo.app.domain.repository.TaskRepository
import com.calmtodo.app.domain.scheduler.AlarmScheduler
import com.calmtodo.app.domain.usecase.CompleteTaskUseCase
import com.calmtodo.app.domain.voice.FuzzyTaskMatcher
import com.calmtodo.app.domain.voice.VoiceIntent
import com.calmtodo.app.presentation.pomodoro.PomodoroTimerManager
import com.calmtodo.app.presentation.today.SmartFilter
import com.calmtodo.app.presentation.updater.UpdateUiState
import com.calmtodo.app.widget.WidgetRefresher
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

sealed interface MainUiEvent {
    data class ShowMessage(val message: String) : MainUiEvent
    data class OpenQuickAdd(val initialText: String) : MainUiEvent
}

@HiltViewModel
class MainViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val taskRepository: TaskRepository,
    private val backupRepository: BackupRepository,
    private val completeTaskUseCase: CompleteTaskUseCase,
    private val alarmScheduler: AlarmScheduler,
    private val prefs: AppPreferencesRepository,
    private val pomodoroManager: PomodoroTimerManager,
    private val dailyReviewScheduler: DailyReviewScheduler,
    private val widgetRefresher: WidgetRefresher,
    private val appUpdateManager: AppUpdateManager
) : ViewModel() {

    val tasks: StateFlow<List<Task>> = taskRepository.observeAllTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val settings: StateFlow<AppSettings> = prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    val settingsLoaded: StateFlow<AppSettings?> = prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val pomodoroState: StateFlow<PomodoroTimerState> = pomodoroManager.state

    val pomodoroSessions: StateFlow<List<PomodoroSession>> = pomodoroManager.sessionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _selectedFilter = MutableStateFlow(SmartFilter.TODAY)
    val selectedFilter: StateFlow<SmartFilter> = _selectedFilter.asStateFlow()

    private val _updateState = MutableStateFlow(UpdateUiState())
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()
    private var updateDownloadJob: Job? = null

    private val _events = MutableSharedFlow<MainUiEvent>()
    val events: SharedFlow<MainUiEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            pomodoroManager.completedEvents.collect { session ->
                _events.emit(
                    MainUiEvent.ShowMessage("${session.mode.label} complete (${session.completedMinutes} min logged)")
                )
            }
        }
        viewModelScope.launch {
            prefs.settingsFlow.collect { s ->
                dailyReviewScheduler.syncSchedules(
                    morningEnabled = s.morningBriefingEnabled,
                    morningHour = s.morningBriefingHour,
                    morningMinute = s.morningBriefingMinute,
                    eveningEnabled = s.eveningReviewEnabled,
                    eveningHour = s.eveningReviewHour,
                    eveningMinute = s.eveningReviewMinute
                )
            }
        }
        viewModelScope.launch {
            taskRepository.observeAllTasks().collect {
                widgetRefresher.refreshAll(appContext)
            }
        }
        viewModelScope.launch {
            val lastCheck = prefs.settingsFlow.first().lastUpdateCheckMillis
            if (System.currentTimeMillis() - lastCheck >= AppUpdateManager.UPDATE_CHECK_INTERVAL_MS) {
                checkForUpdates(manual = false)
            }
        }
    }

    fun openPomodoroForTask(task: Task?) {
        pomodoroManager.attachTask(task)
    }

    fun selectPomodoroMode(mode: PomodoroMode) = pomodoroManager.selectMode(mode)
    fun startOrResumePomodoro() = pomodoroManager.startOrResume()
    fun pausePomodoro() = pomodoroManager.pause()
    fun resetPomodoro() = pomodoroManager.reset()
    fun finishPomodoroEarly() = pomodoroManager.finishEarlyAndLog()

    fun selectFilter(filter: SmartFilter) {
        _selectedFilter.value = filter
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { prefs.setLanguage(language) }
    }

    fun setVoiceLanguage(language: AppLanguage) {
        viewModelScope.launch { prefs.setVoiceLanguage(language) }
    }

    fun setPomodoroDurations(focus: Int, shortBreak: Int, longBreak: Int) {
        viewModelScope.launch { prefs.setPomodoroDurations(focus, shortBreak, longBreak) }
    }

    fun setMorningBriefing(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch { prefs.setMorningBriefing(enabled, hour, minute) }
    }

    fun setEveningReview(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch { prefs.setEveningReview(enabled, hour, minute) }
    }

    fun completeOnboarding() {
        viewModelScope.launch { prefs.setOnboardingCompleted(true) }
    }

    fun exportJsonToUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val payload = backupRepository.exportJson()
                withContext(Dispatchers.IO) {
                    appContext.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(payload.toByteArray(Charsets.UTF_8))
                    } ?: error("Could not open file for writing")
                }
            }.onSuccess {
                _events.emit(MainUiEvent.ShowMessage("Exported JSON backup"))
            }.onFailure { err ->
                _events.emit(MainUiEvent.ShowMessage("Export failed: ${err.localizedMessage ?: "unknown error"}"))
            }
        }
    }

    fun importJsonFromUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val content = withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("Could not open file for reading")
                }
                val count = backupRepository.importJson(content).getOrThrow()
                alarmScheduler.rescheduleAllActiveTasks()
                widgetRefresher.refreshAll(appContext)
                count
            }.onSuccess { count ->
                _events.emit(MainUiEvent.ShowMessage("Imported $count task(s) from JSON"))
            }.onFailure { err ->
                _events.emit(MainUiEvent.ShowMessage("Import failed: ${err.localizedMessage ?: "invalid JSON"}"))
            }
        }
    }

    fun exportCsvToUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val csv = backupRepository.exportCsv()
                withContext(Dispatchers.IO) {
                    appContext.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: error("Could not open file for writing")
                }
            }.onSuccess {
                _events.emit(MainUiEvent.ShowMessage("Exported CSV backup"))
            }.onFailure { err ->
                _events.emit(MainUiEvent.ShowMessage("Export failed: ${err.localizedMessage ?: "unknown error"}"))
            }
        }
    }

    fun importCsvFromUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val content = withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("Could not open file for reading")
                }
                val count = backupRepository.importCsv(content).getOrThrow()
                alarmScheduler.rescheduleAllActiveTasks()
                widgetRefresher.refreshAll(appContext)
                count
            }.onSuccess { count ->
                _events.emit(MainUiEvent.ShowMessage("Imported $count task(s) from CSV"))
            }.onFailure { err ->
                _events.emit(MainUiEvent.ShowMessage("Import failed: ${err.localizedMessage ?: "invalid CSV"}"))
            }
        }
    }

    fun saveTask(task: Task) {
        viewModelScope.launch {
            val savedId = taskRepository.saveTask(task)
            val saved = taskRepository.getTaskById(savedId)
            if (saved != null) {
                if (saved.isCompleted) {
                    alarmScheduler.cancelTaskReminders(savedId)
                } else {
                    alarmScheduler.scheduleTaskReminders(saved)
                }
            }
            _events.emit(
                MainUiEvent.ShowMessage(if (task.id == 0L) "Task saved" else "Task updated")
            )
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            alarmScheduler.cancelTaskReminders(taskId)
            alarmScheduler.cancelEscalation(taskId)
            taskRepository.deleteTask(taskId)
            _events.emit(MainUiEvent.ShowMessage("Task deleted"))
        }
    }

    fun toggleTaskComplete(task: Task) {
        viewModelScope.launch {
            val newCompleted = !task.isCompleted
            val result = completeTaskUseCase(task.id, newCompleted)
            if (result != null && newCompleted) {
                val msg = if (result.nextRecurringTaskId != null) {
                    "Completed · Next repeat scheduled"
                } else {
                    "Completed \"${task.title}\""
                }
                _events.emit(MainUiEvent.ShowMessage(msg))
            }
        }
    }

    fun toggleSubtask(subtaskId: Long, isDone: Boolean) {
        viewModelScope.launch {
            taskRepository.toggleSubtask(subtaskId, isDone)
        }
    }

    fun moveTaskToQuadrant(taskId: Long, quadrant: EisenhowerQuadrant) {
        viewModelScope.launch {
            taskRepository.updateTaskQuadrant(taskId, quadrant)
        }
    }

    fun reorderTasks(orderedTaskIds: List<Long>) {
        viewModelScope.launch {
            taskRepository.reorderTasks(orderedTaskIds)
        }
    }

    fun rescheduleTaskDaysFromToday(task: Task, daysToAdd: Long) {
        viewModelScope.launch {
            val targetDate = LocalDate.now().plusDays(daysToAdd)
            val newDueMillis = if (task.hasExplicitTime && task.dueAtMillis != null) {
                val existingTime = DateTimeUtils.toLocalDateTime(task.dueAtMillis).toLocalTime()
                DateTimeUtils.toMillis(LocalDateTime.of(targetDate, existingTime))
            } else {
                DateTimeUtils.defaultDateMillis(targetDate)
            }
            taskRepository.updateTaskDueDate(task.id, newDueMillis, task.hasExplicitTime)
            val updated = taskRepository.getTaskById(task.id)
            if (updated != null) {
                alarmScheduler.scheduleTaskReminders(updated)
            }
            val label = when (daysToAdd) {
                0L -> "today"
                1L -> "tomorrow"
                7L -> "next week"
                else -> "new date"
            }
            _events.emit(MainUiEvent.ShowMessage("Moved to $label"))
        }
    }

    fun rolloverOverdueToToday() {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val today = LocalDate.now()
            val overdue = tasks.value.filter {
                !it.isCompleted && DateTimeUtils.isOverdue(it.dueAtMillis, it.hasExplicitTime, now)
            }
            if (overdue.isEmpty()) return@launch

            overdue.forEach { task ->
                val newDueMillis = if (task.hasExplicitTime && task.dueAtMillis != null) {
                    val existingTime = DateTimeUtils.toLocalDateTime(task.dueAtMillis).toLocalTime()
                    DateTimeUtils.toMillis(LocalDateTime.of(today, existingTime))
                } else {
                    DateTimeUtils.defaultDateMillis(today)
                }
                taskRepository.updateTaskDueDate(task.id, newDueMillis, task.hasExplicitTime)
                taskRepository.getTaskById(task.id)?.let { alarmScheduler.scheduleTaskReminders(it) }
            }

            val suffix = if (overdue.size == 1) "task" else "tasks"
            _events.emit(MainUiEvent.ShowMessage("Rolled over ${overdue.size} $suffix to today"))
        }
    }

    fun handleVoiceCommandTranscript(transcript: String) {
        viewModelScope.launch {
            when (val intent = FuzzyTaskMatcher.classifyIntent(transcript)) {
                is VoiceIntent.MarkTaskDone -> {
                    val match = FuzzyTaskMatcher.findBestMatch(intent.targetQuery, tasks.value)
                    if (match != null) {
                        val result = completeTaskUseCase(match.task.id, true)
                        val msg = if (result?.nextRecurringTaskId != null) {
                            "Completed \"${match.task.title}\" · Next repeat scheduled"
                        } else {
                            "Completed \"${match.task.title}\""
                        }
                        _events.emit(MainUiEvent.ShowMessage(msg))
                    } else {
                        _events.emit(
                            MainUiEvent.ShowMessage("No active task matched \"${intent.targetQuery}\"")
                        )
                    }
                }
                is VoiceIntent.CreateTask -> {
                    _events.emit(MainUiEvent.OpenQuickAdd(intent.rawText))
                }
            }
        }
    }

    fun checkForUpdates(manual: Boolean) {
        val current = _updateState.value
        if (current.isChecking || current.isDownloading) return

        viewModelScope.launch {
            if (manual) {
                _updateState.update { it.copy(isChecking = true, errorMessage = null) }
            }
            when (val result = appUpdateManager.checkForUpdate()) {
                is UpdateCheckResult.Available -> {
                    prefs.setLastUpdateCheckMillis(System.currentTimeMillis())
                    _updateState.value = UpdateUiState(availableUpdate = result.info)
                }
                UpdateCheckResult.UpToDate -> {
                    prefs.setLastUpdateCheckMillis(System.currentTimeMillis())
                    _updateState.update { it.copy(isChecking = false) }
                    if (manual) {
                        _events.emit(
                            MainUiEvent.ShowMessage(
                                appContext.getString(R.string.update_up_to_date, BuildConfig.VERSION_NAME)
                            )
                        )
                    }
                }
                is UpdateCheckResult.Failed -> {
                    _updateState.update { it.copy(isChecking = false) }
                    if (manual) {
                        _events.emit(
                            MainUiEvent.ShowMessage(appContext.getString(R.string.update_check_failed))
                        )
                    }
                }
            }
        }
    }

    fun startOrInstallUpdate() {
        val current = _updateState.value
        val existingApk = current.downloadedApk
        if (existingApk != null && existingApk.exists()) {
            val launched = runCatching { appUpdateManager.installOrRequestPermission(existingApk) }
                .getOrDefault(false)
            _updateState.update { it.copy(awaitingInstallPermission = !launched) }
            return
        }

        val info = current.availableUpdate ?: return
        if (current.isDownloading) return

        updateDownloadJob?.cancel()
        updateDownloadJob = viewModelScope.launch {
            _updateState.update {
                it.copy(
                    isDownloading = true,
                    downloadProgress = 0f,
                    awaitingInstallPermission = false,
                    errorMessage = null
                )
            }
            appUpdateManager.downloadUpdate(info.downloadUrl).collect { event ->
                when (event) {
                    is UpdateDownloadEvent.Progress -> {
                        _updateState.update { it.copy(downloadProgress = event.fraction) }
                    }
                    is UpdateDownloadEvent.Completed -> {
                        val launched = runCatching {
                            appUpdateManager.installOrRequestPermission(event.apkFile)
                        }.getOrDefault(false)
                        _updateState.update {
                            it.copy(
                                isDownloading = false,
                                downloadProgress = 1f,
                                downloadedApk = event.apkFile,
                                awaitingInstallPermission = !launched
                            )
                        }
                    }
                    is UpdateDownloadEvent.Failed -> {
                        _updateState.update {
                            it.copy(
                                isDownloading = false,
                                errorMessage = event.message
                            )
                        }
                    }
                }
            }
        }
    }

    fun refreshInstallPermissionState() {
        if (_updateState.value.awaitingInstallPermission && appUpdateManager.canInstallPackages()) {
            _updateState.update { it.copy(awaitingInstallPermission = false) }
        }
    }

    fun dismissUpdateDialog() {
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        _updateState.value = UpdateUiState()
    }
}
