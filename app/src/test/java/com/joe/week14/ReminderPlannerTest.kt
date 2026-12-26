package com.joe.week14

import com.joe.week14.data.AppData
import com.joe.week14.data.Deadline
import com.joe.week14.data.DeadlineType
import com.joe.week14.data.ReminderSettings
import com.joe.week14.data.Semester
import com.joe.week14.logic.countdownText
import com.joe.week14.logic.deadlinesToRemind
import com.joe.week14.logic.dueSentence
import com.joe.week14.logic.isScheduleCheckDue
import com.joe.week14.logic.nextWakeUp
import com.joe.week14.logic.nextWeeklyReminder
import com.joe.week14.logic.weeklyMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

/** These tests are about the other reminders, so the check-ins are off. */
val noCheckIns = ReminderSettings(checkIns = emptyList())

class ReminderPlannerTest {
    private val dueAt = LocalDateTime.of(2027, 1, 15, 23, 59) // Friday of W2
    private val lab = Deadline(1, "Titration", "CHM101", DeadlineType.LAB_REPORT, dueAt)
    private val data = AppData(reminders = noCheckIns, semester = Semester(LocalDate.of(2027, 1, 4)), deadlines = listOf(lab))

    @Test
    fun wakesUpThreeDaysBeforeThenOneDayThenThreeHoursButNotAtNight() {
        val monday = LocalDateTime.of(2027, 1, 11, 9, 0)
        val first = nextWakeUp(data, monday)!!
        val second = nextWakeUp(data, first)!!
        val third = nextWakeUp(data, second)!!
        assertEquals(LocalDateTime.of(2027, 1, 12, 22, 0), first)
        assertEquals(LocalDateTime.of(2027, 1, 14, 22, 0), second)
        assertEquals(dueAt.minusHours(3), third)
    }

    @Test
    fun remindsAtTheAlarmTimeAndOnlyOnce() {
        val alarm = dueAt.minusHours(3)
        assertEquals(listOf(lab), deadlinesToRemind(data, alarm.minusHours(1), alarm))
        assertTrue(deadlinesToRemind(data, alarm, alarm.plusHours(1)).isEmpty())
    }

    @Test
    fun doneDeadlinesAreSilent() {
        val doneData = data.copy(deadlines = listOf(lab.copy(isDone = true)))
        assertTrue(deadlinesToRemind(doneData, dueAt.minusDays(10), dueAt).isEmpty())
    }

    @Test
    fun finalPapersAlsoGetTwoWeeksNotice() {
        val paper = lab.copy(type = DeadlineType.FINAL_PAPER)
        val twoWeeksBefore = dueAt.minusDays(14).withHour(22).withMinute(0)
        assertEquals(
            listOf(paper),
            deadlinesToRemind(data.copy(deadlines = listOf(paper)), twoWeeksBefore.minusMinutes(1), twoWeeksBefore),
        )
    }

    @Test
    fun weeklyReminderIsSundayEveningAndStopsAfterTheSemester() {
        val sunday = LocalDateTime.of(2027, 1, 10, 20, 0)
        assertEquals(sunday, nextWeeklyReminder(data, LocalDateTime.of(2027, 1, 6, 12, 0)))
        assertEquals(sunday.plusWeeks(1), nextWeeklyReminder(data, sunday))
        assertNull(nextWeeklyReminder(data, LocalDateTime.of(2027, 4, 11, 20, 0)))
    }

    @Test
    fun weeklyReminderContinuesUntilTheLastFinalPaper() {
        val paper = lab.copy(type = DeadlineType.FINAL_PAPER, dueAt = LocalDateTime.of(2027, 4, 28, 9, 0))
        val withPaper = data.copy(deadlines = listOf(paper))
        assertEquals(
            LocalDateTime.of(2027, 4, 18, 20, 0),
            nextWeeklyReminder(withPaper, LocalDateTime.of(2027, 4, 11, 20, 0)),
        )
    }

    @Test
    fun scheduleCheckStaysDueUntilConfirmed() {
        val checked = data.copy(lastScheduleCheck = LocalDateTime.of(2027, 1, 6, 12, 0))
        assertFalse(isScheduleCheckDue(checked, LocalDateTime.of(2027, 1, 10, 19, 59)))
        assertTrue(isScheduleCheckDue(checked, LocalDateTime.of(2027, 1, 12, 8, 0)))
    }

    @Test
    fun weeklyMessageNamesTheComingWeek() {
        val message = weeklyMessage(data, LocalDateTime.of(2027, 1, 10, 20, 0))
        assertTrue(message, message.startsWith("W2 of W14 starts tomorrow. 1 thing is due in the next 7 days."))
    }

    @Test
    fun countdownIsEasyToRead() {
        assertEquals("3 days", countdownText(dueAt.minusDays(3), dueAt))
        assertEquals("Tomorrow", countdownText(dueAt.minusHours(24), dueAt))
        assertEquals("3 hours", countdownText(dueAt.minusHours(3), dueAt))
        assertEquals("Overdue", countdownText(dueAt, dueAt))
        assertEquals("Due tomorrow, 11:59 PM", dueSentence(dueAt.minusDays(1), dueAt, isExam = false))
        assertEquals("Starts today, 11:59 PM", dueSentence(dueAt.minusHours(3), dueAt, isExam = true))
    }
}
