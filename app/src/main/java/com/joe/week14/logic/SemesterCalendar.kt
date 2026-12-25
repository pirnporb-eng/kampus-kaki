package com.joe.week14.logic

import com.joe.week14.data.Semester
import com.joe.week14.data.TEACHING_WEEKS
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Where a date falls in the semester. */
sealed interface SemesterPosition {
    data class BeforeStart(val daysUntilStart: Int) : SemesterPosition
    data class Teaching(val week: Int) : SemesterPosition
    data class OnBreak(val nextWeek: Int) : SemesterPosition
    data object Finished : SemesterPosition
}

/** The first day of a teaching week. Weeks after the break are pushed later by the break. */
fun Semester.firstDayOfWeek(week: Int): LocalDate {
    val weeksOfBreakBefore = if (week > breakAfterWeek) breakWeeks else 0
    return firstDay.plusWeeks((week - 1L) + weeksOfBreakBefore)
}

/** The last day of W14. */
fun Semester.lastTeachingDay(): LocalDate = firstDayOfWeek(TEACHING_WEEKS).plusDays(6)

fun Semester.positionOn(date: LocalDate): SemesterPosition {
    if (date < firstDay) {
        return SemesterPosition.BeforeStart(ChronoUnit.DAYS.between(date, firstDay).toInt())
    }
    for (week in 1..TEACHING_WEEKS) {
        val start = firstDayOfWeek(week)
        if (date < start) return SemesterPosition.OnBreak(nextWeek = week)
        if (date < start.plusWeeks(1)) return SemesterPosition.Teaching(week)
    }
    return SemesterPosition.Finished
}
