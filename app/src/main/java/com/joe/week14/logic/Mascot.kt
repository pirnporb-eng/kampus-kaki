package com.joe.week14.logic

import com.joe.week14.data.AppData
import com.joe.week14.data.isExam
import com.joe.week14.data.isOpen
import java.time.LocalDateTime

/** How the mascot feels. ui/MascotPicture.kt draws each one. */
enum class Mood(val lines: List<String>) {
    RELAXED(
        listOf("Nothing urgent. Go lepak first.", "So free ah? Enjoy la.", "All under control, boss.")
    ),
    FOCUSED(
        listOf("Something is due soon. Slowly slowly can.", "One by one, we settle it.", "Start now, sleep early later.")
    ),
    PANIC(
        listOf("Aiyo, so many things due!", "No more Netflix. Work first!", "Breathe in, open laptop.")
    ),
    PARTY(
        listOf("Settled! Power la you.", "One down. Steady!", "Wah, so hardworking one!")
    ),
}

/** Late work or three things due within three days makes the mascot panic. */
fun moodFor(data: AppData, now: LocalDateTime): Mood {
    val notDone = data.deadlines.filter { it.isOpen }
    val late = overdueWork(data, now).size
    val soon = notDone.count { it.dueAt > now && it.dueAt <= now.plusDays(3) }
    return when {
        late > 0 || soon >= 3 -> Mood.PANIC
        soon > 0 -> Mood.FOCUSED
        notDone.isEmpty() && data.deadlines.any { it.isDone } -> Mood.PARTY // everything is finished
        else -> Mood.RELAXED
    }
}

/**
 * How many submissions in a row were on time, counting back from the newest.
 * Quizzes and exams are left out, because they are ticked after they happen.
 */
fun onTimeStreak(data: AppData, now: LocalDateTime): Int {
    val finishedOrLate = data.deadlines
        .filter { !it.type.isExam }
        .mapNotNull { deadline ->
            val doneAt = deadline.doneAt
            when {
                deadline.isDone && doneAt != null -> doneAt to (doneAt <= deadline.dueAt)
                // Still late, or missed
                !deadline.isDone && deadline.dueAt <= now -> deadline.dueAt to false
                else -> null // not due yet, or ticked before the app kept the time
            }
        }
    return finishedOrLate
        .sortedByDescending { (time, _) -> time }
        .takeWhile { (_, wasOnTime) -> wasOnTime }
        .size
}
