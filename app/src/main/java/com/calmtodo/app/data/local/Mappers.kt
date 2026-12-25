package com.calmtodo.app.data.local

import com.calmtodo.app.domain.model.PomodoroSession
import com.calmtodo.app.domain.model.ReminderConfig
import com.calmtodo.app.domain.model.RepeatRule
import com.calmtodo.app.domain.model.Subtask
import com.calmtodo.app.domain.model.Task

fun TaskWithRelations.toDomain(): Task = Task(
    id = task.id,
    title = task.title,
    notes = task.notes,
    dueAtMillis = task.dueAtMillis,
    hasExplicitTime = task.hasExplicitTime,
    priority = task.priority,
    quadrant = task.quadrant,
    isCompleted = task.isCompleted,
    completedAtMillis = task.completedAtMillis,
    sortOrder = task.sortOrder,
    createdAtMillis = task.createdAtMillis,
    updatedAtMillis = task.updatedAtMillis,
    subtasks = subtasks.sortedBy { it.sortOrder }.map { it.toDomain() },
    repeatRule = repeatRule?.toDomain(),
    reminderConfig = reminderConfig?.toDomain() ?: ReminderConfig(taskId = task.id)
)

fun Task.toEntity(): TaskEntity = TaskEntity(
    id = id,
    title = title,
    notes = notes,
    dueAtMillis = dueAtMillis,
    hasExplicitTime = hasExplicitTime,
    priority = priority,
    quadrant = quadrant,
    isCompleted = isCompleted,
    completedAtMillis = completedAtMillis,
    sortOrder = sortOrder,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun SubtaskEntity.toDomain(): Subtask = Subtask(
    id = id,
    taskId = taskId,
    title = title,
    isDone = isDone,
    sortOrder = sortOrder
)

fun Subtask.toEntity(parentTaskId: Long = taskId): SubtaskEntity = SubtaskEntity(
    id = id,
    taskId = parentTaskId,
    title = title,
    isDone = isDone,
    sortOrder = sortOrder
)

fun RepeatRuleEntity.toDomain(): RepeatRule = RepeatRule(
    id = id,
    taskId = taskId,
    type = type,
    interval = interval.coerceAtLeast(1),
    daysOfWeek = daysOfWeekCsv
        .split(",")
        .mapNotNull { it.trim().toIntOrNull() }
        .filter { it in 1..7 }
        .toSet(),
    dayOfMonth = dayOfMonth
)

fun RepeatRule.toEntity(parentTaskId: Long = taskId): RepeatRuleEntity = RepeatRuleEntity(
    id = id,
    taskId = parentTaskId,
    type = type,
    interval = interval.coerceAtLeast(1),
    daysOfWeekCsv = daysOfWeek.sorted().joinToString(","),
    dayOfMonth = dayOfMonth
)

fun ReminderConfigEntity.toDomain(): ReminderConfig = ReminderConfig(
    id = id,
    taskId = taskId,
    alertMode = alertMode,
    preReminderEnabled = preReminderEnabled,
    preReminderMinutesBefore = preReminderMinutesBefore,
    preReminderAlertMode = preReminderAlertMode,
    escalateIgnoredNotification = escalateIgnoredNotification,
    escalateAfterMinutes = escalateAfterMinutes,
    snoozeMinutes = snoozeMinutes
)

fun ReminderConfig.toEntity(parentTaskId: Long = taskId): ReminderConfigEntity = ReminderConfigEntity(
    id = id,
    taskId = parentTaskId,
    alertMode = alertMode,
    preReminderEnabled = preReminderEnabled,
    preReminderMinutesBefore = preReminderMinutesBefore,
    preReminderAlertMode = preReminderAlertMode,
    escalateIgnoredNotification = escalateIgnoredNotification,
    escalateAfterMinutes = escalateAfterMinutes,
    snoozeMinutes = snoozeMinutes
)

fun PomodoroSessionEntity.toDomain(): PomodoroSession = PomodoroSession(
    id = id,
    taskId = taskId,
    mode = mode,
    plannedMinutes = plannedMinutes,
    completedMinutes = completedMinutes,
    startedAtMillis = startedAtMillis,
    endedAtMillis = endedAtMillis,
    completed = completed
)

fun PomodoroSession.toEntity(): PomodoroSessionEntity = PomodoroSessionEntity(
    id = id,
    taskId = taskId,
    mode = mode,
    plannedMinutes = plannedMinutes,
    completedMinutes = completedMinutes,
    startedAtMillis = startedAtMillis,
    endedAtMillis = endedAtMillis,
    completed = completed
)
