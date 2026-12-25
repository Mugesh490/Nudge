package com.calmtodo.app.domain.repository

import com.calmtodo.app.domain.model.EisenhowerQuadrant
import com.calmtodo.app.domain.model.PomodoroSession
import com.calmtodo.app.domain.model.Subtask
import com.calmtodo.app.domain.model.Task
import kotlinx.coroutines.flow.Flow

interface TaskRepository {
    fun observeAllTasks(): Flow<List<Task>>
    fun observeActiveTasks(): Flow<List<Task>>
    fun observeTaskById(taskId: Long): Flow<Task?>
    suspend fun getTaskById(taskId: Long): Task?
    suspend fun getAllTasksSnapshot(): List<Task>
    suspend fun getActiveTasksWithReminders(): List<Task>
    suspend fun saveTask(task: Task): Long
    suspend fun deleteTask(taskId: Long)
    suspend fun toggleTaskCompleted(taskId: Long, completed: Boolean, nowMillis: Long = System.currentTimeMillis()): Task?
    suspend fun toggleSubtask(subtaskId: Long, isDone: Boolean)
    suspend fun addSubtask(taskId: Long, title: String): Long
    suspend fun deleteSubtask(subtaskId: Long)
    suspend fun updateTaskDueDate(taskId: Long, dueAtMillis: Long?, hasExplicitTime: Boolean)
    suspend fun updateTaskQuadrant(taskId: Long, quadrant: EisenhowerQuadrant)
    suspend fun reorderTasks(orderedTaskIds: List<Long>)
    suspend fun replaceAllTasks(tasks: List<Task>)
}

interface PomodoroRepository {
    fun observeSessionsForTask(taskId: Long): Flow<List<PomodoroSession>>
    fun observeAllSessions(): Flow<List<PomodoroSession>>
    suspend fun getAllSessionsSnapshot(): List<PomodoroSession>
    suspend fun recordSession(session: PomodoroSession): Long
    suspend fun replaceAllSessions(sessions: List<PomodoroSession>)
}

interface BackupRepository {
    suspend fun exportJson(): String
    suspend fun importJson(json: String): Result<Int>
    suspend fun exportCsv(): String
    suspend fun importCsv(csv: String): Result<Int>
}

/**
 * Clean abstraction for optional free-tier cloud sync (e.g., Google Drive AppData or Firebase Spark)
 * with zero paid/proprietary SDK dependencies bundled into the base offline-first app.
 */
interface CloudBackupRepository {
    suspend fun isConnected(): Boolean
    suspend fun lastBackupTimestampMillis(): Long?
    suspend fun uploadBackup(payloadJson: String): Result<Long>
    suspend fun downloadLatestBackup(): Result<String?>
}
