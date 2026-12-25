package com.calmtodo.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

@Serializable
enum class AppLanguage(val tag: String, val label: String, val voiceLocaleTag: String?) {
    SYSTEM("", "System", null),
    ENGLISH("en", "English", "en-IN"),
    TAMIL("ta", "தமிழ்", "ta-IN")
}

@Serializable
enum class TaskPriority(val level: Int, val label: String) {
    LOW(0, "Low"),
    MEDIUM(1, "Medium"),
    HIGH(2, "High"),
    URGENT(3, "Urgent")
}

@Serializable
enum class EisenhowerQuadrant(val title: String, val subtitle: String) {
    DO_FIRST("Do First", "Urgent & Important"),
    SCHEDULE("Schedule", "Important, Not Urgent"),
    DELEGATE("Delegate", "Urgent, Not Important"),
    ELIMINATE("Eliminate", "Neither")
}

@Serializable
enum class AlertMode(val label: String) {
    NONE("None"),
    NOTIFICATION("Notification"),
    ALARM("Alarm")
}

@Serializable
enum class RepeatType(val label: String) {
    DAILY("Daily"),
    WEEKDAYS("Weekdays"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    LAST_DAY_OF_MONTH("Last day of month"),
    DAYS_AFTER_COMPLETION("Days after completion")
}

@Serializable
enum class PomodoroMode(val label: String, val defaultMinutes: Int) {
    FOCUS("Focus", 25),
    SHORT_BREAK("Short Break", 5),
    LONG_BREAK("Long Break", 15)
}
