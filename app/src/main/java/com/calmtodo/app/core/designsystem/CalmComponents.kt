package com.calmtodo.app.core.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.calmtodo.app.R
import com.calmtodo.app.core.util.DateTimeUtils
import com.calmtodo.app.domain.model.AlertMode
import com.calmtodo.app.domain.model.Task
import com.calmtodo.app.domain.model.TaskPriority
import com.calmtodo.app.domain.recurrence.RecurrenceEngine

@Composable
fun calmFilterChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = MaterialTheme.colorScheme.surface,
    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    selectedContainerColor = MaterialTheme.colorScheme.primary,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
)

@Composable
fun calmFilterChipBorder(selected: Boolean) = FilterChipDefaults.filterChipBorder(
    enabled = true,
    selected = selected,
    borderColor = MaterialTheme.colorScheme.outline,
    selectedBorderColor = MaterialTheme.colorScheme.primary,
    borderWidth = 1.dp,
    selectedBorderWidth = 1.dp
)

@Composable
fun priorityAccentColor(priority: TaskPriority): Color = when (priority) {
    TaskPriority.URGENT -> MaterialTheme.colorScheme.error
    TaskPriority.HIGH -> MaterialTheme.colorScheme.onSurface
    TaskPriority.MEDIUM -> MaterialTheme.colorScheme.onSurfaceVariant
    TaskPriority.LOW -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
}

@Composable
fun SpringCheckbox(
    checked: Boolean,
    accentColor: Color,
    onCheckedChange: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (checked) 1.0f else 0.96f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "checkbox_scale"
    )
    val fillAlpha by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(180),
        label = "checkbox_fill"
    )
    val successColor = MaterialTheme.colorScheme.secondary
    val fillColor = if (checked) successColor else accentColor
    val borderColor by animateColorAsState(
        targetValue = if (checked) successColor else accentColor.copy(alpha = 0.72f),
        animationSpec = tween(180),
        label = "checkbox_border"
    )
    val checkScale by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "check_icon_scale"
    )

    Box(
        modifier = modifier
            .size(28.dp)
            .scale(scale)
            .clip(CircleShape)
            .clickable {
                haptics.performHapticFeedback(
                    if (checked) HapticFeedbackType.TextHandleMove else HapticFeedbackType.LongPress
                )
                onCheckedChange()
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(fillColor.copy(alpha = fillAlpha))
                .border(width = 1.75.dp, color = borderColor, shape = CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (checkScale > 0.05f) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Complete",
                    tint = Color.White,
                    modifier = Modifier
                        .size(14.dp)
                        .scale(checkScale)
                )
            }
        }
    }
}

@Composable
fun AnimatedStrikeText(
    text: String,
    struck: Boolean,
    modifier: Modifier = Modifier
) {
    val strikeProgress by animateFloatAsState(
        targetValue = if (struck) 1f else 0f,
        animationSpec = tween(durationMillis = 260),
        label = "strike_progress"
    )
    val textColor by animateColorAsState(
        targetValue = if (struck) {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = tween(durationMillis = 220),
        label = "strike_text_color"
    )

    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(color = textColor),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.drawWithContent {
            drawContent()
            if (strikeProgress > 0.01f) {
                val y = size.height / 2f
                drawLine(
                    color = textColor,
                    start = Offset(0f, y),
                    end = Offset(size.width * strikeProgress, y),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskCard(
    task: Task,
    onToggleComplete: () -> Unit,
    onToggleSubtask: (Long, Boolean) -> Unit,
    onClick: () -> Unit,
    onStartPomodoro: () -> Unit,
    modifier: Modifier = Modifier,
    showDragHandle: Boolean = false,
    dragModifier: Modifier = Modifier
) {
    var expanded by rememberSaveable(task.id) { mutableStateOf(false) }
    val accent = priorityAccentColor(task.priority)
    val isOverdue = !task.isCompleted && DateTimeUtils.isOverdue(task.dueAtMillis, task.hasExplicitTime)
    val cardAlpha by animateFloatAsState(
        targetValue = if (task.isCompleted) 0.72f else 1f,
        animationSpec = tween(220),
        label = "card_alpha"
    )
    val progress by animateFloatAsState(
        targetValue = task.subtaskProgress,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "subtask_progress"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .alpha(cardAlpha)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isOverdue) MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SpringCheckbox(
                    checked = task.isCompleted,
                    accentColor = accent,
                    onCheckedChange = onToggleComplete,
                    modifier = Modifier.padding(top = 1.dp)
                )

                Column(modifier = Modifier.weight(1f)) {
                    AnimatedStrikeText(text = task.title, struck = task.isCompleted)

                    if (task.notes.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = task.notes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val hasMeta = task.dueAtMillis != null ||
                        task.repeatRule != null ||
                        task.reminderConfig.alertMode != AlertMode.NONE ||
                        task.subtasks.isNotEmpty()

                    if (hasMeta) {
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            task.dueAtMillis?.let { due ->
                                MetaPill(
                                    icon = Icons.Rounded.Schedule,
                                    text = DateTimeUtils.formatDueLabel(
                                        due,
                                        task.hasExplicitTime,
                                        todayLabel = stringResource(R.string.label_today),
                                        tomorrowLabel = stringResource(R.string.label_tomorrow),
                                        yesterdayLabel = stringResource(R.string.label_yesterday)
                                    ),
                                    tint = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    container = if (isOverdue) MaterialTheme.colorScheme.errorContainer
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                            if (task.reminderConfig.alertMode == AlertMode.ALARM) {
                                MetaPill(
                                    icon = Icons.Rounded.Alarm,
                                    text = stringResource(R.string.label_alarm),
                                    tint = MaterialTheme.colorScheme.error,
                                    container = MaterialTheme.colorScheme.errorContainer
                                )
                            } else if (task.reminderConfig.alertMode == AlertMode.NOTIFICATION) {
                                MetaPill(
                                    icon = Icons.Rounded.NotificationsActive,
                                    text = stringResource(R.string.label_notify),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    container = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                            task.repeatRule?.let { rule ->
                                MetaPill(
                                    icon = Icons.Rounded.Repeat,
                                    text = RecurrenceEngine.describe(rule),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    container = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                            if (task.subtasks.isNotEmpty()) {
                                MetaPill(
                                    icon = Icons.Rounded.Check,
                                    text = "${task.completedSubtaskCount}/${task.subtasks.size}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    container = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (!task.isCompleted) {
                        IconButton(
                            onClick = onStartPomodoro,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = "Start focus timer",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (task.subtasks.isNotEmpty()) {
                        IconButton(
                            onClick = { expanded = !expanded },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (expanded) "Collapse subtasks" else "Expand subtasks",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (showDragHandle) {
                        Icon(
                            imageVector = Icons.Rounded.DragHandle,
                            contentDescription = "Reorder",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                            modifier = dragModifier
                                .padding(horizontal = 2.dp)
                                .size(20.dp)
                        )
                    }
                }
            }

            if (task.subtasks.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (task.completedSubtaskCount == task.subtasks.size) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }

            AnimatedVisibility(
                visible = expanded && task.subtasks.isNotEmpty(),
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .padding(top = 10.dp, start = 6.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    task.subtasks.forEach { sub ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onToggleSubtask(sub.id, !sub.isDone) }
                                .padding(vertical = 4.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SpringCheckbox(
                                checked = sub.isDone,
                                accentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                onCheckedChange = { onToggleSubtask(sub.id, !sub.isDone) },
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = sub.title,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = if (sub.isDone) {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                    } else MaterialTheme.colorScheme.onSurface
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MetaPill(
    icon: ImageVector,
    text: String,
    tint: Color,
    container: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = container
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableTaskRow(
    onSwipeComplete: () -> Unit,
    onSwipeLeftAction: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSwipeComplete()
                    false // Keep item animated; repository update drives state cleanly
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSwipeLeftAction()
                    false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val color by animateColorAsState(
                targetValue = when (direction) {
                    SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)
                    SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.error.copy(alpha = 0.18f)
                    SwipeToDismissBoxValue.Settled -> Color.Transparent
                },
                label = "swipe_bg"
            )
            val alignment = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                else -> Alignment.CenterEnd
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(color)
                    .padding(horizontal = 20.dp),
                contentAlignment = alignment
            ) {
                if (direction == SwipeToDismissBoxValue.StartToEnd) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Check, contentDescription = stringResource(R.string.swipe_done), tint = MaterialTheme.colorScheme.secondary)
                        Text(stringResource(R.string.swipe_done), color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelLarge)
                    }
                } else if (direction == SwipeToDismissBoxValue.EndToStart) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(R.string.swipe_actions), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge)
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.swipe_actions), tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        content = { content() }
    )
}
