package com.calmtodo.app.data.repository

import androidx.room.withTransaction
import com.calmtodo.app.data.local.CalmTodoDatabase
import com.calmtodo.app.data.local.PomodoroDao
import com.calmtodo.app.data.local.ReminderConfigDao
import com.calmtodo.app.data.local.RepeatRuleDao
import com.calmtodo.app.data.local.SubtaskDao
import com.calmtodo.app.data.local.TaskDao
import com.calmtodo.app.data.local.toDomain
import com.calmtodo.app.data.local.toEntity
import com.calmtodo.app.domain.model.AlertMode
import com.calmtodo.app.domain.model.EisenhowerQuadrant
import com.calmtodo.app.domain.model.PomodoroSession
import com.calmtodo.app.domain.model.Subtask
import com.calmtodo.app.domain.model.Task
import com.calmtodo.app.domain.repository.PomodoroRepository
import com.calmtodo.app.domain.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepositoryImpl @Inject constructor(
    private val db: CalmTodoDatabase,
    private val taskDao: TaskDao,
    private val subtaskDao: SubtaskDao,
    private val repeatRuleDao: RepeatRuleDao,
    private val reminderConfigDao: ReminderConfigDao
) : TaskRepository {

    override fun observeAllTasks(): Flow<List<Task>> =
        taskDao.observeAllTasksWithRelations().map { list -> list.map { it.toDomain() } }

    override fun observeActiveTasks(): Flow<List<Task>> =
        taskDao.observeActiveTasksWithRelations().map { list -> list.map { it.toDomain() } }

    override fun observeTaskById(taskId: Long): Flow<Task?> =
        taskDao.observeTaskById(taskId).map { it?.toDomain() }

    override suspend fun getTaskById(taskId: Long): Task? =
        taskDao.getTaskById(taskId)?.toDomain()

    override suspend fun getAllTasksSnapshot(): List<Task> =
        taskDao.getAllTasksSnapshot().map { it.toDomain() }

    override suspend fun getActiveTasksWithReminders(): List<Task> =
        taskDao.getAllTasksSnapshot()
            .map { it.toDomain() }
            .filter { task ->
                !task.isCompleted &&
                    task.dueAtMillis != null &&
                    (task.reminderConfig.alertMode != AlertMode.NONE ||
                        task.reminderConfig.preReminderEnabled)
            }

    override suspend fun saveTask(task: Task): Long = db.withTransaction {
        val now = System.currentTimeMillis()
        val sortOrder = if (task.id == 0L && task.sortOrder == 0) {
            taskDao.getMaxSortOrder() + 1
        } else {
            task.sortOrder
        }
        val entity = task.copy(
            sortOrder = sortOrder,
            createdAtMillis = if (task.id == 0L) now else task.createdAtMillis,
            updatedAtMillis = now
        ).toEntity()

        val savedId = taskDao.upsertTask(entity)

        // Subtasks: replace atomically preserving order
        subtaskDao.deleteByTaskId(savedId)
        if (task.subtasks.isNotEmpty()) {
            val subtaskEntities = task.subtasks.mapIndexed { idx, sub ->
                sub.copy(id = 0L, taskId = savedId, sortOrder = idx).toEntity(savedId)
            }
            subtaskDao.insertAll(subtaskEntities)
        }

        // Repeat rule
        repeatRuleDao.deleteByTaskId(savedId)
        task.repeatRule?.let { rule ->
            repeatRuleDao.upsert(rule.copy(id = 0L, taskId = savedId).toEntity(savedId))
        }

        // Reminder config
        reminderConfigDao.deleteByTaskId(savedId)
        reminderConfigDao.upsert(
            task.reminderConfig.copy(id = 0L, taskId = savedId).toEntity(savedId)
        )

        savedId
    }

    override suspend fun deleteTask(taskId: Long) {
        taskDao.deleteTaskById(taskId)
    }

    override suspend fun toggleTaskCompleted(
        taskId: Long,
        completed: Boolean,
        nowMillis: Long
    ): Task? = db.withTransaction {
        taskDao.updateCompletion(
            taskId = taskId,
            completed = completed,
            completedAtMillis = if (completed) nowMillis else null,
            updatedAtMillis = nowMillis
        )
        taskDao.getTaskById(taskId)?.toDomain()
    }

    override suspend fun toggleSubtask(subtaskId: Long, isDone: Boolean) {
        subtaskDao.updateDone(subtaskId, isDone)
    }

    override suspend fun addSubtask(taskId: Long, title: String): Long = db.withTransaction {
        val nextOrder = subtaskDao.getMaxSortOrder(taskId) + 1
        subtaskDao.insert(Subtask(taskId = taskId, title = title, sortOrder = nextOrder).toEntity(taskId))
    }

    override suspend fun deleteSubtask(subtaskId: Long) {
        subtaskDao.deleteById(subtaskId)
    }

    override suspend fun updateTaskDueDate(
        taskId: Long,
        dueAtMillis: Long?,
        hasExplicitTime: Boolean
    ) {
        taskDao.updateDueDate(taskId, dueAtMillis, hasExplicitTime, System.currentTimeMillis())
    }

    override suspend fun updateTaskQuadrant(taskId: Long, quadrant: EisenhowerQuadrant) {
        taskDao.updateQuadrant(taskId, quadrant, System.currentTimeMillis())
    }

    override suspend fun reorderTasks(orderedTaskIds: List<Long>) = db.withTransaction {
        val now = System.currentTimeMillis()
        orderedTaskIds.forEachIndexed { index, id ->
            taskDao.updateSortOrder(id, index, now)
        }
    }

    override suspend fun replaceAllTasks(tasks: List<Task>) = db.withTransaction {
        taskDao.deleteAll()
        tasks.forEach { task ->
            val savedId = taskDao.upsertTask(task.copy(id = 0L).toEntity())
            if (task.subtasks.isNotEmpty()) {
                subtaskDao.insertAll(
                    task.subtasks.mapIndexed { idx, s ->
                        s.copy(id = 0L, taskId = savedId, sortOrder = idx).toEntity(savedId)
                    }
                )
            }
            task.repeatRule?.let {
                repeatRuleDao.upsert(it.copy(id = 0L, taskId = savedId).toEntity(savedId))
            }
            reminderConfigDao.upsert(
                task.reminderConfig.copy(id = 0L, taskId = savedId).toEntity(savedId)
            )
        }
    }
}

@Singleton
class PomodoroRepositoryImpl @Inject constructor(
    private val db: CalmTodoDatabase,
    private val pomodoroDao: PomodoroDao
) : PomodoroRepository {

    override fun observeSessionsForTask(taskId: Long): Flow<List<PomodoroSession>> =
        pomodoroDao.observeSessionsForTask(taskId).map { list -> list.map { it.toDomain() } }

    override fun observeAllSessions(): Flow<List<PomodoroSession>> =
        pomodoroDao.observeAllSessions().map { list -> list.map { it.toDomain() } }

    override suspend fun getAllSessionsSnapshot(): List<PomodoroSession> =
        pomodoroDao.getAllSnapshot().map { it.toDomain() }

    override suspend fun recordSession(session: PomodoroSession): Long =
        pomodoroDao.insert(session.toEntity())

    override suspend fun replaceAllSessions(sessions: List<PomodoroSession>) = db.withTransaction {
        pomodoroDao.deleteAll()
        if (sessions.isNotEmpty()) {
            pomodoroDao.insertAll(sessions.map { it.copy(id = 0L).toEntity() })
        }
    }
}
