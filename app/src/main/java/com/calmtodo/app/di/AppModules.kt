package com.calmtodo.app.di

import android.content.Context
import androidx.room.Room
import com.calmtodo.app.data.local.CalmTodoDatabase
import com.calmtodo.app.data.local.PomodoroDao
import com.calmtodo.app.data.local.ReminderConfigDao
import com.calmtodo.app.data.local.RepeatRuleDao
import com.calmtodo.app.data.local.SubtaskDao
import com.calmtodo.app.data.local.TaskDao
import com.calmtodo.app.data.repository.BackupRepositoryImpl
import com.calmtodo.app.data.repository.PomodoroRepositoryImpl
import com.calmtodo.app.data.repository.TaskRepositoryImpl
import com.calmtodo.app.data.scheduler.AlarmSchedulerImpl
import com.calmtodo.app.domain.repository.BackupRepository
import com.calmtodo.app.domain.repository.PomodoroRepository
import com.calmtodo.app.domain.repository.TaskRepository
import com.calmtodo.app.domain.scheduler.AlarmScheduler
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): CalmTodoDatabase =
        Room.databaseBuilder(
            context,
            CalmTodoDatabase::class.java,
            CalmTodoDatabase.DATABASE_NAME
        )
            .fallbackToDestructiveMigrationOnDowngrade()
            .build()

    @Provides fun provideTaskDao(db: CalmTodoDatabase): TaskDao = db.taskDao()
    @Provides fun provideSubtaskDao(db: CalmTodoDatabase): SubtaskDao = db.subtaskDao()
    @Provides fun provideRepeatRuleDao(db: CalmTodoDatabase): RepeatRuleDao = db.repeatRuleDao()
    @Provides fun provideReminderConfigDao(db: CalmTodoDatabase): ReminderConfigDao = db.reminderConfigDao()
    @Provides fun providePomodoroDao(db: CalmTodoDatabase): PomodoroDao = db.pomodoroDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindTaskRepository(impl: TaskRepositoryImpl): TaskRepository

    @Binds
    @Singleton
    abstract fun bindPomodoroRepository(impl: PomodoroRepositoryImpl): PomodoroRepository

    @Binds
    @Singleton
    abstract fun bindBackupRepository(impl: BackupRepositoryImpl): BackupRepository

    @Binds
    @Singleton
    abstract fun bindAlarmScheduler(impl: AlarmSchedulerImpl): AlarmScheduler
}
