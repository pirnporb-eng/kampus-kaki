package com.joe.week14.logic

import com.joe.week14.data.AppData
import com.joe.week14.data.SubjectStyle

const val SUBJECT_COLOR_COUNT = 10
const val SUBJECT_ICON_COUNT = 14

/** Words in a course name or code that give away a good icon. The first match wins. The numbers match the list in ui/SubjectBadge.kt. */
private val iconForWord = mapOf(
    "MATERIAL" to 5, "MAT" to 1, "CALC" to 1, "ALGEBRA" to 1, "CHEM" to 2, "CHM" to 2, "LAB" to 2, "PROGRAM" to 3, "COMPUT" to 3, "SOFTWARE" to 3,
    "ELECT" to 4, "CIRCUIT" to 4, "PHY" to 4, "WORKSHOP" to 5, "CONSTRUCT" to 5, "ENGIN" to 11, "ENG" to 6, "BAHASA" to 6, "LANGUAGE" to 6,
    "STATIS" to 7, "ECONOM" to 7, "DESIGN" to 8, "ART" to 8, "BIO" to 9, "MECH" to 11, "MACHINE" to 11, "PSYCHO" to 12, "LAW" to 13,
)

/** Gives every subject without a style the first colour and icon that nobody uses yet. */
fun addMissingStyles(data: AppData): AppData {
    val styles = data.styles.toMutableList()
    for (course in knownCourses(data)) {
        val key = subjectKey(course)
        if (styles.any { it.key == key }) continue

        val color = (0 until SUBJECT_COLOR_COUNT).firstOrNull { number -> styles.none { it.color == number } }
            ?: (styles.size % SUBJECT_COLOR_COUNT) // every colour is taken, so share one
        val icon = iconForWord.entries.firstOrNull { it.key in key }?.value
            ?: (0 until SUBJECT_ICON_COUNT).firstOrNull { number -> styles.none { it.icon == number } }
            ?: 0
        styles += SubjectStyle(key, color, icon)
    }
    return data.copy(styles = styles)
}

fun styleFor(data: AppData, course: String): SubjectStyle? {
    val key = subjectKey(course)
    return data.styles.find { it.key == key }
}
