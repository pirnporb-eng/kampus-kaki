package com.joe.week14.logic

/** One row of the grade table. */
data class Grade(val name: String, val lowestMark: Int, val point: Double)

/** The UTeM grade table, from the best grade to the lowest. */
val utemGrades = listOf(
    Grade("A", 80, 4.00),
    Grade("A-", 75, 3.70),
    Grade("B+", 70, 3.30),
    Grade("B", 65, 3.00),
    Grade("B-", 60, 2.70),
    Grade("C+", 55, 2.30),
    Grade("C", 50, 2.00),
    Grade("C-", 47, 1.70),
    Grade("D+", 44, 1.30),
    Grade("D", 40, 1.00),
    Grade("E", 0, 0.00),
)

/** The best grade this mark reaches. 79.9 is still an A-, because an A starts at 80. */
fun gradeFor(mark: Double): Grade = utemGrades.first { mark >= it.lowestMark }
