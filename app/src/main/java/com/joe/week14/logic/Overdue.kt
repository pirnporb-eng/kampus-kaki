package com.joe.week14.logic

import com.joe.week14.data.AppData
import com.joe.week14.data.Deadline
import com.joe.week14.data.isExam
import com.joe.week14.data.isOpen
import java.time.Duration
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

// Everything about work that is late: what is overdue, how late it is, and the one reminder a day.
// Quizzes and exams are never overdue, because the student sits for them instead of handing them in.

private const val NAMES_IN_REMINDER = 3 // more names than this do not fit in a notification

/** Work that should have been handed in already, with the oldest first. */
fun overdueWork(data: AppData, now: LocalDateTime): List<Deadline> =
    data.deadlines.filter { it.isOpen && !it.type.isExam && it.dueAt <= now }.sortedBy { it.dueAt }

/** "20 min late", "5 hours late" or "2 days late". From 24 hours on it counts dates, like the countdown does. */
fun lateText(now: LocalDateTime, dueAt: LocalDateTime): String {
    val minutes = Duration.between(dueAt, now).toMinutes()
    return when {
        minutes < 60 -> "${minutes.coerceAtLeast(1)} min late"
        minutes < 24 * 60 -> "${countText(minutes / 60, "hour")} late"
        else -> "${countText(ChronoUnit.DAYS.between(dueAt.toLocalDate(), now.toLocalDate()), "day")} late"
    }
}

/** The next daily overdue reminder. Null when it is off, or when nothing is waiting to be handed in. */
fun nextOverdueReminder(data: AppData, after: LocalDateTime): LocalDateTime? {
    val setting = data.reminders.overdue
    if (!setting.isOn) return null
    val oldest = data.deadlines.filter { it.isOpen && !it.type.isExam }.minOfOrNull { it.dueAt } ?: return null

    // It can only ring once something is late, so start looking from that moment
    val today = maxOf(after, oldest).toLocalDate().atTime(setting.time)
    return if (today > after && today >= oldest) today else today.plusDays(1)
}

/** True when the overdue reminder rang after [after] and up to [until]. */
fun isOverdueReminderDue(data: AppData, after: LocalDateTime, until: LocalDateTime): Boolean {
    val next = nextOverdueReminder(data, after) ?: return false
    return next <= until
}

/** "Lab report 3 is 2 days late" or "3 things are overdue" */
fun overdueTitle(late: List<Deadline>, now: LocalDateTime): String =
    if (late.size == 1) "${late.single().title} is ${lateText(now, late.single().dueAt)}"
    else "${late.size} things are overdue"

fun overdueMessage(late: List<Deadline>, now: LocalDateTime): String {
    if (late.size == 1) return "Submitted it already? Open Kampus Kaki and tick it off."
    val names = late.take(NAMES_IN_REMINDER).joinToString(", ") { "${it.title} (${lateText(now, it.dueAt)})" }
    val more = if (late.size > NAMES_IN_REMINDER) " and ${late.size - NAMES_IN_REMINDER} more" else ""
    return "$names$more. Submitted them already? Open Kampus Kaki and tick them off."
}
