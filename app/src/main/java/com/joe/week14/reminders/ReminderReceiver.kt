package com.joe.week14.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.joe.week14.data.AppStorage

/**
 * Android runs this when the alarm rings, and also after a restart, an app update
 * or a clock change (see AndroidManifest.xml). The app does not need to be open.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val data = AppStorage(context).load()
        val scheduler = ReminderScheduler(context)
        scheduler.showDueReminders(data)
        scheduler.scheduleNext(data)
    }
}
