package com.calmtodo.app.data.repository

import com.calmtodo.app.domain.model.AlertMode
import com.calmtodo.app.domain.model.EisenhowerQuadrant
import com.calmtodo.app.domain.model.PomodoroSession
import com.calmtodo.app.domain.model.ReminderConfig
import com.calmtodo.app.domain.model.Task
import com.calmtodo.app.domain.model.TaskPriority
import com.calmtodo.app.domain.repository.BackupRepository
import com.calmtodo.app.domain.repository.PomodoroRepository
import com.calmtodo.app.domain.repository.TaskRepository
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class CalmTodoBackupPayload(
    val version: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val tasks: List<Task> = emptyList(),
    val pomodoroSessions: List<PomodoroSession> = emptyList()
)

@Singleton
class BackupRepositoryImpl @Inject constructor(
    private val taskRepository: TaskRepository,
    private val pomodoroRepository: PomodoroRepository
) : BackupRepository {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override suspend fun exportJson(): String {
        val payload = CalmTodoBackupPayload(
            tasks = taskRepository.getAllTasksSnapshot(),
            pomodoroSessions = pomodoroRepository.getAllSessionsSnapshot()
        )
        return json.encodeToString(payload)
    }

    override suspend fun importJson(json: String): Result<Int> = runCatching {
        val payload = this.json.decodeFromString<CalmTodoBackupPayload>(json)
        taskRepository.replaceAllTasks(payload.tasks)
        pomodoroRepository.replaceAllSessions(payload.pomodoroSessions)
        payload.tasks.size
    }

    override suspend fun exportCsv(): String = encodeCsv(taskRepository.getAllTasksSnapshot())

    override suspend fun importCsv(csv: String): Result<Int> = runCatching {
        val parsed = decodeCsv(csv)
        taskRepository.replaceAllTasks(parsed)
        parsed.size
    }

    companion object {
        private const val CSV_HEADER =
            "title,notes,dueAtMillis,hasExplicitTime,priority,quadrant,isCompleted,completedAtMillis,alertMode"

        fun encodeCsv(tasks: List<Task>): String {
            val sb = StringBuilder()
            sb.appendLine(CSV_HEADER)
            tasks.forEach { task ->
                val fields = listOf(
                    task.title,
                    task.notes,
                    task.dueAtMillis?.toString().orEmpty(),
                    task.hasExplicitTime.toString(),
                    task.priority.name,
                    task.quadrant.name,
                    task.isCompleted.toString(),
                    task.completedAtMillis?.toString().orEmpty(),
                    task.reminderConfig.alertMode.name
                )
                sb.appendLine(fields.joinToString(",") { escapeCsvField(it) })
            }
            return sb.toString()
        }

        fun decodeCsv(csv: String): List<Task> {
            val rows = parseCsvRows(csv)
            if (rows.isEmpty()) return emptyList()
            val dataRows = if (rows.first().firstOrNull()?.equals("title", ignoreCase = true) == true) {
                rows.drop(1)
            } else {
                rows
            }
            return dataRows.mapNotNull { cols ->
                val title = cols.getOrNull(0)?.trim().orEmpty()
                if (title.isEmpty()) return@mapNotNull null

                val notes = cols.getOrNull(1).orEmpty()
                val dueAtMillis = cols.getOrNull(2)?.trim()?.toLongOrNull()
                val hasExplicitTime = cols.getOrNull(3)?.trim()?.toBooleanStrictOrNull() ?: false
                val priority = cols.getOrNull(4)?.trim()
                    ?.let { runCatching { TaskPriority.valueOf(it) }.getOrNull() }
                    ?: TaskPriority.MEDIUM
                val quadrant = cols.getOrNull(5)?.trim()
                    ?.let { runCatching { EisenhowerQuadrant.valueOf(it) }.getOrNull() }
                    ?: EisenhowerQuadrant.SCHEDULE
                val isCompleted = cols.getOrNull(6)?.trim()?.toBooleanStrictOrNull() ?: false
                val completedAtMillis = cols.getOrNull(7)?.trim()?.toLongOrNull()
                val alertMode = cols.getOrNull(8)?.trim()
                    ?.let { runCatching { AlertMode.valueOf(it) }.getOrNull() }
                    ?: AlertMode.NONE

                Task(
                    title = title,
                    notes = notes,
                    dueAtMillis = dueAtMillis,
                    hasExplicitTime = hasExplicitTime,
                    priority = priority,
                    quadrant = quadrant,
                    isCompleted = isCompleted,
                    completedAtMillis = completedAtMillis,
                    reminderConfig = ReminderConfig(alertMode = alertMode)
                )
            }
        }

        private fun escapeCsvField(value: String): String {
            val needsQuotes = value.contains(',') || value.contains('"') ||
                value.contains('\n') || value.contains('\r')
            if (!needsQuotes) return value
            return "\"${value.replace("\"", "\"\"")}\""
        }

        private fun parseCsvRows(input: String): List<List<String>> {
            val rows = mutableListOf<List<String>>()
            var currentRow = mutableListOf<String>()
            val currentField = StringBuilder()
            var inQuotes = false
            var i = 0

            while (i < input.length) {
                val c = input[i]
                when {
                    inQuotes -> {
                        if (c == '"') {
                            if (i + 1 < input.length && input[i + 1] == '"') {
                                currentField.append('"')
                                i++
                            } else {
                                inQuotes = false
                            }
                        } else {
                            currentField.append(c)
                        }
                    }
                    c == '"' -> inQuotes = true
                    c == ',' -> {
                        currentRow.add(currentField.toString())
                        currentField.setLength(0)
                    }
                    c == '\n' -> {
                        currentRow.add(currentField.toString())
                        currentField.setLength(0)
                        if (currentRow.any { it.isNotBlank() }) rows.add(currentRow)
                        currentRow = mutableListOf()
                    }
                    c == '\r' -> Unit
                    else -> currentField.append(c)
                }
                i++
            }
            if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
                currentRow.add(currentField.toString())
                if (currentRow.any { it.isNotBlank() }) rows.add(currentRow)
            }
            return rows
        }
    }
}
