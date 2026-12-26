package com.joe.week14

import com.joe.week14.data.AppData
import com.joe.week14.data.Deadline
import com.joe.week14.data.DeadlineType
import com.joe.week14.data.LeadTime
import com.joe.week14.data.ReminderSettings
import com.joe.week14.data.Semester
import com.joe.week14.logic.checkInExtra
import com.joe.week14.logic.deadlineMessage
import com.joe.week14.logic.deadlineTitle
import com.joe.week14.logic.deadlinesToRemind
import com.joe.week14.logic.nextReminders
import com.joe.week14.logic.nextWakeUp
import com.joe.week14.logic.outsideTheNight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class DeadlineRemindersTest {
    private val friday = LocalDate.of(2026, 12, 25)
    private val tenPm = friday.atTime(22, 0)

    // Four deadlines that used to ring one by one around midnight
    private val deadlines = listOf(
        Deadline(1, "Assignment 2", "Quality", DeadlineType.ASSIGNMENT, LocalDateTime.of(2026, 12, 27, 0, 0)),
        Deadline(2, "Assignment 1", "Fundamentals", DeadlineType.ASSIGNMENT, LocalDateTime.of(2026, 12, 28, 23, 59)),
        Deadline(3, "Tutorial 2", "Physics", DeadlineType.TUTORIAL, LocalDateTime.of(2027, 1, 1, 23, 59)),
        Deadline(4, "Tutorial 3", "Physics", DeadlineType.TUTORIAL, LocalDateTime.of(2027, 1, 1, 23, 59)),
    )
    private val data = AppData(
        semester = Semester(LocalDate.of(2026, 10, 5)),
        deadlines = deadlines,
        reminders = ReminderSettings(leadTimes = LeadTime.entries.toSet()),
    )

    @Test
    fun aTimeAtNightMovesToTenPmBefore() {
        assertEquals(tenPm, outsideTheNight(friday.atTime(23, 59)))
        assertEquals(tenPm, outsideTheNight(friday.plusDays(1).atTime(0, 0)))
        assertEquals(tenPm, outsideTheNight(friday.plusDays(1).atTime(6, 59)))
    }

    @Test
    fun aTimeInTheDayStaysTheSame() {
        for (time in listOf(friday.atTime(7, 0), friday.atTime(20, 59), tenPm)) assertEquals(time, outsideTheNight(time))
    }

    @Test
    fun remindersAroundMidnightRingTogetherAtTenPm() {
        assertEquals(tenPm, nextWakeUp(data, friday.atTime(17, 0)))
        assertEquals(deadlines, deadlinesToRemind(data, friday.atTime(17, 0), tenPm))
        assertEquals(deadlines to tenPm, nextReminders(data, friday.atTime(17, 0)).deadlines)
        // and nothing until the check-in in the morning
        assertTrue(deadlinesToRemind(data, tenPm, friday.plusDays(1).atTime(7, 0)).isEmpty())
        assertEquals(friday.plusDays(1).atTime(7, 0), nextWakeUp(data, tenPm))
    }

    @Test
    fun severalDeadlinesGetALineEach() {
        assertEquals("4 deadlines coming up", deadlineTitle(deadlines))
        assertEquals(
            "Assignment 2 (Quality): due in 2 days: Sun 27 Dec, 12:00 AM\n" +
                "Assignment 1 (Fundamentals): due in 3 days: Mon 28 Dec, 11:59 PM\n" +
                "Tutorial 2 (Physics): due in 7 days: Fri 1 Jan, 11:59 PM\n" +
                "Tutorial 3 (Physics): due in 7 days: Fri 1 Jan, 11:59 PM",
            deadlineMessage(deadlines, tenPm),
        )
        assertEquals("No classes tomorrow.", checkInExtra(data, tenPm))
    }

    @Test
    fun aLongListIsCut() {
        val many = (1..7).map { deadlines[0].copy(id = it) }
        val lines = deadlineMessage(many, tenPm).lines()
        assertEquals(6, lines.size)
        assertEquals("and 2 more", lines.last())
    }

    @Test
    fun oneDeadlineReadsAsBefore() {
        val one = deadlines.take(1)
        assertEquals("Assignment: Assignment 2 (Quality)", deadlineTitle(one))
        assertEquals("Due in 2 days: Sun 27 Dec, 12:00 AM", deadlineMessage(one, tenPm))
    }
}
