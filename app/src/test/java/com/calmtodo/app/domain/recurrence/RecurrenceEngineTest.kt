package com.calmtodo.app.domain.recurrence

import com.calmtodo.app.domain.model.RepeatRule
import com.calmtodo.app.domain.model.RepeatType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class RecurrenceEngineTest {

    private val zone = ZoneId.of("UTC")

    private fun millis(y: Int, m: Int, d: Int, h: Int = 9, min: Int = 0): Long =
        LocalDateTime.of(y, m, d, h, min).atZone(zone).toInstant().toEpochMilli()

    private fun dateOf(ms: Long): LocalDate =
        Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()

    @Test
    fun `daily advances by interval`() {
        val next = RecurrenceEngine.nextOccurrenceMillis(
            rule = RepeatRule(type = RepeatType.DAILY, interval = 2),
            dueAtMillis = millis(2026, 12, 25, 9, 0),
            completedAtMillis = millis(2026, 12, 25, 11, 0),
            zoneId = zone
        )
        assertEquals(LocalDate.of(2026, 12, 27), dateOf(next))
    }

    @Test
    fun `weekdays skips weekend from friday to monday`() {
        // 2026-12-25 is Friday
        val next = RecurrenceEngine.nextOccurrenceMillis(
            rule = RepeatRule(type = RepeatType.WEEKDAYS),
            dueAtMillis = millis(2026, 12, 25, 8, 30),
            completedAtMillis = millis(2026, 12, 25, 9, 0),
            zoneId = zone
        )
        assertEquals(LocalDate.of(2026, 12, 28), dateOf(next))
    }

    @Test
    fun `monthly clamps 31st to February end`() {
        val next = RecurrenceEngine.nextOccurrenceMillis(
            rule = RepeatRule(type = RepeatType.MONTHLY, dayOfMonth = 31),
            dueAtMillis = millis(2027, 1, 31, 9, 0),
            completedAtMillis = millis(2027, 1, 31, 10, 0),
            zoneId = zone
        )
        assertEquals(LocalDate.of(2027, 2, 28), dateOf(next))
    }

    @Test
    fun `last day of month handles leap year february`() {
        val next = RecurrenceEngine.nextOccurrenceMillis(
            rule = RepeatRule(type = RepeatType.LAST_DAY_OF_MONTH),
            dueAtMillis = millis(2028, 1, 31, 9, 0),
            completedAtMillis = millis(2028, 1, 31, 10, 0),
            zoneId = zone
        )
        assertEquals(LocalDate.of(2028, 2, 29), dateOf(next))
    }

    @Test
    fun `days after completion anchors to completion date not due date`() {
        val next = RecurrenceEngine.nextOccurrenceMillis(
            rule = RepeatRule(type = RepeatType.DAYS_AFTER_COMPLETION, interval = 5),
            dueAtMillis = millis(2026, 12, 10, 9, 0),
            completedAtMillis = millis(2026, 12, 20, 14, 0),
            zoneId = zone
        )
        assertEquals(LocalDate.of(2026, 12, 25), dateOf(next))
    }

    @Test
    fun `weekly picks next matching day in same week`() {
        // 2026-12-21 is Monday; Wed=3, Fri=5
        val next = RecurrenceEngine.nextOccurrenceMillis(
            rule = RepeatRule(type = RepeatType.WEEKLY, interval = 1, daysOfWeek = setOf(1, 3, 5)),
            dueAtMillis = millis(2026, 12, 21, 9, 0),
            completedAtMillis = millis(2026, 12, 21, 9, 30),
            zoneId = zone
        )
        assertEquals(LocalDate.of(2026, 12, 23), dateOf(next))
    }
}
