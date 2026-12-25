package com.joe.week14.logic

import com.joe.week14.data.AppData
import com.joe.week14.data.Deadline
import com.joe.week14.data.SubjectPlan
import com.joe.week14.data.hasMarks
import com.joe.week14.data.isFinal
import kotlin.math.ceil
import kotlin.math.round

/** The marks of one subject, added up. All numbers are percent of the whole subject. */
data class SubjectMarks(
    val course: String,
    val plan: SubjectPlan?,      // null until the student answers how the subject ends
    val work: List<Deadline>,
    val earned: Double,          // percent already collected
    val marked: Double,          // percent that has been marked so far
    val finalWeight: Double,     // how much the final is worth
    val planned: Double,         // total weightage entered, which should reach 100
    val isFinalMarked: Boolean,
)

/** What the student needs on the final. All numbers are percent of the whole subject. */
data class FinalNeed(
    val finalWeight: Double,
    val safeGoal: Double,         // the target plus the spare marks, such as 80 + 5 = 85
    val neededToBeSafe: Double,   // needed on the final to reach the safe goal
    val neededForTarget: Double,  // needed on the final to only just reach the target
    val unmarkedCoursework: Double,
    val bestPossible: Double,     // the total if everything left gets full marks
)

/** "mat 102" and "MAT102" become the same key, so they count as one subject. */
fun subjectKey(course: String): String = course.filterNot { it.isWhitespace() }.uppercase()

/** Every subject the student has typed so far, without repeats. */
fun knownCourses(data: AppData): List<String> =
    (data.deadlines.map { it.course } + data.classes.map { it.course })
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinctBy { subjectKey(it) }
        .sorted()

/** How many percent of the subject this work earned. 17 out of 20, worth 10%, earns 8.5. Missed work earns 0. */
fun earnedPercent(deadline: Deadline): Double? {
    val weight = deadline.weight ?: return null
    if (deadline.isMissed && deadline.marksGot == null) return 0.0
    val got = deadline.marksGot ?: return null
    val total = deadline.marksTotal ?: return null
    return got / total * weight
}

/** Adds up the marks for each subject. */
fun marksBySubject(data: AppData): List<SubjectMarks> = knownCourses(data).map { course ->
    val key = subjectKey(course)
    val plan = data.subjects.find { it.key == key }
    val work = data.deadlines.filter { it.type.hasMarks && subjectKey(it.course) == key }.sortedBy { it.dueAt }
    val marked = work.filter { earnedPercent(it) != null }

    // Use the weightage on the final itself. If it has none, use the one from the subject's goal.
    val finals = work.filter { it.type.isFinal }
    val weightOnFinals = finals.sumOf { it.weight ?: 0.0 }
    val finalWeight = if (weightOnFinals > 0) weightOnFinals else plan?.finalWeight ?: 0.0
    val courseworkWeight = work.filter { !it.type.isFinal }.sumOf { it.weight ?: 0.0 }

    SubjectMarks(
        course = course,
        plan = plan,
        work = work,
        earned = marked.sumOf { earnedPercent(it) ?: 0.0 },
        marked = marked.sumOf { it.weight ?: 0.0 },
        finalWeight = finalWeight,
        planned = courseworkWeight + finalWeight,
        isFinalMarked = finals.isNotEmpty() && finals.all { earnedPercent(it) != null },
    )
}

/**
 * Works out what the student needs on the final.
 * Coursework that is not marked yet is a guess: we assume the student scores the safe goal in it.
 * Example: 45 earned, goal 85, final worth 40 and nothing else left, so 85 - 45 = 40 is needed.
 */
fun finalNeed(subject: SubjectMarks): FinalNeed? {
    val plan = subject.plan ?: return null
    if (subject.isFinalMarked || subject.finalWeight <= 0) return null

    val safeGoal = (plan.targetMark + plan.spareMarks).coerceAtMost(100.0)
    val unmarkedCoursework = (100 - subject.finalWeight - subject.marked).coerceAtLeast(0.0)
    val beforeFinal = subject.earned + unmarkedCoursework * safeGoal / 100
    return FinalNeed(
        finalWeight = subject.finalWeight,
        safeGoal = safeGoal,
        neededToBeSafe = safeGoal - beforeFinal,
        neededForTarget = plan.targetMark - beforeFinal,
        unmarkedCoursework = unmarkedCoursework,
        bestPossible = subject.earned + unmarkedCoursework + subject.finalWeight,
    )
}

/** Explains what is wrong with the typed numbers, or returns null when they are fine. */
fun marksProblem(weight: String, got: String, total: String): String? {
    if (listOf(weight, got, total).any { it.isNotBlank() && !isNumber(it) }) return "Use numbers only, such as 17 or 17.5."
    if ((weight.toDoubleOrNull() ?: 0.0) > 100) return "Weightage cannot be more than 100%."
    if (got.isBlank() != total.isBlank()) return "Fill in both the marks you got and what they are out of."
    if (total.toDoubleOrNull() == 0.0) return "The marks cannot be out of 0."
    if (got.isNotBlank() && weight.isBlank()) return "Add the weightage too, so the app can count these marks."
    return null
}

fun isNumber(text: String): Boolean {
    val number = text.toDoubleOrNull() ?: return false
    return number.isFinite() && number >= 0
}

/** 8.0 -> "8", 8.25 -> "8.3", null -> "" */
fun numberText(number: Double?): String {
    if (number == null) return ""
    val rounded = round(number * 10) / 10
    return if (rounded == round(rounded)) rounded.toLong().toString() else rounded.toString()
}

/** Rounds up, so the app never says you need less than you really do. 33.31 -> "33.4" */
fun neededText(number: Double): String = numberText(ceil(number * 10 - 0.0001) / 10)
