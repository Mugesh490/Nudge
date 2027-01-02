package com.calmtodo.app.presentation.matrix

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.draganddrop.dragAndDropSource
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.DragAndDropTransferData
import androidx.compose.ui.draganddrop.mimeTypes
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import android.content.ClipData
import android.content.ClipDescription
import com.calmtodo.app.R
import com.calmtodo.app.core.designsystem.SpringCheckbox
import com.calmtodo.app.core.designsystem.priorityAccentColor
import com.calmtodo.app.core.theme.QuadrantDelegateDark
import com.calmtodo.app.core.theme.QuadrantDelegateLight
import com.calmtodo.app.core.theme.QuadrantDoFirstBorderDark
import com.calmtodo.app.core.theme.QuadrantDoFirstBorderLight
import com.calmtodo.app.core.theme.QuadrantDoFirstDark
import com.calmtodo.app.core.theme.QuadrantDoFirstLight
import com.calmtodo.app.core.theme.QuadrantEliminateDark
import com.calmtodo.app.core.theme.QuadrantEliminateLight
import com.calmtodo.app.core.theme.QuadrantScheduleDark
import com.calmtodo.app.core.theme.QuadrantScheduleLight
import com.calmtodo.app.domain.model.EisenhowerQuadrant
import com.calmtodo.app.domain.model.Task
import com.calmtodo.app.domain.model.ThemeMode

@Composable
fun MatrixScreen(
    tasks: List<Task>,
    themeMode: ThemeMode,
    onMoveTaskToQuadrant: (Long, EisenhowerQuadrant) -> Unit,
    onToggleTask: (Task) -> Unit,
    onTaskClick: (Task) -> Unit,
    onOpenSettings: () -> Unit = {},
    bottomContentPadding: Dp = 100.dp,
    modifier: Modifier = Modifier
) {
    val active = tasks.filter { !it.isCompleted }
    val dark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.matrix_title), style = MaterialTheme.typography.displaySmall)
                Text(
                    stringResource(R.string.matrix_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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

        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuadrantCard(
                quadrant = EisenhowerQuadrant.DO_FIRST,
                tasks = active.filter { it.quadrant == EisenhowerQuadrant.DO_FIRST },
                bg = if (dark) QuadrantDoFirstDark else QuadrantDoFirstLight,
                borderColor = if (dark) QuadrantDoFirstBorderDark else QuadrantDoFirstBorderLight,
                accent = MaterialTheme.colorScheme.error,
                onDropTask = { id -> onMoveTaskToQuadrant(id, EisenhowerQuadrant.DO_FIRST) },
                onToggleTask = onToggleTask,
                onTaskClick = onTaskClick,
                modifier = Modifier.weight(1f)
            )
            QuadrantCard(
                quadrant = EisenhowerQuadrant.SCHEDULE,
                tasks = active.filter { it.quadrant == EisenhowerQuadrant.SCHEDULE },
                bg = if (dark) QuadrantScheduleDark else QuadrantScheduleLight,
                borderColor = MaterialTheme.colorScheme.outline,
                accent = MaterialTheme.colorScheme.onSurface,
                onDropTask = { id -> onMoveTaskToQuadrant(id, EisenhowerQuadrant.SCHEDULE) },
                onToggleTask = onToggleTask,
                onTaskClick = onTaskClick,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuadrantCard(
                quadrant = EisenhowerQuadrant.DELEGATE,
                tasks = active.filter { it.quadrant == EisenhowerQuadrant.DELEGATE },
                bg = if (dark) QuadrantDelegateDark else QuadrantDelegateLight,
                borderColor = MaterialTheme.colorScheme.outline,
                accent = MaterialTheme.colorScheme.onSurfaceVariant,
                onDropTask = { id -> onMoveTaskToQuadrant(id, EisenhowerQuadrant.DELEGATE) },
                onToggleTask = onToggleTask,
                onTaskClick = onTaskClick,
                modifier = Modifier.weight(1f)
            )
            QuadrantCard(
                quadrant = EisenhowerQuadrant.ELIMINATE,
                tasks = active.filter { it.quadrant == EisenhowerQuadrant.ELIMINATE },
                bg = if (dark) QuadrantEliminateDark else QuadrantEliminateLight,
                borderColor = MaterialTheme.colorScheme.outline,
                accent = MaterialTheme.colorScheme.onSurfaceVariant,
                onDropTask = { id -> onMoveTaskToQuadrant(id, EisenhowerQuadrant.ELIMINATE) },
                onToggleTask = onToggleTask,
                onTaskClick = onTaskClick,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuadrantCard(
    quadrant: EisenhowerQuadrant,
    tasks: List<Task>,
    bg: Color,
    borderColor: Color,
    accent: Color,
    onDropTask: (Long) -> Unit,
    onToggleTask: (Task) -> Unit,
    onTaskClick: (Task) -> Unit,
    onOpenSettings: () -> Unit = {},
    bottomContentPadding: Dp = 100.dp,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var isTargeted by remember { mutableStateOf(false) }

    val dropTarget = remember(quadrant) {
        object : DragAndDropTarget {
            override fun onEntered(event: DragAndDropEvent) {
                isTargeted = true
            }

            override fun onExited(event: DragAndDropEvent) {
                isTargeted = false
            }

            override fun onEnded(event: DragAndDropEvent) {
                isTargeted = false
            }

            override fun onDrop(event: DragAndDropEvent): Boolean {
                isTargeted = false
                val dragEvent = event.toAndroidDragEvent()
                val text = dragEvent.clipData?.getItemAt(0)?.text?.toString()
                val taskId = text?.toLongOrNull() ?: return false
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onDropTask(taskId)
                return true
            }
        }
    }

    Card(
        modifier = modifier
            .fillMaxSize()
            .dragAndDropTarget(
                shouldStartDragAndDrop = { event ->
                    event.mimeTypes().contains(ClipDescription.MIMETYPE_TEXT_PLAIN)
                },
                target = dropTarget
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(
            width = if (isTargeted) 2.dp else 1.dp,
            color = if (isTargeted) accent else borderColor
        )
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(
                        when (quadrant) {
                            EisenhowerQuadrant.DO_FIRST -> R.string.quadrant_do_first_title
                            EisenhowerQuadrant.SCHEDULE -> R.string.quadrant_schedule_title
                            EisenhowerQuadrant.DELEGATE -> R.string.quadrant_delegate_title
                            EisenhowerQuadrant.ELIMINATE -> R.string.quadrant_eliminate_title
                        }
                    ),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.14f)
                ) {
                    Text(
                        "${tasks.size}",
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
            }
            Text(
                stringResource(
                    when (quadrant) {
                        EisenhowerQuadrant.DO_FIRST -> R.string.quadrant_do_first_subtitle
                        EisenhowerQuadrant.SCHEDULE -> R.string.quadrant_schedule_subtitle
                        EisenhowerQuadrant.DELEGATE -> R.string.quadrant_delegate_subtitle
                        EisenhowerQuadrant.ELIMINATE -> R.string.quadrant_eliminate_subtitle
                    }
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(8.dp))

            if (tasks.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        if (isTargeted) stringResource(R.string.quadrant_drop_here) else stringResource(R.string.quadrant_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(tasks, key = { it.id }) { task ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .dragAndDropSource {
                                    detectTapGestures(
                                        onTap = { onTaskClick(task) },
                                        onLongPress = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            startTransfer(
                                                DragAndDropTransferData(
                                                    clipData = ClipData.newPlainText(
                                                        "task_id",
                                                        task.id.toString()
                                                    )
                                                )
                                            )
                                        }
                                    )
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SpringCheckbox(
                                    checked = task.isCompleted,
                                    accentColor = priorityAccentColor(task.priority),
                                    onCheckedChange = { onToggleTask(task) },
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
