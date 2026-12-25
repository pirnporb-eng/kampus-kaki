package com.joe.week14.reminders

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.joe.week14.MainActivity
import com.joe.week14.R
import com.joe.week14.data.AppData
import com.joe.week14.data.Deadline
import com.joe.week14.data.isExam
import com.joe.week14.logic.UpcomingClass
import com.joe.week14.logic.UpcomingBus
import com.joe.week14.logic.busJoke
import com.joe.week14.logic.busSentence
import com.joe.week14.logic.classJoke
import com.joe.week14.logic.deadlineJoke
import com.joe.week14.logic.dueSentence
import com.joe.week14.logic.soonSentence
import com.joe.week14.logic.weeklyJoke
import com.joe.week14.logic.weeklyMessage
import java.time.LocalDateTime

private const val DEADLINE_CHANNEL = "deadlines"
private const val WEEKLY_CHANNEL = "weekly"
private const val CLASS_CHANNEL = "classes"
private const val BUS_CHANNEL = "buses"

// Deadlines use their own id (1, 2, 3...), so these two use numbers a deadline never has
private const val WEEKLY_NOTIFICATION_ID = -1
private const val TEST_NOTIFICATION_ID = -2

// Class and bus ids also start at 1, so add a big number to keep them apart from deadlines
private const val CLASS_NOTIFICATION_START = 1_000_000
private const val BUS_NOTIFICATION_START = 2_000_000

/** Builds and shows the app's notifications. */
class Notifications(private val context: Context) {

    private val manager = context.getSystemService(NotificationManager::class.java)

    /** Channels let the student turn each kind of notification on or off in the phone's settings. */
    fun createChannels() {
        manager.createNotificationChannel(
            NotificationChannel(DEADLINE_CHANNEL, "Deadlines and finals", NotificationManager.IMPORTANCE_HIGH)
        )
        manager.createNotificationChannel(
            NotificationChannel(WEEKLY_CHANNEL, "Weekly schedule check", NotificationManager.IMPORTANCE_DEFAULT)
        )
        manager.createNotificationChannel(
            NotificationChannel(CLASS_CHANNEL, "Classes", NotificationManager.IMPORTANCE_HIGH)
        )
        manager.createNotificationChannel(
            NotificationChannel(BUS_CHANNEL, "Buses", NotificationManager.IMPORTANCE_HIGH)
        )
    }

    fun showClass(upcoming: UpcomingClass, now: LocalDateTime, isFunny: Boolean) {
        val room = upcoming.session.room
        show(
            id = CLASS_NOTIFICATION_START + upcoming.session.id,
            channel = CLASS_CHANNEL,
            title = if (room.isBlank()) upcoming.session.course else "${upcoming.session.course} at $room",
            text = withJoke(soonSentence("Starts", now, upcoming.startsAt), isFunny, classJoke(now)),
        )
    }

    fun showBus(upcoming: UpcomingBus, now: LocalDateTime, isFunny: Boolean) {
        val bus = upcoming.bus
        show(
            id = BUS_NOTIFICATION_START + bus.id,
            channel = BUS_CHANNEL,
            title = if (bus.goingTo.isBlank()) "Bus from ${bus.stop}" else "Bus from ${bus.stop} to ${bus.goingTo}",
            text = withJoke(busSentence(upcoming, now), isFunny, busJoke(now)),
        )
    }

    /** The facts always come first, so a reminder is clear even when the joke is cut off. */
    private fun withJoke(facts: String, isFunny: Boolean, joke: String): String =
        if (isFunny && joke.isNotEmpty()) "$facts. $joke".replace("..", ".") else facts

    fun areAllowed(): Boolean = manager.areNotificationsEnabled()

    fun showDeadline(deadline: Deadline, now: LocalDateTime, isFunny: Boolean) {
        val courseText = if (deadline.course.isBlank()) "" else " (${deadline.course})"
        show(
            id = deadline.id,
            channel = DEADLINE_CHANNEL,
            title = "${deadline.type.label}: ${deadline.title}$courseText",
            text = withJoke(dueSentence(now, deadline.dueAt, deadline.type.isExam), isFunny, deadlineJoke(deadline, now)),
        )
    }

    fun showWeekly(data: AppData, now: LocalDateTime) =
        show(WEEKLY_NOTIFICATION_ID, WEEKLY_CHANNEL, "Update your schedule", withJoke(weeklyMessage(data, now), data.reminders.isFunny, weeklyJoke(now)))

    fun showTest() =
        show(TEST_NOTIFICATION_ID, DEADLINE_CHANNEL, "Reminders are working", "Your deadline reminders will look like this.")

    private fun show(id: Int, channel: String, title: String, text: String) {
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = Notification.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        manager.notify(id, notification)
    }
}
