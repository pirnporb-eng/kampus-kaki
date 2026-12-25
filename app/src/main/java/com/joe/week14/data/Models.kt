package com.joe.week14.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** The number of teaching weeks in a semester (W1 to W14). */
const val TEACHING_WEEKS = 14

enum class DeadlineType(val label: String) {
    ASSIGNMENT("Assignment"),
    TUTORIAL("Tutorial"),
    QUIZ("Quiz"),
    TEST("Test"),
    MIDTERM_TEST("Midterm test"),
    LAB_REPORT("Lab report"),
    LAB_TEST("Lab test"),
    PROJECT("Project"),
    FINAL_PAPER("Final exam"), // keep the name FINAL_PAPER: files saved by version 1.0 use it
    FINAL_ASSESSMENT("Final assessment"),
}

/** False for a tutorial: it must be handed in, but it does not count toward the grade. */
val DeadlineType.hasMarks: Boolean
    get() = this != DeadlineType.TUTORIAL

/** True for something the student sits for at a set time, instead of handing in. */
val DeadlineType.isExam: Boolean
    get() = this in setOf(
        DeadlineType.QUIZ,
        DeadlineType.TEST,
        DeadlineType.MIDTERM_TEST,
        DeadlineType.LAB_TEST,
        DeadlineType.FINAL_PAPER,
    )

/** True for the exam or assessment that ends the subject. */
val DeadlineType.isFinal: Boolean
    get() = this == DeadlineType.FINAL_PAPER || this == DeadlineType.FINAL_ASSESSMENT

/** One thing the student must submit or sit for. */
data class Deadline(
    val id: Int,
    val title: String,
    val course: String,
    val type: DeadlineType,
    val dueAt: LocalDateTime,
    val note: String = "",
    val isDone: Boolean = false,
    val weight: Double? = null,     // how many percent of the subject this is worth, such as 10.0
    val marksGot: Double? = null,   // 17.0 in "17 out of 20"
    val marksTotal: Double? = null, // 20.0 in "17 out of 20"
    val doneAt: LocalDateTime? = null, // when it was ticked, used for the on-time streak
    val isMissed: Boolean = false,     // the student said "Missed it", so it will not be handed in
)

/** True while the student still has to do it. */
val Deadline.isOpen: Boolean
    get() = !isDone && !isMissed

/** One class in the weekly timetable. */
data class ClassSession(
    val id: Int,
    val course: String,
    val day: DayOfWeek,
    val startsAt: LocalTime,
    val endsAt: LocalTime,
    val room: String = "",
)

/** When Week 1 starts, and where the mid-semester break is. */
data class Semester(
    val firstDay: LocalDate,
    val breakAfterWeek: Int = 7,
    val breakWeeks: Int = 0, // 0 means there is no break
)

/** One bus the student can take. It leaves at the same time on each of its days. */
data class Bus(
    val id: Int,
    val stop: String,             // where the student gets on
    val goingTo: String = "",
    val days: Set<DayOfWeek>,
    val time: LocalTime,
    val until: LocalTime? = null, // set when buses come and go from "time" until this time
    val note: String = "",
    val remindMe: Boolean = true,
)

/** The colour and icon of one subject. The numbers are places in the lists in ui/SubjectBadge.kt. */
data class SubjectStyle(val key: String, val color: Int, val icon: Int)

/** How long before a deadline the app can remind the student. */
enum class LeadTime(val label: String, val hours: Long) {
    ONE_WEEK("1 week before", 7 * 24),
    THREE_DAYS("3 days before", 3 * 24),
    ONE_DAY("1 day before", 24),
    THREE_HOURS("3 hours before", 3),
}

/** How long before a class the app can remind the student. */
enum class ClassLeadTime(val label: String, val minutes: Long) {
    ONE_HOUR("1 hour before", 60),
    THIRTY_MINUTES("30 minutes before", 30),
    TEN_MINUTES("10 minutes before", 10),
}

/** How long before a bus the app can remind the student. */
enum class BusLeadTime(val label: String, val minutes: Long) {
    THIRTY_MINUTES("30 minutes before", 30),
    FIFTEEN_MINUTES("15 minutes before", 15),
    FIVE_MINUTES("5 minutes before", 5),
}

/** The student's goal for one subject. */
data class SubjectPlan(
    val key: String,              // see subjectKey() in logic/Marks.kt
    val finalType: DeadlineType,  // FINAL_PAPER (exam) or FINAL_ASSESSMENT
    val finalWeight: Double,      // how many percent the final is worth
    val targetMark: Int = 80,
    val spareMarks: Double = 5.0, // extra marks to aim for, just in case
)

/** The colour styles the student can choose from. */
enum class AppLook(val label: String) {
    NAVY("Navy"),
    FOREST("Forest"),
    BERRY("Berry"),
}

/** A reminder that comes every day at this time, such as a short summary of the day. */
data class CheckIn(val time: LocalTime, val isOn: Boolean = true)

data class ReminderSettings(
    val leadTimes: Set<LeadTime> = setOf(LeadTime.THREE_DAYS, LeadTime.ONE_DAY, LeadTime.THREE_HOURS),
    val classLeadTimes: Set<ClassLeadTime> = setOf(ClassLeadTime.ONE_HOUR, ClassLeadTime.THIRTY_MINUTES),
    val busLeadTimes: Set<BusLeadTime> = setOf(BusLeadTime.THIRTY_MINUTES, BusLeadTime.FIFTEEN_MINUTES),
    val isFunny: Boolean = true, // adds a joke after the facts
    val weeklyDay: DayOfWeek = DayOfWeek.SUNDAY,
    val weeklyTime: LocalTime = LocalTime.of(20, 0),
    val checkIns: List<CheckIn> = listOf(7, 12, 17, 22).map { hour -> CheckIn(LocalTime.of(hour, 0)) },
    val overdue: CheckIn = CheckIn(LocalTime.of(18, 0)), // once a day, only while something is overdue
)

/** Everything the app saves on the phone. */
data class AppData(
    val semester: Semester? = null, // null until the student finishes the welcome screen
    val deadlines: List<Deadline> = emptyList(),
    val classes: List<ClassSession> = emptyList(),
    val subjects: List<SubjectPlan> = emptyList(),
    val styles: List<SubjectStyle> = emptyList(),
    val buses: List<Bus> = emptyList(),
    val reminders: ReminderSettings = ReminderSettings(),
    val look: AppLook = AppLook.NAVY,
    val lastScheduleCheck: LocalDateTime? = null, // last time the student said "my schedule is up to date"
    val userName: String = "", // for the "Welcome, ..." on the home screen
)
