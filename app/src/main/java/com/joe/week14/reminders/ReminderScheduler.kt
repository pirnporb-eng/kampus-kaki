package com.joe.week14.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.joe.week14.data.AppData
import com.joe.week14.logic.busesToRemind
import com.joe.week14.logic.classesToRemind
import com.joe.week14.logic.deadlinesToRemind
import com.joe.week14.logic.nextWakeUp
import com.joe.week14.logic.nextWeeklyReminder
import java.time.LocalDateTime
import java.time.ZoneId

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
        if (next == null) {
            alarmManager.cancel(alarm)
            return
        }
        val millis = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, alarm)
    }

    /** Shows every reminder since the last check, including any missed while the phone was off. */
    fun showDueReminders(data: AppData, now: LocalDateTime = LocalDateTime.now()) {
        val lastChecked = preferences.getString("lastChecked", null)?.let(LocalDateTime::parse) ?: now
        val notifications = Notifications(context)
        notifications.createChannels()

        for (deadline in deadlinesToRemind(data, after = lastChecked, until = now)) {
            notifications.showDeadline(deadline, now, data.reminders.isFunny)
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
    }
}
