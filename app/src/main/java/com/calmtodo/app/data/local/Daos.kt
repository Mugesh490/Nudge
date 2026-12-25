package com.calmtodo.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.calmtodo.app.domain.model.EisenhowerQuadrant
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Transaction
    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, sortOrder ASC, dueAtMillis ASC, id DESC")
    fun observeAllTasksWithRelations(): Flow<List<TaskWithRelations>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE isCompleted = 0 ORDER BY sortOrder ASC, dueAtMillis ASC, id DESC")
    fun observeActiveTasksWithRelations(): Flow<List<TaskWithRelations>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    fun observeTaskById(taskId: Long): Flow<TaskWithRelations?>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    suspend fun getTaskById(taskId: Long): TaskWithRelations?

    @Transaction
    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, sortOrder ASC, id DESC")
    suspend fun getAllTasksSnapshot(): List<TaskWithRelations>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: Long)

    @Query("DELETE FROM tasks")
    suspend fun deleteAll()

    @Query("UPDATE tasks SET isCompleted = :completed, completedAtMillis = :completedAtMillis, updatedAtMillis = :updatedAtMillis WHERE id = :taskId")
    suspend fun updateCompletion(taskId: Long, completed: Boolean, completedAtMillis: Long?, updatedAtMillis: Long)

    @Query("UPDATE tasks SET dueAtMillis = :dueAtMillis, hasExplicitTime = :hasExplicitTime, updatedAtMillis = :updatedAtMillis WHERE id = :taskId")
    suspend fun updateDueDate(taskId: Long, dueAtMillis: Long?, hasExplicitTime: Boolean, updatedAtMillis: Long)

    @Query("UPDATE tasks SET quadrant = :quadrant, updatedAtMillis = :updatedAtMillis WHERE id = :taskId")
    suspend fun updateQuadrant(taskId: Long, quadrant: EisenhowerQuadrant, updatedAtMillis: Long)

    @Query("UPDATE tasks SET sortOrder = :sortOrder, updatedAtMillis = :updatedAtMillis WHERE id = :taskId")
    suspend fun updateSortOrder(taskId: Long, sortOrder: Int, updatedAtMillis: Long)

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM tasks")
    suspend fun getMaxSortOrder(): Int
}

@Dao
interface SubtaskDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(subtasks: List<SubtaskEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(subtask: SubtaskEntity): Long

    @Query("UPDATE subtasks SET isDone = :isDone WHERE id = :subtaskId")
    suspend fun updateDone(subtaskId: Long, isDone: Boolean)

    @Query("DELETE FROM subtasks WHERE id = :subtaskId")
    suspend fun deleteById(subtaskId: Long)

    @Query("DELETE FROM subtasks WHERE taskId = :taskId")
    suspend fun deleteByTaskId(taskId: Long)

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM subtasks WHERE taskId = :taskId")
    suspend fun getMaxSortOrder(taskId: Long): Int
}

@Dao
interface RepeatRuleDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: RepeatRuleEntity): Long

    @Query("DELETE FROM repeat_rules WHERE taskId = :taskId")
    suspend fun deleteByTaskId(taskId: Long)
}

@Dao
interface ReminderConfigDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(config: ReminderConfigEntity): Long

    @Query("DELETE FROM reminder_configs WHERE taskId = :taskId")
    suspend fun deleteByTaskId(taskId: Long)
}

@Dao
interface PomodoroDao {
    @Query("SELECT * FROM pomodoro_sessions WHERE taskId = :taskId ORDER BY startedAtMillis DESC")
    fun observeSessionsForTask(taskId: Long): Flow<List<PomodoroSessionEntity>>

    @Query("SELECT * FROM pomodoro_sessions ORDER BY startedAtMillis DESC")
    fun observeAllSessions(): Flow<List<PomodoroSessionEntity>>

    @Query("SELECT * FROM pomodoro_sessions ORDER BY startedAtMillis DESC")
    suspend fun getAllSnapshot(): List<PomodoroSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: PomodoroSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sessions: List<PomodoroSessionEntity>)

    @Query("DELETE FROM pomodoro_sessions")
    suspend fun deleteAll()
}
