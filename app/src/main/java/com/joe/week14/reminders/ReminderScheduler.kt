package com.joe.week14.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.joe.week14.data.AppData
import com.joe.week14.logic.busesToRemind
import com.joe.week14.logic.classesToRemind
import com.joe.week14.logic.deadlinesToRemind
import com.joe.week14.logic.isCheckInDue
import com.joe.week14.logic.isOverdueReminderDue
import com.joe.week14.logic.nextCheckIn
import com.joe.week14.logic.nextReminders
import com.joe.week14.logic.nextWakeUp
import com.joe.week14.logic.nextWeeklyReminder
import com.joe.week14.logic.overdueWork
import com.joe.week14.logic.ringText
import java.time.LocalDateTime
import java.time.ZoneId

const val REAL_TEST = "com.joe.week14.REAL_TEST"
const val REAL_TEST_SECONDS = 10

/**
 * The app keeps only ONE alarm: the next one.
 * When it rings, the app shows what is due and then sets the alarm after that.
 */
class ReminderScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(AlarmManager::class.java)
    private val preferences = context.getSharedPreferences("reminders", Context.MODE_PRIVATE)

    /** Call this whenever the deadlines or the settings change. */
    fun scheduleNext(data: AppData, now: LocalDateTime = LocalDateTime.now()) {
        preferences.edit().putString("lastChecked", now.toString()).apply()

        val alarm = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, ReminderReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val next = nextWakeUp(data, after = now)
        preferences.edit().putString("nextAlarm", next?.toString()).apply()
        if (next == null) {
            alarmManager.cancel(alarm)
            return
        }
        val millis = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, alarm)
    }

    /**
     * Shows what is due, then sets the next alarm. The alarm uses this, and so does opening the app,
     * so a reminder that the phone held back is shown late instead of being lost.
     */
    fun catchUp(data: AppData, now: LocalDateTime = LocalDateTime.now()) {
        rememberRing(now)
        showDueReminders(data, now)
        scheduleNext(data, now)
    }

    /** Remembers if the alarm rang on time, so Settings can show it. */
    private fun rememberRing(now: LocalDateTime) {
        val planned = preferences.getString("nextAlarm", null)?.let(LocalDateTime::parse) ?: return
        if (planned > now) return
        preferences.edit().putString("lastPlanned", planned.toString()).putString("lastRang", now.toString()).apply()
    }

    /** "Last reminder: Tue 22 Dec, 7:00 AM, on time", or null when none has rung yet. */
    fun lastRingText(): String? {
        val planned = preferences.getString("lastPlanned", null)?.let(LocalDateTime::parse) ?: return null
        val rang = preferences.getString("lastRang", null)?.let(LocalDateTime::parse) ?: return null
        return ringText(planned, rang)
    }

    /** Rings a real alarm in a few seconds. It is separate, so it does not touch the normal reminders. */
    fun scheduleRealTest() {
        val alarm = PendingIntent.getBroadcast(
            context,
            1,
            Intent(context, ReminderReceiver::class.java).setAction(REAL_TEST),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val millis = System.currentTimeMillis() + REAL_TEST_SECONDS * 1000
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, alarm)
    }

    /** Shows the next deadline, class and bus reminder and check-in, with the same words as on the real day. */
    fun showRealTest(data: AppData, now: LocalDateTime = LocalDateTime.now()) {
        val notifications = Notifications(context, isTest = true)
        notifications.createChannels()
        val isFunny = data.reminders.isFunny
        val next = nextReminders(data, now)

        next.deadlines?.let { (deadlines, ringsAt) -> notifications.showDeadlines(deadlines, data, ringsAt, withCheckIn = false) }
        next.classes?.let { (upcoming, ringsAt) -> notifications.showClass(upcoming, ringsAt, isFunny) }
        next.bus?.let { (upcoming, ringsAt) -> notifications.showBus(upcoming, ringsAt, isFunny) }
        val checkIn = nextCheckIn(data, now)
        if (checkIn != null) notifications.showCheckIn(data, checkIn)
        val late = overdueWork(data, now)
        if (late.isNotEmpty() && data.reminders.overdue.isOn) notifications.showOverdue(late, now)
        if (next.isEmpty && checkIn == null) notifications.showWeekly(data, now)
    }

    /** Shows every reminder since the last check, including any missed while the phone was off. */
    fun showDueReminders(data: AppData, now: LocalDateTime = LocalDateTime.now()) {
        val lastChecked = preferences.getString("lastChecked", null)?.let(LocalDateTime::parse) ?: now
        val notifications = Notifications(context)
        notifications.createChannels()

        // A deadline reminder and a check-in at the same time become one notification
        val deadlines = deadlinesToRemind(data, after = lastChecked, until = now)
        val isCheckIn = isCheckInDue(data, after = lastChecked, until = now)
        if (deadlines.isNotEmpty()) {
            notifications.showDeadlines(deadlines, data, now, withCheckIn = isCheckIn)
        } else if (isCheckIn) {
            notifications.showCheckIn(data, now)
        }
        for (upcoming in classesToRemind(data, after = lastChecked, until = now)) {
            notifications.showClass(upcoming, now, data.reminders.isFunny)
        }
        for (upcoming in busesToRemind(data, after = lastChecked, until = now)) {
            notifications.showBus(upcoming, now, data.reminders.isFunny)
        }
        val weekly = nextWeeklyReminder(data, after = lastChecked)
        if (weekly != null && weekly <= now) {
            notifications.showWeekly(data, now)
        }
        if (isOverdueReminderDue(data, after = lastChecked, until = now)) {
            notifications.showOverdue(overdueWork(data, now), now)
        }
    }
}
