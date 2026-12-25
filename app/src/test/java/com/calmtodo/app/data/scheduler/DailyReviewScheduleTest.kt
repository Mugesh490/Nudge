package com.calmtodo.app.data.scheduler

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.LocalDateTime

class DailyReviewScheduleTest {

    @Test
    fun `schedules same day when target time is still ahead`() {
        val now = LocalDateTime.of(2026, 12, 25, 7, 30)
        val delayMs = DailyReviewScheduler.computeInitialDelayMillis(8, 0, now)
        assertEquals(Duration.ofMinutes(30).toMillis(), delayMs)
    }

    @Test
    fun `schedules next day when target time has already passed`() {
        val now = LocalDateTime.of(2026, 12, 25, 22, 0)
        val delayMs = DailyReviewScheduler.computeInitialDelayMillis(21, 0, now)
        assertEquals(Duration.ofHours(23).toMillis(), delayMs)
    }

    @Test
    fun `schedules next day when target time equals current time`() {
        val now = LocalDateTime.of(2026, 12, 25, 8, 0)
        val delayMs = DailyReviewScheduler.computeInitialDelayMillis(8, 0, now)
        assertEquals(Duration.ofHours(24).toMillis(), delayMs)
    }
}
