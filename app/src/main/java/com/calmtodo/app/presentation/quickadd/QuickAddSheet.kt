package com.calmtodo.app.presentation.quickadd

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.calmtodo.app.R
import com.calmtodo.app.core.designsystem.calmFilterChipBorder
import com.calmtodo.app.core.designsystem.calmFilterChipColors
import com.calmtodo.app.core.util.DateTimeUtils
import com.calmtodo.app.domain.model.AlertMode
import com.calmtodo.app.domain.model.EisenhowerQuadrant
import com.calmtodo.app.domain.model.ReminderConfig
import com.calmtodo.app.domain.model.RepeatRule
import com.calmtodo.app.domain.model.RepeatType
import com.calmtodo.app.domain.model.Subtask
import com.calmtodo.app.domain.model.Task
import com.calmtodo.app.domain.model.TaskPriority
import com.calmtodo.app.domain.parser.NaturalLanguageTaskParser
import com.calmtodo.app.domain.recurrence.RecurrenceEngine
import com.calmtodo.app.presentation.onboarding.readPermissionStatus
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickAddSheet(
    initialText: String = "",
    onDismiss: () -> Unit,
    onVoiceCapture: () -> Unit,
    onSave: (Task) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var rawInput by remember(initialText) { mutableStateOf(initialText) }
    var notes by remember { mutableStateOf("") }
    var subtaskDraft by remember { mutableStateOf("") }
    val subtasks = remember { mutableStateListOf<String>() }

    var overridePriority by remember { mutableStateOf<TaskPriority?>(null) }
    var overrideAlertMode by remember { mutableStateOf<AlertMode?>(null) }
    var overrideRepeat by remember { mutableStateOf<RepeatRule?>(null) }
    var overrideDate by remember { mutableStateOf<LocalDate?>(null) }
    var overrideTime by remember { mutableStateOf<LocalTime?>(null) }
    var preReminderEnabled by remember { mutableStateOf(false) }
    var preReminderMode by remember { mutableStateOf(AlertMode.NOTIFICATION) }
    var escalateToAlarm by remember { mutableStateOf(false) }
    var showExtras by remember { mutableStateOf(false) }

    val parsed = remember(rawInput) {
        if (rawInput.isBlank()) null else NaturalLanguageTaskParser.parse(rawInput)
    }

    val parsedDate = parsed?.dueAtMillis?.let { DateTimeUtils.toLocalDate(it) }
    val parsedTime = if (parsed?.hasExplicitTime == true && parsed.dueAtMillis != null) {
        DateTimeUtils.toLocalDateTime(parsed.dueAtMillis).toLocalTime()
    } else null

    val effectiveDate = overrideDate ?: parsedDate
    val effectiveTime = overrideTime ?: parsedTime
    val effectiveHasTime = effectiveTime != null
    val effectiveDue: Long? = when {
        effectiveDate != null && effectiveTime != null ->
            DateTimeUtils.toMillis(LocalDateTime.of(effectiveDate, effectiveTime))
        effectiveDate != null ->
            DateTimeUtils.defaultDateMillis(effectiveDate)
        effectiveTime != null -> {
            val today = LocalDate.now()
            val candidate = LocalDateTime.of(today, effectiveTime)
            val chosenDate = if (candidate.isAfter(LocalDateTime.now())) today else today.plusDays(1)
            DateTimeUtils.toMillis(LocalDateTime.of(chosenDate, effectiveTime))
        }
        else -> null
    }

    val effectivePriority = overridePriority ?: parsed?.priority ?: TaskPriority.MEDIUM
    val effectiveAlert = overrideAlertMode ?: parsed?.alertMode ?: AlertMode.NONE
    val effectiveRepeat = overrideRepeat ?: parsed?.repeatRule
    val effectiveQuadrant = parsed?.quadrant ?: when (effectivePriority) {
        TaskPriority.URGENT, TaskPriority.HIGH -> EisenhowerQuadrant.DO_FIRST
        TaskPriority.LOW -> EisenhowerQuadrant.ELIMINATE
        TaskPriority.MEDIUM -> EisenhowerQuadrant.SCHEDULE
    }

    val permStatus = remember(effectiveAlert, rawInput) { readPermissionStatus(context) }
    val needsPermWarning = (effectiveAlert == AlertMode.NOTIFICATION && !permStatus.notificationsGranted) ||
        (effectiveAlert == AlertMode.ALARM && (!permStatus.notificationsGranted || !permStatus.exactAlarmGranted))

    val openDatePicker: () -> Unit = {
        val base = effectiveDate ?: LocalDate.now()
        DatePickerDialog(
            context,
            { _, year, monthZeroBased, dayOfMonth ->
                overrideDate = LocalDate.of(year, monthZeroBased + 1, dayOfMonth)
            },
            base.year,
            base.monthValue - 1,
            base.dayOfMonth
        ).show()
    }

    val openTimePicker: () -> Unit = {
        val base = effectiveTime ?: LocalTime.now().plusMinutes(10).withSecond(0).withNano(0)
        TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                val picked = LocalTime.of(hourOfDay, minute)
                overrideTime = picked
                if (overrideDate == null && parsedDate == null) {
                    val today = LocalDate.now()
                    overrideDate = if (LocalDateTime.of(today, picked).isAfter(LocalDateTime.now())) {
                        today
                    } else {
                        today.plusDays(1)
                    }
                }
            },
            base.hour,
            base.minute,
            false
        ).show()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.statusBarsPadding(),
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(stringResource(R.string.new_task), style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilledTonalIconButton(onClick = onVoiceCapture) {
                        Icon(Icons.Rounded.Mic, contentDescription = "Voice input")
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
            }

            OutlinedTextField(
                value = rawInput,
                onValueChange = { rawInput = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(stringResource(R.string.quick_add_placeholder))
                },
                shape = RoundedCornerShape(16.dp),
                singleLine = false,
                maxLines = 3
            )

            // Live preview chips (NLP + picked date/time)
            AnimatedVisibility(
                visible = effectiveDue != null || effectivePriority != TaskPriority.MEDIUM ||
                    effectiveAlert != AlertMode.NONE || effectiveRepeat != null
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    effectiveDue?.let { due ->
                        AssistChip(
                            onClick = {
                                overrideDate = null
                                overrideTime = null
                            },
                            label = {
                                Text(
                                    DateTimeUtils.formatDueLabel(
                                        due,
                                        effectiveHasTime,
                                        todayLabel = stringResource(R.string.label_today),
                                        tomorrowLabel = stringResource(R.string.label_tomorrow),
                                        yesterdayLabel = stringResource(R.string.label_yesterday)
                                    )
                                )
                            },
                            leadingIcon = { Icon(Icons.Rounded.CalendarToday, null, Modifier.size(16.dp)) },
                            trailingIcon = { Icon(Icons.Rounded.Close, null, Modifier.size(14.dp)) }
                        )
                    }
                    if (effectivePriority != TaskPriority.MEDIUM) {
                        val priorityLabel = when (effectivePriority) {
                            TaskPriority.LOW -> stringResource(R.string.priority_low)
                            TaskPriority.MEDIUM -> stringResource(R.string.priority_medium)
                            TaskPriority.HIGH -> stringResource(R.string.priority_high)
                            TaskPriority.URGENT -> stringResource(R.string.priority_urgent)
                        }
                        AssistChip(
                            onClick = { overridePriority = TaskPriority.MEDIUM },
                            label = { Text(priorityLabel) },
                            leadingIcon = { Icon(Icons.Rounded.Flag, null, Modifier.size(16.dp)) }
                        )
                    }
                    if (effectiveAlert != AlertMode.NONE) {
                        val alertLabel = if (effectiveAlert == AlertMode.ALARM) {
                            stringResource(R.string.label_alarm)
                        } else {
                            stringResource(R.string.label_notification)
                        }
                        AssistChip(
                            onClick = { overrideAlertMode = AlertMode.NONE },
                            label = { Text(alertLabel) },
                            leadingIcon = {
                                Icon(
                                    if (effectiveAlert == AlertMode.ALARM) Icons.Rounded.Alarm
                                    else Icons.Rounded.NotificationsActive,
                                    null,
                                    Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                    effectiveRepeat?.let { rule ->
                        AssistChip(
                            onClick = { overrideRepeat = null },
                            label = { Text(RecurrenceEngine.describe(rule)) },
                            leadingIcon = { Icon(Icons.Rounded.Repeat, null, Modifier.size(16.dp)) }
                        )
                    }
                }
            }

            // Date, Time, and Alert chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val today = LocalDate.now()
                val tomorrow = today.plusDays(1)
                FilterChip(
                    selected = effectiveDate == today,
                    onClick = { overrideDate = today },
                    label = { Text(stringResource(R.string.chip_today)) },
                    colors = calmFilterChipColors(),
                    border = calmFilterChipBorder(effectiveDate == today)
                )
                FilterChip(
                    selected = effectiveDate == tomorrow,
                    onClick = { overrideDate = tomorrow },
                    label = { Text(stringResource(R.string.chip_tomorrow)) },
                    colors = calmFilterChipColors(),
                    border = calmFilterChipBorder(effectiveDate == tomorrow)
                )
                FilterChip(
                    selected = overrideDate != null && overrideDate != today && overrideDate != tomorrow,
                    onClick = openDatePicker,
                    label = {
                        Text(
                            if (overrideDate != null && overrideDate != today && overrideDate != tomorrow) {
                                DateTimeUtils.formatDueLabel(DateTimeUtils.defaultDateMillis(overrideDate!!), false)
                            } else {
                                stringResource(R.string.chip_pick_date)
                            }
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.DateRange, null, Modifier.size(15.dp)) },
                    colors = calmFilterChipColors(),
                    border = calmFilterChipBorder(overrideDate != null && overrideDate != today && overrideDate != tomorrow)
                )
                FilterChip(
                    selected = effectiveTime != null,
                    onClick = openTimePicker,
                    label = {
                        Text(
                            effectiveTime?.let { DateTimeUtils.formatTime(it.hour, it.minute) }
                                ?: stringResource(R.string.chip_pick_time)
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Schedule, null, Modifier.size(15.dp)) },
                    colors = calmFilterChipColors(),
                    border = calmFilterChipBorder(effectiveTime != null)
                )
                FilterChip(
                    selected = effectiveAlert == AlertMode.NOTIFICATION,
                    onClick = {
                        overrideAlertMode = if (effectiveAlert == AlertMode.NOTIFICATION) {
                            AlertMode.NONE
                        } else {
                            AlertMode.NOTIFICATION
                        }
                    },
                    label = { Text(stringResource(R.string.chip_notify)) },
                    leadingIcon = { Icon(Icons.Rounded.NotificationsActive, null, Modifier.size(15.dp)) },
                    colors = calmFilterChipColors(),
                    border = calmFilterChipBorder(effectiveAlert == AlertMode.NOTIFICATION)
                )
                FilterChip(
                    selected = effectiveAlert == AlertMode.ALARM,
                    onClick = {
                        overrideAlertMode = if (effectiveAlert == AlertMode.ALARM) {
                            AlertMode.NONE
                        } else {
                            AlertMode.ALARM
                        }
                    },
                    label = { Text(stringResource(R.string.chip_alarm)) },
                    leadingIcon = { Icon(Icons.Rounded.Alarm, null, Modifier.size(15.dp)) },
                    colors = calmFilterChipColors(),
                    border = calmFilterChipBorder(effectiveAlert == AlertMode.ALARM)
                )
            }

            AnimatedVisibility(visible = needsPermWarning) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.alarm_permission_warning),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                if (!permStatus.notificationsGranted) {
                                    context.startActivity(
                                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                        }
                                    )
                                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    context.startActivity(
                                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                        }
                                    )
                                }
                            }
                        ) {
                            Text(stringResource(R.string.fix_permissions))
                        }
                    }
                }
            }

            TextButton(onClick = { showExtras = !showExtras }) {
                Text(
                    stringResource(
                        if (showExtras) R.string.hide_details else R.string.show_details
                    )
                )
            }

            AnimatedVisibility(visible = showExtras) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Notes") },
                        shape = RoundedCornerShape(14.dp),
                        maxLines = 3
                    )

                    Text("Priority", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TaskPriority.entries.forEach { p ->
                            FilterChip(
                                selected = effectivePriority == p,
                                onClick = { overridePriority = p },
                                label = { Text(p.label) },
                                colors = calmFilterChipColors(),
                                border = calmFilterChipBorder(effectivePriority == p)
                            )
                        }
                    }

                    Text("Repeat", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = effectiveRepeat == null,
                            onClick = { overrideRepeat = null },
                            label = { Text("None") },
                            colors = calmFilterChipColors(),
                            border = calmFilterChipBorder(effectiveRepeat == null)
                        )
                        listOf(
                            RepeatRule(type = RepeatType.DAILY) to "Daily",
                            RepeatRule(type = RepeatType.WEEKDAYS) to "Weekdays",
                            RepeatRule(type = RepeatType.WEEKLY) to "Weekly",
                            RepeatRule(type = RepeatType.MONTHLY) to "Monthly",
                            RepeatRule(type = RepeatType.LAST_DAY_OF_MONTH) to "Month End",
                            RepeatRule(type = RepeatType.DAYS_AFTER_COMPLETION, interval = 3) to "+3d Done"
                        ).forEach { (rule, label) ->
                            FilterChip(
                                selected = effectiveRepeat?.type == rule.type,
                                onClick = { overrideRepeat = rule },
                                label = { Text(label) },
                                colors = calmFilterChipColors(),
                                border = calmFilterChipBorder(effectiveRepeat?.type == rule.type)
                            )
                        }
                    }

                    Text("Pre-reminder (15m before)", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = preReminderEnabled && preReminderMode == AlertMode.NOTIFICATION,
                            onClick = {
                                if (preReminderEnabled && preReminderMode == AlertMode.NOTIFICATION) {
                                    preReminderEnabled = false
                                } else {
                                    preReminderEnabled = true
                                    preReminderMode = AlertMode.NOTIFICATION
                                }
                            },
                            label = { Text("Notify 15m before") },
                            colors = calmFilterChipColors(),
                            border = calmFilterChipBorder(preReminderEnabled && preReminderMode == AlertMode.NOTIFICATION)
                        )
                        FilterChip(
                            selected = preReminderEnabled && preReminderMode == AlertMode.ALARM,
                            onClick = {
                                if (preReminderEnabled && preReminderMode == AlertMode.ALARM) {
                                    preReminderEnabled = false
                                } else {
                                    preReminderEnabled = true
                                    preReminderMode = AlertMode.ALARM
                                }
                            },
                            label = { Text("Alarm 15m before") },
                            colors = calmFilterChipColors(),
                            border = calmFilterChipBorder(preReminderEnabled && preReminderMode == AlertMode.ALARM)
                        )
                        FilterChip(
                            selected = escalateToAlarm,
                            onClick = { escalateToAlarm = !escalateToAlarm },
                            label = { Text("Escalate ignored to Alarm") },
                            colors = calmFilterChipColors(),
                            border = calmFilterChipBorder(escalateToAlarm)
                        )
                    }

                    Text("Subtasks", style = MaterialTheme.typography.labelLarge)
                    subtasks.forEachIndexed { idx, title ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("• $title", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = { subtasks.removeAt(idx) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove subtask", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = subtaskDraft,
                            onValueChange = { subtaskDraft = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("Add step...") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                        FilledTonalIconButton(
                            onClick = {
                                val cleaned = subtaskDraft.trim()
                                if (cleaned.isNotEmpty()) {
                                    subtasks.add(cleaned)
                                    subtaskDraft = ""
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add subtask")
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    val title = parsed?.title?.takeIf { it.isNotBlank() } ?: rawInput.trim()
                    if (title.isBlank()) return@Button
                    val task = Task(
                        title = title,
                        notes = notes.trim(),
                        dueAtMillis = effectiveDue,
                        hasExplicitTime = effectiveHasTime,
                        priority = effectivePriority,
                        quadrant = effectiveQuadrant,
                        subtasks = subtasks.mapIndexed { i, t -> Subtask(title = t, sortOrder = i) },
                        repeatRule = effectiveRepeat,
                        reminderConfig = ReminderConfig(
                            alertMode = effectiveAlert,
                            preReminderEnabled = preReminderEnabled,
                            preReminderMinutesBefore = 15,
                            preReminderAlertMode = preReminderMode,
                            escalateIgnoredNotification = escalateToAlarm,
                            escalateAfterMinutes = 10,
                            snoozeMinutes = 10
                        )
                    )
                    onSave(task)
                },
                enabled = rawInput.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.save_task),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}
