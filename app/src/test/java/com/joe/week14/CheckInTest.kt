package com.joe.week14

import com.joe.week14.data.AppData
import com.joe.week14.data.CheckIn
import com.joe.week14.data.ClassSession
import com.joe.week14.data.Deadline
import com.joe.week14.data.DeadlineType
import com.joe.week14.data.Semester
import com.joe.week14.logic.checkInMessage
import com.joe.week14.logic.checkInTitle
import com.joe.week14.logic.isCheckInDue
import com.joe.week14.logic.nextCheckIn
import com.joe.week14.logic.nextWakeUp
import com.joe.week14.logic.ringText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

class CheckInTest {
    private val monday = LocalDate.of(2027, 1, 4)
    private val data = AppData(
        semester = Semester(monday),
        userName = "Joe",
        classes = listOf(ClassSession(1, "MAT102", DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(11, 0))),
        deadlines = listOf(
            Deadline(1, "Titration", "CHM101", DeadlineType.LAB_REPORT, monday.plusDays(1).atTime(23, 59)),
            Deadline(2, "Quiz 1", "MAT102", DeadlineType.QUIZ, monday.plusDays(3).atTime(9, 0)),
        ),
    )

    @Test
    fun ringsFourTimesADay() {
        val times = generateSequence(monday.atStartOfDay()) { nextCheckIn(data, it) }.drop(1).take(5).toList()
        assertEquals(
            listOf(monday.atTime(7, 0), monday.atTime(12, 0), monday.atTime(17, 0), monday.atTime(22, 0), monday.plusDays(1).atTime(7, 0)),
            times,
        )
        assertEquals(monday.atTime(7, 0), nextWakeUp(data, monday.atTime(6, 59)))
    }

    @Test
    fun aCheckInCanBeTurnedOff() {
        val onlyNoon = data.reminders.copy(checkIns = listOf(CheckIn(LocalTime.of(7, 0), false), CheckIn(LocalTime.of(12, 0))))
        assertEquals(monday.atTime(12, 0), nextCheckIn(data.copy(reminders = onlyNoon), monday.atStartOfDay()))
        val none = data.reminders.copy(checkIns = emptyList())
        assertNull(nextCheckIn(data.copy(reminders = none), monday.atStartOfDay()))
    }

    @Test
    fun stopsAfterTheSemester() = assertNull(nextCheckIn(data, LocalDate.of(2027, 4, 11).atTime(22, 0)))

    @Test
    fun ringsOnceAndNotHoursLate() {
        val seven = monday.atTime(7, 0)
        assertTrue(isCheckInDue(data, seven.minusMinutes(1), seven))
        assertFalse(isCheckInDue(data, seven, seven.plusMinutes(30)))
        assertFalse(isCheckInDue(data, seven.minusMinutes(1), seven.plusHours(3))) // the phone was off
    }

    @Test
    fun saysWhatIsComing() {
        assertEquals("Good morning, Joe", checkInTitle(data, monday.atTime(7, 0)))
        assertEquals(
            "Classes today: MAT102 9:00 AM. Next: Titration, due tomorrow, 11:59 PM. 1 more in the next 7 days.",
            checkInMessage(data, monday.atTime(7, 0)),
        )
        assertEquals(
            "No classes tomorrow. Next: Quiz 1, starts tomorrow, 9:00 AM.",
            checkInMessage(data, monday.plusDays(2).atTime(17, 0)),
        )
        // Without the overdue reminder, the check-ins talk about late work
        val noOverdue = data.reminders.copy(overdue = CheckIn(LocalTime.of(18, 0), isOn = false))
        assertEquals(
            "No classes tomorrow. Titration is late. Next: Quiz 1, starts tomorrow, 9:00 AM.",
            checkInMessage(data.copy(reminders = noOverdue), monday.plusDays(2).atTime(17, 0)),
        )
        assertEquals("Nothing new is due in the next 7 days.", checkInMessage(AppData(semester = Semester(monday)), monday.atTime(12, 0)))
    }

    @Test
    fun saysHowLateAReminderWas() {
        val seven = monday.atTime(7, 0)
        assertEquals("Last reminder: Mon 4 Jan, 7:00 AM, on time", ringText(seven, seven.plusSeconds(3)))
        assertEquals("Last reminder: Mon 4 Jan, 7:00 AM, 25 minutes late", ringText(seven, seven.plusMinutes(25)))
    }
}
