package com.joe.week14.logic

import com.joe.week14.data.Bus
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.util.Locale

/** One bus on one real date. */
data class UpcomingBus(val bus: Bus, val leavesAt: LocalDateTime) {
    /** The moment it is too late: when the bus leaves, or when the 7:15 to 8:30 kind of time ends. */
    val lastChance: LocalDateTime
        get() = if (bus.until == null) leavesAt else leavesAt.toLocalDate().atTime(bus.until)
}

fun busesOn(buses: List<Bus>, date: LocalDate): List<UpcomingBus> =
    buses
        .filter { date.dayOfWeek in it.days }
        .map { UpcomingBus(it, date.atTime(it.time)) }

/** The next bus from now. Looks up to one week ahead. */
fun nextBus(buses: List<Bus>, now: LocalDateTime): UpcomingBus? =
    (0L..7L)
        .flatMap { day -> busesOn(buses, now.toLocalDate().plusDays(day)) }
        .filter { it.lastChance > now }
        .minByOrNull { it.leavesAt }

/** "9:30 AM", or "7:15 AM to 8:30 AM" when buses come and go. */
fun busTimeText(bus: Bus): String =
    if (bus.until == null) timeText(bus.time) else "${timeText(bus.time)} to ${timeText(bus.until)}"

/** The notification text, such as "Leaves in 15 minutes, 9:30 AM". */
fun busSentence(upcoming: UpcomingBus, now: LocalDateTime): String {
    val until = upcoming.bus.until ?: return soonSentence("Leaves", now, upcoming.leavesAt)
    return "${soonSentence("Buses start", now, upcoming.leavesAt)}, until ${timeText(until)}"
}

private val weekdays = setOf(
    DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY,
)

/** "Every day", "Mon to Fri" or "Mon, Wed". */
fun daysText(days: Set<DayOfWeek>): String = when (days) {
    DayOfWeek.entries.toSet() -> "Every day"
    weekdays -> "Mon to Fri"
    else -> days.sorted().joinToString(", ") { it.getDisplayName(TextStyle.SHORT, Locale.ENGLISH) }
}
