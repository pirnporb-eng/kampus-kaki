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
        if (intent.action == REAL_TEST) {
            scheduler.showRealTest(data)
            return // leave the normal reminders as they are
        }
        if (intent.action == null) {
            scheduler.catchUp(data) // our own alarm has no action
        } else {
            // After a restart the phone was off, so that does not count as a late reminder
            scheduler.showDueReminders(data)
            scheduler.scheduleNext(data)
        }
    }
}
