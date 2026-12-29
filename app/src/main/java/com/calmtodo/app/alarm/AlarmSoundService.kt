package com.calmtodo.app.alarm

import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.calmtodo.app.data.scheduler.NotificationHelper
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class AlarmSoundService : Service() {

    @Inject lateinit var notificationHelper: NotificationHelper

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == AlarmConstants.ACTION_STOP_ALARM) {
            stopSelf()
            return START_NOT_STICKY
        }

        val taskId = intent?.getLongExtra(AlarmConstants.EXTRA_TASK_ID, -1L) ?: -1L
        val title = intent?.getStringExtra(AlarmConstants.EXTRA_TASK_TITLE) ?: "Task Alarm"
        val isPreReminder = intent?.getBooleanExtra(AlarmConstants.EXTRA_IS_PRE_REMINDER, false) ?: false
        val snoozeMinutes = (intent?.getIntExtra(AlarmConstants.EXTRA_SNOOZE_MINUTES, 10) ?: 10).coerceAtLeast(1)

        val notification = notificationHelper.buildAlarmNotification(taskId, title, isPreReminder, snoozeMinutes)
        startForeground(NotificationHelper.alarmNotificationIdForTask(taskId), notification)

        startAlarmSound()
        startVibration()

        return START_NOT_STICKY
    }

    private fun startAlarmSound() {
        stopAlarmSound()
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        runCatching {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(this@AlarmSoundService, uri)
                isLooping = true
                prepare()
                start()
            }
        }
    }

    private fun startVibration() {
        val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        vibrator = vib
        val pattern = longArrayOf(0, 600, 400, 600, 600)
        vib.vibrate(VibrationEffect.createWaveform(pattern, 0))
    }

    private fun stopAlarmSound() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    override fun onDestroy() {
        stopAlarmSound()
        vibrator?.cancel()
        vibrator = null
        super.onDestroy()
    }
}
