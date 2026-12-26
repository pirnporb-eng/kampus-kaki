package com.joe.week14.logic

import com.joe.week14.data.AppData
import com.joe.week14.data.Deadline
import com.joe.week14.data.isExam
import java.time.LocalDateTime
import java.time.LocalTime

// Deadline reminders that ring together become one notification, and none of them ring at night.

private val NIGHT_STARTS = LocalTime.of(22, 0)
private val NIGHT_ENDS = LocalTime.of(7, 0)

private const val LINES_IN_REMINDER = 5 // more lines than this do not fit in a notification

/** A time at night becomes 10 PM before it, so a reminder is early and never late. Other times stay the same. */
fun outsideTheNight(time: LocalDateTime): LocalDateTime = when {
    time.toLocalTime() > NIGHT_STARTS -> time.toLocalDate().atTime(NIGHT_STARTS)
    time.toLocalTime() < NIGHT_ENDS -> time.toLocalDate().minusDays(1).atTime(NIGHT_STARTS)
    else -> time
}

/** "Assignment: Report (Physics)" for one deadline, or "4 deadlines coming up". */
fun deadlineTitle(deadlines: List<Deadline>): String {
    val only = deadlines.singleOrNull() ?: return "${deadlines.size} deadlines coming up"
    return "${only.type.label}: ${nameWithCourse(only)}"
}

/** When it is due. Several deadlines get a line each, with the first one on top. */
fun deadlineMessage(deadlines: List<Deadline>, now: LocalDateTime): String {
    val only = deadlines.singleOrNull()
    if (only != null) return dueSentence(now, only.dueAt, only.type.isExam)

    val lines = deadlines.sortedBy { it.dueAt }.take(LINES_IN_REMINDER).map { deadline ->
        val due = dueSentence(now, deadline.dueAt, deadline.type.isExam).replaceFirstChar { it.lowercase() }
        "${nameWithCourse(deadline)}: $due"
    }
    val more = deadlines.size - lines.size
    return (if (more > 0) lines + "and $more more" else lines).joinToString("\n")
}

/** What a check-in adds when it rings together with a deadline reminder, so that only one notification comes. */
fun checkInExtra(data: AppData, now: LocalDateTime): String =
    listOf(classSummary(data, now), lateSummary(data, now)).filter { it.isNotEmpty() }.joinToString(" ")

private fun nameWithCourse(deadline: Deadline): String =
    if (deadline.course.isBlank()) deadline.title else "${deadline.title} (${deadline.course})"
