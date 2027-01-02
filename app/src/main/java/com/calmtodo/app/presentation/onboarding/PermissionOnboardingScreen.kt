package com.calmtodo.app.presentation.onboarding

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.calmtodo.app.R

data class PermissionStatusSnapshot(
    val notificationsGranted: Boolean,
    val exactAlarmGranted: Boolean,
    val fullScreenIntentGranted: Boolean,
    val recordAudioGranted: Boolean,
    val batteryUnrestricted: Boolean
)

fun readPermissionStatus(context: Context): PermissionStatusSnapshot {
    val runtimeNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    } else true
    val notif = runtimeNotif && NotificationManagerCompat.from(context).areNotificationsEnabled()

    val exactAlarm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.canScheduleExactAlarms()
    } else true

    val fullScreen = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.canUseFullScreenIntent()
    } else true

    val mic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED

    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    val battery = pm.isIgnoringBatteryOptimizations(context.packageName)

    return PermissionStatusSnapshot(notif, exactAlarm, fullScreen, mic, battery)
}

@Composable
fun PermissionChecklistSection(
    autoPromptRuntimePermissions: Boolean = false,
    onAllDoneClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var refreshKey by remember { mutableIntStateOf(0) }
    var showMissingDialog by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshKey++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val status = remember(refreshKey) { readPermissionStatus(context) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { refreshKey++ }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { refreshKey++ }

    LaunchedEffect(autoPromptRuntimePermissions) {
        if (autoPromptRuntimePermissions &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !status.notificationsGranted
        ) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val requestNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
            )
        }
    }

    val requestExactAlarm: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = Uri.parse("package:${context.packageName}")
                    }
                )
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PermissionRow(
            icon = Icons.Rounded.NotificationsActive,
            title = stringResource(R.string.perm_notifications_title),
            subtitle = stringResource(R.string.perm_notifications_desc),
            granted = status.notificationsGranted,
            onRequest = requestNotifications
        )

        PermissionRow(
            icon = Icons.Rounded.Alarm,
            title = stringResource(R.string.perm_exact_alarm_title),
            subtitle = stringResource(R.string.perm_exact_alarm_desc),
            granted = status.exactAlarmGranted,
            onRequest = requestExactAlarm
        )

        PermissionRow(
            icon = Icons.Rounded.Fullscreen,
            title = stringResource(R.string.perm_fullscreen_title),
            subtitle = stringResource(R.string.perm_fullscreen_desc),
            granted = status.fullScreenIntentGranted,
            onRequest = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                        )
                    }
                }
            }
        )

        PermissionRow(
            icon = Icons.Rounded.Mic,
            title = stringResource(R.string.perm_mic_title),
            subtitle = stringResource(R.string.perm_mic_desc),
            granted = status.recordAudioGranted,
            onRequest = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) }
        )

        PermissionRow(
            icon = Icons.Rounded.BatterySaver,
            title = stringResource(R.string.perm_battery_title),
            subtitle = stringResource(R.string.perm_battery_desc),
            granted = status.batteryUnrestricted,
            onRequest = {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                            data = Uri.parse("package:${context.packageName}")
                        }
                    )
                }
            }
        )

        if (onAllDoneClick != null) {
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = {
                    if (!status.notificationsGranted || !status.exactAlarmGranted) {
                        showMissingDialog = true
                    } else {
                        onAllDoneClick()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(stringResource(R.string.continue_to_app))
            }
        }
    }

    if (showMissingDialog && onAllDoneClick != null) {
        val missingNames = buildList {
            if (!status.notificationsGranted) add(stringResource(R.string.perm_notifications_title))
            if (!status.exactAlarmGranted) add(stringResource(R.string.perm_exact_alarm_title))
        }.joinToString(" & ")

        AlertDialog(
            onDismissRequest = { showMissingDialog = false },
            title = { Text(stringResource(R.string.perm_missing_title)) },
            text = { Text(stringResource(R.string.perm_missing_body, missingNames)) },
            confirmButton = {
                Button(
                    onClick = {
                        showMissingDialog = false
                        if (!status.notificationsGranted) requestNotifications()
                        else requestExactAlarm()
                    }
                ) {
                    Text(stringResource(R.string.perm_grant_now))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showMissingDialog = false
                        onAllDoneClick()
                    }
                ) {
                    Text(stringResource(R.string.perm_continue_anyway))
                }
            }
        )
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onRequest: () -> Unit
) {
    val successColor = MaterialTheme.colorScheme.secondary
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
                contentDescription = null,
                tint = if (granted) successColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!granted) {
                FilledTonalButton(onClick = onRequest, shape = RoundedCornerShape(10.dp)) {
                    Text(stringResource(R.string.perm_allow))
                }
            } else {
                Text(
                    stringResource(R.string.perm_ready),
                    style = MaterialTheme.typography.labelMedium,
                    color = successColor
                )
            }
        }
    }
}
