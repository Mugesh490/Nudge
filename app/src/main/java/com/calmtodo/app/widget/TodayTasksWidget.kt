package com.calmtodo.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.calmtodo.app.MainActivity
import com.calmtodo.app.alarm.AlarmConstants
import com.calmtodo.app.core.util.DateTimeUtils
import com.calmtodo.app.domain.model.Task
import dagger.hilt.android.EntryPointAccessors

class TodayTasksWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            WidgetEntryPoint::class.java
        )
        val now = System.currentTimeMillis()
        val allTasks = entryPoint.taskRepository().getAllTasksSnapshot()
        val todayTasks = allTasks.filter { task ->
            !task.isCompleted && (
                task.dueAtMillis == null ||
                    DateTimeUtils.isToday(task.dueAtMillis, now) ||
                    DateTimeUtils.isOverdue(task.dueAtMillis, task.hasExplicitTime, now)
                )
        }.sortedWith(
            compareByDescending<Task> {
                DateTimeUtils.isOverdue(it.dueAtMillis, it.hasExplicitTime, now)
            }.thenByDescending { it.priority.level }
                .thenBy { it.sortOrder }
        )

        val overdueCount = todayTasks.count {
            DateTimeUtils.isOverdue(it.dueAtMillis, it.hasExplicitTime, now)
        }

        provideContent {
            GlanceTheme(colors = NudgeWidgetColors.colors) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(GlanceTheme.colors.outline)
                        .cornerRadius(20.dp)
                        .padding(1.dp)
                ) {
                    Column(
                        modifier = GlanceModifier
                            .fillMaxSize()
                            .background(GlanceTheme.colors.surface)
                            .cornerRadius(19.dp)
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = GlanceModifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = GlanceModifier.defaultWeight()) {
                                Text(
                                    text = "Today",
                                    style = TextStyle(
                                        color = GlanceTheme.colors.onSurface,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = if (overdueCount > 0) {
                                        "${todayTasks.size} open · $overdueCount overdue"
                                    } else {
                                        "${todayTasks.size} open"
                                    },
                                    style = TextStyle(
                                        color = if (overdueCount > 0) GlanceTheme.colors.error
                                        else GlanceTheme.colors.onSurfaceVariant,
                                        fontSize = 12.sp
                                    )
                                )
                            }

                            Box(
                                modifier = GlanceModifier
                                    .size(32.dp)
                                    .cornerRadius(10.dp)
                                    .background(GlanceTheme.colors.primary)
                                    .clickable(
                                        actionStartActivity(
                                            Intent(context, MainActivity::class.java).apply {
                                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                                putExtra(WidgetIntentExtras.EXTRA_OPEN_QUICK_ADD, true)
                                            }
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "+",
                                    style = TextStyle(
                                        color = GlanceTheme.colors.onPrimary,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }

                        Spacer(GlanceModifier.height(10.dp))

                        if (todayTasks.isEmpty()) {
                            Box(
                                modifier = GlanceModifier
                                    .fillMaxSize()
                                    .clickable(
                                        actionStartActivity(
                                            Intent(context, MainActivity::class.java).apply {
                                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                            }
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "All clear for today",
                                    style = TextStyle(
                                        color = GlanceTheme.colors.onSurfaceVariant,
                                        fontSize = 13.sp
                                    )
                                )
                            }
                        } else {
                            todayTasks.take(5).forEach { task ->
                                val isOverdue = DateTimeUtils.isOverdue(task.dueAtMillis, task.hasExplicitTime, now)
                                Row(
                                    modifier = GlanceModifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = GlanceModifier
                                            .size(22.dp)
                                            .cornerRadius(7.dp)
                                            .background(GlanceTheme.colors.surfaceVariant)
                                            .clickable(
                                                actionRunCallback<CompleteTaskWidgetAction>(
                                                    actionParametersOf(TASK_ID_PARAM to task.id)
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "○",
                                            style = TextStyle(
                                                color = if (isOverdue) GlanceTheme.colors.error
                                                else GlanceTheme.colors.onSurfaceVariant,
                                                fontSize = 12.sp
                                            )
                                        )
                                    }

                                    Spacer(GlanceModifier.width(8.dp))

                                    Column(
                                        modifier = GlanceModifier
                                            .defaultWeight()
                                            .clickable(
                                                actionStartActivity(
                                                    Intent(context, MainActivity::class.java).apply {
                                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                                        putExtra(AlarmConstants.EXTRA_TASK_ID, task.id)
                                                    }
                                                )
                                            )
                                    ) {
                                        Text(
                                            text = task.title,
                                            maxLines = 1,
                                            style = TextStyle(
                                                color = GlanceTheme.colors.onSurface,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        )
                                        val dueLabel = DateTimeUtils.formatDueLabel(
                                            task.dueAtMillis,
                                            task.hasExplicitTime,
                                            now
                                        )
                                        if (dueLabel.isNotEmpty()) {
                                            Text(
                                                text = dueLabel,
                                                maxLines = 1,
                                                style = TextStyle(
                                                    color = if (isOverdue) GlanceTheme.colors.error
                                                    else GlanceTheme.colors.onSurfaceVariant,
                                                    fontSize = 11.sp
                                                )
                                            )
                                        }
                                    }
                                }
                            }

                            if (todayTasks.size > 5) {
                                Spacer(GlanceModifier.height(4.dp))
                                Text(
                                    text = "+${todayTasks.size - 5} more in Nudge",
                                    style = TextStyle(
                                        color = GlanceTheme.colors.onSurfaceVariant,
                                        fontSize = 11.sp
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    companion object {
        val TASK_ID_PARAM = ActionParameters.Key<Long>("task_id")
    }
}

class CompleteTaskWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val taskId = parameters[TodayTasksWidget.TASK_ID_PARAM] ?: return
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            WidgetEntryPoint::class.java
        )
        entryPoint.completeTaskUseCase()(taskId, true)
        TodayTasksWidget().update(context, glanceId)
    }
}

class TodayTasksWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayTasksWidget()
}
