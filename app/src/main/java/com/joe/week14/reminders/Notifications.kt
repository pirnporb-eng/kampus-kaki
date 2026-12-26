package com.joe.week14.reminders

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import com.joe.week14.MainActivity
import com.joe.week14.R
import com.joe.week14.data.AppData
import com.joe.week14.data.Deadline
import com.joe.week14.logic.UpcomingClass
import com.joe.week14.logic.UpcomingBus
import com.joe.week14.logic.BusType
import com.joe.week14.logic.busJoke
import com.joe.week14.logic.busSentence
import com.joe.week14.logic.busTypeOf
import com.joe.week14.logic.checkInExtra
import com.joe.week14.logic.checkInJoke
import com.joe.week14.logic.checkInMessage
import com.joe.week14.logic.checkInTitle
import com.joe.week14.logic.classJoke
import com.joe.week14.logic.deadlineJoke
import com.joe.week14.logic.deadlineMessage
import com.joe.week14.logic.deadlineTitle
import com.joe.week14.logic.overdueMessage
import com.joe.week14.logic.overdueTitle
import com.joe.week14.logic.routeName
import com.joe.week14.logic.soonSentence
import com.joe.week14.logic.weeklyJoke
import com.joe.week14.logic.weeklyMessage
import java.time.LocalDateTime

private const val DEADLINE_CHANNEL = "deadlines2"
private const val WEEKLY_CHANNEL = "weekly2"
private const val CLASS_CHANNEL = "classes2"
private const val BUS_CHANNEL = "buses2"
private const val CHECK_IN_CHANNEL = "checkins"
private const val OVERDUE_CHANNEL = "overdue"

// Deadlines use their own id, so these use numbers a deadline never has
private const val WEEKLY_NOTIFICATION_ID = -1
private const val TEST_NOTIFICATION_ID = -2
private const val CHECK_IN_NOTIFICATION_ID = -3
private const val OVERDUE_NOTIFICATION_ID = -4

/** Builds and shows the app's notifications. [isTest] adds a small "Test" and never replaces a real reminder. */
class Notifications(private val context: Context, private val isTest: Boolean = false) {

    private val manager = context.getSystemService(NotificationManager::class.java)

    /**
     * Channels let the student turn each kind of notification on or off in the phone's settings.
     * Android never changes the sound or vibration of a channel that already exists, so version 1.5
     * uses new names (with "2") to add the vibration, and removes the old ones.
     */
    fun createChannels() {
        for (oldChannel in listOf("deadlines", "weekly", "classes", "buses")) {
            manager.deleteNotificationChannel(oldChannel)
        }
        val high = NotificationManager.IMPORTANCE_HIGH // rings and pops up
        createChannel(DEADLINE_CHANNEL, "Deadlines and finals", high)
        createChannel(OVERDUE_CHANNEL, "Overdue work", high)
        createChannel(CLASS_CHANNEL, "Classes", high)
        createChannel(BUS_CHANNEL, "Buses", high)
        createChannel(CHECK_IN_CHANNEL, "Daily check-ins", high)
        createChannel(WEEKLY_CHANNEL, "Weekly schedule check", high)
    }

    private fun createChannel(id: String, name: String, importance: Int) {
        val channel = NotificationChannel(id, name, importance)
        channel.enableVibration(true)
        channel.vibrationPattern = longArrayOf(0, 400, 200, 400) // wait, buzz, wait, buzz (milliseconds)
        manager.createNotificationChannel(channel)
    }

    /** The names of the kinds of reminders that the student made silent or turned off in the phone's settings. */
    fun silentChannels(): List<String> = manager.notificationChannels
        .filter { it.importance < NotificationManager.IMPORTANCE_DEFAULT }
        .map { it.name.toString() }

    fun showClass(upcoming: UpcomingClass, now: LocalDateTime, isFunny: Boolean) {
        val room = upcoming.session.room
        show(
            id = upcoming.session.id,
            channel = CLASS_CHANNEL,
            title = if (room.isBlank()) upcoming.session.course else "${upcoming.session.course} at $room",
            text = withJoke(soonSentence("Starts", now, upcoming.startsAt), isFunny, classJoke(now)),
        )
    }

    fun showBus(upcoming: UpcomingBus, now: LocalDateTime, isFunny: Boolean) {
        val bus = upcoming.bus
        val name = if (busTypeOf(routeName(bus)) == BusType.HOP_ON) "Hop On bus" else "Bus"
        show(
            id = bus.id,
            channel = BUS_CHANNEL,
            title = if (bus.goingTo.isBlank()) "$name from ${bus.stop}" else "$name from ${bus.stop} to ${bus.goingTo}",
            text = withJoke(busSentence(upcoming, now), isFunny, busJoke(now)),
        )
    }

    /** The facts always come first, so a reminder is clear even when the joke is cut off. */
    private fun withJoke(facts: String, isFunny: Boolean, joke: String): String =
        if (isFunny && joke.isNotEmpty()) "$facts. $joke".replace("..", ".") else facts

    fun areAllowed(): Boolean = manager.areNotificationsEnabled()

    /**
     * One notification for all deadlines that ring together. [withCheckIn] adds what a check-in at the
     * same time would say. An older reminder of the same deadline goes away.
     */
    fun showDeadlines(deadlines: List<Deadline>, data: AppData, now: LocalDateTime, withCheckIn: Boolean) {
        val first = deadlines.minBy { it.dueAt }
        for (deadline in deadlines - first) {
            manager.cancel(tagOf(DEADLINE_CHANNEL), deadline.id)
        }
        val facts = deadlineMessage(deadlines, now)
        val extra = if (withCheckIn) checkInExtra(data, now) else ""
        val text = when {
            deadlines.size > 1 -> listOf(facts, extra).filter { it.isNotEmpty() }.joinToString("\n")
            extra.isNotEmpty() -> "$facts. $extra"
            else -> withJoke(facts, data.reminders.isFunny, deadlineJoke(first, now))
        }
        show(id = first.id, channel = DEADLINE_CHANNEL, title = deadlineTitle(deadlines), text = text)
    }

    fun showWeekly(data: AppData, now: LocalDateTime) =
        show(WEEKLY_NOTIFICATION_ID, WEEKLY_CHANNEL, "Update your schedule", withJoke(weeklyMessage(data, now), data.reminders.isFunny, weeklyJoke(now)))

    /** All check-ins share one id, so a new one replaces the last one. */
    fun showCheckIn(data: AppData, now: LocalDateTime) = show(
        id = CHECK_IN_NOTIFICATION_ID,
        channel = CHECK_IN_CHANNEL,
        title = checkInTitle(data, now),
        text = withJoke(checkInMessage(data, now), data.reminders.isFunny, checkInJoke(now)),
    )

    /** One reminder for all late work together. It has no joke, because late work is not funny. */
    fun showOverdue(late: List<Deadline>, now: LocalDateTime) =
        show(OVERDUE_NOTIFICATION_ID, OVERDUE_CHANNEL, overdueTitle(late, now), overdueMessage(late, now))

    /** Takes the overdue reminder away once everything is dealt with. */
    fun removeOverdue() = manager.cancel(OVERDUE_CHANNEL, OVERDUE_NOTIFICATION_ID)

    /** Takes away the reminders that are showing now. */
    fun removeAll() = manager.cancelAll()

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
            // The logo as an ordinary picture. Some watches may be able to show this one.
            .setLargeIcon(Icon.createWithResource(context, R.drawable.ic_notification_large))
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_REMINDER) // "Do Not Disturb" can let reminders through
            .setSubText(if (isTest) "Test" else null)
            .build()
        manager.notify(tagOf(channel), id, notification)
    }

    /** A deadline, a class and a bus can have the same id, so the tag keeps them apart. */
    private fun tagOf(channel: String): String = if (isTest) "$channel test" else channel
}
