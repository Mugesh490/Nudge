package com.calmtodo.app.data.repository

import com.calmtodo.app.domain.model.AlertMode
import com.calmtodo.app.domain.model.EisenhowerQuadrant
import com.calmtodo.app.domain.model.PomodoroMode
import com.calmtodo.app.domain.model.PomodoroSession
import com.calmtodo.app.domain.model.ReminderConfig
import com.calmtodo.app.domain.model.Subtask
import com.calmtodo.app.domain.model.Task
import com.calmtodo.app.domain.model.TaskPriority
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupRepositoryTest {

    @Test
    fun `csv export and import preserve quotes commas and newlines`() {
        val original = listOf(
            Task(
                title = "Pay, \"electricity\" bill",
                notes = "Line 1\nLine 2, urgent",
                dueAtMillis = 1766670000000L,
                hasExplicitTime = true,
                priority = TaskPriority.HIGH,
                quadrant = EisenhowerQuadrant.DO_FIRST,
                isCompleted = false,
                reminderConfig = ReminderConfig(alertMode = AlertMode.ALARM)
            ),
            Task(
                title = "Buy milk",
                notes = "",
                priority = TaskPriority.LOW,
                quadrant = EisenhowerQuadrant.ELIMINATE,
                isCompleted = true,
                completedAtMillis = 1766673600000L
            )
        )

        val csv = BackupRepositoryImpl.encodeCsv(original)
        val restored = BackupRepositoryImpl.decodeCsv(csv)

        assertEquals(2, restored.size)
        assertEquals("Pay, \"electricity\" bill", restored[0].title)
        assertEquals("Line 1\nLine 2, urgent", restored[0].notes)
        assertEquals(1766670000000L, restored[0].dueAtMillis)
        assertTrue(restored[0].hasExplicitTime)
        assertEquals(TaskPriority.HIGH, restored[0].priority)
        assertEquals(EisenhowerQuadrant.DO_FIRST, restored[0].quadrant)
        assertEquals(AlertMode.ALARM, restored[0].reminderConfig.alertMode)

        assertEquals("Buy milk", restored[1].title)
        assertTrue(restored[1].isCompleted)
        assertEquals(1766673600000L, restored[1].completedAtMillis)
    }

    @Test
    fun `json backup payload round trips tasks subtasks and pomodoro sessions`() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val payload = CalmTodoBackupPayload(
            version = 1,
            exportedAtMillis = 1766670000000L,
            tasks = listOf(
                Task(
                    id = 5L,
                    title = "Deep work",
                    subtasks = listOf(Subtask(title = "Draft outline", isDone = true))
                )
            ),
            pomodoroSessions = listOf(
                PomodoroSession(
                    taskId = 5L,
                    mode = PomodoroMode.FOCUS,
                    plannedMinutes = 25,
                    completedMinutes = 25,
                    completed = true
                )
            )
        )

        val encoded = json.encodeToString(payload)
        val decoded = json.decodeFromString<CalmTodoBackupPayload>(encoded)

        assertEquals(1, decoded.tasks.size)
        assertEquals("Deep work", decoded.tasks[0].title)
        assertEquals(1, decoded.tasks[0].subtasks.size)
        assertTrue(decoded.tasks[0].subtasks[0].isDone)
        assertEquals(1, decoded.pomodoroSessions.size)
        assertEquals(25, decoded.pomodoroSessions[0].completedMinutes)
    }
}
