package com.calmtodo.app.data.scheduler

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.calmtodo.app.core.util.DateTimeUtils
import com.calmtodo.app.domain.repository.TaskRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class DailyReviewWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val taskRepository: TaskRepository,
    private val notificationHelper: NotificationHelper
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val isEvening = inputData.getBoolean(KEY_IS_EVENING, false)
        val now = System.currentTimeMillis()
        val tasks = taskRepository.getAllTasksSnapshot()

        val overdueCount = tasks.count {
            !it.isCompleted && DateTimeUtils.isOverdue(it.dueAtMillis, it.hasExplicitTime, now)
        }
        val dueTodayCount = tasks.count {
            !it.isCompleted && DateTimeUtils.isToday(it.dueAtMillis, now)
        }
        val completedTodayCount = tasks.count {
            it.isCompleted && it.completedAtMillis?.let { c -> DateTimeUtils.isToday(c, now) } == true
        }

        if (isEvening) {
            val body = when {
                overdueCount > 0 ->
                    "Completed $completedTodayCount today · $overdueCount task(s) ready to roll over."
                completedTodayCount > 0 ->
                    "Nice work — $completedTodayCount completed today and nothing overdue."
                else -> "Take a moment to review your day and plan tomorrow calmly."
            }
            notificationHelper.showDailyReviewNotification(
                notificationId = NotificationHelper.EVENING_REVIEW_ID,
                title = "Evening Review",
                body = body,
                openEveningReview = true
            )
        } else {
            val body = when {
                dueTodayCount == 0 && overdueCount == 0 ->
                    "Your day is clear. Set one calm priority."
                overdueCount > 0 ->
                    "$dueTodayCount due today · $overdueCount overdue to review."
                else -> "$dueTodayCount task(s) lined up for today."
            }
            notificationHelper.showDailyReviewNotification(
                notificationId = NotificationHelper.MORNING_BRIEFING_ID,
                title = "Morning Briefing",
                body = body,
                openEveningReview = false
            )
        }

        return Result.success()
    }

    companion object {
        const val KEY_IS_EVENING = "key_is_evening"
    }
}
