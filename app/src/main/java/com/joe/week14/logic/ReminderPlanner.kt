package com.joe.week14.logic

import com.joe.week14.data.AppData
import com.joe.week14.data.ClassSession
import com.joe.week14.data.Deadline
import com.joe.week14.data.isFinal
import com.joe.week14.data.isOpen
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.TemporalAdjusters

// This file only decides WHEN to remind and WHAT to say.
// Setting alarms and showing notifications is in the "reminders" folder.

/** Finals need more time, so they always get these earlier reminders too. */
private val extraFinalHours = listOf(14 * 24L, 7 * 24L)

/** Every time the app should remind the student about this deadline. */
fun reminderTimes(deadline: Deadline, data: AppData): List<LocalDateTime> {
    if (!deadline.isOpen) return emptyList()
    val hoursBefore = data.reminders.leadTimes.map { it.hours }.toMutableSet()
    if (deadline.type.isFinal) hoursBefore += extraFinalHours
    return hoursBefore.map { hours -> outsideTheNight(deadline.dueAt.minusHours(hours)) }.distinct()
}

/** The deadlines that had a reminder after [after], up to and including [until]. */
fun deadlinesToRemind(data: AppData, after: LocalDateTime, until: LocalDateTime): List<Deadline> =
    data.deadlines
        .filter { deadline -> reminderTimes(deadline, data).any { it > after && it <= until } }
        .sortedBy { it.dueAt }

/** The last day the weekly reminder and the check-ins are useful: the end of W14 or the last final. */
fun lastUsefulDay(data: AppData): LocalDate? {
    val semester = data.semester ?: return null
    val lastFinal = data.deadlines
        .filter { it.type.isFinal }
        .maxOfOrNull { it.dueAt.toLocalDate() }
    val lastTeachingDay = semester.lastTeachingDay()
    return if (lastFinal != null && lastFinal > lastTeachingDay) lastFinal else lastTeachingDay
}

/** The next "update your schedule" reminder, or null when the semester is over. */
fun nextWeeklyReminder(data: AppData, after: LocalDateTime): LocalDateTime? {
    val lastDay = lastUsefulDay(data) ?: return null
    val day = after.toLocalDate().with(TemporalAdjusters.nextOrSame(data.reminders.weeklyDay))
    var next = day.atTime(data.reminders.weeklyTime)
    if (next <= after) next = next.plusWeeks(1)
    return if (next.toLocalDate() <= lastDay) next else null
}

/** One class on one real date. */
data class UpcomingClass(val session: ClassSession, val startsAt: LocalDateTime)

/** The classes on this date. There are none before W1, during the break or after W14. */
fun classesOn(data: AppData, date: LocalDate): List<UpcomingClass> {
    val semester = data.semester ?: return emptyList()
    if (semester.positionOn(date) !is SemesterPosition.Teaching) return emptyList()
    return data.classes
        .filter { it.day == date.dayOfWeek }
        .map { UpcomingClass(it, date.atTime(it.startsAt)) }
}

private fun classReminderTimes(upcoming: UpcomingClass, data: AppData): List<LocalDateTime> =
    data.reminders.classLeadTimes.map { upcoming.startsAt.minusMinutes(it.minutes) }

/** The next class reminder, or null when there are no more. */
fun nextClassReminder(data: AppData, after: LocalDateTime): LocalDateTime? {
    if (data.classes.isEmpty()) return null
    return nextDailyReminder(data, after) { date ->
        classesOn(data, date).flatMap { classReminderTimes(it, data) }
    }
}

/** Classes that had a reminder after [after] and up to [until], and have not started yet. */
fun classesToRemind(data: AppData, after: LocalDateTime, until: LocalDateTime): List<UpcomingClass> =
    (classesOn(data, until.toLocalDate()) + classesOn(data, until.toLocalDate().plusDays(1)))
        .filter { it.startsAt > until }
        .filter { upcoming -> classReminderTimes(upcoming, data).any { it > after && it <= until } }

private fun busReminderTimes(upcoming: UpcomingBus, data: AppData): List<LocalDateTime> =
    data.reminders.busLeadTimes.map { upcoming.leavesAt.minusMinutes(it.minutes) }

/** Buses with their reminder on. Only in teaching weeks, because these are lecture buses. */
private fun busesToWatchOn(data: AppData, date: LocalDate): List<UpcomingBus> {
    val semester = data.semester ?: return emptyList()
    if (semester.positionOn(date) !is SemesterPosition.Teaching) return emptyList()
    return busesOn(data.buses, date).filter { it.bus.remindMe }
}

/** The next bus reminder, or null when there are no more. */
fun nextBusReminder(data: AppData, after: LocalDateTime): LocalDateTime? {
    if (data.buses.isEmpty()) return null
    return nextDailyReminder(data, after) { date ->
        busesToWatchOn(data, date).flatMap { busReminderTimes(it, data) }
    }
}

/** Buses that had a reminder after [after] and up to [until], and have not left yet. */
fun busesToRemind(data: AppData, after: LocalDateTime, until: LocalDateTime): List<UpcomingBus> =
    (busesToWatchOn(data, until.toLocalDate()) + busesToWatchOn(data, until.toLocalDate().plusDays(1)))
        .filter { it.leavesAt > until }
        .filter { upcoming -> busReminderTimes(upcoming, data).any { it > after && it <= until } }

/**
 * Looks one day at a time for the first reminder after [after], until the semester is over.
 * It also looks at the day after, because a bus at 12:05 AM has its reminder the evening before.
 */
private fun nextDailyReminder(
    data: AppData,
    after: LocalDateTime,
    timesOn: (LocalDate) -> List<LocalDateTime>,
): LocalDateTime? {
    val lastDay = lastUsefulDay(data) ?: return null
    var date = after.toLocalDate()
    while (date <= lastDay) {
        val next = (timesOn(date) + timesOn(date.plusDays(1))).filter { it > after }.minOrNull()
        if (next != null) return next
        date = date.plusDays(1)
    }
    return null
}

/** The next moment the app must wake up, or null if there is nothing left to remind about. */
fun nextWakeUp(data: AppData, after: LocalDateTime): LocalDateTime? {
    val deadlineTimes = data.deadlines
        .flatMap { reminderTimes(it, data) }
        .filter { it > after }
    val otherTimes = listOfNotNull(
        nextWeeklyReminder(data, after),
        nextClassReminder(data, after),
        nextBusReminder(data, after),
        nextCheckIn(data, after),
        nextOverdueReminder(data, after),
    )
    return (deadlineTimes + otherTimes).minOrNull()
}

/** The student's own next reminder of each kind, for the real test in Settings. Null when there is none. */
data class NextReminders(
    val deadlines: Pair<List<Deadline>, LocalDateTime>?, // the deadlines that ring together, and when
    val classes: Pair<UpcomingClass, LocalDateTime>?,
    val bus: Pair<UpcomingBus, LocalDateTime>?,
) {
    val isEmpty: Boolean get() = deadlines == null && classes == null && bus == null
}

fun nextReminders(data: AppData, now: LocalDateTime): NextReminders {
    val deadlines = data.deadlines.flatMap { reminderTimes(it, data) }.filter { it > now }.minOrNull()?.let { ringsAt ->
        deadlinesToRemind(data, ringsAt.minusSeconds(1), ringsAt) to ringsAt
    }
    val session = nextClassReminder(data, now)?.let { ringsAt ->
        classesToRemind(data, ringsAt.minusSeconds(1), ringsAt).firstOrNull()?.to(ringsAt)
    }
    val bus = nextBusReminder(data, now)?.let { ringsAt ->
        busesToRemind(data, ringsAt.minusSeconds(1), ringsAt).firstOrNull()?.to(ringsAt)
    }
    return NextReminders(deadlines, session, bus)
}

/** True from the weekly reminder until the student says the schedule is up to date. */
fun isScheduleCheckDue(data: AppData, now: LocalDateTime): Boolean {
    val lastCheck = data.lastScheduleCheck ?: return false
    val next = nextWeeklyReminder(data, lastCheck) ?: return false
    return next <= now
}

/** The text of the weekly notification. */
fun weeklyMessage(data: AppData, now: LocalDateTime): String {
    val semester = data.semester ?: return ""
    val tomorrow = now.toLocalDate().plusDays(1)
    val weekText = when (val position = semester.positionOn(tomorrow)) {
        is SemesterPosition.BeforeStart -> "Week 1 starts ${dateText(semester.firstDay)}."
        is SemesterPosition.Teaching ->
            if (tomorrow == semester.firstDayOfWeek(position.week)) "W${position.week} of W14 starts tomorrow."
            else "You are in W${position.week} of W14."
        is SemesterPosition.OnBreak ->
            "It is the mid-semester break. W${position.nextWeek} starts ${dateText(semester.firstDayOfWeek(position.nextWeek))}."
        SemesterPosition.Finished -> "Teaching weeks are over."
    }
    val dueSoon = data.deadlines.count { !it.isDone && it.dueAt > now && it.dueAt <= now.plusWeeks(1) }
    val dueText = when (dueSoon) {
        0 -> "Nothing is due in the next 7 days."
        1 -> "1 thing is due in the next 7 days."
        else -> "$dueSoon things are due in the next 7 days."
    }
    return "$weekText $dueText Add anything new your lecturers gave you."
}
