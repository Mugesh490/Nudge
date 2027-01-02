package com.calmtodo.app.alarm

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.calmtodo.app.R
import com.calmtodo.app.core.theme.CalmTodoTheme
import com.calmtodo.app.data.scheduler.NotificationHelper
import com.calmtodo.app.domain.model.ThemeMode
import com.calmtodo.app.domain.repository.TaskRepository
import com.calmtodo.app.domain.scheduler.AlarmScheduler
import com.calmtodo.app.domain.usecase.CompleteTaskUseCase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AlarmActivity : ComponentActivity() {

    @Inject lateinit var completeTaskUseCase: CompleteTaskUseCase
    @Inject lateinit var taskRepository: TaskRepository
    @Inject lateinit var alarmScheduler: AlarmScheduler
    @Inject lateinit var notificationHelper: NotificationHelper

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(com.calmtodo.app.core.util.LocaleHelper.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }

        val taskId = intent.getLongExtra(AlarmConstants.EXTRA_TASK_ID, -1L)
        val title = intent.getStringExtra(AlarmConstants.EXTRA_TASK_TITLE) ?: "Task Alarm"
        val isPreReminder = intent.getBooleanExtra(AlarmConstants.EXTRA_IS_PRE_REMINDER, false)

        setContent {
            CalmTodoTheme(themeMode = ThemeMode.DARK) {
                AlarmFullScreenUI(
                    title = title,
                    subtitle = stringResource(
                        if (isPreReminder) R.string.alarm_pre_reminder_label
                        else R.string.alarm_task_label
                    ),
                    onSnooze = {
                        stopService(Intent(this, AlarmSoundService::class.java))
                        notificationHelper.cancelTaskNotification(taskId)
                        lifecycleScope.launch {
                            taskRepository.getTaskById(taskId)?.let { task ->
                                alarmScheduler.scheduleSnooze(
                                    task = task,
                                    snoozeMinutes = task.reminderConfig.snoozeMinutes.coerceAtLeast(1),
                                    isAlarm = true
                                )
                            }
                            finish()
                        }
                    },
                    onComplete = {
                        stopService(Intent(this, AlarmSoundService::class.java))
                        notificationHelper.cancelTaskNotification(taskId)
                        lifecycleScope.launch {
                            if (taskId > 0L) {
                                completeTaskUseCase(taskId, completed = true)
                            }
                            finish()
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun AlarmFullScreenUI(
    title: String,
    subtitle: String,
    onSnooze: () -> Unit,
    onComplete: () -> Unit
) {
    val pulse by rememberInfiniteTransition(label = "alarm_pulse").animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulse_scale"
    )

    val coral = MaterialTheme.colorScheme.error
    val onBackground = MaterialTheme.colorScheme.onBackground

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = 28.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            subtitle.uppercase(),
            style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp),
            color = coral
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .scale(pulse)
                    .background(coral.copy(alpha = 0.18f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .background(coral, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Alarm,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                color = onBackground,
                textAlign = TextAlign.Center
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Button(
                onClick = onComplete,
                modifier = Modifier.fillMaxWidth().height(58.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(Icons.Rounded.Check, null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.alarm_complete_task), style = MaterialTheme.typography.titleMedium)
            }
            OutlinedButton(
                onClick = onSnooze,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Snooze, null, tint = onBackground)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.alarm_snooze), style = MaterialTheme.typography.titleMedium, color = onBackground)
                }
            }
        }
    }
}

private val Int.sp get() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)
