package com.calmtodo.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        TaskEntity::class,
        SubtaskEntity::class,
        RepeatRuleEntity::class,
        ReminderConfigEntity::class,
        PomodoroSessionEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class CalmTodoDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun subtaskDao(): SubtaskDao
    abstract fun repeatRuleDao(): RepeatRuleDao
    abstract fun reminderConfigDao(): ReminderConfigDao
    abstract fun pomodoroDao(): PomodoroDao

    companion object {
        const val DATABASE_NAME = "calm_todo.db"
    }
}
