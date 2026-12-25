package com.calmtodo.app.domain.parser

import com.calmtodo.app.domain.model.AlertMode
import com.calmtodo.app.domain.model.EisenhowerQuadrant
import com.calmtodo.app.domain.model.RepeatRule
import com.calmtodo.app.domain.model.RepeatType
import com.calmtodo.app.domain.model.TaskPriority
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.Month
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

data class ParsedTask(
    val rawInput: String,
    val title: String,
    val dueAtMillis: Long? = null,
    val hasExplicitTime: Boolean = false,
    val priority: TaskPriority? = null,
    val quadrant: EisenhowerQuadrant? = null,
    val alertMode: AlertMode? = null,
    val repeatRule: RepeatRule? = null,
    val matchedTokens: List<String> = emptyList()
)

/**
 * Pure Kotlin Natural Language Input parser.
 * Example: "Pay electricity bill tomorrow at 9am every month !high !alarm"
 */
object NaturalLanguageTaskParser {

    private val alertRegex = Regex("""(?i)(?:^|\s)(!alarm|!notify|!notification|!silent|!none|with alarm|as alarm)\b""")
    private val priorityRegex = Regex("""(?i)(?:^|\s)(!p1|!urgent|!critical|!p2|!high|!p3|!medium|!med|!p4|!low)\b""")
    private val quadrantRegex = Regex("""(?i)(?:^|\s)(!q1|!dofirst|!q2|!schedule|!q3|!delegate|!q4|!eliminate)\b""")

    private val repeatAfterCompletionRegex = Regex(
        """(?i)\b(?:every\s+)?(\d+)\s+days?\s+after\s+(?:completion|done|finishing)\b"""
    )
    private val repeatLastDayRegex = Regex(
        """(?i)\b(?:on\s+(?:the\s+)?)?last\s+day\s+of\s+(?:the\s+|every\s+)?month\b"""
    )
    private val repeatEveryNDaysRegex = Regex("""(?i)\bevery\s+(\d+)\s+days?\b""")
    private val repeatEveryNWeeksRegex = Regex("""(?i)\bevery\s+(\d+)\s+weeks?\b""")
    private val repeatEveryNMonthsRegex = Regex("""(?i)\bevery\s+(\d+)\s+months?\b""")
    private val repeatDayNameRegex = Regex(
        """(?i)\bevery\s+(monday|mon|tuesday|tue|tues|wednesday|wed|thursday|thu|thur|thurs|friday|fri|saturday|sat|sunday|sun)(?:\s*(?:,|and)\s*(monday|mon|tuesday|tue|tues|wednesday|wed|thursday|thu|thur|thurs|friday|fri|saturday|sat|sunday|sun))*\b"""
    )
    private val repeatSimpleRegex = Regex(
        """(?i)\b(every\s+weekday|weekdays|every\s+day|daily|every\s+week|weekly|every\s+month|monthly)\b"""
    )

    private val timeAtRegex = Regex(
        """(?i)\b(?:at\s+)?(\d{1,2})(?::(\d{2}))?\s*(am|pm)\b|\bat\s+(\d{1,2}):(\d{2})\b|\b([01]?\d|2[0-3]):([0-5]\d)\b"""
    )
    private val inNDaysRegex = Regex("""(?i)\bin\s+(\d+)\s+(day|days|week|weeks|month|months)\b""")
    private val relativeDayRegex = Regex(
        """(?i)\b(today|tod|tomorrow|tmr|tmrw|tonight|this\s+evening|next\s+week|next\s+month)\b"""
    )
    private val weekdayDateRegex = Regex(
        """(?i)\b(?:(on|this|next)\s+)?(monday|mon|tuesday|tue|tues|wednesday|wed|thursday|thu|thur|thurs|friday|fri|saturday|sat|sunday|sun)\b"""
    )
    private val monthDayRegex = Regex(
        """(?i)\b(?:on\s+)?(jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|jun(?:e)?|jul(?:y)?|aug(?:ust)?|sep(?:t(?:ember)?)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)\s+(\d{1,2})(?:st|nd|rd|th)?\b"""
    )

    fun parse(
        input: String,
        referenceDateTime: LocalDateTime = LocalDateTime.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ParsedTask {
        var working = input
        val tokens = mutableListOf<String>()

        var alertMode: AlertMode? = null
        alertRegex.find(working)?.let { match ->
            val token = match.groupValues[1].lowercase(Locale.US)
            alertMode = when (token) {
                "!alarm", "with alarm", "as alarm" -> AlertMode.ALARM
                "!notify", "!notification" -> AlertMode.NOTIFICATION
                "!silent", "!none" -> AlertMode.NONE
                else -> null
            }
            tokens += match.value.trim()
            working = working.removeRange(match.range)
        }

        var priority: TaskPriority? = null
        priorityRegex.find(working)?.let { match ->
            val token = match.groupValues[1].lowercase(Locale.US)
            priority = when (token) {
                "!p1", "!urgent", "!critical" -> TaskPriority.URGENT
                "!p2", "!high" -> TaskPriority.HIGH
                "!p3", "!medium", "!med" -> TaskPriority.MEDIUM
                "!p4", "!low" -> TaskPriority.LOW
                else -> null
            }
            tokens += match.value.trim()
            working = working.removeRange(match.range)
        }

        var quadrant: EisenhowerQuadrant? = null
        quadrantRegex.find(working)?.let { match ->
            val token = match.groupValues[1].lowercase(Locale.US)
            quadrant = when (token) {
                "!q1", "!dofirst" -> EisenhowerQuadrant.DO_FIRST
                "!q2", "!schedule" -> EisenhowerQuadrant.SCHEDULE
                "!q3", "!delegate" -> EisenhowerQuadrant.DELEGATE
                "!q4", "!eliminate" -> EisenhowerQuadrant.ELIMINATE
                else -> null
            }
            tokens += match.value.trim()
            working = working.removeRange(match.range)
        }

        var repeatRule: RepeatRule? = null
        when {
            repeatAfterCompletionRegex.containsMatchIn(working) -> {
                val match = repeatAfterCompletionRegex.find(working)!!
                val n = match.groupValues[1].toIntOrNull()?.coerceAtLeast(1) ?: 1
                repeatRule = RepeatRule(type = RepeatType.DAYS_AFTER_COMPLETION, interval = n)
                tokens += match.value.trim()
                working = working.removeRange(match.range)
            }
            repeatLastDayRegex.containsMatchIn(working) -> {
                val match = repeatLastDayRegex.find(working)!!
                repeatRule = RepeatRule(type = RepeatType.LAST_DAY_OF_MONTH, interval = 1)
                tokens += match.value.trim()
                working = working.removeRange(match.range)
            }
            repeatEveryNDaysRegex.containsMatchIn(working) -> {
                val match = repeatEveryNDaysRegex.find(working)!!
                val n = match.groupValues[1].toIntOrNull()?.coerceAtLeast(1) ?: 1
                repeatRule = RepeatRule(type = RepeatType.DAILY, interval = n)
                tokens += match.value.trim()
                working = working.removeRange(match.range)
            }
            repeatEveryNWeeksRegex.containsMatchIn(working) -> {
                val match = repeatEveryNWeeksRegex.find(working)!!
                val n = match.groupValues[1].toIntOrNull()?.coerceAtLeast(1) ?: 1
                repeatRule = RepeatRule(type = RepeatType.WEEKLY, interval = n)
                tokens += match.value.trim()
                working = working.removeRange(match.range)
            }
            repeatEveryNMonthsRegex.containsMatchIn(working) -> {
                val match = repeatEveryNMonthsRegex.find(working)!!
                val n = match.groupValues[1].toIntOrNull()?.coerceAtLeast(1) ?: 1
                repeatRule = RepeatRule(type = RepeatType.MONTHLY, interval = n)
                tokens += match.value.trim()
                working = working.removeRange(match.range)
            }
            repeatDayNameRegex.containsMatchIn(working) -> {
                val match = repeatDayNameRegex.find(working)!!
                val days = Regex("""(?i)\b(monday|mon|tuesday|tue|tues|wednesday|wed|thursday|thu|thur|thurs|friday|fri|saturday|sat|sunday|sun)\b""")
                    .findAll(match.value)
                    .mapNotNull { parseDayOfWeek(it.value)?.value }
                    .toSet()
                repeatRule = RepeatRule(type = RepeatType.WEEKLY, interval = 1, daysOfWeek = days)
                tokens += match.value.trim()
                working = working.removeRange(match.range)
            }
            repeatSimpleRegex.containsMatchIn(working) -> {
                val match = repeatSimpleRegex.find(working)!!
                val norm = match.value.lowercase(Locale.US).replace(Regex("\\s+"), " ")
                repeatRule = when (norm) {
                    "every weekday", "weekdays" -> RepeatRule(type = RepeatType.WEEKDAYS)
                    "every day", "daily" -> RepeatRule(type = RepeatType.DAILY)
                    "every week", "weekly" -> RepeatRule(type = RepeatType.WEEKLY)
                    "every month", "monthly" -> RepeatRule(type = RepeatType.MONTHLY)
                    else -> null
                }
                tokens += match.value.trim()
                working = working.removeRange(match.range)
            }
        }

        // Parse date
        var parsedDate: LocalDate? = null
        var impliedEveningTime: LocalTime? = null
        val refDate = referenceDateTime.toLocalDate()

        inNDaysRegex.find(working)?.let { match ->
            val count = match.groupValues[1].toLongOrNull() ?: 1L
            val unit = match.groupValues[2].lowercase(Locale.US)
            parsedDate = when {
                unit.startsWith("day") -> refDate.plusDays(count)
                unit.startsWith("week") -> refDate.plusWeeks(count)
                unit.startsWith("month") -> refDate.plusMonths(count)
                else -> refDate.plusDays(count)
            }
            tokens += match.value.trim()
            working = working.removeRange(match.range)
        }

        if (parsedDate == null) {
            relativeDayRegex.find(working)?.let { match ->
                val norm = match.value.lowercase(Locale.US).replace(Regex("\\s+"), " ")
                parsedDate = when (norm) {
                    "today", "tod" -> refDate
                    "tomorrow", "tmr", "tmrw" -> refDate.plusDays(1)
                    "tonight", "this evening" -> {
                        impliedEveningTime = LocalTime.of(20, 0)
                        refDate
                    }
                    "next week" -> refDate.plusWeeks(1)
                    "next month" -> refDate.plusMonths(1)
                    else -> null
                }
                tokens += match.value.trim()
                working = working.removeRange(match.range)
            }
        }

        if (parsedDate == null) {
            monthDayRegex.find(working)?.let { match ->
                val month = parseMonth(match.groupValues[1])
                val day = match.groupValues[2].toIntOrNull()
                if (month != null && day != null) {
                    var year = refDate.year
                    var candidate = YearMonth.of(year, month).atDay(day.coerceIn(1, YearMonth.of(year, month).lengthOfMonth()))
                    if (candidate.isBefore(refDate)) {
                        year += 1
                        candidate = YearMonth.of(year, month).atDay(day.coerceIn(1, YearMonth.of(year, month).lengthOfMonth()))
                    }
                    parsedDate = candidate
                    tokens += match.value.trim()
                    working = working.removeRange(match.range)
                }
            }
        }

        if (parsedDate == null) {
            weekdayDateRegex.find(working)?.let { match ->
                val modifier = match.groupValues[1].lowercase(Locale.US)
                val dow = parseDayOfWeek(match.groupValues[2])
                if (dow != null) {
                    var daysAhead = (dow.value - refDate.dayOfWeek.value + 7) % 7
                    if (daysAhead == 0 && modifier != "this") daysAhead = 7
                    if (modifier == "next" && daysAhead < 7) daysAhead += 7
                    parsedDate = refDate.plusDays(daysAhead.toLong())
                    tokens += match.value.trim()
                    working = working.removeRange(match.range)
                }
            }
        }

        // Parse time
        var parsedTime: LocalTime? = null
        timeAtRegex.find(working)?.let { match ->
            val hour12 = match.groupValues[1].toIntOrNull()
            val min12 = match.groupValues[2].toIntOrNull() ?: 0
            val ampm = match.groupValues[3].lowercase(Locale.US)

            val hourAt24 = match.groupValues[4].toIntOrNull()
            val minAt24 = match.groupValues[5].toIntOrNull()

            val hour24 = match.groupValues[6].toIntOrNull()
            val min24 = match.groupValues[7].toIntOrNull()

            parsedTime = when {
                hour12 != null && ampm.isNotEmpty() -> {
                    val h = when {
                        hour12 == 12 && ampm == "am" -> 0
                        hour12 == 12 && ampm == "pm" -> 12
                        ampm == "pm" -> (hour12 % 12) + 12
                        else -> hour12 % 12
                    }
                    if (h in 0..23 && min12 in 0..59) LocalTime.of(h, min12) else null
                }
                hourAt24 != null && minAt24 != null -> {
                    if (hourAt24 in 0..23 && minAt24 in 0..59) LocalTime.of(hourAt24, minAt24) else null
                }
                hour24 != null && min24 != null -> {
                    if (hour24 in 0..23 && min24 in 0..59) LocalTime.of(hour24, min24) else null
                }
                else -> null
            }
            if (parsedTime != null) {
                tokens += match.value.trim()
                working = working.removeRange(match.range)
            }
        }

        val hasExplicitTime = parsedTime != null || impliedEveningTime != null
        val effectiveTime = parsedTime ?: impliedEveningTime
        val effectiveDate = parsedDate ?: when {
            effectiveTime != null -> {
                val todayAttempt = LocalDateTime.of(refDate, effectiveTime)
                if (todayAttempt.isAfter(referenceDateTime)) refDate else refDate.plusDays(1)
            }
            repeatRule?.type == RepeatType.LAST_DAY_OF_MONTH -> refDate.withDayOfMonth(refDate.lengthOfMonth())
            repeatRule != null -> refDate
            else -> null
        }

        val dueAtMillis = effectiveDate?.let { date ->
            val time = effectiveTime ?: LocalTime.of(9, 0)
            LocalDateTime.of(date, time).atZone(zoneId).toInstant().toEpochMilli()
        }

        val finalRepeatRule = repeatRule?.let { rule ->
            when {
                rule.type == RepeatType.MONTHLY && rule.dayOfMonth == null && effectiveDate != null ->
                    rule.copy(dayOfMonth = effectiveDate.dayOfMonth)
                rule.type == RepeatType.WEEKLY && rule.daysOfWeek.isEmpty() && effectiveDate != null ->
                    rule.copy(daysOfWeek = setOf(effectiveDate.dayOfWeek.value))
                else -> rule
            }
        }

        val cleanedTitle = working
            .replace(Regex("""\s+"""), " ")
            .replace(Regex("""\s+([,.;])"""), "$1")
            .trim()
            .trim('-', ',', ';')
            .trim()

        val inferredQuadrant = quadrant ?: when (priority) {
            TaskPriority.URGENT -> EisenhowerQuadrant.DO_FIRST
            TaskPriority.HIGH -> EisenhowerQuadrant.DO_FIRST
            TaskPriority.LOW -> EisenhowerQuadrant.ELIMINATE
            else -> null
        }

        return ParsedTask(
            rawInput = input,
            title = cleanedTitle.ifBlank { input.trim() },
            dueAtMillis = dueAtMillis,
            hasExplicitTime = hasExplicitTime,
            priority = priority,
            quadrant = inferredQuadrant,
            alertMode = alertMode,
            repeatRule = finalRepeatRule,
            matchedTokens = tokens
        )
    }

    private fun parseDayOfWeek(text: String): DayOfWeek? = when (text.lowercase(Locale.US)) {
        "mon", "monday" -> DayOfWeek.MONDAY
        "tue", "tues", "tuesday" -> DayOfWeek.TUESDAY
        "wed", "wednesday" -> DayOfWeek.WEDNESDAY
        "thu", "thur", "thurs", "thursday" -> DayOfWeek.THURSDAY
        "fri", "friday" -> DayOfWeek.FRIDAY
        "sat", "saturday" -> DayOfWeek.SATURDAY
        "sun", "sunday" -> DayOfWeek.SUNDAY
        else -> null
    }

    private fun parseMonth(text: String): Month? = when (text.lowercase(Locale.US).take(3)) {
        "jan" -> Month.JANUARY
        "feb" -> Month.FEBRUARY
        "mar" -> Month.MARCH
        "apr" -> Month.APRIL
        "may" -> Month.MAY
        "jun" -> Month.JUNE
        "jul" -> Month.JULY
        "aug" -> Month.AUGUST
        "sep" -> Month.SEPTEMBER
        "oct" -> Month.OCTOBER
        "nov" -> Month.NOVEMBER
        "dec" -> Month.DECEMBER
        else -> null
    }
}
