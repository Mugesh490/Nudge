package com.calmtodo.app.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.calmtodo.app.domain.repository.TaskRepository
import com.calmtodo.app.domain.usecase.CompleteTaskUseCase
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun taskRepository(): TaskRepository
    fun completeTaskUseCase(): CompleteTaskUseCase
}

object WidgetIntentExtras {
    const val EXTRA_OPEN_QUICK_ADD = "extra_open_quick_add"
    const val EXTRA_OPEN_VOICE = "extra_open_voice"
}

@Singleton
class WidgetRefresher @Inject constructor() {
    suspend fun refreshAll(context: Context) {
        runCatching { TodayTasksWidget().updateAll(context) }
        runCatching { QuickAddWidget().updateAll(context) }
    }
}
