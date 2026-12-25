package com.calmtodo.app.domain.parser

import com.calmtodo.app.domain.model.AlertMode
import com.calmtodo.app.domain.model.EisenhowerQuadrant
import com.calmtodo.app.domain.model.RepeatType
import com.calmtodo.app.domain.model.TaskPriority
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class NaturalLanguageTaskParserTest {

    private val zone = ZoneId.of("UTC")
    // Friday, 2026-12-25 10:00 UTC
    private val ref = LocalDateTime.of(2026, 12, 25, 10, 0)

    @Test
    fun `parses prompt example with tomorrow time and alarm`() {
        val result = NaturalLanguageTaskParser.parse(
            input = "Pay bill tomorrow at 9am !alarm",
            referenceDateTime = ref,
            zoneId = zone
        )
        assertEquals("Pay bill", result.title)
        assertEquals(AlertMode.ALARM, result.alertMode)
        assertTrue(result.hasExplicitTime)
        assertNotNull(result.dueAtMillis)
        val dt = Instant.ofEpochMilli(result.dueAtMillis!!).atZone(zone).toLocalDateTime()
        assertEquals(LocalDateTime.of(2026, 12, 26, 9, 0), dt)
    }

    @Test
    fun `parses priority repeat rule and explicit 24h time`() {
        val result = NaturalLanguageTaskParser.parse(
            input = "Standup meeting weekdays 14:30 !high !notify",
            referenceDateTime = ref,
            zoneId = zone
        )
        assertEquals("Standup meeting", result.title)
        assertEquals(TaskPriority.HIGH, result.priority)
        assertEquals(EisenhowerQuadrant.DO_FIRST, result.quadrant)
        assertEquals(AlertMode.NOTIFICATION, result.alertMode)
        assertEquals(RepeatType.WEEKDAYS, result.repeatRule?.type)
        val dt = Instant.ofEpochMilli(result.dueAtMillis!!).atZone(zone).toLocalDateTime()
        assertEquals(14, dt.hour)
        assertEquals(30, dt.minute)
    }

    @Test
    fun `parses days after completion recurrence`() {
        val result = NaturalLanguageTaskParser.parse(
            input = "Change water filter every 30 days after completion",
            referenceDateTime = ref,
            zoneId = zone
        )
        assertEquals("Change water filter", result.title)
        assertEquals(RepeatType.DAYS_AFTER_COMPLETION, result.repeatRule?.type)
        assertEquals(30, result.repeatRule?.interval)
    }

    @Test
    fun `parses last day of month recurrence`() {
        val result = NaturalLanguageTaskParser.parse(
            input = "Submit expense report last day of month !p1",
            referenceDateTime = ref,
            zoneId = zone
        )
        assertEquals("Submit expense report", result.title)
        assertEquals(RepeatType.LAST_DAY_OF_MONTH, result.repeatRule?.type)
        assertEquals(TaskPriority.URGENT, result.priority)
        val dt = Instant.ofEpochMilli(result.dueAtMillis!!).atZone(zone).toLocalDate()
        assertEquals(31, dt.dayOfMonth)
    }

    @Test
    fun `parses plain task with no metadata`() {
        val result = NaturalLanguageTaskParser.parse(
            input = "Read Clean Architecture chapter 4",
            referenceDateTime = ref,
            zoneId = zone
        )
        assertEquals("Read Clean Architecture chapter 4", result.title)
        assertNull(result.dueAtMillis)
        assertFalse(result.hasExplicitTime)
        assertNull(result.priority)
        assertNull(result.alertMode)
        assertNull(result.repeatRule)
    }

    @Test
    fun `parses month and day in next year if already passed`() {
        val result = NaturalLanguageTaskParser.parse(
            input = "Renew passport Jan 10",
            referenceDateTime = ref,
            zoneId = zone
        )
        assertEquals("Renew passport", result.title)
        val dt = Instant.ofEpochMilli(result.dueAtMillis!!).atZone(zone).toLocalDate()
        assertEquals(2027, dt.year)
        assertEquals(1, dt.monthValue)
        assertEquals(10, dt.dayOfMonth)
    }
}
