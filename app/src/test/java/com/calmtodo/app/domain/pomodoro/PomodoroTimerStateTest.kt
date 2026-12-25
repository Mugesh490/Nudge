package com.calmtodo.app.domain.pomodoro

import com.calmtodo.app.domain.model.PomodoroMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PomodoroTimerStateTest {

    @Test
    fun `forMode uses configured durations clamped to bounds`() {
        val focus = PomodoroTimerState.forMode(
            mode = PomodoroMode.FOCUS,
            focusMinutes = 30,
            shortBreakMinutes = 7,
            longBreakMinutes = 20,
            taskId = 42L,
            taskTitle = "Write spec"
        )
        assertEquals(1800, focus.totalSeconds)
        assertEquals(1800, focus.remainingSeconds)
        assertEquals(42L, focus.taskId)
        assertEquals("Write spec", focus.taskTitle)
        assertFalse(focus.isActive)

        val clamped = PomodoroTimerState.forMode(
            mode = PomodoroMode.SHORT_BREAK,
            focusMinutes = 200,
            shortBreakMinutes = 0,
            longBreakMinutes = 150
        )
        assertEquals(60, clamped.totalSeconds)
    }

    @Test
    fun `progress and elapsed seconds track remaining countdown`() {
        val state = PomodoroTimerState(
            mode = PomodoroMode.FOCUS,
            totalSeconds = 1000,
            remainingSeconds = 250,
            isRunning = false,
            hasStarted = true
        )
        assertEquals(750, state.elapsedSeconds)
        assertEquals(0.75f, state.progress, 0.0001f)
        assertTrue(state.isActive)
    }

    @Test
    fun `nextSuggestedMode triggers long break every fourth focus session`() {
        assertEquals(PomodoroMode.SHORT_BREAK, PomodoroTimerState.nextSuggestedMode(PomodoroMode.FOCUS, 1))
        assertEquals(PomodoroMode.SHORT_BREAK, PomodoroTimerState.nextSuggestedMode(PomodoroMode.FOCUS, 3))
        assertEquals(PomodoroMode.LONG_BREAK, PomodoroTimerState.nextSuggestedMode(PomodoroMode.FOCUS, 4))
        assertEquals(PomodoroMode.LONG_BREAK, PomodoroTimerState.nextSuggestedMode(PomodoroMode.FOCUS, 8))
        assertEquals(PomodoroMode.FOCUS, PomodoroTimerState.nextSuggestedMode(PomodoroMode.SHORT_BREAK, 4))
        assertEquals(PomodoroMode.FOCUS, PomodoroTimerState.nextSuggestedMode(PomodoroMode.LONG_BREAK, 4))
    }
}
