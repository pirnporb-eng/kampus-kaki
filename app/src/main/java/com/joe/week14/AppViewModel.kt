package com.joe.week14

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.joe.week14.data.AppData
import com.joe.week14.data.AppLook
import com.joe.week14.data.AppStorage
import com.joe.week14.data.Bus
import com.joe.week14.data.ClassSession
import com.joe.week14.data.Deadline
import com.joe.week14.data.ReminderSettings
import com.joe.week14.data.Semester
import com.joe.week14.data.SubjectPlan
import com.joe.week14.data.SubjectStyle
import com.joe.week14.data.isFinal
import com.joe.week14.logic.addMissingStyles
import com.joe.week14.logic.BusRoute
import com.joe.week14.logic.subjectKey
import com.joe.week14.logic.withRoute
import com.joe.week14.reminders.Notifications
import com.joe.week14.reminders.ReminderScheduler
import java.time.LocalDateTime

/** Holds the data the screens show. Every change is saved and the next alarm is set again. */
class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val storage = AppStorage(application)
    private val scheduler = ReminderScheduler(application)
    private val notifications = Notifications(application)

    var data by mutableStateOf(addMissingStyles(storage.load()))
        private set
    var now: LocalDateTime by mutableStateOf(LocalDateTime.now())
        private set
    var notificationsAllowed by mutableStateOf(notifications.areAllowed())
        private set

    init {
        notifications.createChannels()
        scheduler.scheduleNext(data)
    }

    /** Called when the app opens and once a minute, so the countdowns stay correct. */
    fun refresh() {
        now = LocalDateTime.now()
        notificationsAllowed = notifications.areAllowed()
    }

    fun setSemester(semester: Semester) = change(
        data.copy(
            semester = semester,
            // Start counting weekly checks from the day the app is set up
            lastScheduleCheck = data.lastScheduleCheck ?: LocalDateTime.now(),
        )
    )

    /** Adds a new deadline (id 0) or replaces the one with the same id. */
    fun saveDeadline(deadline: Deadline) {
        val newList = if (deadline.id == 0) {
            val newId = (data.deadlines.maxOfOrNull { it.id } ?: 0) + 1
            data.deadlines + deadline.copy(id = newId)
        } else {
            data.deadlines.map { if (it.id == deadline.id) deadline else it }
        }
        change(data.copy(deadlines = newList))
    }

    fun deleteDeadline(id: Int) = change(data.copy(deadlines = data.deadlines.filter { it.id != id }))

    /** Adds a new class (id 0) or replaces the one with the same id. */
    fun saveClass(session: ClassSession) {
        val newList = if (session.id == 0) {
            val newId = (data.classes.maxOfOrNull { it.id } ?: 0) + 1
            data.classes + session.copy(id = newId)
        } else {
            data.classes.map { if (it.id == session.id) session else it }
        }
        change(data.copy(classes = newList))
    }

    fun deleteClass(id: Int) = change(data.copy(classes = data.classes.filter { it.id != id }))

    /** Ticks or unticks a deadline, and remembers when it was ticked. */
    fun toggleDone(deadline: Deadline) {
        val isNowDone = !deadline.isDone
        saveDeadline(deadline.copy(isDone = isNowDone, doneAt = if (isNowDone) LocalDateTime.now() else null))
    }

    /** Adds a new bus (id 0) or replaces the one with the same id. */
    fun saveBus(bus: Bus) {
        val newList = if (bus.id == 0) {
            val newId = (data.buses.maxOfOrNull { it.id } ?: 0) + 1
            data.buses + bus.copy(id = newId)
        } else {
            data.buses.map { if (it.id == bus.id) bus else it }
        }
        change(data.copy(buses = newList))
    }

    fun deleteBus(id: Int) = change(data.copy(buses = data.buses.filter { it.id != id }))

    /** Adds or removes a whole UTeM route. */
    fun setRoute(route: BusRoute, isOn: Boolean) = change(data.copy(buses = withRoute(data.buses, route, isOn)))

    fun saveStyle(style: SubjectStyle) =
        change(data.copy(styles = data.styles.filter { it.key != style.key } + style))

    /** Saves the goal of a subject. If its final is already in the list, that gets the same weightage. */
    fun saveSubject(plan: SubjectPlan) {
        val finals = data.deadlines.filter { it.type.isFinal && subjectKey(it.course) == plan.key }
        val theFinal = finals.singleOrNull()
        change(
            data.copy(
                subjects = data.subjects.filter { it.key != plan.key } + plan,
                deadlines = data.deadlines.map {
                    if (it.id == theFinal?.id) it.copy(type = plan.finalType, weight = plan.finalWeight) else it
                },
            )
        )
    }

    fun setReminders(reminders: ReminderSettings) = change(data.copy(reminders = reminders))

    fun setLook(look: AppLook) = change(data.copy(look = look))

    fun confirmScheduleChecked() = change(data.copy(lastScheduleCheck = LocalDateTime.now()))

    fun sendTestNotification() = notifications.showTest()

    private fun change(changedData: AppData) {
        val newData = addMissingStyles(changedData) // a new subject gets its colour and icon here
        data = newData
        storage.save(newData)
        scheduler.scheduleNext(newData)
        refresh()
    }
}
