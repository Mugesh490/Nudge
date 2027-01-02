package com.calmtodo.app.presentation.upcoming

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.calmtodo.app.R
import com.calmtodo.app.core.designsystem.SwipeableTaskRow
import com.calmtodo.app.core.designsystem.TaskCard
import com.calmtodo.app.core.util.DateTimeUtils
import com.calmtodo.app.domain.model.Task
import java.time.LocalDate

private data class UpcomingGroup(
    val title: String,
    val tasks: List<Task>
)

@Composable
fun UpcomingScreen(
    tasks: List<Task>,
    onToggleComplete: (Task) -> Unit,
    onToggleSubtask: (Long, Boolean) -> Unit,
    onTaskClick: (Task) -> Unit,
    onSwipeLeftAction: (Task) -> Unit,
    onStartPomodoro: (Task) -> Unit,
    onOpenSettings: () -> Unit = {},
    bottomContentPadding: Dp = 100.dp,
    modifier: Modifier = Modifier
) {
    val groups = remember(tasks) {
        val active = tasks.filter { !it.isCompleted }
        val today = LocalDate.now()
        val tomorrow = today.plusDays(1)
        val weekEnd = today.plusDays(7)

        val overdue = mutableListOf<Task>()
        val todayList = mutableListOf<Task>()
        val tomorrowList = mutableListOf<Task>()
        val thisWeek = mutableListOf<Task>()
        val later = mutableListOf<Task>()
        val someday = mutableListOf<Task>()

        active.sortedBy { it.dueAtMillis ?: Long.MAX_VALUE }.forEach { task ->
            val due = task.dueAtMillis
            if (due == null) {
                someday += task
            } else {
                val date = DateTimeUtils.toLocalDate(due)
                when {
                    date.isBefore(today) -> overdue += task
                    date == today -> todayList += task
                    date == tomorrow -> tomorrowList += task
                    !date.isAfter(weekEnd) -> thisWeek += task
                    else -> later += task
                }
            }
        }

        buildList {
            if (overdue.isNotEmpty()) add(UpcomingGroup("Overdue", overdue))
            if (todayList.isNotEmpty()) add(UpcomingGroup("Today", todayList))
            if (tomorrowList.isNotEmpty()) add(UpcomingGroup("Tomorrow", tomorrowList))
            if (thisWeek.isNotEmpty()) add(UpcomingGroup("Next 7 Days", thisWeek))
            if (later.isNotEmpty()) add(UpcomingGroup("Later", later))
            if (someday.isNotEmpty()) add(UpcomingGroup("No Date", someday))
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.upcoming_title), style = MaterialTheme.typography.displaySmall)
                Text(
                    stringResource(R.string.upcoming_subtitle),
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

        if (groups.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = bottomContentPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    stringResource(R.string.upcoming_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomContentPadding),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                groups.forEach { group ->
                    item(key = "hdr_${group.title}") {
                        Text(
                            text = "${group.title} · ${group.tasks.size}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (group.title == "Overdue") MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 4.dp, top = 8.dp, bottom = 2.dp)
                        )
                    }
                    items(group.tasks, key = { it.id }) { task ->
                        SwipeableTaskRow(
                            onSwipeComplete = { onToggleComplete(task) },
                            onSwipeLeftAction = { onSwipeLeftAction(task) }
                        ) {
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
