package com.joe.week14

import com.joe.week14.data.AppData
import com.joe.week14.data.AppLook
import com.joe.week14.data.Deadline
import com.joe.week14.data.DeadlineType
import com.joe.week14.data.Semester
import com.joe.week14.logic.BusRoute
import com.joe.week14.logic.freshData
import com.joe.week14.logic.mergeData
import com.joe.week14.logic.routeName
import com.joe.week14.logic.withRoute
import com.joe.week14.sync.AppTooOldException
import com.joe.week14.sync.NoInternetException
import com.joe.week14.sync.LastSync
import com.joe.week14.sync.OnlineCopy
import com.joe.week14.sync.SyncManager
import com.joe.week14.sync.SyncStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

/** Two pretend phones share one pretend online copy. */
class SyncTest {

    private class Cloud {
        var text: String? = null
        val watchers = mutableListOf<() -> Unit>()
    }

    private class PretendCopy(private val cloud: Cloud, private val phone: Phone) : OnlineCopy {
        private var watcher: (() -> Unit)? = null

        override fun update(merge: (String?) -> String, onDone: (String) -> Unit, onError: (Exception) -> Unit) {
            phone.error?.let { return onError(it) }
            val answer = {
                val old = cloud.text
                val new = merge(old)
                cloud.text = new
                onDone(new)
                if (new != old) cloud.watchers.toList().forEach { it() }
            }
            if (phone.isSlow) phone.waiting = answer else answer()
        }

        override fun watch(onChange: () -> Unit, onError: (Exception) -> Unit) {
            stopWatching()
            watcher = onChange
            cloud.watchers += onChange
        }

        override fun stopWatching() {
            cloud.watchers.remove(watcher)
        }
    }

    private class Phone(var data: AppData, private val cloud: Cloud) : LastSync {
        var error: Exception? = null
        var isSlow = false
        var waiting: (() -> Unit)? = null
        var status = SyncStatus.SIGNED_OUT
        var isLoaded = false
        private val saved = mutableMapOf<String, AppData>()
        val sync = SyncManager(this, { data }, { data = it }, onLoaded = { isLoaded = true }, onStatus = { status = it })

        override fun load(userId: String) = saved[userId]
        override fun save(userId: String, data: AppData) {
            saved[userId] = data
        }

        fun signIn() = sync.start("joe", PretendCopy(cloud, this))
        fun change(newData: AppData) {
            data = newData
            sync.syncNow()
        }

        fun titles() = data.deadlines.map { it.title }.toSet()
    }

    private val semester = Semester(LocalDate.of(2026, 10, 5))
    private fun work(id: Int, title: String) =
        Deadline(id, title, "MAT102", DeadlineType.QUIZ, LocalDateTime.of(2026, 11, 2, 23, 59))

    private fun with(vararg deadlines: Deadline) = freshData.copy(semester = semester, deadlines = deadlines.toList())

    @Test
    fun firstSignInUploadsWhatIsOnThePhone() {
        val cloud = Cloud()
        val phone = Phone(with(work(1, "Quiz 1")), cloud)
        val before = phone.data
        phone.signIn()
        assertEquals(before, phone.data)
        assertEquals(SyncStatus.SYNCED, phone.status)

        val newPhone = Phone(freshData, cloud)
        newPhone.signIn()
        assertEquals(before, newPhone.data)
    }

    @Test
    fun firstSignInKeepsTheThingsFromBothPhones() {
        val cloud = Cloud()
        Phone(with(work(1, "Quiz 1"), work(2, "Same")), cloud).signIn()
        val second = Phone(with(work(1, "Test 1"), work(2, "Same"), work(3, "Lab")), cloud)
        second.signIn()
        assertEquals(setOf("Quiz 1", "Same", "Test 1", "Lab"), second.titles())
        assertEquals(4, second.data.deadlines.size)
        assertEquals(4, second.data.deadlines.map { it.id }.toSet().size) // every id is different
    }

    @Test
    fun firstSignInKeepsTheOnlineBusesAndSettings() {
        val cloud = Cloud()
        val old = with().let { it.copy(userName = "Joe", look = AppLook.BERRY, buses = it.buses.drop(3).map { bus -> bus.copy(remindMe = true) }) }
        Phone(old, cloud).signIn()
        val newPhone = Phone(freshData.copy(userName = "Google name", semester = Semester(LocalDate.of(2026, 12, 21))), cloud)
        newPhone.signIn()
        assertEquals(old, newPhone.data)
    }

    @Test
    fun changesGoToTheOtherPhone() {
        val cloud = Cloud()
        val a = Phone(with(work(1, "Quiz 1"), work(2, "Quiz 2")), cloud).apply { signIn() }
        val b = Phone(freshData, cloud).apply { signIn() }
        a.change(a.data.copy(deadlines = listOf(work(1, "Quiz 1 moved"))))
        assertEquals(setOf("Quiz 1 moved"), b.titles())
        b.change(b.data.copy(deadlines = b.data.deadlines + work(77, "Report")))
        assertEquals(setOf("Quiz 1 moved", "Report"), a.titles())
    }

    @Test
    fun aClosedAppHasNoConnectionAndCatchesUpWhenOpened() {
        val cloud = Cloud()
        val a = Phone(with(work(1, "Quiz 1")), cloud).apply { signIn() }
        val b = Phone(freshData, cloud).apply { signIn() }
        b.sync.pause()
        assertEquals(1, cloud.watchers.size) // only phone A is still connected
        a.change(a.data.copy(deadlines = listOf(work(1, "Quiz 1 moved"))))
        assertEquals(setOf("Quiz 1"), b.titles())

        b.sync.restart()
        assertEquals(setOf("Quiz 1 moved"), b.titles())
        assertEquals(2, cloud.watchers.size)
        a.change(a.data.copy(deadlines = listOf(work(1, "Quiz 1 again"))))
        assertEquals(setOf("Quiz 1 again"), b.titles()) // changes come in by themselves again
    }

    @Test
    fun changesMadeWithoutInternetAreJoinedLater() {
        val cloud = Cloud()
        val a = Phone(with(work(1, "One"), work(2, "Two"), work(3, "Three")), cloud).apply { signIn() }
        val b = Phone(freshData, cloud).apply { signIn() }
        b.error = NoInternetException()
        b.change(b.data.copy(deadlines = listOf(work(1, "One"), work(2, "Two on B"), work(9, "New on B"))))
        assertEquals(SyncStatus.NO_INTERNET, b.status)
        a.change(a.data.copy(deadlines = listOf(work(2, "Two"), work(3, "Three"), work(8, "New on A"))))
        b.error = null
        b.sync.restart()
        // One was deleted on A and Three on B
        assertEquals(setOf("Two on B", "New on A", "New on B"), b.titles())
        assertEquals(b.titles(), a.titles())
    }

    @Test
    fun aChangeWhileSyncingIsNotLost() {
        val cloud = Cloud()
        val phone = Phone(with(work(1, "One")), cloud)
        phone.isSlow = true
        phone.signIn()
        phone.change(phone.data.copy(deadlines = phone.data.deadlines + work(2, "Two")))
        phone.isSlow = false
        phone.waiting!!()
        assertEquals(setOf("One", "Two"), phone.titles())
        assertTrue(cloud.text!!.contains("Two"))
        assertEquals(SyncStatus.SYNCED, phone.status)
    }

    @Test
    fun anAnswerAfterSigningOutIsIgnored() {
        val cloud = Cloud()
        Phone(with(work(1, "Online")), cloud).signIn()
        val phone = Phone(with(work(5, "Mine")), cloud)
        phone.isSlow = true
        phone.signIn()
        phone.sync.stop()
        phone.waiting!!()
        assertEquals(setOf("Mine"), phone.titles())
        assertEquals(SyncStatus.SIGNED_OUT, phone.status)
    }

    @Test
    fun aFailedLoadIsNotAnEmptyAccount() {
        val cloud = Cloud()
        Phone(with(work(1, "Online")), cloud).signIn()
        val before = cloud.text
        val phone = Phone(freshData, cloud)
        for (error in listOf(NoInternetException(), AppTooOldException(), Exception("Server"))) {
            phone.error = error
            phone.signIn()
            assertTrue(phone.status.isProblem)
            assertEquals(false, phone.isLoaded)
        }
        assertEquals(before, cloud.text)

        phone.error = null
        phone.sync.restart()
        assertTrue(phone.isLoaded)
        assertEquals(setOf("Online"), phone.titles())
    }

    @Test
    fun tryAgainWorksWhileTheFirstTryIsStillWaiting() {
        val cloud = Cloud()
        Phone(with(work(1, "Online")), cloud).signIn()
        val phone = Phone(freshData, cloud)
        phone.isSlow = true
        phone.signIn()
        assertEquals(SyncStatus.SYNCING, phone.status)
        assertEquals(false, phone.isLoaded)

        val firstTry = phone.waiting!!
        phone.isSlow = false
        phone.signIn()
        assertTrue(phone.isLoaded)
        firstTry() // the late answer changes nothing
        assertEquals(setOf("Online"), phone.titles())
        assertEquals(SyncStatus.SYNCED, phone.status)
    }

    @Test
    fun erasingAnAccountErasesItOnEveryPhone() {
        val cloud = Cloud()
        val a = Phone(with(work(1, "Quiz 1")).copy(userName = "Joe"), cloud).apply { signIn() }
        val b = Phone(freshData, cloud).apply { signIn() }
        b.change(freshData)
        assertEquals(freshData, a.data)
        assertEquals(freshData, b.data)
        assertTrue("Quiz 1" !in cloud.text!!)
    }

    @Test
    fun deletedOnOnePhoneButEditedOnTheOtherIsKept() {
        val base = with(work(1, "Quiz"))
        val merged = mergeData(base, phone = with(), online = with(work(1, "Quiz, new date")))
        assertEquals(listOf("Quiz, new date"), merged.deadlines.map { it.title })
    }

    @Test
    fun theSameRouteAddedOnBothPhonesIsNotDoubled() {
        val route = BusRoute.all[2]
        val phone = freshData.copy(buses = withRoute(freshData.buses, route, true))
        val online = freshData.copy(buses = withRoute(freshData.buses, route, true).map { it.copy(remindMe = true) })
        assertEquals(online.buses, mergeData(null, phone, online).buses)

        // Two different routes that got the same ids are both kept
        val other = freshData.copy(buses = withRoute(freshData.buses, BusRoute.all[3], true))
        val both = mergeData(freshData, other, online).buses
        assertEquals(4, both.map { routeName(it) }.toSet().size)
        assertEquals(both.size, both.map { it.id }.toSet().size)
    }
}
