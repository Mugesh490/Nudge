package com.calmtodo.app.presentation.pomodoro

import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.calmtodo.app.BuildConfig
import com.calmtodo.app.R
import com.calmtodo.app.core.util.DateTimeUtils
import com.calmtodo.app.core.util.LocaleHelper
import com.calmtodo.app.data.scheduler.NotificationHelper
import com.calmtodo.app.domain.model.PomodoroMode
import com.calmtodo.app.domain.pomodoro.PomodoroTimerState
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class PomodoroForegroundService : Service() {

    @Inject lateinit var timerManager: PomodoroTimerManager
    @Inject lateinit var notificationHelper: NotificationHelper

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observerJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PAUSE -> timerManager.pause()
            ACTION_RESUME -> timerManager.startOrResume()
            ACTION_STOP -> {
                timerManager.reset()
                stopForegroundCleanly()
                return START_NOT_STICKY
            }
            ACTION_START, ACTION_SYNC -> Unit
        }

        val current = timerManager.state.value
        val notification = buildNotification(current)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NotificationHelper.FOCUS_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NotificationHelper.FOCUS_NOTIFICATION_ID, notification)
        }

        if (observerJob == null) {
            observerJob = serviceScope.launch {
                timerManager.state.collect { state ->
                    if (!state.isActive) {
                        stopForegroundCleanly()
                    } else {
                        notificationHelper.updateFocusTimerNotification(buildNotification(state))
                    }
                }
            }
        }

        if (!current.isActive) {
            stopForegroundCleanly()
        }

        return START_NOT_STICKY
    }

    private fun buildNotification(state: PomodoroTimerState): android.app.Notification {
        val loc = LocaleHelper.wrapContext(this)
        val modeLabel = when (state.mode) {
            PomodoroMode.FOCUS -> loc.getString(R.string.pomodoro_mode_focus)
            PomodoroMode.SHORT_BREAK -> loc.getString(R.string.pomodoro_mode_short)
            PomodoroMode.LONG_BREAK -> loc.getString(R.string.pomodoro_mode_long)
        }
        val label = if (state.taskTitle.isNullOrBlank()) {
            modeLabel
        } else {
            "$modeLabel · ${state.taskTitle}"
        }
        val countdown = DateTimeUtils.formatCountdown(state.remainingSeconds) +
            if (state.isRunning) "" else " ${loc.getString(R.string.notif_paused_suffix)}"

        val toggleAction = if (state.isRunning) ACTION_PAUSE else ACTION_RESUME
        val toggleIntent = PendingIntent.getService(
            this,
            9101,
            Intent(this, PomodoroForegroundService::class.java).apply { action = toggleAction },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            9102,
            Intent(this, PomodoroForegroundService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return notificationHelper.buildFocusTimerNotification(
            title = label,
            countdownText = countdown,
            isRunning = state.isRunning,
            pauseOrResumeIntent = toggleIntent,
            stopIntent = stopIntent
        )
    }

    private fun stopForegroundCleanly() {
        observerJob?.cancel()
        observerJob = null
        notificationHelper.cancelFocusTimerNotification()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        observerJob?.cancel()
        observerJob = null
        notificationHelper.cancelFocusTimerNotification()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        val ACTION_START: String = "${BuildConfig.APPLICATION_ID}.action.POMODORO_START"
        val ACTION_SYNC: String = "${BuildConfig.APPLICATION_ID}.action.POMODORO_SYNC"
        val ACTION_PAUSE: String = "${BuildConfig.APPLICATION_ID}.action.POMODORO_PAUSE"
        val ACTION_RESUME: String = "${BuildConfig.APPLICATION_ID}.action.POMODORO_RESUME"
        val ACTION_STOP: String = "${BuildConfig.APPLICATION_ID}.action.POMODORO_STOP"
    }
}
