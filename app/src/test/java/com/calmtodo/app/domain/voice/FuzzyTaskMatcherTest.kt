package com.calmtodo.app.domain.voice

import com.calmtodo.app.domain.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FuzzyTaskMatcherTest {

    private val tasks = listOf(
        Task(id = 1, title = "Pay electricity bill"),
        Task(id = 2, title = "Buy almond milk"),
        Task(id = 3, title = "Call dentist appointment"),
        Task(id = 4, title = "Pay internet bill", isCompleted = true)
    )

    @Test
    fun `classifies mark as read command`() {
        val intent = FuzzyTaskMatcher.classifyIntent("Mark pay electricity bill as read")
        assertTrue(intent is VoiceIntent.MarkTaskDone)
        assertEquals("pay electricity bill", (intent as VoiceIntent.MarkTaskDone).targetQuery)
    }

    @Test
    fun `classifies natural task creation command`() {
        val intent = FuzzyTaskMatcher.classifyIntent("Remind me to stretch tomorrow at 8am")
        assertTrue(intent is VoiceIntent.CreateTask)
    }

    @Test
    fun `fuzzy matches slightly misspelled active task and skips completed`() {
        val match = FuzzyTaskMatcher.findBestMatch("pay electric bill", tasks)
        assertNotNull(match)
        assertEquals(1L, match!!.task.id)
    }

    @Test
    fun `returns null when no task is close`() {
        val match = FuzzyTaskMatcher.findBestMatch("launch orbital rocket", tasks)
        assertNull(match)
    }

    @Test
    fun `classifies and matches tamil mark done command`() {
        val intent = FuzzyTaskMatcher.classifyIntent("மின் கட்டணம் முடிந்தது")
        assertTrue(intent is VoiceIntent.MarkTaskDone)
        val query = (intent as VoiceIntent.MarkTaskDone).targetQuery
        assertEquals("மின் கட்டணம்", query)

        val tamilTasks = listOf(
            Task(id = 10, title = "மின் கட்டணம் செலுத்து")
        )
        val match = FuzzyTaskMatcher.findBestMatch(query, tamilTasks)
        assertNotNull(match)
        assertEquals(10L, match!!.task.id)
    }
}
