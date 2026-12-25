package com.joe.week14.reminders

import android.app.ActivityManager
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import android.os.PowerManager

/** Where the student can fix a problem. */
enum class FixPage { NOTIFICATIONS, BATTERY, SOUND }

/** One thing that can stop a reminder from ringing. */
data class PhoneProblem(val text: String, val fixPage: FixPage)

/** Looks at the phone's settings for everything that can keep a reminder quiet. */
fun findPhoneProblems(context: Context): List<PhoneProblem> {
    val notifications = Notifications(context)
    val notificationManager = context.getSystemService(NotificationManager::class.java)
    val problems = mutableListOf<PhoneProblem>()

    if (!notifications.areAllowed()) {
        problems += PhoneProblem("Notifications are off for Kampus Kaki.", FixPage.NOTIFICATIONS)
    }
    val silent = notifications.silentChannels()
    if (silent.isNotEmpty()) {
        problems += PhoneProblem("These are silent or off: ${silent.joinToString(", ")}.", FixPage.NOTIFICATIONS)
    }
    if (!context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()) {
        problems += PhoneProblem("The phone does not allow exact alarms, so reminders can be late.", FixPage.BATTERY)
    }
    if (context.getSystemService(ActivityManager::class.java).isBackgroundRestricted) {
        problems += PhoneProblem("The phone blocks Kampus Kaki when it is closed.", FixPage.BATTERY)
    } else if (!context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)) {
        problems += PhoneProblem(
            "Battery saving may delay reminders when the phone is locked. Open Battery and choose Unrestricted.",
            FixPage.BATTERY,
        )
    }
    when (context.getSystemService(AudioManager::class.java).ringerMode) {
        AudioManager.RINGER_MODE_SILENT -> problems += PhoneProblem("The phone is on silent.", FixPage.SOUND)
        AudioManager.RINGER_MODE_VIBRATE -> problems += PhoneProblem("The phone is on vibrate, so it only buzzes.", FixPage.SOUND)
    }
    if (notificationManager.currentInterruptionFilter > NotificationManager.INTERRUPTION_FILTER_ALL) {
        problems += PhoneProblem("Do Not Disturb is on.", FixPage.SOUND)
    }
    return problems
}
