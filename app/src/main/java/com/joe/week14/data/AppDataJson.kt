package com.joe.week14.data

import com.joe.week14.logic.startBuses
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

// These two functions turn AppData into text for the file, and turn the text back into AppData.

fun appDataToJson(data: AppData): String {
    val json = JSONObject()
    json.put("userName", data.userName)

    if (data.semester != null) {
        json.put(
            "semester",
            JSONObject()
                .put("firstDay", data.semester.firstDay.toString())
                .put("breakAfterWeek", data.semester.breakAfterWeek)
                .put("breakWeeks", data.semester.breakWeeks)
        )
    }

    val deadlines = JSONArray()
    for (deadline in data.deadlines) {
        deadlines.put(
            JSONObject()
                .put("id", deadline.id)
                .put("title", deadline.title)
                .put("course", deadline.course)
                .put("type", deadline.type.name)
                .put("dueAt", deadline.dueAt.toString())
                .put("note", deadline.note)
                .put("isDone", deadline.isDone)
                // JSONObject leaves out a value that is null
                .put("weight", deadline.weight)
                .put("marksGot", deadline.marksGot)
                .put("marksTotal", deadline.marksTotal)
                .put("doneAt", deadline.doneAt?.toString())
                .put("isMissed", deadline.isMissed)
        )
    }
    json.put("deadlines", deadlines)

    val classes = JSONArray()
    for (session in data.classes) {
        classes.put(
            JSONObject()
                .put("id", session.id)
                .put("course", session.course)
                .put("day", session.day.name)
                .put("startsAt", session.startsAt.toString())
                .put("endsAt", session.endsAt.toString())
                .put("room", session.room)
        )
    }
    json.put("classes", classes)

    val subjects = JSONArray()
    for (plan in data.subjects) {
        subjects.put(
            JSONObject()
                .put("key", plan.key)
                .put("finalType", plan.finalType.name)
                .put("finalWeight", plan.finalWeight)
                .put("targetMark", plan.targetMark)
                .put("spareMarks", plan.spareMarks)
        )
    }
    json.put("subjects", subjects)

    val styles = JSONArray()
    for (style in data.styles) {
        styles.put(JSONObject().put("key", style.key).put("color", style.color).put("icon", style.icon))
    }
    json.put("styles", styles)

    val buses = JSONArray()
    for (bus in data.buses) {
        buses.put(
            JSONObject()
                .put("id", bus.id)
                .put("stop", bus.stop)
                .put("goingTo", bus.goingTo)
                .put("days", JSONArray(bus.days.map { it.name }))
                .put("time", bus.time.toString())
                .put("until", bus.until?.toString())
                .put("note", bus.note)
                .put("remindMe", bus.remindMe)
        )
    }
    json.put("buses", buses)
    json.put("busLeadTimes", JSONArray(data.reminders.busLeadTimes.map { it.name }))
    val checkIns = JSONArray()
    for (checkIn in data.reminders.checkIns) {
        checkIns.put(checkInToJson(checkIn))
    }
    json.put("checkIns", checkIns)
    json.put("overdueReminder", checkInToJson(data.reminders.overdue))
    json.put("isFunny", data.reminders.isFunny)

    val classLeadTimes = JSONArray()
    for (leadTime in data.reminders.classLeadTimes) {
        classLeadTimes.put(leadTime.name)
    }
    json.put("classLeadTimes", classLeadTimes)

    val leadTimes = JSONArray()
    for (leadTime in data.reminders.leadTimes) {
        leadTimes.put(leadTime.name)
    }
    json.put("leadTimes", leadTimes)
    json.put("weeklyDay", data.reminders.weeklyDay.name)
    json.put("weeklyTime", data.reminders.weeklyTime.toString())
    json.put("look", data.look.name)
    if (data.lastScheduleCheck != null) {
        json.put("lastScheduleCheck", data.lastScheduleCheck.toString())
    }
    return json.toString()
}

fun appDataFromJson(text: String): AppData {
    val json = JSONObject(text)

    val semesterJson = json.optJSONObject("semester")
    val semester = if (semesterJson == null) null else Semester(
        firstDay = LocalDate.parse(semesterJson.getString("firstDay")),
        breakAfterWeek = semesterJson.getInt("breakAfterWeek"),
        breakWeeks = semesterJson.getInt("breakWeeks"),
    )

    val deadlinesJson = json.getJSONArray("deadlines")
    val deadlines = (0 until deadlinesJson.length()).map { index ->
        val item = deadlinesJson.getJSONObject(index)
        Deadline(
            id = item.getInt("id"),
            title = item.getString("title"),
            course = item.getString("course"),
            type = DeadlineType.valueOf(item.getString("type")),
            dueAt = LocalDateTime.parse(item.getString("dueAt")),
            note = item.getString("note"),
            isDone = item.getBoolean("isDone"),
            weight = numberOrNull(item, "weight"),
            marksGot = numberOrNull(item, "marksGot"),
            marksTotal = numberOrNull(item, "marksTotal"),
            doneAt = if (item.has("doneAt")) LocalDateTime.parse(item.getString("doneAt")) else null,
            isMissed = item.optBoolean("isMissed"), // false in files from before version 1.6.4
        )
    }

    // Files saved by version 1.0 have no "classes", so use an empty list for them
    val classesJson = json.optJSONArray("classes") ?: JSONArray()
    val classes = (0 until classesJson.length()).map { index ->
        val item = classesJson.getJSONObject(index)
        ClassSession(
            id = item.getInt("id"),
            course = item.getString("course"),
            day = DayOfWeek.valueOf(item.getString("day")),
            startsAt = LocalTime.parse(item.getString("startsAt")),
            endsAt = LocalTime.parse(item.getString("endsAt")),
            room = item.getString("room"),
        )
    }

    val subjectsJson = json.optJSONArray("subjects") ?: JSONArray()
    val subjects = (0 until subjectsJson.length()).map { index ->
        val item = subjectsJson.getJSONObject(index)
        SubjectPlan(
            key = item.getString("key"),
            finalType = DeadlineType.valueOf(item.getString("finalType")),
            finalWeight = item.getDouble("finalWeight"),
            targetMark = item.getInt("targetMark"),
            spareMarks = item.getDouble("spareMarks"),
        )
    }

    val stylesJson = json.optJSONArray("styles") ?: JSONArray()
    val styles = (0 until stylesJson.length()).map { index ->
        val item = stylesJson.getJSONObject(index)
        SubjectStyle(item.getString("key"), item.getInt("color"), item.getInt("icon"))
    }

    // Older files have no buses, so they start with the UTeM routes
    val busesJson = json.optJSONArray("buses")
    val buses = if (busesJson == null) startBuses() else (0 until busesJson.length()).map { index ->
        val item = busesJson.getJSONObject(index)
        Bus(
            id = item.getInt("id"),
            stop = item.getString("stop"),
            goingTo = item.getString("goingTo"),
            days = textList(item.getJSONArray("days")).map { DayOfWeek.valueOf(it) }.toSet(),
            time = LocalTime.parse(item.getString("time")),
            until = if (item.has("until")) LocalTime.parse(item.getString("until")) else null,
            note = item.getString("note"),
            remindMe = item.getBoolean("remindMe"),
        )
    }
    val busLeadTimesJson = json.optJSONArray("busLeadTimes")
    val busLeadTimes = if (busLeadTimesJson == null) {
        ReminderSettings().busLeadTimes
    } else {
        textList(busLeadTimesJson).map { BusLeadTime.valueOf(it) }.toSet()
    }

    // Files from before version 1.5 have no check-ins, so they start with the normal four
    val checkInsJson = json.optJSONArray("checkIns")
    val checkIns = if (checkInsJson == null) ReminderSettings().checkIns else (0 until checkInsJson.length()).map { index ->
        checkInFromJson(checkInsJson.getJSONObject(index))
    }
    val overdueJson = json.optJSONObject("overdueReminder")
    val overdue = if (overdueJson == null) ReminderSettings().overdue else checkInFromJson(overdueJson)

    val classLeadTimesJson = json.optJSONArray("classLeadTimes")
    val classLeadTimes = if (classLeadTimesJson == null) {
        ReminderSettings().classLeadTimes // version 1.0 had no class reminders, so use the normal ones
    } else {
        (0 until classLeadTimesJson.length())
            .map { index -> ClassLeadTime.valueOf(classLeadTimesJson.getString(index)) }
            .toSet()
    }

    val leadTimesJson = json.getJSONArray("leadTimes")
    val leadTimes = (0 until leadTimesJson.length())
        .map { index -> LeadTime.valueOf(leadTimesJson.getString(index)) }
        .toSet()

    return AppData(
        userName = json.optString("userName"), // empty in files from before version 1.4
        semester = semester,
        deadlines = deadlines,
        classes = classes,
        subjects = subjects,
        styles = styles,
        buses = buses,
        reminders = ReminderSettings(
            leadTimes = leadTimes,
            classLeadTimes = classLeadTimes,
            busLeadTimes = busLeadTimes,
            isFunny = json.optBoolean("isFunny", true),
            weeklyDay = DayOfWeek.valueOf(json.getString("weeklyDay")),
            weeklyTime = LocalTime.parse(json.getString("weeklyTime")),
            checkIns = checkIns,
            overdue = overdue,
        ),
        look = AppLook.valueOf(json.getString("look")),
        lastScheduleCheck = if (json.has("lastScheduleCheck")) {
            LocalDateTime.parse(json.getString("lastScheduleCheck"))
        } else {
            null
        },
    )
}

private fun checkInToJson(checkIn: CheckIn): JSONObject =
    JSONObject().put("time", checkIn.time.toString()).put("isOn", checkIn.isOn)

private fun checkInFromJson(item: JSONObject): CheckIn =
    CheckIn(LocalTime.parse(item.getString("time")), item.getBoolean("isOn"))

/** Files saved by version 1.0 have no marks, so a missing number becomes null. */
private fun numberOrNull(item: JSONObject, name: String): Double? =
    if (item.has(name)) item.getDouble(name) else null

private fun textList(array: JSONArray): List<String> =
    (0 until array.length()).map { index -> array.getString(index) }
