package com.joe.week14.logic

import com.joe.week14.data.Deadline
import com.joe.week14.data.isExam
import com.joe.week14.data.isFinal
import java.time.Duration
import java.time.LocalDateTime

// The jokes at the end of a reminder. The facts (what and when) are added before them.
// Add your own lines to any list here.

private val finalJokes = listOf(
    "Slow and steady, you can do this one.",
    "Past year papers are calling your name.",
    "Future you will say thank you.",
)
private val examJokes = listOf(
    "Notes won't read themselves la.",
    "Time to open the book you never open.",
    "Study a bit now, cry less later.",
)
private val lastMinuteJokes = listOf(
    "This is not a drill. Go go go!",
    "Close TikTok. Yes, that one also.",
    "Submit first, relax later.",
)
private val submissionJokes = listOf(
    "Don't say I never warn you la.",
    "Start today, no need to panic later.",
    "Your lecturer is waiting. Lovingly.",
    "\"Later\" is not a time, boss.",
)
private val classJokes = listOf(
    "Front row still empty, just saying.",
    "Go early, got nice seat.",
    "Attendance also counts, you know.",
)
private val busJokes = listOf(
    "The bus won't wait, even for you.",
    "Shoes on, let's go!",
    "Miss this one and you exercise for free.",
)
private val weeklyJokes = listOf(
    "Two minutes only, promise.",
    "Do it before you forget. You will forget.",
)

private val checkInJokes = listOf(
    "Drink water also ya.",
    "Kaki is watching. Nicely.",
    "One small task now, big nap later.",
    "Have you eaten? Priorities.",
)

/** Changes from hour to hour, so the same task doesn't get the same joke every time. */
private fun pick(jokes: List<String>, now: LocalDateTime, extra: Int = 0): String =
    jokes[(now.dayOfYear + now.hour + extra) % jokes.size]

fun deadlineJoke(deadline: Deadline, now: LocalDateTime): String {
    val hoursLeft = Duration.between(now, deadline.dueAt).toHours()
    val jokes = when {
        deadline.dueAt <= now -> return "" // it is already late, so no jokes
        deadline.type.isFinal -> finalJokes
        deadline.type.isExam -> examJokes
        hoursLeft < 6 -> lastMinuteJokes
        else -> submissionJokes
    }
    return pick(jokes, now, extra = deadline.id)
}

fun classJoke(now: LocalDateTime): String = pick(classJokes, now, extra = now.minute)
fun busJoke(now: LocalDateTime): String = pick(busJokes, now, extra = now.minute)
fun weeklyJoke(now: LocalDateTime): String = pick(weeklyJokes, now)
fun checkInJoke(now: LocalDateTime): String = pick(checkInJokes, now)
