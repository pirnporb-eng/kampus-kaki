package com.joe.week14.logic

import com.joe.week14.data.AppData
import com.joe.week14.data.SubjectStyle

const val SUBJECT_COLOR_COUNT = 10
const val SUBJECT_ICON_COUNT = 14

/** Words in a course name or code that give away a good icon. The first match wins. The numbers match the list in ui/SubjectBadge.kt. */
private val iconForWord = mapOf(
    // These contain another word below, such as MAT in INFORMATION, so they come first
    "INFORMAT" to 3, "AUTOMAT" to 11, "MATERIAL" to 5, "KINEMAT" to 11, "THERMO" to 11,
    "MAT" to 1, "CALC" to 1, "ALGEBRA" to 1, "KALKULUS" to 1,
    "CHEM" to 2, "CHM" to 2, "KIMIA" to 2, "LAB" to 2,
    "PROGRAM" to 3, "COMPUT" to 3, "SOFTWARE" to 3, "DATA" to 3, "NETWORK" to 3, "CODING" to 3,
    "ELECT" to 4, "ELEKT" to 4, "CIRCUIT" to 4, "SIGNAL" to 4, "PHY" to 4, "FIZIK" to 4,
    "WORKSHOP" to 5, "CONSTRUCT" to 5, "MANUFACT" to 5, "BENGKEL" to 5,
    "ENGIN" to 11, "ENG" to 6, "BAHASA" to 6, "LANGUAGE" to 6, "MANDARIN" to 6, "ARAB" to 6, "JAPANESE" to 6, "COMMUNICAT" to 6,
    "STATIS" to 7, "ECONOM" to 7, "ACCOUNT" to 7, "FINANCE" to 7, "BUSINESS" to 7, "MANAGE" to 7,
    "DESIGN" to 8, "ART" to 8, "BIO" to 9, "MECH" to 11, "MEKANIK" to 11, "MACHINE" to 11,
    "PSYCHO" to 12, "PHILO" to 12, "FALSAFAH" to 12, "LAW" to 13,
)

/** Gives every subject without a style the first colour and icon that nobody uses yet. */
fun addMissingStyles(data: AppData): AppData {
    val styles = data.styles.toMutableList()
    for (course in knownCourses(data)) {
        val key = subjectKey(course)
        if (styles.any { it.key == key }) continue
        styles += newStyle(key, styles)
    }
    return data.copy(styles = styles)
}

/** A colour and icon for a new subject. The icon comes from its name when a word gives it away. */
private fun newStyle(key: String, styles: List<SubjectStyle>): SubjectStyle {
    val color = (0 until SUBJECT_COLOR_COUNT).firstOrNull { number -> styles.none { it.color == number } }
        ?: (styles.size % SUBJECT_COLOR_COUNT) // every colour is taken, so share one
    val icon = iconForWord.entries.firstOrNull { it.key in key }?.value
        ?: (0 until SUBJECT_ICON_COUNT).firstOrNull { number -> styles.none { it.icon == number } }
        ?: 0
    return SubjectStyle(key, color, icon)
}

/** The style a course has, or would get when it is saved. Null when no course is typed. */
fun styleWhileTyping(data: AppData, course: String): SubjectStyle? =
    if (course.isBlank()) null else styleFor(data, course) ?: newStyle(subjectKey(course), data.styles)

fun styleFor(data: AppData, course: String): SubjectStyle? {
    val key = subjectKey(course)
    return data.styles.find { it.key == key }
}
