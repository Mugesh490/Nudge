package com.calmtodo.app.data.local

import androidx.room.TypeConverter
import com.calmtodo.app.domain.model.AlertMode
import com.calmtodo.app.domain.model.EisenhowerQuadrant
import com.calmtodo.app.domain.model.PomodoroMode
import com.calmtodo.app.domain.model.RepeatType
import com.calmtodo.app.domain.model.TaskPriority

class Converters {
    @TypeConverter fun fromPriority(v: TaskPriority): String = v.name
    @TypeConverter fun toPriority(v: String): TaskPriority =
        runCatching { TaskPriority.valueOf(v) }.getOrDefault(TaskPriority.MEDIUM)

    @TypeConverter fun fromQuadrant(v: EisenhowerQuadrant): String = v.name
    @TypeConverter fun toQuadrant(v: String): EisenhowerQuadrant =
        runCatching { EisenhowerQuadrant.valueOf(v) }.getOrDefault(EisenhowerQuadrant.SCHEDULE)

    @TypeConverter fun fromAlertMode(v: AlertMode): String = v.name
    @TypeConverter fun toAlertMode(v: String): AlertMode =
        runCatching { AlertMode.valueOf(v) }.getOrDefault(AlertMode.NONE)

    @TypeConverter fun fromRepeatType(v: RepeatType): String = v.name
    @TypeConverter fun toRepeatType(v: String): RepeatType =
        runCatching { RepeatType.valueOf(v) }.getOrDefault(RepeatType.DAILY)

    @TypeConverter fun fromPomodoroMode(v: PomodoroMode): String = v.name
    @TypeConverter fun toPomodoroMode(v: String): PomodoroMode =
        runCatching { PomodoroMode.valueOf(v) }.getOrDefault(PomodoroMode.FOCUS)
}
