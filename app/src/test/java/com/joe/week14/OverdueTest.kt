package com.joe.week14

import com.joe.week14.data.AppData
import com.joe.week14.data.CheckIn
import com.joe.week14.data.Deadline
import com.joe.week14.data.DeadlineType
import com.joe.week14.data.Semester
import com.joe.week14.data.appDataFromJson
import com.joe.week14.data.appDataToJson
import com.joe.week14.logic.earnedPercent
import com.joe.week14.logic.isOverdueReminderDue
import com.joe.week14.logic.lateText
import com.joe.week14.logic.nextOverdueReminder
import com.joe.week14.logic.nextWakeUp
import com.joe.week14.logic.onTimeStreak
import com.joe.week14.logic.overdueMessage
import com.joe.week14.logic.overdueTitle
import com.joe.week14.logic.overdueWork
import com.joe.week14.logic.reminderTimes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class OverdueTest {
    private val monday = LocalDate.of(2027, 1, 4)
    private val report = Deadline(1, "Lab report 3", "CHM101", DeadlineType.LAB_REPORT, monday.atTime(23, 59), weight = 10.0)
    private val essay = Deadline(2, "Essay", "ENG101", DeadlineType.ASSIGNMENT, monday.plusDays(2).atTime(12, 0))
    private val quiz = Deadline(3, "Quiz 1", "MAT102", DeadlineType.QUIZ, monday.atTime(9, 0))

    private fun with(vararg deadlines: Deadline) = AppData(semester = Semester(monday), deadlines = deadlines.toList())

    @Test
    fun oldestFirstWithoutQuizzesAndSettledWork() {
        val now = monday.plusDays(3).atTime(17, 0)
        assertEquals(listOf(report, essay), overdueWork(with(essay, quiz, report), now))
        assertEquals(listOf(essay), overdueWork(with(essay, report.copy(isMissed = true)), now))
        assertEquals(emptyList<Deadline>(), overdueWork(with(essay.copy(isDone = true)), now))
        assertEquals(emptyList<Deadline>(), overdueWork(with(essay), essay.dueAt.minusMinutes(1)))
    }

    @Test
    fun saysHowLate() {
        val due = report.dueAt
        assertEquals("1 min late", lateText(due, due))
        assertEquals("59 min late", lateText(due.plusMinutes(59), due))
        assertEquals("1 hour late", lateText(due.plusMinutes(60), due))
        assertEquals("23 hours late", lateText(due.plusHours(24).minusMinutes(1), due))
        assertEquals("1 day late", lateText(due.plusHours(24), due))
        assertEquals("2 days late", lateText(monday.plusDays(2).atTime(18, 0), due))
    }

    @Test
    fun remindsOnceADayUntilItIsSettled() {
        val data = with(report)
        val first = monday.plusDays(1).atTime(18, 0)
        assertEquals(first, nextOverdueReminder(data, monday.atTime(8, 0))) // it is not late on Monday at 6 PM
        assertEquals(first.plusDays(1), nextOverdueReminder(data, first))
        assertTrue(isOverdueReminderDue(data, first.minusMinutes(1), first))
        assertFalse(isOverdueReminderDue(data, first, first.plusHours(5)))

        assertNull(nextOverdueReminder(with(report.copy(isDone = true)), first))
        assertNull(nextOverdueReminder(with(report.copy(isMissed = true)), first))
        assertNull(nextOverdueReminder(with(quiz), first))
        assertEquals(monday.plusDays(9).atTime(18, 0), nextOverdueReminder(with(report.copy(dueAt = monday.plusDays(9).atTime(12, 0))), first))
    }

    @Test
    fun dueAtTheReminderTimeRingsTheSameDay() {
        val due = monday.atTime(18, 0)
        assertEquals(due, nextOverdueReminder(with(report.copy(dueAt = due)), monday.atTime(8, 0)))
        assertEquals(1, overdueWork(with(report.copy(dueAt = due)), due).size)
    }

    @Test
    fun theAlarmAlsoWaitsForTheOverdueReminder() {
        val data = with(report).let { it.copy(reminders = it.reminders.copy(checkIns = emptyList())) }
        assertEquals(monday.plusDays(1).atTime(18, 0), nextWakeUp(data, monday.plusDays(1).atTime(0, 0)))
        val off = data.copy(reminders = data.reminders.copy(overdue = CheckIn(LocalTime.of(18, 0), isOn = false)))
        assertNull(nextOverdueReminder(off, monday.atTime(8, 0)))
    }

    @Test
    fun reminderWords() {
        val now = monday.plusDays(2).atTime(18, 0)
        assertEquals("Lab report 3 is 2 days late", overdueTitle(listOf(report), now))
        assertEquals("Submitted it already? Open Kampus Kaki and tick it off.", overdueMessage(listOf(report), now))
        assertEquals("2 things are overdue", overdueTitle(listOf(report, essay), now))
        assertEquals(
            "Lab report 3 (2 days late), Essay (6 hours late). Submitted them already? Open Kampus Kaki and tick them off.",
            overdueMessage(listOf(report, essay), now),
        )
        assertTrue(overdueMessage(List(5) { report }, now).contains("(2 days late) and 2 more. "))
    }

    @Test
    fun missedWorkCountsAsZeroUntilMarksAreTyped() {
        val missed = report.copy(isMissed = true)
        assertNull(earnedPercent(report))
        assertEquals(0.0, earnedPercent(missed)!!, 0.0)
        assertEquals(5.0, earnedPercent(missed.copy(marksGot = 10.0, marksTotal = 20.0))!!, 0.0)
        assertNull(earnedPercent(missed.copy(weight = null)))
        assertEquals(emptyList<Any>(), reminderTimes(missed, with(missed)))
    }

    @Test
    fun missedWorkEndsTheStreak() {
        val onTime = essay.copy(isDone = true, doneAt = essay.dueAt.minusHours(1))
        val now = monday.plusDays(5).atTime(8, 0)
        assertEquals(1, onTimeStreak(with(report.copy(isMissed = true), onTime), now))
        assertEquals(0, onTimeStreak(with(onTime, report.copy(isMissed = true, dueAt = essay.dueAt.plusHours(1))), now))
    }

    @Test
    fun missedWorkAndTheReminderAreSaved() {
        val data = with(report.copy(isMissed = true)).let {
            it.copy(reminders = it.reminders.copy(overdue = CheckIn(LocalTime.of(20, 30), isOn = false)))
        }
        val text = appDataToJson(data)
        assertEquals(data, appDataFromJson(text))

        // A file from version 1.6.3 does not have them
        val oldText = text.replace(Regex("\"isMissed\":true,?"), "").replace(Regex("\"overdueReminder\":\\{[^}]*\\},?"), "")
            .replace(",}", "}")
        assertFalse(oldText.contains("isMissed") || oldText.contains("overdueReminder"))
        assertEquals(with(report), appDataFromJson(oldText))
    }
}
