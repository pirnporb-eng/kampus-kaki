package com.joe.week14

import com.joe.week14.data.Semester
import com.joe.week14.logic.SemesterPosition
import com.joe.week14.logic.lastTeachingDay
import com.joe.week14.logic.positionOn
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class SemesterCalendarTest {
    private val start = LocalDate.of(2027, 1, 4) // a Monday
    private val noBreak = Semester(start)
    private val withBreak = Semester(start, breakAfterWeek = 7, breakWeeks = 1)

    @Test
    fun countsDaysBeforeWeekOne() {
        assertEquals(SemesterPosition.BeforeStart(1), noBreak.positionOn(start.minusDays(1)))
    }

    @Test
    fun weekChangesAfterSevenDays() {
        assertEquals(SemesterPosition.Teaching(1), noBreak.positionOn(start))
        assertEquals(SemesterPosition.Teaching(1), noBreak.positionOn(start.plusDays(6)))
        assertEquals(SemesterPosition.Teaching(2), noBreak.positionOn(start.plusDays(7)))
    }

    @Test
    fun breakDoesNotCountAsAWeek() {
        val breakStart = start.plusWeeks(7)
        assertEquals(SemesterPosition.Teaching(7), withBreak.positionOn(breakStart.minusDays(1)))
        assertEquals(SemesterPosition.OnBreak(nextWeek = 8), withBreak.positionOn(breakStart))
        assertEquals(SemesterPosition.Teaching(8), withBreak.positionOn(breakStart.plusWeeks(1)))
    }

    @Test
    fun semesterEndsAfterWeekFourteen() {
        assertEquals(LocalDate.of(2027, 4, 11), noBreak.lastTeachingDay())
        assertEquals(LocalDate.of(2027, 4, 18), withBreak.lastTeachingDay())
        assertEquals(SemesterPosition.Teaching(14), withBreak.positionOn(withBreak.lastTeachingDay()))
        assertEquals(SemesterPosition.Finished, withBreak.positionOn(withBreak.lastTeachingDay().plusDays(1)))
    }
}
