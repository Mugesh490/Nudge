package com.calmtodo.app.presentation.pomodoro

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import com.calmtodo.app.core.datastore.AppPreferencesRepository
import com.calmtodo.app.core.datastore.AppSettings
import com.calmtodo.app.domain.model.PomodoroMode
import com.calmtodo.app.domain.model.PomodoroSession
import com.calmtodo.app.domain.model.Task
import com.calmtodo.app.domain.pomodoro.PomodoroTimerState
import com.calmtodo.app.domain.repository.PomodoroRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PomodoroTimerManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val pomodoroRepository: PomodoroRepository,
    private val preferencesRepository: AppPreferencesRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickerJob: Job? = null
    private var endElapsedRealtimeMs: Long = 0L
    private var latestSettings: AppSettings = AppSettings()

    private val _state = MutableStateFlow(PomodoroTimerState())
    val state: StateFlow<PomodoroTimerState> = _state.asStateFlow()

    private val _completedEvents = MutableSharedFlow<PomodoroSession>()
    val completedEvents: SharedFlow<PomodoroSession> = _completedEvents.asSharedFlow()

    val sessionsFlow: Flow<List<PomodoroSession>> = pomodoroRepository.observeAllSessions()

    init {
        scope.launch {
            preferencesRepository.settingsFlow.collect { settings ->
                latestSettings = settings
                val current = _state.value
                if (!current.hasStarted && !current.isRunning) {
                    _state.value = PomodoroTimerState.forMode(
                        mode = current.mode,
                        focusMinutes = settings.focusMinutes,
                        shortBreakMinutes = settings.shortBreakMinutes,
                        longBreakMinutes = settings.longBreakMinutes,
                        taskId = current.taskId,
                        taskTitle = current.taskTitle
                    )
                }
            }
        }
    }

    fun attachTask(task: Task?) {
        val current = _state.value
        if (current.isRunning && current.taskId == task?.id) return
        if (current.isRunning) {
            _state.value = current.copy(taskId = task?.id, taskTitle = task?.title)
        } else {
            _state.value = PomodoroTimerState.forMode(
                mode = PomodoroMode.FOCUS,
                focusMinutes = latestSettings.focusMinutes,
                shortBreakMinutes = latestSettings.shortBreakMinutes,
                longBreakMinutes = latestSettings.longBreakMinutes,
                taskId = task?.id,
                taskTitle = task?.title
            )
        }
    }

    fun selectMode(mode: PomodoroMode) {
        stopTicker()
        stopService()
        val current = _state.value
        _state.value = PomodoroTimerState.forMode(
            mode = mode,
            focusMinutes = latestSettings.focusMinutes,
            shortBreakMinutes = latestSettings.shortBreakMinutes,
            longBreakMinutes = latestSettings.longBreakMinutes,
            taskId = current.taskId,
            taskTitle = current.taskTitle
        )
    }

    fun startOrResume() {
        val current = _state.value
        if (current.isRunning) return
        val remaining = if (current.remainingSeconds <= 0) current.totalSeconds else current.remainingSeconds
        val startedAt = current.startedAtMillis ?: System.currentTimeMillis()

        endElapsedRealtimeMs = SystemClock.elapsedRealtime() + remaining * 1000L
        _state.value = current.copy(
            remainingSeconds = remaining,
            isRunning = true,
            hasStarted = true,
            startedAtMillis = startedAt
        )
        startService()
        startTicker()
    }

    fun pause() {
        val current = _state.value
        if (!current.isRunning) return
        stopTicker()
        val remaining = ((endElapsedRealtimeMs - SystemClock.elapsedRealtime() + 999L) / 1000L)
            .toInt()
            .coerceIn(0, current.totalSeconds)
        _state.value = current.copy(
            remainingSeconds = remaining,
            isRunning = false
        )
        updateServiceNotification()
    }

    fun reset() {
        stopTicker()
        stopService()
        val current = _state.value
        _state.value = PomodoroTimerState.forMode(
            mode = current.mode,
            focusMinutes = latestSettings.focusMinutes,
            shortBreakMinutes = latestSettings.shortBreakMinutes,
            longBreakMinutes = latestSettings.longBreakMinutes,
            taskId = current.taskId,
            taskTitle = current.taskTitle
        )
    }

    fun finishEarlyAndLog() {
        val current = _state.value
        stopTicker()
        stopService()
        scope.launch {
            if (current.hasStarted && current.elapsedSeconds >= 60) {
                logSession(current, completed = false)
            }
            _state.value = PomodoroTimerState.forMode(
                mode = current.mode,
                focusMinutes = latestSettings.focusMinutes,
                shortBreakMinutes = latestSettings.shortBreakMinutes,
                longBreakMinutes = latestSettings.longBreakMinutes,
                taskId = current.taskId,
                taskTitle = current.taskTitle
            )
        }
    }

    private fun startTicker() {
        stopTicker()
        tickerJob = scope.launch {
            while (isActive) {
                val remainingMs = endElapsedRealtimeMs - SystemClock.elapsedRealtime()
                val remainingSec = ((remainingMs + 999L) / 1000L).toInt().coerceAtLeast(0)
                val current = _state.value
                if (remainingSec <= 0) {
                    onTimerComplete(current)
                    break
                }
                if (remainingSec != current.remainingSeconds) {
                    _state.value = current.copy(remainingSeconds = remainingSec)
                }
                delay(250L)
            }
        }
    }

    private suspend fun onTimerComplete(current: PomodoroTimerState) {
        stopService()
        val logged = logSession(current.copy(remainingSeconds = 0), completed = true)
        _completedEvents.emit(logged)

        val focusCount = if (current.mode == PomodoroMode.FOCUS) {
            runCatching {
                pomodoroRepository.getAllSessionsSnapshot()
                    .count { it.mode == PomodoroMode.FOCUS && it.completed }
            }.getOrDefault(1)
        } else 0

        val nextMode = PomodoroTimerState.nextSuggestedMode(current.mode, focusCount)
        _state.value = PomodoroTimerState.forMode(
            mode = nextMode,
            focusMinutes = latestSettings.focusMinutes,
            shortBreakMinutes = latestSettings.shortBreakMinutes,
            longBreakMinutes = latestSettings.longBreakMinutes,
            taskId = current.taskId,
            taskTitle = current.taskTitle
        )
    }

    private suspend fun logSession(snapshot: PomodoroTimerState, completed: Boolean): PomodoroSession {
        val now = System.currentTimeMillis()
        val plannedMinutes = (snapshot.totalSeconds / 60).coerceAtLeast(1)
        val completedMinutes = if (completed) plannedMinutes else (snapshot.elapsedSeconds / 60).coerceAtLeast(1)
        val session = PomodoroSession(
            taskId = snapshot.taskId,
            mode = snapshot.mode,
            plannedMinutes = plannedMinutes,
            completedMinutes = completedMinutes,
            startedAtMillis = snapshot.startedAtMillis ?: now,
            endedAtMillis = now,
            completed = completed
        )
        pomodoroRepository.recordSession(session)
        return session
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    private fun startService() {
        val intent = Intent(context, PomodoroForegroundService::class.java).apply {
            action = PomodoroForegroundService.ACTION_START
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }

    private fun updateServiceNotification() {
        if (!_state.value.isActive) return
        val intent = Intent(context, PomodoroForegroundService::class.java).apply {
            action = PomodoroForegroundService.ACTION_SYNC
        }
        runCatching { context.startService(intent) }
    }

    private fun stopService() {
        runCatching {
            context.stopService(Intent(context, PomodoroForegroundService::class.java))
        }
    }
}
