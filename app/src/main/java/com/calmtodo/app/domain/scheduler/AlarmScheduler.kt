package com.calmtodo.app.domain.scheduler

import com.calmtodo.app.domain.model.Task

interface AlarmScheduler {
    fun scheduleTaskReminders(task: Task)
    fun cancelTaskReminders(taskId: Long)
    fun scheduleSnooze(task: Task, snoozeMinutes: Int, isAlarm: Boolean)
    fun scheduleEscalation(task: Task, delayMinutes: Int)
    fun cancelEscalation(taskId: Long)
    suspend fun rescheduleAllActiveTasks()
}
