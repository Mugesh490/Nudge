package com.calmtodo.app.data.scheduler

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import androidx.core.app.NotificationCompat
import com.calmtodo.app.MainActivity
import com.calmtodo.app.R
import com.calmtodo.app.alarm.AlarmActivity
import com.calmtodo.app.alarm.AlarmConstants
import com.calmtodo.app.alarm.NotificationActionReceiver
import com.calmtodo.app.core.util.LocaleHelper
import com.calmtodo.app.domain.model.Task
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val manager: NotificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private fun localizedContext(): Context = LocaleHelper.wrapContext(context)

    fun createAllChannels() {
        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDERS,
            "Task Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Standard task notifications with Done and Snooze actions."
            enableVibration(true)
        }

        val alarmChannel = NotificationChannel(
            CHANNEL_ALARMS,
            "Task Alarms",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Full-screen persistent alarms for critical tasks."
            enableVibration(true)
            setBypassDnd(true)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            setSound(
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
        }

        val focusChannel = NotificationChannel(
            CHANNEL_FOCUS,
            "Focus Timer",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Active Pomodoro countdown timer."
            setShowBadge(false)
        }

        val reviewChannel = NotificationChannel(
            CHANNEL_DAILY_REVIEW,
            "Daily Review",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Morning briefing and evening rollover prompts."
        }

        manager.createNotificationChannels(
            listOf(reminderChannel, alarmChannel, focusChannel, reviewChannel)
        )
    }

    fun showTaskReminderNotification(task: Task, isPreReminder: Boolean) {
        createAllChannels()
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AlarmConstants.EXTRA_TASK_ID, task.id)
        }
        val contentPending = PendingIntent.getActivity(
            context,
            (task.id * 10 + 1).toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val doneIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = AlarmConstants.ACTION_MARK_DONE
            putExtra(AlarmConstants.EXTRA_TASK_ID, task.id)
        }
        val donePending = PendingIntent.getBroadcast(
            context,
            (task.id * 10 + 2).toInt(),
            doneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeMins = task.reminderConfig.snoozeMinutes.coerceAtLeast(1)
        val snoozeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = AlarmConstants.ACTION_SNOOZE
            putExtra(AlarmConstants.EXTRA_TASK_ID, task.id)
            putExtra(AlarmConstants.EXTRA_SNOOZE_MINUTES, snoozeMins)
            putExtra(AlarmConstants.EXTRA_IS_ALARM, false)
        }
        val snoozePending = PendingIntent.getBroadcast(
            context,
            (task.id * 10 + 3).toInt(),
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val loc = localizedContext()
        val subtitle = if (isPreReminder) {
            loc.getString(R.string.notif_coming_up_mins, task.reminderConfig.preReminderMinutesBefore)
        } else {
            task.notes.ifBlank { loc.getString(R.string.notif_task_reminder) }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(task.title)
            .setContentText(subtitle)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .addAction(0, loc.getString(R.string.notif_mark_done), donePending)
            .addAction(0, loc.getString(R.string.notif_snooze_mins, snoozeMins), snoozePending)
            .build()

        manager.notify(notificationIdForTask(task.id), notification)
    }

    fun buildAlarmNotification(
        taskId: Long,
        title: String,
        isPreReminder: Boolean,
        snoozeMinutes: Int = 10
    ): android.app.Notification {
        createAllChannels()
        val loc = localizedContext()
        val safeSnooze = snoozeMinutes.coerceAtLeast(1)
        val fullScreenIntent = Intent(context, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AlarmConstants.EXTRA_TASK_ID, taskId)
            putExtra(AlarmConstants.EXTRA_TASK_TITLE, title)
            putExtra(AlarmConstants.EXTRA_IS_PRE_REMINDER, isPreReminder)
        }
        val fullScreenPending = PendingIntent.getActivity(
            context,
            (taskId * 10 + 5).toInt(),
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val doneIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = AlarmConstants.ACTION_MARK_DONE
            putExtra(AlarmConstants.EXTRA_TASK_ID, taskId)
        }
        val donePending = PendingIntent.getBroadcast(
            context,
            (taskId * 10 + 6).toInt(),
            doneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = AlarmConstants.ACTION_SNOOZE
            putExtra(AlarmConstants.EXTRA_TASK_ID, taskId)
            putExtra(AlarmConstants.EXTRA_SNOOZE_MINUTES, safeSnooze)
            putExtra(AlarmConstants.EXTRA_IS_ALARM, true)
        }
        val snoozePending = PendingIntent.getBroadcast(
            context,
            (taskId * 10 + 7).toInt(),
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_ALARMS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(if (isPreReminder) loc.getString(R.string.notif_upcoming_prefix, title) else title)
            .setContentText(
                if (isPreReminder) loc.getString(R.string.alarm_pre_reminder_label)
                else loc.getString(R.string.notif_tap_to_open_alarm)
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setFullScreenIntent(fullScreenPending, true)
            .setContentIntent(fullScreenPending)
            .addAction(0, loc.getString(R.string.notif_complete), donePending)
            .addAction(0, loc.getString(R.string.notif_snooze_mins, safeSnooze), snoozePending)
            .build()
    }

    fun showDailyReviewNotification(notificationId: Int, title: String, body: String, openEveningReview: Boolean) {
        createAllChannels()
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_EVENING_REVIEW, openEveningReview)
        }
        val pending = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_DAILY_REVIEW)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        manager.notify(notificationId, notification)
    }

    fun buildFocusTimerNotification(
        title: String,
        countdownText: String,
        isRunning: Boolean,
        pauseOrResumeIntent: PendingIntent,
        stopIntent: PendingIntent
    ): android.app.Notification {
        createAllChannels()
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_POMODORO, true)
        }
        val contentPending = PendingIntent.getActivity(
            context,
            FOCUS_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val loc = localizedContext()
        return NotificationCompat.Builder(context, CHANNEL_FOCUS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(countdownText)
            .setOngoing(isRunning)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(contentPending)
            .addAction(
                0,
                loc.getString(if (isRunning) R.string.notif_pause else R.string.notif_resume),
                pauseOrResumeIntent
            )
            .addAction(0, loc.getString(R.string.notif_stop), stopIntent)
            .build()
    }

    fun updateFocusTimerNotification(notification: android.app.Notification) {
        manager.notify(FOCUS_NOTIFICATION_ID, notification)
    }

    fun cancelFocusTimerNotification() {
        manager.cancel(FOCUS_NOTIFICATION_ID)
    }

    fun cancelTaskNotification(taskId: Long) {
        manager.cancel(notificationIdForTask(taskId))
        manager.cancel(alarmNotificationIdForTask(taskId))
    }

    companion object {
        const val CHANNEL_REMINDERS = "calm_todo_reminders"
        const val CHANNEL_ALARMS = "calm_todo_alarms"
        const val CHANNEL_FOCUS = "calm_todo_focus"
        const val CHANNEL_DAILY_REVIEW = "calm_todo_daily_review"
        const val EXTRA_OPEN_EVENING_REVIEW = "extra_open_evening_review"
        const val EXTRA_OPEN_POMODORO = "extra_open_pomodoro"
        const val MORNING_BRIEFING_ID = 9001
        const val EVENING_REVIEW_ID = 9002
        const val FOCUS_NOTIFICATION_ID = 9100

        fun notificationIdForTask(taskId: Long): Int = 10000 + taskId.toInt()
        fun alarmNotificationIdForTask(taskId: Long): Int = 20000 + taskId.toInt()
    }
}
