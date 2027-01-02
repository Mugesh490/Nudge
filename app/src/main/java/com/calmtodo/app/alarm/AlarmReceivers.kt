package com.calmtodo.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.calmtodo.app.BuildConfig
import com.calmtodo.app.data.scheduler.NotificationHelper
import com.calmtodo.app.domain.repository.TaskRepository
import com.calmtodo.app.domain.scheduler.AlarmScheduler
import com.calmtodo.app.domain.usecase.CompleteTaskUseCase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

object AlarmConstants {
    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_TASK_TITLE = "extra_task_title"
    const val EXTRA_IS_ALARM = "extra_is_alarm"
    const val EXTRA_IS_PRE_REMINDER = "extra_is_pre_reminder"
    const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"

    val ACTION_TRIGGER_REMINDER: String = "${BuildConfig.APPLICATION_ID}.ACTION_TRIGGER_REMINDER"
    val ACTION_MARK_DONE: String = "${BuildConfig.APPLICATION_ID}.ACTION_MARK_DONE"
    val ACTION_SNOOZE: String = "${BuildConfig.APPLICATION_ID}.ACTION_SNOOZE"
    val ACTION_STOP_ALARM: String = "${BuildConfig.APPLICATION_ID}.ACTION_STOP_ALARM"
}

@AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {

    @Inject lateinit var taskRepository: TaskRepository
    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var alarmScheduler: AlarmScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(AlarmConstants.EXTRA_TASK_ID, -1L)
        if (taskId <= 0L) return
        val isAlarm = intent.getBooleanExtra(AlarmConstants.EXTRA_IS_ALARM, false)
        val isPreReminder = intent.getBooleanExtra(AlarmConstants.EXTRA_IS_PRE_REMINDER, false)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val task = taskRepository.getTaskById(taskId)
                if (task != null && !task.isCompleted) {
                    if (isAlarm) {
                        val serviceIntent = Intent(context, AlarmSoundService::class.java).apply {
                            putExtra(AlarmConstants.EXTRA_TASK_ID, task.id)
                            putExtra(AlarmConstants.EXTRA_TASK_TITLE, task.title)
                            putExtra(AlarmConstants.EXTRA_IS_PRE_REMINDER, isPreReminder)
                            putExtra(
                                AlarmConstants.EXTRA_SNOOZE_MINUTES,
                                task.reminderConfig.snoozeMinutes.coerceAtLeast(1)
                            )
                        }
                        ContextCompat.startForegroundService(context, serviceIntent)
                    } else {
                        notificationHelper.showTaskReminderNotification(task, isPreReminder)
                        if (task.reminderConfig.escalateIgnoredNotification) {
                            alarmScheduler.scheduleEscalation(
                                task = task,
                                delayMinutes = task.reminderConfig.escalateAfterMinutes
                            )
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

@AndroidEntryPoint
class EscalationReceiver : BroadcastReceiver() {

    @Inject lateinit var taskRepository: TaskRepository

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(AlarmConstants.EXTRA_TASK_ID, -1L)
        if (taskId <= 0L) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val task = taskRepository.getTaskById(taskId)
                if (task != null && !task.isCompleted) {
                    val serviceIntent = Intent(context, AlarmSoundService::class.java).apply {
                        putExtra(AlarmConstants.EXTRA_TASK_ID, task.id)
                        putExtra(AlarmConstants.EXTRA_TASK_TITLE, task.title)
                        putExtra(AlarmConstants.EXTRA_IS_PRE_REMINDER, false)
                        putExtra(
                            AlarmConstants.EXTRA_SNOOZE_MINUTES,
                            task.reminderConfig.snoozeMinutes.coerceAtLeast(1)
                        )
                    }
                    ContextCompat.startForegroundService(context, serviceIntent)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

@AndroidEntryPoint
class NotificationActionReceiver : BroadcastReceiver() {

    @Inject lateinit var taskRepository: TaskRepository
    @Inject lateinit var completeTaskUseCase: CompleteTaskUseCase
    @Inject lateinit var alarmScheduler: AlarmScheduler
    @Inject lateinit var notificationHelper: NotificationHelper

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(AlarmConstants.EXTRA_TASK_ID, -1L)
        if (taskId <= 0L) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Stop alarm service if active
                context.stopService(Intent(context, AlarmSoundService::class.java))
                notificationHelper.cancelTaskNotification(taskId)
                alarmScheduler.cancelEscalation(taskId)

                when (intent.action) {
                    AlarmConstants.ACTION_MARK_DONE -> {
                        completeTaskUseCase(taskId, completed = true)
                    }
                    AlarmConstants.ACTION_SNOOZE -> {
                        val snoozeMins = intent.getIntExtra(AlarmConstants.EXTRA_SNOOZE_MINUTES, 10)
                        val isAlarm = intent.getBooleanExtra(AlarmConstants.EXTRA_IS_ALARM, false)
                        taskRepository.getTaskById(taskId)?.let { task ->
                            alarmScheduler.scheduleSnooze(task, snoozeMins, isAlarm)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

@AndroidEntryPoint
class BootCompletedReceiver : BroadcastReceiver() {

    @Inject lateinit var alarmScheduler: AlarmScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    alarmScheduler.rescheduleAllActiveTasks()
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
