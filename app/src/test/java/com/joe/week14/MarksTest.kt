package com.joe.week14

import com.joe.week14.data.AppData
import com.joe.week14.data.Deadline
import com.joe.week14.data.DeadlineType
import com.joe.week14.data.SubjectPlan
import com.joe.week14.logic.finalNeed
import com.joe.week14.logic.gradeFor
import com.joe.week14.logic.marksBySubject
import com.joe.week14.logic.marksProblem
import com.joe.week14.logic.neededText
import com.joe.week14.logic.numberText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class MarksTest {
    private val plan = SubjectPlan("MAT102", DeadlineType.FINAL_PAPER, finalWeight = 40.0) // target 80, spare 5

    private fun work(
        id: Int, course: String, weight: Double?, got: Double? = null, total: Double? = null,
        type: DeadlineType = DeadlineType.QUIZ,
    ) = Deadline(id, "Work $id", course, type, LocalDateTime.of(2027, 1, id, 9, 0),
        weight = weight, marksGot = got, marksTotal = total)

    private fun subject(vararg work: Deadline) =
        marksBySubject(AppData(deadlines = work.toList(), subjects = listOf(plan))).first()

    @Test
    fun differentSpellingIsOneSubject() {
        val subject = subject(work(1, "MAT102", 10.0, 17.0, 20.0), work(2, "mat 102 ", 50.0))
        assertEquals(8.5, subject.earned, 0.001)
        assertEquals(10.0, subject.marked, 0.001)
        assertEquals(100.0, subject.planned, 0.001) // 10 + 50 + the 40 for the final
    }

    @Test
    fun allCourseworkMarked() {
        val need = finalNeed(subject(work(1, "MAT102", 60.0, 51.0, 60.0)))!!
        assertEquals(34.0, need.neededToBeSafe, 0.001)  // 51 + 34 = 85
        assertEquals(29.0, need.neededForTarget, 0.001) // 51 + 29 = 80
        assertEquals(0.0, need.unmarkedCoursework, 0.001)
    }

    @Test
    fun unmarkedCourseworkIsAssumedToReachTheGoal() {
        val need = finalNeed(subject(work(1, "MAT102", 20.0, 10.0, 20.0)))!!
        // 10 earned + 85% of the 40 not marked yet = 44, so 85 - 44 = 41, which is more than the 40 on offer
        assertEquals(41.0, need.neededToBeSafe, 0.001)
        assertEquals(36.0, need.neededForTarget, 0.001)
        assertEquals(90.0, need.bestPossible, 0.001)
    }

    @Test
    fun theFinalsOwnWeightageWins() {
        val subject = subject(work(1, "MAT102", 50.0, 50.0, 50.0), work(2, "MAT102", 50.0, type = DeadlineType.FINAL_PAPER))
        assertEquals(50.0, subject.finalWeight, 0.001)
        assertEquals(35.0, finalNeed(subject)!!.neededToBeSafe, 0.001)
    }

    @Test
    fun nothingIsNeededOnceTheFinalIsMarked() {
        val subject = subject(
            work(1, "MAT102", 60.0, 50.0, 60.0),
            work(2, "MAT102", 40.0, 75.0, 100.0, DeadlineType.FINAL_PAPER),
        )
        assertNull(finalNeed(subject))
        assertTrue(subject.isFinalMarked)
        assertEquals(80.0, subject.earned, 0.001)
    }

    @Test
    fun tutorialsDoNotCount() {
        val quiz = work(1, "MAT102", 60.0, 51.0, 60.0)
        val tutorial = work(2, "MAT102", null, type = DeadlineType.TUTORIAL)
        assertEquals(subject(quiz), subject(quiz, tutorial))
    }

    @Test
    fun usesTheUtemGradeTable() {
        val expected = mapOf(
            100.0 to "A", 80.0 to "A", 79.9 to "A-", 75.0 to "A-", 70.0 to "B+", 65.0 to "B", 60.0 to "B-",
            55.0 to "C+", 50.0 to "C", 49.0 to "C-", 47.0 to "C-", 46.0 to "D+", 44.0 to "D+", 40.0 to "D", 39.0 to "E", 0.0 to "E",
        )
        for ((mark, grade) in expected) assertEquals("mark $mark", grade, gradeFor(mark).name)
    }

    @Test
    fun findsTypingMistakes() {
        assertNull(marksProblem("", "", ""))
        assertNull(marksProblem("10", "17.5", "20"))
        assertNotNull(marksProblem("abc", "", ""))
        assertNotNull(marksProblem("120", "", ""))
        assertNotNull(marksProblem("10", "17", ""))
        assertNotNull(marksProblem("10", "17", "0"))
        assertNotNull(marksProblem("", "17", "20"))
    }

    @Test
    fun showsNumbersClearly() {
        assertEquals("8", numberText(8.0))
        assertEquals("8.5", numberText(8.5))
        assertEquals("", numberText(null))
        assertEquals("33.4", neededText(33.31)) // rounds up
        assertEquals("34", neededText(34.0))
    }
}
