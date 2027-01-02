package com.calmtodo.app.presentation.pomodoro

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.calmtodo.app.R
import com.calmtodo.app.domain.model.PomodoroMode
import com.calmtodo.app.domain.model.Task
import com.calmtodo.app.domain.pomodoro.PomodoroTimerState
import java.util.Locale

@Composable
fun FocusFlipClockScreen(
    state: PomodoroTimerState,
    activeTasks: List<Task>,
    todayFocusSessions: Int,
    todayFocusMinutes: Int,
    isDarkTheme: Boolean,
    isDeskMode: Boolean,
    onToggleDeskMode: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectMode: (PomodoroMode) -> Unit,
    onAttachTask: (Task?) -> Unit,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onComplete: () -> Unit,
    bottomContentPadding: Dp = 106.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showTaskPicker by remember { mutableStateOf(false) }

    BackHandler(enabled = isDeskMode) {
        onToggleDeskMode()
    }

    DisposableEffect(context, isDeskMode, state.isRunning) {
        val window = (context as? Activity)?.window
        val keepOn = isDeskMode && state.isRunning
        if (keepOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (keepOn) {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    val tileColor = if (isDarkTheme) Color(0xFF0F0F12) else Color(0xFFFFFFFF)
    val tileBorderColor = if (isDarkTheme) Color(0xFF222228) else Color(0xFFE5E5EA)
    val splitLineColor = if (isDarkTheme) Color(0xE6000000) else Color(0xFFE5E5EA)
    val digitColor = if (isDarkTheme) Color(0xFFF5F5F7) else Color(0xFF111113)
    val currentRemainingSeconds by rememberUpdatedState(state.remainingSeconds)
    val remainingSecondsProvider = remember { { currentRemainingSeconds } }

    if (isDeskMode) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                if (!state.taskTitle.isNullOrBlank()) {
                    Text(
                        text = state.taskTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                }
                IconButton(
                    onClick = onToggleDeskMode,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FullscreenExit,
                        contentDescription = stringResource(R.string.focus_exit_desk_mode),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val isLandscape = maxWidth > maxHeight
                val gap = if (isLandscape) 20.dp else 14.dp
                val maxTileW = ((maxWidth - gap) / 2f).coerceAtLeast(100.dp)
                val maxTileH = (if (isLandscape) maxHeight * 0.90f else maxHeight * 0.72f).coerceAtLeast(110.dp)
                val tileHeight = minOf(maxTileH, maxTileW * 1.12f)
                val tileWidth = minOf(maxTileW, tileHeight * 1.02f)

                FlipClockPair(
                    remainingSecondsProvider = remainingSecondsProvider,
                    tileWidth = tileWidth,
                    tileHeight = tileHeight,
                    gap = gap,
                    cornerRadius = 28.dp,
                    tileColor = tileColor,
                    borderColor = tileBorderColor,
                    splitLineColor = splitLineColor,
                    digitColor = digitColor
                )
            }

            Row(
                modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    IconButton(
                        onClick = onReset,
                        enabled = state.hasStarted || state.isRunning,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.focus_reset),
                            tint = if (state.hasStarted || state.isRunning) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            }
                        )
                    }
                }

                Button(
                    onClick = { if (state.isRunning) onPause() else onStartOrResume() },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(
                        imageVector = if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (state.isRunning) R.string.focus_pause else R.string.focus_start
                        ),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    IconButton(
                        onClick = onComplete,
                        enabled = state.hasStarted,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = stringResource(R.string.focus_complete),
                            tint = if (state.hasStarted) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            }
                        )
                    }
                }
            }
        }
    } else {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = bottomContentPadding)
        ) {
            val isLandscape = maxWidth > maxHeight
            val statusText = stringResource(
                when {
                    state.isRunning -> R.string.pomodoro_in_progress
                    state.hasStarted -> R.string.pomodoro_paused
                    else -> R.string.pomodoro_ready
                }
            )

            if (isLandscape) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = stringResource(R.string.nav_focus),
                                style = MaterialTheme.typography.headlineMedium
                            )
                            Text(
                                text = stringResource(R.string.pomodoro_stats, todayFocusSessions, todayFocusMinutes),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onToggleDeskMode, modifier = Modifier.size(40.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.Fullscreen,
                                    contentDescription = stringResource(R.string.focus_desk_mode),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = onOpenSettings, modifier = Modifier.size(40.dp)) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = stringResource(R.string.nav_settings),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        val columnGap = 20.dp
                        val tileGap = 10.dp
                        val leftColumnWidth = (maxWidth - columnGap) * 0.52f
                        val maxTileWidth = ((leftColumnWidth - tileGap) / 2f).coerceAtLeast(60.dp)
                        val rawTileHeight = (maxHeight * 0.88f).coerceAtLeast(110.dp)
                        val tileHeight = minOf(rawTileHeight, maxTileWidth * 1.18f).coerceAtLeast(110.dp)
                        val tileWidth = minOf(maxTileWidth, tileHeight * 0.96f)

                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(columnGap)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(0.52f)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.Center
                            ) {
                                FlipClockPair(
                                    remainingSecondsProvider = remainingSecondsProvider,
                                    tileWidth = tileWidth,
                                    tileHeight = tileHeight,
                                    gap = tileGap,
                                    cornerRadius = 22.dp,
                                    tileColor = tileColor,
                                    borderColor = tileBorderColor,
                                    splitLineColor = splitLineColor,
                                    digitColor = digitColor
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .weight(0.48f)
                                    .fillMaxHeight(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
                            ) {
                                ModePillSelector(
                                    selectedMode = state.mode,
                                    onSelectMode = onSelectMode
                                )

                                TaskLinkChip(
                                    taskTitle = state.taskTitle,
                                    onClick = { showTaskPicker = true },
                                    onClear = { onAttachTask(null) }
                                )

                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                    ) {
                                        IconButton(
                                            onClick = onReset,
                                            enabled = state.hasStarted || state.isRunning,
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = stringResource(R.string.focus_reset),
                                                tint = if (state.hasStarted || state.isRunning) {
                                                    MaterialTheme.colorScheme.onSurface
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                                }
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = { if (state.isRunning) onPause() else onStartOrResume() },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier.height(46.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(
                                                if (state.isRunning) R.string.focus_pause else R.string.focus_start
                                            ),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                    }

                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                    ) {
                                        IconButton(
                                            onClick = onComplete,
                                            enabled = state.hasStarted,
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = stringResource(R.string.focus_complete),
                                                tint = if (state.hasStarted) {
                                                    MaterialTheme.colorScheme.onSurface
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.nav_focus),
                                style = MaterialTheme.typography.displaySmall
                            )
                            Text(
                                text = stringResource(R.string.pomodoro_stats, todayFocusSessions, todayFocusMinutes),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onToggleDeskMode) {
                                Icon(
                                    imageVector = Icons.Rounded.Fullscreen,
                                    contentDescription = stringResource(R.string.focus_desk_mode),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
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

                    Spacer(Modifier.height(18.dp))

                    ModePillSelector(
                        selectedMode = state.mode,
                        onSelectMode = onSelectMode
                    )

                    Spacer(Modifier.height(14.dp))

                    TaskLinkChip(
                        taskTitle = state.taskTitle,
                        onClick = { showTaskPicker = true },
                        onClear = { onAttachTask(null) }
                    )

                    Spacer(Modifier.weight(1f))

                    BoxWithConstraints(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        val gap = 12.dp
                        val tileWidth = ((maxWidth - gap) / 2f).coerceAtMost(178.dp)
                        val tileHeight = (tileWidth * 1.16f).coerceAtMost(212.dp)

                        FlipClockPair(
                            remainingSecondsProvider = remainingSecondsProvider,
                            tileWidth = tileWidth,
                            tileHeight = tileHeight,
                            gap = gap,
                            cornerRadius = 24.dp,
                            tileColor = tileColor,
                            borderColor = tileBorderColor,
                            splitLineColor = splitLineColor,
                            digitColor = digitColor
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.weight(1f))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            IconButton(
                                onClick = onReset,
                                enabled = state.hasStarted || state.isRunning,
                                modifier = Modifier.size(52.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.focus_reset),
                                    tint = if (state.hasStarted || state.isRunning) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                    }
                                )
                            }
                        }

                        Button(
                            onClick = { if (state.isRunning) onPause() else onStartOrResume() },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.height(54.dp)
                        ) {
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    if (state.isRunning) R.string.focus_pause else R.string.focus_start
                                ),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Spacer(Modifier.width(8.dp))
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            IconButton(
                                onClick = onComplete,
                                enabled = state.hasStarted,
                                modifier = Modifier.size(52.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = stringResource(R.string.focus_complete),
                                    tint = if (state.hasStarted) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                    }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }

    if (showTaskPicker) {
        AlertDialog(
            onDismissRequest = { showTaskPicker = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = stringResource(R.string.focus_choose_task),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (state.taskId == null) {
                            MaterialTheme.colorScheme.surfaceVariant
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onAttachTask(null)
                                showTaskPicker = false
                            }
                    ) {
                        Text(
                            text = stringResource(R.string.focus_standalone),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }

                    if (activeTasks.isEmpty()) {
                        Text(
                            text = stringResource(R.string.focus_no_active_tasks),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 280.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(activeTasks, key = { it.id }) { task ->
                                val selected = state.taskId == task.id
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            onAttachTask(task)
                                            showTaskPicker = false
                                        }
                                ) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTaskPicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun ModePillSelector(
    selectedMode: PomodoroMode,
    onSelectMode: (PomodoroMode) -> Unit
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            PomodoroMode.entries.forEach { mode ->
                val selected = selectedMode == mode
                val bg by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    animationSpec = tween(180),
                    label = "mode_pill_bg"
                )
                val fg by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(180),
                    label = "mode_pill_fg"
                )
                val labelRes = when (mode) {
                    PomodoroMode.FOCUS -> R.string.pomodoro_mode_focus
                    PomodoroMode.SHORT_BREAK -> R.string.pomodoro_mode_short
                    PomodoroMode.LONG_BREAK -> R.string.pomodoro_mode_long
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(CircleShape)
                        .background(bg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelectMode(mode) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = fg,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskLinkChip(
    taskTitle: String?,
    onClick: () -> Unit,
    onClear: () -> Unit
) {
    val hasTask = !taskTitle.isNullOrBlank()
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (hasTask) Icons.Rounded.Link else Icons.Rounded.Add,
                contentDescription = null,
                tint = if (hasTask) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (hasTask) taskTitle!! else stringResource(R.string.focus_link_task),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = if (hasTask) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (hasTask) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.focus_unlink_task),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClear)
                )
            }
        }
    }
}

@Composable
private fun FlipClockPair(
    remainingSecondsProvider: () -> Int,
    tileWidth: Dp,
    tileHeight: Dp,
    gap: Dp,
    cornerRadius: Dp,
    tileColor: Color,
    borderColor: Color,
    splitLineColor: Color,
    digitColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(gap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FlipClockSlot(
            valueProvider = { (remainingSecondsProvider() / 60).coerceIn(0, 999) },
            width = tileWidth,
            height = tileHeight,
            cornerRadius = cornerRadius,
            tileColor = tileColor,
            borderColor = borderColor,
            splitLineColor = splitLineColor,
            digitColor = digitColor
        )
        FlipClockSlot(
            valueProvider = { (remainingSecondsProvider() % 60).coerceIn(0, 59) },
            width = tileWidth,
            height = tileHeight,
            cornerRadius = cornerRadius,
            tileColor = tileColor,
            borderColor = borderColor,
            splitLineColor = splitLineColor,
            digitColor = digitColor
        )
    }
}

@Composable
private fun FlipClockSlot(
    valueProvider: () -> Int,
    width: Dp,
    height: Dp,
    cornerRadius: Dp,
    tileColor: Color,
    borderColor: Color,
    splitLineColor: Color,
    digitColor: Color
) {
    val value by remember(valueProvider) { derivedStateOf { valueProvider() } }
    FlipClockTile(
        value = value,
        width = width,
        height = height,
        cornerRadius = cornerRadius,
        tileColor = tileColor,
        borderColor = borderColor,
        splitLineColor = splitLineColor,
        digitColor = digitColor
    )
}

@Composable
private fun FlipClockTile(
    value: Int,
    width: Dp,
    height: Dp,
    cornerRadius: Dp,
    tileColor: Color,
    borderColor: Color,
    splitLineColor: Color,
    digitColor: Color
) {
    val density = LocalDensity.current
    val shape = RoundedCornerShape(cornerRadius)
    val fontSize = with(density) { (minOf(width * 0.92f, height) * 0.70f).toSp() }
    val digitStyle = remember(fontSize, digitColor) {
        TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            lineHeight = fontSize,
            color = digitColor,
            fontFeatureSettings = "tnum",
            platformStyle = PlatformTextStyle(includeFontPadding = false)
        )
    }

    var previousValue by remember { mutableStateOf(value) }
    var animatingTarget by remember { mutableStateOf(value) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(value) {
        if (value != previousValue) {
            progress.snapTo(0f)
            animatingTarget = value
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
            )
            previousValue = value
        } else {
            animatingTarget = value
            progress.snapTo(1f)
        }
    }

    val targetText = remember(value) { String.format(Locale.US, "%02d", value) }
    val previousText = remember(previousValue) { String.format(Locale.US, "%02d", previousValue) }

    Box(
        modifier = Modifier
            .size(width = width, height = height)
            .clip(shape)
            .background(tileColor)
            .border(1.dp, borderColor, shape)
    ) {
        FlipHalfLayer(
            text = targetText,
            style = digitStyle,
            fullWidth = width,
            fullHeight = height,
            isTop = true,
            tileColor = tileColor,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.5f)
        )

        FlipHalfLayer(
            text = previousText,
            style = digitStyle,
            fullWidth = width,
            fullHeight = height,
            isTop = false,
            tileColor = tileColor,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.5f)
        )

        FlipHalfLayer(
            text = previousText,
            style = digitStyle,
            fullWidth = width,
            fullHeight = height,
            isTop = true,
            tileColor = tileColor,
            scrimAlphaProvider = {
                val p = if (animatingTarget != value) 0f else progress.value
                if (p < 0.5f) (p * 0.45f).coerceIn(0f, 0.24f) else 0f
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.5f)
                .graphicsLayer {
                    val p = if (animatingTarget != value) 0f else progress.value
                    alpha = if (p < 0.5f) 1f else 0f
                    rotationX = -180f * p
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    cameraDistance = 12f * density.density
                }
        )

        FlipHalfLayer(
            text = targetText,
            style = digitStyle,
            fullWidth = width,
            fullHeight = height,
            isTop = false,
            tileColor = tileColor,
            scrimAlphaProvider = {
                val p = if (animatingTarget != value) 0f else progress.value
                if (p >= 0.5f) ((1f - p) * 0.36f).coerceIn(0f, 0.18f) else 0f
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.5f)
                .graphicsLayer {
                    val p = if (animatingTarget != value) 0f else progress.value
                    alpha = if (p >= 0.5f) 1f else 0f
                    rotationX = 180f * (1f - p)
                    transformOrigin = TransformOrigin(0.5f, 0f)
                    cameraDistance = 12f * density.density
                }
        )

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(1.5.dp)
                .background(splitLineColor)
        )
    }
}

@Composable
private fun FlipHalfLayer(
    text: String,
    style: TextStyle,
    fullWidth: Dp,
    fullHeight: Dp,
    isTop: Boolean,
    tileColor: Color,
    scrimAlphaProvider: (() -> Float)? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clipToBounds()
            .background(tileColor)
            .then(
                if (scrimAlphaProvider != null) {
                    Modifier.drawWithContent {
                        drawContent()
                        val shadeAlpha = scrimAlphaProvider()
                        if (shadeAlpha > 0f) {
                            drawRect(Color.Black.copy(alpha = shadeAlpha))
                        }
                    }
                } else {
                    Modifier
                }
            ),
        contentAlignment = if (isTop) Alignment.TopCenter else Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .requiredSize(width = fullWidth, height = fullHeight)
                .offset(y = if (isTop) fullHeight / 4 else -fullHeight / 4),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = style,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
