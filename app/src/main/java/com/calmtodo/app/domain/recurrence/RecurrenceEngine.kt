package com.calmtodo.app.domain.recurrence

import com.calmtodo.app.domain.model.RepeatRule
import com.calmtodo.app.domain.model.RepeatType
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId

/**
 * Pure Kotlin recurrence calculator supporting:
 * - DAILY (every N days)
 * - WEEKDAYS (Mon-Fri)
 * - WEEKLY (selected ISO weekdays every N weeks)
 * - MONTHLY (day of month clamped to month length)
 * - LAST_DAY_OF_MONTH
 * - DAYS_AFTER_COMPLETION (anchored to completion date, not original due date)
 */
object RecurrenceEngine {

    fun nextOccurrenceMillis(
        rule: RepeatRule,
        dueAtMillis: Long?,
        completedAtMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val interval = rule.interval.coerceAtLeast(1)
        val completedDateTime = Instant.ofEpochMilli(completedAtMillis).atZone(zoneId).toLocalDateTime()
        val baseDueDateTime = dueAtMillis?.let {
            Instant.ofEpochMilli(it).atZone(zoneId).toLocalDateTime()
        } ?: completedDateTime

        val timeOfDay: LocalTime = baseDueDateTime.toLocalTime()
        val nextDate: LocalDate = when (rule.type) {
            RepeatType.DAILY -> {
                var candidate = baseDueDateTime.toLocalDate().plusDays(interval.toLong())
                if (candidate.isBefore(completedDateTime.toLocalDate())) {
                    candidate = completedDateTime.toLocalDate().plusDays(interval.toLong())
                }
                candidate
            }

            RepeatType.WEEKDAYS -> {
                var candidate = maxOfDate(baseDueDateTime.toLocalDate(), completedDateTime.toLocalDate()).plusDays(1)
                while (candidate.dayOfWeek == DayOfWeek.SATURDAY || candidate.dayOfWeek == DayOfWeek.SUNDAY) {
                    candidate = candidate.plusDays(1)
                }
                candidate
            }

            RepeatType.WEEKLY -> {
                val allowedDays = rule.daysOfWeek
                    .filter { it in 1..7 }
                    .toSortedSet()
                    .ifEmpty { setOf(baseDueDateTime.dayOfWeek.value) }
                nextWeeklyDate(
                    baseDate = maxOfDate(baseDueDateTime.toLocalDate(), completedDateTime.toLocalDate()),
                    allowedIsoDays = allowedDays,
                    weekInterval = interval
                )
            }

            RepeatType.MONTHLY -> {
                val targetDay = (rule.dayOfMonth ?: baseDueDateTime.dayOfMonth).coerceIn(1, 31)
                val baseMonth = YearMonth.from(baseDueDateTime.toLocalDate())
                var targetMonth = baseMonth.plusMonths(interval.toLong())
                val today = completedDateTime.toLocalDate()
                var candidate = clampDay(targetMonth, targetDay)
                while (!candidate.isAfter(today)) {
                    targetMonth = targetMonth.plusMonths(interval.toLong())
                    candidate = clampDay(targetMonth, targetDay)
                }
                candidate
            }

            RepeatType.LAST_DAY_OF_MONTH -> {
                val baseDate = baseDueDateTime.toLocalDate()
                var targetMonth = YearMonth.from(baseDate).plusMonths(interval.toLong())
                var candidate = targetMonth.atEndOfMonth()
                val today = completedDateTime.toLocalDate()
                while (!candidate.isAfter(today)) {
                    targetMonth = targetMonth.plusMonths(interval.toLong())
                    candidate = targetMonth.atEndOfMonth()
                }
                candidate
            }

            RepeatType.DAYS_AFTER_COMPLETION -> {
                completedDateTime.toLocalDate().plusDays(interval.toLong())
            }
        }

        return LocalDateTime.of(nextDate, timeOfDay).atZone(zoneId).toInstant().toEpochMilli()
    }

    fun describe(rule: RepeatRule): String {
        val n = rule.interval.coerceAtLeast(1)
        return when (rule.type) {
            RepeatType.DAILY -> if (n == 1) "Daily" else "Every $n days"
            RepeatType.WEEKDAYS -> "Weekdays (Mon–Fri)"
            RepeatType.WEEKLY -> {
                val dayNames = rule.daysOfWeek.sorted().map {
                    DayOfWeek.of(it).name.take(3).lowercase().replaceFirstChar { c -> c.uppercase() }
                }
                val prefix = if (n == 1) "Weekly" else "Every $n weeks"
                if (dayNames.isEmpty()) prefix else "$prefix · ${dayNames.joinToString(", ")}"
            }
            RepeatType.MONTHLY -> {
                val suffix = rule.dayOfMonth?.let { " on day $it" } ?: ""
                if (n == 1) "Monthly$suffix" else "Every $n months$suffix"
            }
            RepeatType.LAST_DAY_OF_MONTH -> if (n == 1) "Last day of month" else "Last day every $n months"
            RepeatType.DAYS_AFTER_COMPLETION -> if (n == 1) "1 day after completion" else "$n days after completion"
        }
    }

    private fun nextWeeklyDate(
        baseDate: LocalDate,
        allowedIsoDays: Set<Int>,
        weekInterval: Int
    ): LocalDate {
        // First look for a later matching day in the current ISO week (Mon..Sun)
        for (offset in 1..7) {
            val candidate = baseDate.plusDays(offset.toLong())
            val sameIsoWeek = sameIsoWeek(baseDate, candidate)
            if (sameIsoWeek && candidate.dayOfWeek.value in allowedIsoDays) {
                return candidate
            }
        }
        // Otherwise jump to the start of the week weekInterval weeks ahead and pick first allowed day
        val startOfCurrentWeek = baseDate.minusDays((baseDate.dayOfWeek.value - 1).toLong())
        val startOfTargetWeek = startOfCurrentWeek.plusWeeks(weekInterval.toLong())
        val firstDay = allowedIsoDays.minOrNull() ?: baseDate.dayOfWeek.value
        return startOfTargetWeek.plusDays((firstDay - 1).toLong())
    }

    private fun sameIsoWeek(a: LocalDate, b: LocalDate): Boolean {
        val mondayA = a.minusDays((a.dayOfWeek.value - 1).toLong())
        val mondayB = b.minusDays((b.dayOfWeek.value - 1).toLong())
        return mondayA == mondayB
    }

    private fun clampDay(month: YearMonth, dayOfMonth: Int): LocalDate =
        month.atDay(dayOfMonth.coerceIn(1, month.lengthOfMonth()))

    private fun maxOfDate(a: LocalDate, b: LocalDate): LocalDate =
        if (a.isAfter(b)) a else b
}
