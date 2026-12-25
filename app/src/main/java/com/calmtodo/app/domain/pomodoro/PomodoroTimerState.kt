package com.calmtodo.app.domain.pomodoro

import com.calmtodo.app.domain.model.PomodoroMode

data class PomodoroTimerState(
    val mode: PomodoroMode = PomodoroMode.FOCUS,
    val taskId: Long? = null,
    val taskTitle: String? = null,
    val totalSeconds: Int = PomodoroMode.FOCUS.defaultMinutes * 60,
    val remainingSeconds: Int = PomodoroMode.FOCUS.defaultMinutes * 60,
    val isRunning: Boolean = false,
    val hasStarted: Boolean = false,
    val startedAtMillis: Long? = null
) {
    val progress: Float
        get() = if (totalSeconds <= 0) 0f
        else (1f - (remainingSeconds.toFloat() / totalSeconds.toFloat())).coerceIn(0f, 1f)

    val elapsedSeconds: Int
        get() = (totalSeconds - remainingSeconds).coerceIn(0, totalSeconds)

    val isActive: Boolean
        get() = isRunning || (hasStarted && remainingSeconds in 1 until totalSeconds)

    companion object {
        fun durationMinutesFor(
            mode: PomodoroMode,
            focusMinutes: Int,
            shortBreakMinutes: Int,
            longBreakMinutes: Int
        ): Int = when (mode) {
            PomodoroMode.FOCUS -> focusMinutes.coerceIn(1, 120)
            PomodoroMode.SHORT_BREAK -> shortBreakMinutes.coerceIn(1, 60)
            PomodoroMode.LONG_BREAK -> longBreakMinutes.coerceIn(1, 90)
        }

        fun forMode(
            mode: PomodoroMode,
            focusMinutes: Int,
            shortBreakMinutes: Int,
            longBreakMinutes: Int,
            taskId: Long? = null,
            taskTitle: String? = null
        ): PomodoroTimerState {
            val total = durationMinutesFor(mode, focusMinutes, shortBreakMinutes, longBreakMinutes) * 60
            return PomodoroTimerState(
                mode = mode,
                taskId = taskId,
                taskTitle = taskTitle,
                totalSeconds = total,
                remainingSeconds = total,
                isRunning = false,
                hasStarted = false,
                startedAtMillis = null
            )
        }

        fun nextSuggestedMode(current: PomodoroMode, completedFocusCount: Int): PomodoroMode =
            when (current) {
                PomodoroMode.FOCUS -> if (completedFocusCount > 0 && completedFocusCount % 4 == 0) {
                    PomodoroMode.LONG_BREAK
                } else {
                    PomodoroMode.SHORT_BREAK
                }
                PomodoroMode.SHORT_BREAK, PomodoroMode.LONG_BREAK -> PomodoroMode.FOCUS
            }
    }
}
