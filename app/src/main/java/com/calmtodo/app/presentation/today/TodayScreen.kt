package com.calmtodo.app.presentation.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.calmtodo.app.R
import com.calmtodo.app.core.designsystem.SwipeableTaskRow
import com.calmtodo.app.core.designsystem.TaskCard
import com.calmtodo.app.core.designsystem.calmFilterChipBorder
import com.calmtodo.app.core.designsystem.calmFilterChipColors
import com.calmtodo.app.core.util.DateTimeUtils
import com.calmtodo.app.domain.model.Task
import com.calmtodo.app.domain.model.TaskPriority
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class SmartFilter(val label: String) {
    TODAY("Today"),
    OVERDUE("Overdue"),
    HIGH_PRIORITY("High Priority"),
    ALL("All Active")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TodayScreen(
    tasks: List<Task>,
    selectedFilter: SmartFilter,
    onSelectFilter: (SmartFilter) -> Unit,
    onToggleComplete: (Task) -> Unit,
    onToggleSubtask: (Long, Boolean) -> Unit,
    onTaskClick: (Task) -> Unit,
    onSwipeLeftAction: (Task) -> Unit,
    onStartPomodoro: (Task) -> Unit,
    onReorder: (List<Long>) -> Unit,
    onVoiceCommand: () -> Unit,
    onRolloverOverdue: () -> Unit,
    onOpenSettings: () -> Unit = {},
    bottomContentPadding: Dp = 100.dp,
    modifier: Modifier = Modifier
) {
    val now = System.currentTimeMillis()
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    val overdueCount = remember(tasks, now) {
        tasks.count { !it.isCompleted && DateTimeUtils.isOverdue(it.dueAtMillis, it.hasExplicitTime, now) }
    }

    val filteredActive = remember(tasks, selectedFilter, now) {
        tasks.filter { task ->
            if (task.isCompleted) return@filter false
            when (selectedFilter) {
                SmartFilter.TODAY -> {
                    task.dueAtMillis == null ||
                        DateTimeUtils.isToday(task.dueAtMillis, now) ||
                        DateTimeUtils.isOverdue(task.dueAtMillis, task.hasExplicitTime, now)
                }
                SmartFilter.OVERDUE -> DateTimeUtils.isOverdue(task.dueAtMillis, task.hasExplicitTime, now)
                SmartFilter.HIGH_PRIORITY -> task.priority == TaskPriority.HIGH || task.priority == TaskPriority.URGENT
                SmartFilter.ALL -> true
            }
        }
    }

    val completedToday = remember(tasks, now) {
        tasks.filter {
            it.isCompleted && it.completedAtMillis?.let { c -> DateTimeUtils.isToday(c, now) } == true
        }
    }

    var localOrder by remember(filteredActive) { mutableStateOf(filteredActive) }
    var draggingId by remember { mutableStateOf<Long?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val itemStepPx = with(density) { 88.dp.toPx() }

    val dateHeader = remember {
        LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault()))
    }

    var showCompleted by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val filterLabel = when (selectedFilter) {
                SmartFilter.TODAY -> stringResource(R.string.filter_today)
                SmartFilter.OVERDUE -> stringResource(R.string.filter_overdue)
                SmartFilter.HIGH_PRIORITY -> stringResource(R.string.filter_high_priority)
                SmartFilter.ALL -> stringResource(R.string.filter_all_active)
            }
            Column {
                Text(filterLabel, style = MaterialTheme.typography.displaySmall)
                Text(
                    dateHeader,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (overdueCount > 0) {
                    FilledTonalButton(
                        onClick = onRolloverOverdue,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.NightsStay, null, Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(
                            stringResource(R.string.rollover_btn, overdueCount),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                IconButton(onClick = onVoiceCommand) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Voice command",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.nav_settings),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(SmartFilter.entries) { filter ->
                val baseLabel = when (filter) {
                    SmartFilter.TODAY -> stringResource(R.string.filter_today)
                    SmartFilter.OVERDUE -> stringResource(R.string.filter_overdue)
                    SmartFilter.HIGH_PRIORITY -> stringResource(R.string.filter_high_priority)
                    SmartFilter.ALL -> stringResource(R.string.filter_all_active)
                }
                val badge = when (filter) {
                    SmartFilter.OVERDUE -> if (overdueCount > 0) " ($overdueCount)" else ""
                    else -> ""
                }
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { onSelectFilter(filter) },
                    label = { Text("$baseLabel$badge") },
                    colors = calmFilterChipColors(),
                    border = calmFilterChipBorder(selectedFilter == filter)
                )
            }
        }

        if (localOrder.isEmpty() && completedToday.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(bottom = bottomContentPadding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircleOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        stringResource(R.string.all_clear),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        stringResource(R.string.all_clear_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomContentPadding),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(localOrder, key = { _, t -> t.id }) { index, task ->
                    val isDragging = draggingId == task.id
                    val dragModifier = Modifier.pointerInput(task.id) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                draggingId = task.id
                                dragOffsetY = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragOffsetY += dragAmount.y
                                val currentIdx = localOrder.indexOfFirst { it.id == task.id }
                                if (currentIdx != -1) {
                                    val deltaSteps = (dragOffsetY / itemStepPx).toInt()
                                    val targetIdx = (currentIdx + deltaSteps).coerceIn(0, localOrder.lastIndex)
                                    if (targetIdx != currentIdx) {
                                        val mutable = localOrder.toMutableList()
                                        val moved = mutable.removeAt(currentIdx)
                                        mutable.add(targetIdx, moved)
                                        localOrder = mutable
                                        dragOffsetY -= deltaSteps * itemStepPx
                                    }
                                }
                            },
                            onDragEnd = {
                                draggingId = null
                                dragOffsetY = 0f
                                onReorder(localOrder.map { it.id })
                            },
                            onDragCancel = {
                                draggingId = null
                                dragOffsetY = 0f
                            }
                        )
                    }

                    SwipeableTaskRow(
                        onSwipeComplete = { onToggleComplete(task) },
                        onSwipeLeftAction = { onSwipeLeftAction(task) },
                        modifier = Modifier
                            .animateItem()
                            .zIndex(if (isDragging) 1f else 0f)
                            .graphicsLayer {
                                translationY = if (isDragging) dragOffsetY else 0f
                                scaleX = if (isDragging) 1.02f else 1f
                                scaleY = if (isDragging) 1.02f else 1f
                            }
                    ) {
                        TaskCard(
                            task = task,
                            onToggleComplete = { onToggleComplete(task) },
                            onToggleSubtask = onToggleSubtask,
                            onClick = { onTaskClick(task) },
                            onStartPomodoro = { onStartPomodoro(task) },
                            showDragHandle = selectedFilter == SmartFilter.TODAY || selectedFilter == SmartFilter.ALL,
                            dragModifier = dragModifier
                        )
                    }
                }

                if (completedToday.isNotEmpty()) {
                    item(key = "completed_header") {
                        TextButton(onClick = { showCompleted = !showCompleted }) {
                            Text(
                                stringResource(
                                    if (showCompleted) R.string.hide_completed_today
                                    else R.string.show_completed_today,
                                    completedToday.size
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (showCompleted) {
                        items(completedToday, key = { "done_${it.id}" }) { task ->
                            AnimatedVisibility(visible = true) {
                                TaskCard(
                                    task = task,
                                    onToggleComplete = { onToggleComplete(task) },
                                    onToggleSubtask = onToggleSubtask,
                                    onClick = { onTaskClick(task) },
                                    onStartPomodoro = { onStartPomodoro(task) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TaskQuickActionsDialog(
    task: Task,
    onDismiss: () -> Unit,
    onRescheduleTomorrow: () -> Unit,
    onRescheduleNextWeek: () -> Unit,
    onDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(task.title, maxLines = 2) },
        text = { Text("Choose a quick action for this task.") },
        confirmButton = {
            TextButton(onClick = onRescheduleTomorrow) {
                Text("Tomorrow")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onRescheduleNextWeek) {
                    Text("+1 Week")
                }
                TextButton(onClick = onDelete) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    )
}
