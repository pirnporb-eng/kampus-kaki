package com.joe.week14

import com.joe.week14.data.AppData
import com.joe.week14.data.AppLook
import com.joe.week14.data.Bus
import com.joe.week14.data.BusLeadTime
import com.joe.week14.data.CheckIn
import com.joe.week14.data.ClassLeadTime
import com.joe.week14.data.ClassSession
import com.joe.week14.data.Deadline
import com.joe.week14.data.DeadlineType
import com.joe.week14.data.LeadTime
import com.joe.week14.data.ReminderSettings
import com.joe.week14.data.Semester
import com.joe.week14.data.SubjectPlan
import com.joe.week14.data.SubjectStyle
import com.joe.week14.data.appDataFromJson
import com.joe.week14.data.appDataToJson
import com.joe.week14.logic.startBuses
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class AppDataJsonTest {
    @Test
    fun savedDataLoadsBackTheSame() {
        val data = AppData(
            semester = Semester(LocalDate.of(2027, 1, 4), 6, 1),
            deadlines = listOf(
                Deadline(1, "Essay \"draft\"", "", DeadlineType.ASSIGNMENT, LocalDateTime.of(2027, 1, 9, 23, 59), "Line 1\nLine 2"),
                Deadline(2, "Calculus", "MAT101", DeadlineType.FINAL_PAPER, LocalDateTime.of(2027, 5, 3, 9, 0), "Hall B", true, 50.0, 61.5, 100.0, LocalDateTime.of(2027, 5, 3, 12, 0)),
            ),
            classes = listOf(ClassSession(1, "MAT101", DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(11, 0), "B2-14")),
            subjects = listOf(SubjectPlan("MAT101", DeadlineType.FINAL_ASSESSMENT, 40.0, 75, 2.5)),
            styles = listOf(SubjectStyle("MAT101", 3, 1)),
            buses = listOf(
                Bus(1, "Satria", "KT", setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), LocalTime.of(7, 15), LocalTime.of(8, 30), "KSU", false),
                Bus(2, "KT", "", setOf(DayOfWeek.MONDAY), LocalTime.of(11, 30)),
            ),
            reminders = ReminderSettings(setOf(LeadTime.ONE_WEEK), setOf(ClassLeadTime.TEN_MINUTES), setOf(BusLeadTime.FIVE_MINUTES), false, DayOfWeek.FRIDAY, LocalTime.of(18, 30), listOf(CheckIn(LocalTime.of(6, 45), false))),
            look = AppLook.BERRY,
            lastScheduleCheck = LocalDateTime.of(2027, 1, 3, 20, 5),
        )
        assertEquals(data, appDataFromJson(appDataToJson(data)))
    }

    @Test
    fun everyTypeSavesAndLoads() {
        val deadlines = DeadlineType.entries.mapIndexed { index, type ->
            Deadline(index + 1, type.label, "CHM101", type, LocalDateTime.of(2027, 1, 9, 23, 59))
        }
        val data = AppData(deadlines = deadlines)
        assertEquals(data, appDataFromJson(appDataToJson(data)))
    }

    @Test
    fun emptyDataLoadsBackTheSame() {
        assertEquals(AppData(), appDataFromJson(appDataToJson(AppData())))
    }

    @Test
    fun dataSavedByVersionOneStillLoads() {
        // Copied from a file saved by version 1.0, before marks and classes existed
        val oldFile = """{"semester":{"firstDay":"2027-01-04","breakAfterWeek":7,"breakWeeks":0},
            "deadlines":[{"id":1,"title":"Titration","course":"CHM101","type":"LAB_REPORT",
            "dueAt":"2027-01-15T23:59","note":"","isDone":false}],
            "leadTimes":["ONE_DAY"],"weeklyDay":"SUNDAY","weeklyTime":"20:00","look":"NAVY"}"""
        val data = appDataFromJson(oldFile)
        assertEquals("Titration", data.deadlines.single().title)
        assertEquals(null, data.deadlines.single().weight)
        assertEquals(emptyList<ClassSession>(), data.classes)
        assertEquals(setOf(ClassLeadTime.ONE_HOUR, ClassLeadTime.THIRTY_MINUTES), data.reminders.classLeadTimes)
        assertEquals(4, data.reminders.checkIns.size)
        assertEquals(startBuses(), data.buses) // the UTeM routes are added for them
    }
}
