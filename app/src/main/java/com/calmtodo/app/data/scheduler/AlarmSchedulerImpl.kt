package com.calmtodo.app.data.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.calmtodo.app.MainActivity
import com.calmtodo.app.alarm.AlarmConstants
import com.calmtodo.app.alarm.AlarmReceiver
import com.calmtodo.app.alarm.EscalationReceiver
import com.calmtodo.app.domain.model.AlertMode
import com.calmtodo.app.domain.model.Task
import com.calmtodo.app.domain.repository.TaskRepository
import com.calmtodo.app.domain.scheduler.AlarmScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlarmSchedulerImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val taskRepository: TaskRepository
) : AlarmScheduler {

    private val alarmManager: AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    override fun scheduleTaskReminders(task: Task) {
        cancelTaskReminders(task.id)
        if (task.isCompleted) return
        val dueAt = task.dueAtMillis ?: return
        val now = System.currentTimeMillis()
        val cfg = task.reminderConfig

        if (cfg.alertMode != AlertMode.NONE && dueAt > now) {
            scheduleExact(
                triggerAtMillis = dueAt,
                pendingIntent = buildAlarmPendingIntent(
                    taskId = task.id,
                    title = task.title,
                    isAlarm = cfg.alertMode == AlertMode.ALARM,
                    isPreReminder = false,
                    requestCode = mainRequestCode(task.id)
                ),
                useAlarmClock = cfg.alertMode == AlertMode.ALARM
            )
        }

        if (cfg.preReminderEnabled) {
            val preAt = dueAt - (cfg.preReminderMinutesBefore.coerceAtLeast(1) * 60_000L)
            if (preAt > now) {
                scheduleExact(
                    triggerAtMillis = preAt,
                    pendingIntent = buildAlarmPendingIntent(
                        taskId = task.id,
                        title = task.title,
                        isAlarm = cfg.preReminderAlertMode == AlertMode.ALARM,
                        isPreReminder = true,
                        requestCode = preRequestCode(task.id)
                    ),
                    useAlarmClock = cfg.preReminderAlertMode == AlertMode.ALARM
                )
            }
        }
    }

    override fun cancelTaskReminders(taskId: Long) {
        alarmManager.cancel(
            buildAlarmPendingIntent(taskId, "", false, false, mainRequestCode(taskId))
        )
        alarmManager.cancel(
            buildAlarmPendingIntent(taskId, "", false, true, preRequestCode(taskId))
        )
        alarmManager.cancel(
            buildAlarmPendingIntent(taskId, "", true, false, snoozeRequestCode(taskId))
        )
        cancelEscalation(taskId)
    }

    override fun scheduleSnooze(task: Task, snoozeMinutes: Int, isAlarm: Boolean) {
        val triggerAt = System.currentTimeMillis() + (snoozeMinutes.coerceAtLeast(1) * 60_000L)
        scheduleExact(
            triggerAtMillis = triggerAt,
            pendingIntent = buildAlarmPendingIntent(
                taskId = task.id,
                title = task.title,
                isAlarm = isAlarm,
                isPreReminder = false,
                requestCode = snoozeRequestCode(task.id)
            ),
            useAlarmClock = isAlarm
        )
    }

    override fun scheduleEscalation(task: Task, delayMinutes: Int) {
        val triggerAt = System.currentTimeMillis() + (delayMinutes.coerceAtLeast(1) * 60_000L)
        val intent = Intent(context, EscalationReceiver::class.java).apply {
            putExtra(AlarmConstants.EXTRA_TASK_ID, task.id)
            putExtra(AlarmConstants.EXTRA_TASK_TITLE, task.title)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            escalationRequestCode(task.id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExact(triggerAt, pi, useAlarmClock = true)
    }

    override fun cancelEscalation(taskId: Long) {
        val intent = Intent(context, EscalationReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            escalationRequestCode(taskId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pi)
    }

    override suspend fun rescheduleAllActiveTasks() {
        taskRepository.getActiveTasksWithReminders().forEach { task ->
            scheduleTaskReminders(task)
        }
    }

    private fun scheduleExact(
        triggerAtMillis: Long,
        pendingIntent: PendingIntent,
        useAlarmClock: Boolean
    ) {
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else true

        try {
            if (useAlarmClock && canExact) {
                val showIntent = PendingIntent.getActivity(
                    context,
                    0,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                    pendingIntent
                )
            } else if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    private fun buildAlarmPendingIntent(
        taskId: Long,
        title: String,
        isAlarm: Boolean,
        isPreReminder: Boolean,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmConstants.ACTION_TRIGGER_REMINDER
            putExtra(AlarmConstants.EXTRA_TASK_ID, taskId)
            putExtra(AlarmConstants.EXTRA_TASK_TITLE, title)
            putExtra(AlarmConstants.EXTRA_IS_ALARM, isAlarm)
            putExtra(AlarmConstants.EXTRA_IS_PRE_REMINDER, isPreReminder)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun mainRequestCode(taskId: Long): Int = (taskId * 100 + 1).toInt()
    private fun preRequestCode(taskId: Long): Int = (taskId * 100 + 2).toInt()
    private fun snoozeRequestCode(taskId: Long): Int = (taskId * 100 + 3).toInt()
    private fun escalationRequestCode(taskId: Long): Int = (taskId * 100 + 4).toInt()
}
