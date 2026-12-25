package com.calmtodo.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Subtask(
    val id: Long = 0L,
    val taskId: Long = 0L,
    val title: String,
    val isDone: Boolean = false,
    val sortOrder: Int = 0
)

@Serializable
data class RepeatRule(
    val id: Long = 0L,
    val taskId: Long = 0L,
    val type: RepeatType,
    val interval: Int = 1,
    /** Comma-separated ISO DayOfWeek numbers (1=Mon..7=Sun) for WEEKLY. */
    val daysOfWeek: Set<Int> = emptySet(),
    /** Day of month (1..31) for MONTHLY. Clamped to month length. */
    val dayOfMonth: Int? = null
)

@Serializable
data class ReminderConfig(
    val id: Long = 0L,
    val taskId: Long = 0L,
    val alertMode: AlertMode = AlertMode.NONE,
    val preReminderEnabled: Boolean = false,
    val preReminderMinutesBefore: Int = 15,
    val preReminderAlertMode: AlertMode = AlertMode.NOTIFICATION,
    val escalateIgnoredNotification: Boolean = false,
    val escalateAfterMinutes: Int = 10,
    val snoozeMinutes: Int = 10
)

@Serializable
data class Task(
    val id: Long = 0L,
    val title: String,
    val notes: String = "",
    /** Epoch milliseconds in local/UTC instant, or null if undated. */
    val dueAtMillis: Long? = null,
    val hasExplicitTime: Boolean = false,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val quadrant: EisenhowerQuadrant = EisenhowerQuadrant.SCHEDULE,
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val sortOrder: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val subtasks: List<Subtask> = emptyList(),
    val repeatRule: RepeatRule? = null,
    val reminderConfig: ReminderConfig = ReminderConfig()
) {
    val completedSubtaskCount: Int get() = subtasks.count { it.isDone }
    val subtaskProgress: Float
        get() = if (subtasks.isEmpty()) 0f else completedSubtaskCount.toFloat() / subtasks.size
}

@Serializable
data class PomodoroSession(
    val id: Long = 0L,
    val taskId: Long? = null,
    val mode: PomodoroMode = PomodoroMode.FOCUS,
    val plannedMinutes: Int = 25,
    val completedMinutes: Int = 0,
    val startedAtMillis: Long = System.currentTimeMillis(),
    val endedAtMillis: Long? = null,
    val completed: Boolean = false
)
