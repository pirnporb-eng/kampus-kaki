package com.joe.week14

import com.joe.week14.data.AppData
import com.joe.week14.data.Deadline
import com.joe.week14.data.DeadlineType
import com.joe.week14.data.SubjectStyle
import com.joe.week14.logic.Mood
import com.joe.week14.logic.addMissingStyles
import com.joe.week14.logic.styleWhileTyping
import com.joe.week14.logic.deadlineJoke
import com.joe.week14.logic.moodFor
import com.joe.week14.logic.onTimeStreak
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class FunTest {
    private val now = LocalDateTime.of(2027, 1, 20, 12, 0)

    private fun work(id: Int, dueInDays: Long, doneInDays: Long? = null, type: DeadlineType = DeadlineType.ASSIGNMENT, course: String = "") =
        Deadline(id, "Work $id", course, type, now.plusDays(dueInDays), isDone = doneInDays != null, doneAt = doneInDays?.let { now.plusDays(it) })

    private fun moodWith(vararg work: Deadline) = moodFor(AppData(deadlines = work.toList()), now)

    @Test
    fun mascotFeelsTheWorkload() {
        assertEquals(Mood.RELAXED, moodWith())
        assertEquals(Mood.RELAXED, moodWith(work(1, 10)))
        assertEquals(Mood.FOCUSED, moodWith(work(1, 2)))
        assertEquals(Mood.PANIC, moodWith(work(1, 1), work(2, 2), work(3, 3)))
        assertEquals(Mood.PANIC, moodWith(work(1, -1)))
        assertEquals(Mood.RELAXED, moodWith(work(1, -1, type = DeadlineType.QUIZ))) // a past quiz is not late
        assertEquals(Mood.PARTY, moodWith(work(1, 2, doneInDays = -1)))
    }

    @Test
    fun streakStopsAtTheLastLateOne() {
        val late = work(1, dueInDays = -9, doneInDays = -8)
        val onTime = listOf(work(2, -5, -6), work(3, 2, -1))
        val quiz = work(4, -3, -2, DeadlineType.QUIZ) // ticked after it happened, so it doesn't count
        assertEquals(2, onTimeStreak(AppData(deadlines = onTime + late + quiz), now))
        assertEquals(0, onTimeStreak(AppData(deadlines = onTime + work(5, dueInDays = 0)), now))
    }

    @Test
    fun subjectsGetDifferentColoursAndKeepThem() {
        val first = addMissingStyles(AppData(deadlines = listOf(work(1, 1, course = "ENG110"))))
        val second = addMissingStyles(first.copy(deadlines = first.deadlines + work(2, 1, course = "CHEM 101")))
        assertEquals(first.styles, second.styles.take(1))
        assertEquals(SubjectStyle("CHEM101", color = 1, icon = 2), second.styles[1])
    }

    @Test
    fun lateWorkGetsNoJoke() {
        assertEquals("", deadlineJoke(work(1, -1), now))
        assertTrue(deadlineJoke(work(1, 1), now).isNotEmpty())
    }

    @Test
    fun picksTheIconFromTheCourseName() {
        fun iconOf(course: String) = styleWhileTyping(AppData(), course)?.icon
        assertEquals(1, iconOf("Calculus"))
        assertEquals(2, iconOf("Chemistry"))
        assertEquals(6, iconOf("English"))
        assertEquals(3, iconOf("Information Systems")) // not a calculator because of the "MAT"
        assertEquals(null, iconOf("  "))
    }
}
