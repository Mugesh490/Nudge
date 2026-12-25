package com.calmtodo.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.calmtodo.app.alarm.AlarmConstants
import com.calmtodo.app.core.datastore.AppPreferencesRepository
import com.calmtodo.app.core.datastore.AppSettings
import com.calmtodo.app.core.theme.CalmTodoTheme
import com.calmtodo.app.core.util.LocaleHelper
import com.calmtodo.app.data.scheduler.NotificationHelper
import com.calmtodo.app.presentation.navigation.CalmTodoNavHost
import com.calmtodo.app.widget.WidgetIntentExtras
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var preferencesRepository: AppPreferencesRepository

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase))
    }

    private var openEveningReviewRequest by mutableStateOf(false)
    private var openPomodoroRequest by mutableStateOf(false)
    private var openQuickAddRequest by mutableStateOf(false)
    private var openVoiceRequest by mutableStateOf(false)
    private var openTaskIdRequest by mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleLaunchIntent(intent)
        enableEdgeToEdge()
        setContent {
            val settings by preferencesRepository.settingsFlow.collectAsState(initial = AppSettings())
            CalmTodoTheme(themeMode = settings.themeMode) {
                CalmTodoNavHost(
                    openEveningReviewSignal = openEveningReviewRequest,
                    onEveningReviewSignalConsumed = { openEveningReviewRequest = false },
                    openPomodoroSignal = openPomodoroRequest,
                    onPomodoroSignalConsumed = { openPomodoroRequest = false },
                    openQuickAddSignal = openQuickAddRequest,
                    onQuickAddSignalConsumed = { openQuickAddRequest = false },
                    openVoiceSignal = openVoiceRequest,
                    onVoiceSignalConsumed = { openVoiceRequest = false },
                    openTaskIdSignal = openTaskIdRequest,
                    onTaskIdSignalConsumed = { openTaskIdRequest = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(NotificationHelper.EXTRA_OPEN_EVENING_REVIEW, false)) {
            openEveningReviewRequest = true
            intent.removeExtra(NotificationHelper.EXTRA_OPEN_EVENING_REVIEW)
        }
        if (intent.getBooleanExtra(NotificationHelper.EXTRA_OPEN_POMODORO, false)) {
            openPomodoroRequest = true
            intent.removeExtra(NotificationHelper.EXTRA_OPEN_POMODORO)
        }
        if (intent.getBooleanExtra(WidgetIntentExtras.EXTRA_OPEN_QUICK_ADD, false)) {
            openQuickAddRequest = true
            intent.removeExtra(WidgetIntentExtras.EXTRA_OPEN_QUICK_ADD)
        }
        if (intent.getBooleanExtra(WidgetIntentExtras.EXTRA_OPEN_VOICE, false)) {
            openVoiceRequest = true
            intent.removeExtra(WidgetIntentExtras.EXTRA_OPEN_VOICE)
        }
        val taskId = intent.getLongExtra(AlarmConstants.EXTRA_TASK_ID, -1L)
        if (taskId > 0L) {
            openTaskIdRequest = taskId
            intent.removeExtra(AlarmConstants.EXTRA_TASK_ID)
        }
    }
}
