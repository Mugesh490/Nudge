package com.calmtodo.app.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.calmtodo.app.domain.model.AlertMode
import com.calmtodo.app.domain.model.EisenhowerQuadrant
import com.calmtodo.app.domain.model.PomodoroMode
import com.calmtodo.app.domain.model.RepeatType
import com.calmtodo.app.domain.model.TaskPriority

@Entity(
    tableName = "tasks",
    indices = [
        Index("dueAtMillis"),
        Index("isCompleted"),
        Index("quadrant"),
        Index("sortOrder")
    ]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val notes: String = "",
    val dueAtMillis: Long? = null,
    val hasExplicitTime: Boolean = false,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val quadrant: EisenhowerQuadrant = EisenhowerQuadrant.SCHEDULE,
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val sortOrder: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "subtasks",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("taskId")]
)
data class SubtaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val taskId: Long,
    val title: String,
    val isDone: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "repeat_rules",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["taskId"], unique = true)]
)
data class RepeatRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val taskId: Long,
    val type: RepeatType,
    val interval: Int = 1,
    val daysOfWeekCsv: String = "",
    val dayOfMonth: Int? = null
)

@Entity(
    tableName = "reminder_configs",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["taskId"], unique = true)]
)
data class ReminderConfigEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val taskId: Long,
    val alertMode: AlertMode = AlertMode.NONE,
    val preReminderEnabled: Boolean = false,
    val preReminderMinutesBefore: Int = 15,
    val preReminderAlertMode: AlertMode = AlertMode.NOTIFICATION,
    val escalateIgnoredNotification: Boolean = false,
    val escalateAfterMinutes: Int = 10,
    val snoozeMinutes: Int = 10
)

@Entity(
    tableName = "pomodoro_sessions",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("taskId"), Index("startedAtMillis")]
)
data class PomodoroSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val taskId: Long? = null,
    val mode: PomodoroMode = PomodoroMode.FOCUS,
    val plannedMinutes: Int = 25,
    val completedMinutes: Int = 0,
    val startedAtMillis: Long = System.currentTimeMillis(),
    val endedAtMillis: Long? = null,
    val completed: Boolean = false
)

data class TaskWithRelations(
    @Embedded val task: TaskEntity,
    @Relation(parentColumn = "id", entityColumn = "taskId")
    val subtasks: List<SubtaskEntity> = emptyList(),
    @Relation(parentColumn = "id", entityColumn = "taskId")
    val repeatRule: RepeatRuleEntity? = null,
    @Relation(parentColumn = "id", entityColumn = "taskId")
    val reminderConfig: ReminderConfigEntity? = null
)
