package com.calmtodo.app.domain.usecase

import com.calmtodo.app.domain.model.Task
import com.calmtodo.app.domain.recurrence.RecurrenceEngine
import com.calmtodo.app.domain.repository.TaskRepository
import com.calmtodo.app.domain.scheduler.AlarmScheduler
import javax.inject.Inject
import javax.inject.Singleton

data class TaskCompletionResult(
    val updatedTask: Task,
    val nextRecurringTaskId: Long? = null
)

@Singleton
class CompleteTaskUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
    private val alarmScheduler: AlarmScheduler
) {
    suspend operator fun invoke(
        taskId: Long,
        completed: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): TaskCompletionResult? {
        val existing = taskRepository.getTaskById(taskId) ?: return null
        val updated = taskRepository.toggleTaskCompleted(taskId, completed, nowMillis) ?: return null

        var nextId: Long? = null
        if (completed) {
            alarmScheduler.cancelTaskReminders(taskId)
            alarmScheduler.cancelEscalation(taskId)

            val rule = existing.repeatRule
            if (rule != null) {
                val nextDueMillis = RecurrenceEngine.nextOccurrenceMillis(
                    rule = rule,
                    dueAtMillis = existing.dueAtMillis,
                    completedAtMillis = nowMillis
                )
                val nextTask = existing.copy(
                    id = 0L,
                    dueAtMillis = nextDueMillis,
                    isCompleted = false,
                    completedAtMillis = null,
                    createdAtMillis = nowMillis,
                    updatedAtMillis = nowMillis,
                    subtasks = existing.subtasks.map { it.copy(id = 0L, taskId = 0L, isDone = false) },
                    repeatRule = rule.copy(id = 0L, taskId = 0L),
                    reminderConfig = existing.reminderConfig.copy(id = 0L, taskId = 0L)
                )
                nextId = taskRepository.saveTask(nextTask)
                val savedNext = taskRepository.getTaskById(nextId)
                if (savedNext != null) {
                    alarmScheduler.scheduleTaskReminders(savedNext)
                }
            }
        } else {
            alarmScheduler.scheduleTaskReminders(updated)
        }

        return TaskCompletionResult(updatedTask = updated, nextRecurringTaskId = nextId)
    }
}
