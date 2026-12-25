package com.calmtodo.app.data.scheduler

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DailyReviewScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val workManager: WorkManager get() = WorkManager.getInstance(context)

    fun syncSchedules(
        morningEnabled: Boolean,
        morningHour: Int,
        morningMinute: Int,
        eveningEnabled: Boolean,
        eveningHour: Int,
        eveningMinute: Int
    ) {
        if (morningEnabled) {
            scheduleReview(
                uniqueWorkName = WORK_MORNING_BRIEFING,
                isEvening = false,
                hour = morningHour,
                minute = morningMinute
            )
        } else {
            workManager.cancelUniqueWork(WORK_MORNING_BRIEFING)
        }

        if (eveningEnabled) {
            scheduleReview(
                uniqueWorkName = WORK_EVENING_REVIEW,
                isEvening = true,
                hour = eveningHour,
                minute = eveningMinute
            )
        } else {
            workManager.cancelUniqueWork(WORK_EVENING_REVIEW)
        }
    }

    private fun scheduleReview(
        uniqueWorkName: String,
        isEvening: Boolean,
        hour: Int,
        minute: Int
    ) {
        val delayMs = computeInitialDelayMillis(hour, minute)
        val request = PeriodicWorkRequestBuilder<DailyReviewWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(DailyReviewWorker.KEY_IS_EVENING to isEvening))
            .build()

        workManager.enqueueUniquePeriodicWork(
            uniqueWorkName,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    companion object {
        const val WORK_MORNING_BRIEFING = "daily_morning_briefing"
        const val WORK_EVENING_REVIEW = "daily_evening_review"

        fun computeInitialDelayMillis(
            targetHour: Int,
            targetMinute: Int,
            now: LocalDateTime = LocalDateTime.now()
        ): Long {
            val targetTime = LocalTime.of(
                targetHour.coerceIn(0, 23),
                targetMinute.coerceIn(0, 59)
            )
            var nextRun = now.toLocalDate().atTime(targetTime)
            if (!nextRun.isAfter(now)) {
                nextRun = nextRun.plusDays(1)
            }
            return Duration.between(now, nextRun).toMillis().coerceAtLeast(1_000L)
        }
    }
}
