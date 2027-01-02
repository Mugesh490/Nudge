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

    @Test
    fun `parses day after tomorrow before tomorrow`() {
        val result = NaturalLanguageTaskParser.parse(
            input = "bill at 9 am day after tomorrow",
            referenceDateTime = ref,
            zoneId = zone
        )
        assertEquals("bill", result.title)
        assertTrue(result.hasExplicitTime)
        val dt = Instant.ofEpochMilli(result.dueAtMillis!!).atZone(zone).toLocalDateTime()
        assertEquals(LocalDateTime.of(2026, 12, 27, 9, 0), dt)
    }

    @Test
    fun `parses overmorrow in N days next week and tamil day after tomorrow`() {
        val overmorrow = NaturalLanguageTaskParser.parse(
            input = "Doctor visit overmorrow at 11am",
            referenceDateTime = ref,
            zoneId = zone
        )
        assertEquals("Doctor visit", overmorrow.title)
        assertEquals(
            LocalDateTime.of(2026, 12, 27, 11, 0),
            Instant.ofEpochMilli(overmorrow.dueAtMillis!!).atZone(zone).toLocalDateTime()
        )

        val inDays = NaturalLanguageTaskParser.parse(
            input = "Water plants in 4 days",
            referenceDateTime = ref,
            zoneId = zone
        )
        assertEquals("Water plants", inDays.title)
        assertEquals(
            LocalDateTime.of(2026, 12, 29, 9, 0),
            Instant.ofEpochMilli(inDays.dueAtMillis!!).atZone(zone).toLocalDateTime()
        )

        val nextWeek = NaturalLanguageTaskParser.parse(
            input = "Review budget next week",
            referenceDateTime = ref,
            zoneId = zone
        )
        assertEquals("Review budget", nextWeek.title)
        assertEquals(
            LocalDateTime.of(2027, 1, 1, 9, 0),
            Instant.ofEpochMilli(nextWeek.dueAtMillis!!).atZone(zone).toLocalDateTime()
        )

        val tamil = NaturalLanguageTaskParser.parse(
            input = "மின் கட்டணம் நாளை மறுநாள் at 9am",
            referenceDateTime = ref,
            zoneId = zone
        )
        assertEquals("மின் கட்டணம்", tamil.title)
        assertTrue(tamil.hasExplicitTime)
        assertEquals(
            LocalDateTime.of(2026, 12, 27, 9, 0),
            Instant.ofEpochMilli(tamil.dueAtMillis!!).atZone(zone).toLocalDateTime()
        )
    }

    @Test
    fun `parses explicit day-first date with on prefix and ordinal`() {
        val result = NaturalLanguageTaskParser.parse(
            input = "bill at 9 am on 2nd january",
            referenceDateTime = ref,
            zoneId = zone
        )
        assertEquals("bill", result.title)
        assertTrue(result.hasExplicitTime)
        val dt = Instant.ofEpochMilli(result.dueAtMillis!!).atZone(zone).toLocalDateTime()
        assertEquals(LocalDateTime.of(2027, 1, 2, 9, 0), dt)
    }

    @Test
    fun `parses explicit month-first date with time`() {
        val result = NaturalLanguageTaskParser.parse(
            input = "pay bill Jan 15 at 6pm",
            referenceDateTime = ref,
            zoneId = zone
        )
        assertEquals("pay bill", result.title)
        assertTrue(result.hasExplicitTime)
        val dt = Instant.ofEpochMilli(result.dueAtMillis!!).atZone(zone).toLocalDateTime()
        assertEquals(LocalDateTime.of(2027, 1, 15, 18, 0), dt)
    }

    @Test
    fun `parses short day-first and numeric DD MM dates`() {
        val shortDayMonth = NaturalLanguageTaskParser.parse(
            input = "Dentist 2 Jan at 10:30",
            referenceDateTime = ref,
            zoneId = zone
        )
        assertEquals("Dentist", shortDayMonth.title)
        assertEquals(
            LocalDateTime.of(2027, 1, 2, 10, 30),
            Instant.ofEpochMilli(shortDayMonth.dueAtMillis!!).atZone(zone).toLocalDateTime()
        )

        val monthFirstOrdinal = NaturalLanguageTaskParser.parse(
            input = "Pay rent on Jan 2nd",
            referenceDateTime = ref,
            zoneId = zone
        )
        assertEquals("Pay rent", monthFirstOrdinal.title)
        assertEquals(
            LocalDateTime.of(2027, 1, 2, 9, 0),
            Instant.ofEpochMilli(monthFirstOrdinal.dueAtMillis!!).atZone(zone).toLocalDateTime()
        )

        val slashDate = NaturalLanguageTaskParser.parse(
            input = "Call bank on 02/01 at 11am",
            referenceDateTime = ref,
            zoneId = zone
        )
        assertEquals("Call bank", slashDate.title)
        assertEquals(
            LocalDateTime.of(2027, 1, 2, 11, 0),
            Instant.ofEpochMilli(slashDate.dueAtMillis!!).atZone(zone).toLocalDateTime()
        )

        val dashDate = NaturalLanguageTaskParser.parse(
            input = "Submit form 2-1",
            referenceDateTime = ref,
            zoneId = zone
        )
        assertEquals("Submit form", dashDate.title)
        assertEquals(
            LocalDateTime.of(2027, 1, 2, 9, 0),
            Instant.ofEpochMilli(dashDate.dueAtMillis!!).atZone(zone).toLocalDateTime()
        )
    }

    @Test
    fun `rolls explicit past date to next year on Dec 31`() {
        val dec31 = LocalDateTime.of(2026, 12, 31, 14, 0)
        val result = NaturalLanguageTaskParser.parse(
            input = "bill at 9 am on 2nd January",
            referenceDateTime = dec31,
            zoneId = zone
        )
        assertEquals("bill", result.title)
        val dt = Instant.ofEpochMilli(result.dueAtMillis!!).atZone(zone).toLocalDateTime()
        assertEquals(LocalDateTime.of(2027, 1, 2, 9, 0), dt)

        val numericRollover = NaturalLanguageTaskParser.parse(
            input = "Insurance 02/01",
            referenceDateTime = dec31,
            zoneId = zone
        )
        assertEquals("Insurance", numericRollover.title)
        val numericDt = Instant.ofEpochMilli(numericRollover.dueAtMillis!!).atZone(zone).toLocalDateTime()
        assertEquals(LocalDateTime.of(2027, 1, 2, 9, 0), numericDt)
    }

    @Test
    fun `keeps existing weekday parsing and ignores invalid numeric dates`() {
        val weekday = NaturalLanguageTaskParser.parse(
            input = "Sync on monday at 9am",
            referenceDateTime = ref, // Friday 2026-12-25
            zoneId = zone
        )
        assertEquals("Sync", weekday.title)
        assertEquals(
            LocalDateTime.of(2026, 12, 28, 9, 0),
            Instant.ofEpochMilli(weekday.dueAtMillis!!).atZone(zone).toLocalDateTime()
        )

        val invalidNumeric = NaturalLanguageTaskParser.parse(
            input = "Check ratio 15/13",
            referenceDateTime = ref,
            zoneId = zone
        )
        assertEquals("Check ratio 15/13", invalidNumeric.title)
        assertNull(invalidNumeric.dueAtMillis)
    }

    @Test
    fun `parses every Wednesday at 8am on a Saturday to next Wednesday`() {
        // Saturday, 2027-01-02 10:00 UTC
        val saturday = LocalDateTime.of(2027, 1, 2, 10, 0)
        val result = NaturalLanguageTaskParser.parse(
            input = "Trash pickup every Wednesday at 8am",
            referenceDateTime = saturday,
            zoneId = zone
        )
        assertEquals("Trash pickup", result.title)
        assertTrue(result.hasExplicitTime)
        assertEquals(RepeatType.WEEKLY, result.repeatRule?.type)
        assertEquals(setOf(java.time.DayOfWeek.WEDNESDAY.value), result.repeatRule?.daysOfWeek)
        val dt = Instant.ofEpochMilli(result.dueAtMillis!!).atZone(zone).toLocalDateTime()
        assertEquals(LocalDateTime.of(2027, 1, 6, 8, 0), dt)

        // On Wednesday before 8am -> uses today
        val wedMorning = LocalDateTime.of(2027, 1, 6, 7, 0)
        val sameDay = NaturalLanguageTaskParser.parse(
            input = "Trash pickup every Wednesday at 8am",
            referenceDateTime = wedMorning,
            zoneId = zone
        )
        val sameDayDt = Instant.ofEpochMilli(sameDay.dueAtMillis!!).atZone(zone).toLocalDateTime()
        assertEquals(LocalDateTime.of(2027, 1, 6, 8, 0), sameDayDt)

        // Tamil recurring weekday on Saturday -> next Wednesday
        val tamil = NaturalLanguageTaskParser.parse(
            input = "கூட்டம் ஒவ்வொரு புதன்கிழமை at 8am",
            referenceDateTime = saturday,
            zoneId = zone
        )
        assertEquals("கூட்டம்", tamil.title)
        assertEquals(RepeatType.WEEKLY, tamil.repeatRule?.type)
        assertEquals(setOf(java.time.DayOfWeek.WEDNESDAY.value), tamil.repeatRule?.daysOfWeek)
        val tamilDt = Instant.ofEpochMilli(tamil.dueAtMillis!!).atZone(zone).toLocalDateTime()
        assertEquals(LocalDateTime.of(2027, 1, 6, 8, 0), tamilDt)
    }
}
