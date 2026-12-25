package com.joe.week14.logic

import com.joe.week14.data.AppData
import com.joe.week14.data.isExam
import java.time.LocalDate
import java.time.LocalDateTime

// A check-in is a short summary that comes a few times a day, such as at 7 AM and 12 PM.

private const val EVENING_STARTS = 17 // from 5 PM, a finished day talks about tomorrow

/** A check-in that is this late is old news, so it is skipped. */
private const val LATE_HOURS = 1L

/** The next check-in, or null when all are off or the semester is over. */
fun nextCheckIn(data: AppData, after: LocalDateTime): LocalDateTime? {
    val lastDay = lastUsefulDay(data) ?: return null
    val today = after.toLocalDate()
    return listOf(today, today.plusDays(1))
        .flatMap { date -> data.reminders.checkIns.filter { it.isOn }.map { date.atTime(it.time) } }
        .filter { it > after && it.toLocalDate() <= lastDay }
        .minOrNull()
}

/** True when a check-in rang after [after] and up to [until]. */
fun isCheckInDue(data: AppData, after: LocalDateTime, until: LocalDateTime): Boolean {
    val next = nextCheckIn(data, maxOf(after, until.minusHours(LATE_HOURS))) ?: return false
    return next <= until
}

/** "Good morning, Joe" */
fun checkInTitle(data: AppData, now: LocalDateTime): String {
    val greeting = when (now.hour) {
        in 0..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        else -> "Good evening"
    }
    return if (data.userName.isBlank()) greeting else "$greeting, ${data.userName}"
}

/** The classes that are left, then what is due in the next 7 days. */
fun checkInMessage(data: AppData, now: LocalDateTime): String =
    listOf(classSummary(data, now), lateSummary(data, now), dueSummary(data, now))
        .filter { it.isNotEmpty() }
        .joinToString(" ")

private fun classSummary(data: AppData, now: LocalDateTime): String {
    fun classesText(date: LocalDate) = classesOn(data, date)
        .filter { it.startsAt > now }
        .sortedBy { it.startsAt }
        .joinToString(", ") { "${it.session.course} ${timeText(it.session.startsAt)}" }

    val today = now.toLocalDate()
    val todayText = classesText(today)
    val tomorrowText = classesText(today.plusDays(1))
    return when {
        todayText.isNotEmpty() -> "Classes today: $todayText."
        now.hour < EVENING_STARTS -> "" // no more classes today, so there is nothing to say
        tomorrowText.isNotEmpty() -> "Classes tomorrow: $tomorrowText."
        else -> "No classes tomorrow."
    }
}

private fun lateSummary(data: AppData, now: LocalDateTime): String {
    if (data.reminders.overdue.isOn) return "" // late work has its own reminder, so don't say it five times a day
    val late = overdueWork(data, now)
    return when (late.size) {
        0 -> ""
        1 -> "${late.single().title} is late."
        else -> "${late.size} things are late."
    }
}

private fun dueSummary(data: AppData, now: LocalDateTime): String {
    val dueSoon = data.deadlines
        .filter { !it.isDone && it.dueAt > now && it.dueAt <= now.plusWeeks(1) }
        .sortedBy { it.dueAt }
    val first = dueSoon.firstOrNull() ?: return "Nothing new is due in the next 7 days."
    val sentence = dueSentence(now, first.dueAt, first.type.isExam).replaceFirstChar { it.lowercase() }
    val more = if (dueSoon.size > 1) " ${dueSoon.size - 1} more in the next 7 days." else ""
    return "Next: ${first.title}, $sentence.$more"
}
