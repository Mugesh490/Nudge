package com.calmtodo.app.presentation.taskdetail

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.calmtodo.app.core.designsystem.SpringCheckbox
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
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskDetailSheet(
    task: Task,
    onDismiss: () -> Unit,
    onSave: (Task) -> Unit,
    onDelete: (Long) -> Unit,
    onStartPomodoro: (Task) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(task.id) { mutableStateOf(task.title) }
    var notes by remember(task.id) { mutableStateOf(task.notes) }
    var dueAtMillis by remember(task.id) { mutableStateOf(task.dueAtMillis) }
    var hasExplicitTime by remember(task.id) { mutableStateOf(task.hasExplicitTime) }
    var priority by remember(task.id) { mutableStateOf(task.priority) }
    var quadrant by remember(task.id) { mutableStateOf(task.quadrant) }

    // Recurrence
    var repeatType by remember(task.id) { mutableStateOf(task.repeatRule?.type) }
    var repeatInterval by remember(task.id) { mutableIntStateOf(task.repeatRule?.interval ?: 1) }

    // Dual Notification & Alarm Engine config
    var alertMode by remember(task.id) { mutableStateOf(task.reminderConfig.alertMode) }
    var preEnabled by remember(task.id) { mutableStateOf(task.reminderConfig.preReminderEnabled) }
    var preMinutes by remember(task.id) { mutableIntStateOf(task.reminderConfig.preReminderMinutesBefore) }
    var preMode by remember(task.id) { mutableStateOf(task.reminderConfig.preReminderAlertMode) }
    var escalate by remember(task.id) { mutableStateOf(task.reminderConfig.escalateIgnoredNotification) }
    var escalateMinutes by remember(task.id) { mutableIntStateOf(task.reminderConfig.escalateAfterMinutes) }
    var snoozeMinutes by remember(task.id) { mutableIntStateOf(task.reminderConfig.snoozeMinutes) }

    val subtasks = remember(task.id) {
        mutableStateListOf<Subtask>().apply { addAll(task.subtasks) }
    }
    var newSubtaskTitle by remember { mutableStateOf("") }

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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Edit Task", style = MaterialTheme.typography.titleLarge)
                Row {
                    IconButton(onClick = { onStartPomodoro(task) }) {
                        Icon(Icons.Rounded.Timer, contentDescription = "Focus timer")
                    }
                    IconButton(onClick = { onDelete(task.id) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Title") },
                shape = RoundedCornerShape(14.dp)
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Notes") },
                maxLines = 4,
                shape = RoundedCornerShape(14.dp)
            )

            // Date & Time pickers
            Text("Schedule", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        val existing = dueAtMillis?.let { DateTimeUtils.toLocalDate(it) } ?: LocalDate.now()
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                val time = dueAtMillis?.let { DateTimeUtils.toLocalDateTime(it).toLocalTime() }
                                    ?: LocalTime.of(9, 0)
                                dueAtMillis = DateTimeUtils.toMillis(LocalDateTime.of(LocalDate.of(y, m + 1, d), time))
                            },
                            existing.year,
                            existing.monthValue - 1,
                            existing.dayOfMonth
                        ).show()
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.CalendarToday, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(dueAtMillis?.let { DateTimeUtils.formatDueLabel(it, false) } ?: "Set Date")
                }

                FilledTonalButton(
                    onClick = {
                        val existingDt = dueAtMillis?.let { DateTimeUtils.toLocalDateTime(it) }
                            ?: LocalDateTime.now().plusHours(1)
                        TimePickerDialog(
                            context,
                            { _, hour, minute ->
                                val date = dueAtMillis?.let { DateTimeUtils.toLocalDate(it) } ?: LocalDate.now()
                                dueAtMillis = DateTimeUtils.toMillis(LocalDateTime.of(date, LocalTime.of(hour, minute)))
                                hasExplicitTime = true
                            },
                            existingDt.hour,
                            existingDt.minute,
                            false
                        ).show()
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Schedule, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (hasExplicitTime && dueAtMillis != null) {
                            val t = DateTimeUtils.toLocalDateTime(dueAtMillis!!)
                            DateTimeUtils.formatTime(t.hour, t.minute)
                        } else "Set Time"
                    )
                }

                if (dueAtMillis != null) {
                    TextButton(onClick = {
                        dueAtMillis = null
                        hasExplicitTime = false
                    }) {
                        Text("Clear")
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

            // Dual Notification & Alarm Engine section
            Text("Alert Mode", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AlertMode.entries.forEach { mode ->
                    FilterChip(
                        selected = alertMode == mode,
                        onClick = { alertMode = mode },
                        label = { Text(mode.label) },
                        leadingIcon = if (mode == AlertMode.ALARM) {
                            { Icon(Icons.Rounded.Alarm, null, Modifier.size(15.dp)) }
                        } else null,
                        colors = calmFilterChipColors(),
                        border = calmFilterChipBorder(alertMode == mode)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Pre-Reminder", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Alert before due time independently",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = preEnabled, onCheckedChange = { preEnabled = it })
            }

            AnimatedVisibility(visible = preEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 10, 15, 30, 60).forEach { mins ->
                            FilterChip(
                                selected = preMinutes == mins,
                                onClick = { preMinutes = mins },
                                label = { Text("${mins}m before") },
                                colors = calmFilterChipColors(),
                                border = calmFilterChipBorder(preMinutes == mins)
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(AlertMode.NOTIFICATION, AlertMode.ALARM).forEach { mode ->
                            FilterChip(
                                selected = preMode == mode,
                                onClick = { preMode = mode },
                                label = { Text("Pre: ${mode.label}") },
                                colors = calmFilterChipColors(),
                                border = calmFilterChipBorder(preMode == mode)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = alertMode == AlertMode.NOTIFICATION ||
                    (preEnabled && preMode == AlertMode.NOTIFICATION)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Escalate ignored notification to Alarm", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Ring full alarm if ignored for ${escalateMinutes}m",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = escalate, onCheckedChange = { escalate = it })
                    }
                    if (escalate) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 10, 15, 30).forEach { mins ->
                                FilterChip(
                                    selected = escalateMinutes == mins,
                                    onClick = { escalateMinutes = mins },
                                    label = { Text("After ${mins}m") },
                                    colors = calmFilterChipColors(),
                                    border = calmFilterChipBorder(escalateMinutes == mins)
                                )
                            }
                        }
                    }
                }
            }

            Text("Snooze Duration", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 15, 30, 60).forEach { mins ->
                    FilterChip(
                        selected = snoozeMinutes == mins,
                        onClick = { snoozeMinutes = mins },
                        label = { Text("${mins}m") },
                        colors = calmFilterChipColors(),
                        border = calmFilterChipBorder(snoozeMinutes == mins)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

            // Priority & Matrix Quadrant
            Text("Priority", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TaskPriority.entries.forEach { p ->
                    FilterChip(
                        selected = priority == p,
                        onClick = { priority = p },
                        label = { Text(p.label) },
                        colors = calmFilterChipColors(),
                        border = calmFilterChipBorder(priority == p)
                    )
                }
            }

            Text("Eisenhower Quadrant", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EisenhowerQuadrant.entries.forEach { q ->
                    FilterChip(
                        selected = quadrant == q,
                        onClick = { quadrant = q },
                        label = { Text(q.title) },
                        colors = calmFilterChipColors(),
                        border = calmFilterChipBorder(quadrant == q)
                    )
                }
            }

            // Recurrence
            Text("Repeat Schedule", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = repeatType == null,
                    onClick = { repeatType = null },
                    label = { Text("None") },
                    colors = calmFilterChipColors(),
                    border = calmFilterChipBorder(repeatType == null)
                )
                RepeatType.entries.forEach { type ->
                    FilterChip(
                        selected = repeatType == type,
                        onClick = { repeatType = type },
                        label = { Text(type.label) },
                        colors = calmFilterChipColors(),
                        border = calmFilterChipBorder(repeatType == type)
                    )
                }
            }
            AnimatedVisibility(visible = repeatType == RepeatType.DAYS_AFTER_COMPLETION || repeatType == RepeatType.DAILY) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 2, 3, 5, 7, 14, 30).forEach { n ->
                        FilterChip(
                            selected = repeatInterval == n,
                            onClick = { repeatInterval = n },
                            label = { Text("Every $n day${if (n == 1) "" else "s"}") },
                            colors = calmFilterChipColors(),
                            border = calmFilterChipBorder(repeatInterval == n)
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

            // Subtasks
            Text("Subtasks (${subtasks.count { it.isDone }}/${subtasks.size})", style = MaterialTheme.typography.labelLarge)
            subtasks.forEachIndexed { idx, sub ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SpringCheckbox(
                        checked = sub.isDone,
                        accentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        onCheckedChange = { subtasks[idx] = sub.copy(isDone = !sub.isDone) }
                    )
                    Text(
                        text = sub.title,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { subtasks.removeAt(idx) }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp))
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newSubtaskTitle,
                    onValueChange = { newSubtaskTitle = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Add subtask") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
                FilledTonalIconButton(
                    onClick = {
                        val t = newSubtaskTitle.trim()
                        if (t.isNotEmpty()) {
                            subtasks.add(Subtask(taskId = task.id, title = t, sortOrder = subtasks.size))
                            newSubtaskTitle = ""
                        }
                    }
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add")
                }
            }

            Spacer(Modifier.height(6.dp))
            Button(
                onClick = {
                    if (title.isBlank()) return@Button
                    val dueDate = dueAtMillis?.let { DateTimeUtils.toLocalDate(it) }
                    val rule = repeatType?.let { type ->
                        RepeatRule(
                            type = type,
                            interval = repeatInterval.coerceAtLeast(1),
                            daysOfWeek = if (type == RepeatType.WEEKLY && dueDate != null) {
                                setOf(dueDate.dayOfWeek.value)
                            } else task.repeatRule?.daysOfWeek ?: emptySet(),
                            dayOfMonth = if (type == RepeatType.MONTHLY && dueDate != null) {
                                dueDate.dayOfMonth
                            } else task.repeatRule?.dayOfMonth
                        )
                    }
                    onSave(
                        task.copy(
                            title = title.trim(),
                            notes = notes.trim(),
                            dueAtMillis = dueAtMillis,
                            hasExplicitTime = hasExplicitTime,
                            priority = priority,
                            quadrant = quadrant,
                            subtasks = subtasks.mapIndexed { idx, s -> s.copy(sortOrder = idx) },
                            repeatRule = rule,
                            reminderConfig = ReminderConfig(
                                id = task.reminderConfig.id,
                                taskId = task.id,
                                alertMode = alertMode,
                                preReminderEnabled = preEnabled,
                                preReminderMinutesBefore = preMinutes,
                                preReminderAlertMode = preMode,
                                escalateIgnoredNotification = escalate,
                                escalateAfterMinutes = escalateMinutes,
                                snoozeMinutes = snoozeMinutes
                            )
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Save Changes")
            }
        }
    }
}
