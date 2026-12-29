package com.calmtodo.app.core.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateTimeUtils {
    private val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
    private val shortDateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())
    private val fullDateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())

    fun toLocalDateTime(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): LocalDateTime =
        Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDateTime()

    fun toLocalDate(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()

    fun toMillis(dateTime: LocalDateTime, zoneId: ZoneId = ZoneId.systemDefault()): Long =
        dateTime.atZone(zoneId).toInstant().toEpochMilli()

    fun startOfDayMillis(date: LocalDate, zoneId: ZoneId = ZoneId.systemDefault()): Long =
        date.atStartOfDay(zoneId).toInstant().toEpochMilli()

    fun defaultDateMillis(date: LocalDate, zoneId: ZoneId = ZoneId.systemDefault()): Long =
        LocalDateTime.of(date, LocalTime.of(9, 0)).atZone(zoneId).toInstant().toEpochMilli()

    fun isOverdue(dueAtMillis: Long?, hasExplicitTime: Boolean, nowMillis: Long = System.currentTimeMillis(), zoneId: ZoneId = ZoneId.systemDefault()): Boolean {
        if (dueAtMillis == null) return false
        return if (hasExplicitTime) {
            dueAtMillis < nowMillis
        } else {
            val dueDate = toLocalDate(dueAtMillis, zoneId)
            val today = toLocalDate(nowMillis, zoneId)
            dueDate.isBefore(today)
        }
    }

    fun isToday(dueAtMillis: Long?, nowMillis: Long = System.currentTimeMillis(), zoneId: ZoneId = ZoneId.systemDefault()): Boolean {
        if (dueAtMillis == null) return false
        return toLocalDate(dueAtMillis, zoneId) == toLocalDate(nowMillis, zoneId)
    }

    fun formatDueLabel(
        dueAtMillis: Long?,
        hasExplicitTime: Boolean,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        todayLabel: String = "Today",
        tomorrowLabel: String = "Tomorrow",
        yesterdayLabel: String = "Yesterday"
    ): String {
        if (dueAtMillis == null) return ""
        val dateTime = toLocalDateTime(dueAtMillis, zoneId)
        val date = dateTime.toLocalDate()
        val today = toLocalDate(nowMillis, zoneId)

        val datePart = when {
            date == today -> todayLabel
            date == today.plusDays(1) -> tomorrowLabel
            date == today.minusDays(1) -> yesterdayLabel
            date.year == today.year -> date.format(shortDateFormatter)
            else -> date.format(fullDateFormatter)
        }
        return if (hasExplicitTime) {
            "$datePart · ${dateTime.toLocalTime().format(timeFormatter)}"
        } else {
            datePart
        }
    }

    fun formatTime(hour: Int, minute: Int): String =
        LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59)).format(timeFormatter)

    fun formatCountdown(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}
