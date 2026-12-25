package com.joe.week14

import com.joe.week14.data.AppData
import com.joe.week14.data.ClassSession
import com.joe.week14.data.Semester
import com.joe.week14.logic.soonSentence
import com.joe.week14.logic.classesToRemind
import com.joe.week14.logic.nextClassReminder
import com.joe.week14.logic.nextWakeUp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class ClassReminderTest {
    private val mondayClass = ClassSession(1, "MAT102", DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(11, 0), "BK3")
    private val data = AppData(
        reminders = noCheckIns,
        semester = Semester(LocalDate.of(2027, 1, 4), breakAfterWeek = 7, breakWeeks = 1),
        classes = listOf(mondayClass),
    )
    private val classStart = LocalDateTime.of(2027, 1, 11, 9, 0) // Monday of W2

    @Test
    fun remindsOneHourAndThirtyMinutesBefore() {
        val first = nextClassReminder(data, classStart.minusDays(1))!!
        val second = nextClassReminder(data, first)!!
        assertEquals(classStart.minusMinutes(60), first)
        assertEquals(classStart.minusMinutes(30), second)
        assertEquals(classStart.plusWeeks(1).minusMinutes(60), nextClassReminder(data, second))
        assertEquals(first, nextWakeUp(data, classStart.minusHours(5)))
    }

    @Test
    fun skipsTheBreakAndStopsAfterWeekFourteen() {
        val lastClassBeforeBreak = LocalDateTime.of(2027, 2, 15, 9, 0)
        assertEquals(
            LocalDateTime.of(2027, 3, 1, 8, 0), // not 22 Feb, which is in the break
            nextClassReminder(data, lastClassBeforeBreak),
        )
        assertNull(nextClassReminder(data, LocalDateTime.of(2027, 4, 12, 9, 0)))
    }

    @Test
    fun aClassThatAlreadyStartedIsNotReminded() {
        val alarm = classStart.minusMinutes(30)
        assertEquals(1, classesToRemind(data, alarm.minusMinutes(1), alarm).size)
        assertTrue(classesToRemind(data, alarm.minusMinutes(1), classStart.plusMinutes(5)).isEmpty())
    }

    @Test
    fun textIsRightEvenWhenTheAlarmIsAMomentLate() {
        assertEquals("Starts in 1 hour, 9:00 AM", soonSentence("Starts", classStart.minusMinutes(60).plusSeconds(2), classStart))
        assertEquals("Starts in 30 minutes, 9:00 AM", soonSentence("Starts", classStart.minusMinutes(30), classStart))
    }
}
