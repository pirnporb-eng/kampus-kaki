package com.joe.week14

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.AuthResult
import com.joe.week14.data.AppData
import com.joe.week14.data.AppLook
import com.joe.week14.data.AppStorage
import com.joe.week14.data.Background
import com.joe.week14.data.BackgroundSetting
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
import com.joe.week14.logic.freshData
import com.joe.week14.logic.newId
import com.joe.week14.logic.overdueWork
import com.joe.week14.logic.subjectKey
import com.joe.week14.logic.withRoute
import com.joe.week14.reminders.Notifications
import com.joe.week14.reminders.PhoneProblem
import com.joe.week14.reminders.ReminderScheduler
import com.joe.week14.reminders.findPhoneProblems
import com.joe.week14.sync.Account
import com.joe.week14.sync.FirestoreCopy
import com.joe.week14.sync.InternetCheck
import com.joe.week14.sync.LastSyncFile
import com.joe.week14.sync.SyncManager
import com.joe.week14.sync.SyncStatus
import com.joe.week14.update.Updater
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.time.LocalDateTime

/** Holds the data the screens show. Every change is saved and the next alarm is set again. */
class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val storage = AppStorage(application)
    private val scheduler = ReminderScheduler(application)
    private val notifications = Notifications(application)

    var data by mutableStateOf(addMissingStyles(storage.load()))
        private set
    private val backgroundSetting = BackgroundSetting(application)
    var background by mutableStateOf(backgroundSetting.load())
        private set
    var now: LocalDateTime by mutableStateOf(LocalDateTime.now())
        private set
    var notificationsAllowed by mutableStateOf(notifications.areAllowed())
        private set

    private val account = Account(application, onLateSignIn = ::dropUnfinishedSignIn)
    private val internetCheck = InternetCheck(application)
    private var signInJob: Job? = null
    private val sync = SyncManager(
        lastSync = LastSyncFile(application),
        readPhone = { data },
        savePhone = ::saveOnPhone,
        onLoaded = { isLoadingAccount = false },
        onStatus = { syncStatus = it },
    )
    val canSync: Boolean = account.isAvailable
    var syncStatus by mutableStateOf(SyncStatus.SIGNED_OUT)
        private set
    var email by mutableStateOf<String?>(null)
        private set

    /**
     * True after signing in, until the online data has really arrived. An error does not end it: the app must
     * never think that an account is new and ask for its semester, only because the internet did not work.
     */
    var isLoadingAccount by mutableStateOf(false)
        private set
    var isSigningIn by mutableStateOf(false)
        private set
    val hasAccountData: Boolean get() = storage.openAccountId != null
    var signInMessage by mutableStateOf<String?>(null)
        private set

    /** What can stop reminders from ringing, for the check in Settings. */
    var phoneProblems by mutableStateOf(emptyList<PhoneProblem>())
        private set
    var lastRing by mutableStateOf<String?>(null)
        private set

    val updater = Updater(application, viewModelScope)

    init {
        notifications.createChannels()
        scheduler.catchUp(data)
        dropUnfinishedSignIn()
        startSync(isNewSignIn = false)
    }

    /** Called when the app comes back to the screen, to get changes from other phones. */
    fun onAppOpened() {
        refresh()
        scheduler.catchUp(data)
        checkPhone()
        sync.restart()
        updater.onAppOpened()
    }

    /** Called when the student leaves the app. The reminders do not need the internet. */
    fun onAppLeft() {
        sync.pause()
        updater.onAppLeft()
    }

    fun checkPhone() {
        phoneProblems = findPhoneProblems(getApplication())
        lastRing = scheduler.lastRingText()
    }

    /** Called when the app opens and once a minute, so the countdowns stay correct. */
    fun refresh() {
        now = LocalDateTime.now()
        notificationsAllowed = notifications.areAllowed()
    }

    /** The end of the welcome screen. */
    fun startSemester(semester: Semester, userName: String) {
        data = data.copy(userName = userName.trim())
        setSemester(semester) // saves both
    }

    fun setUserName(userName: String) = change(data.copy(userName = userName.trim()))

    fun setSemester(semester: Semester) = change(
        data.copy(
            semester = semester,
            // Start counting weekly checks from the day the app is set up
            lastScheduleCheck = data.lastScheduleCheck ?: LocalDateTime.now(),
        )
    )

    /** Adds a new deadline (id 0) or replaces the one with the same id. */
    fun saveDeadline(deadline: Deadline, style: SubjectStyle? = null) = change(
        data.copy(
            deadlines = saveItem(data.deadlines, deadline, { it.id }, { item, id -> item.copy(id = id) }),
            styles = withStyle(style),
        )
    )

    fun deleteDeadline(id: Int) = change(data.copy(deadlines = data.deadlines.filter { it.id != id }))

    /** Adds a new class (id 0) or replaces the one with the same id. */
    fun saveClass(session: ClassSession, style: SubjectStyle?) = change(
        data.copy(
            classes = saveItem(data.classes, session, { it.id }, { item, id -> item.copy(id = id) }),
            styles = withStyle(style),
        )
    )

    fun deleteClass(id: Int) = change(data.copy(classes = data.classes.filter { it.id != id }))

    /** Ticks or unticks a deadline, and remembers when it was ticked. */
    fun toggleDone(deadline: Deadline) {
        val isNowDone = !deadline.isDone
        val doneAt = if (isNowDone) LocalDateTime.now() else null
        saveDeadline(deadline.copy(isDone = isNowDone, doneAt = doneAt, isMissed = false))
    }

    /** The lecturer gave more time. The reminders start again for the new date. */
    fun setDueDate(deadline: Deadline, dueAt: LocalDateTime) = saveDeadline(deadline.copy(dueAt = dueAt, isMissed = false))

    fun setMissed(deadline: Deadline, isMissed: Boolean) = saveDeadline(deadline.copy(isMissed = isMissed))

    /** Adds a new bus (id 0) or replaces the one with the same id. */
    fun saveBus(bus: Bus) = change(data.copy(buses = saveItem(data.buses, bus, { it.id }, { item, id -> item.copy(id = id) })))

    fun deleteBus(id: Int) = change(data.copy(buses = data.buses.filter { it.id != id }))

    /** Adds or removes a whole UTeM route. */
    fun setRoute(route: BusRoute, isOn: Boolean) = change(data.copy(buses = withRoute(data.buses, route, isOn)))

    fun saveStyle(style: SubjectStyle) = change(data.copy(styles = withStyle(style)))

    /** The styles with this one added or changed. Null changes nothing. */
    private fun withStyle(style: SubjectStyle?): List<SubjectStyle> =
        if (style == null || style in data.styles) data.styles
        else data.styles.filter { it.key != style.key } + style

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

    fun chooseBackground(choice: Background) {
        background = choice
        backgroundSetting.save(choice)
    }

    fun confirmScheduleChecked() = change(data.copy(lastScheduleCheck = LocalDateTime.now()))

    fun sendTestNotification() = notifications.showTest()

    /** Sends the student's own next reminders in a few seconds, through a real alarm. */
    fun sendRealTest() = scheduler.scheduleRealTest()

    fun signIn(activity: ComponentActivity) = signIn { account.signInWithGoogle(activity) }

    /** For the admin login of the test app. The real app never calls this. */
    fun signInForTest(start: () -> Task<AuthResult>) = signIn { account.finishSignIn(start) }

    /** [askAccount] gives null when signing in worked, otherwise a message. It always gives an answer in the end. */
    private fun signIn(askAccount: suspend () -> String?) {
        if (isSigningIn) return // tapped twice
        signInMessage = null
        isSigningIn = true
        signInJob = viewModelScope.launch {
            val message = internetCheck.findProblem() ?: askAccount()
            isSigningIn = false
            signInMessage = message
            if (message == null) startSync(isNewSignIn = true) else dropUnfinishedSignIn()
        }
    }

    fun cancelSignIn() {
        signInJob?.cancel()
        signInMessage = null
        isSigningIn = false
        dropUnfinishedSignIn()
    }

    /**
     * A sign-in can still succeed after the app stopped waiting for it. The student does not expect that any more,
     * so sign out again. Otherwise this account would open by itself and take the data that is on the phone.
     */
    private fun dropUnfinishedSignIn() {
        val userId = account.userId ?: return
        if (!isSigningIn && userId != storage.openAccountId) viewModelScope.launch { account.signOut() }
    }

    /** "Try again" on the loading page. Starts from the beginning, also when the last try is still waiting. */
    fun loadAgain() = startSync(isNewSignIn = true)

    /** Stops waiting. This phone already has data of the account, and the rest comes when the internet is back. */
    fun useDataOnPhone() {
        isLoadingAccount = false
    }

    /** Puts the account's data away and goes back to the welcome page. Signing in again brings it back. */
    fun signOut() {
        sync.stop()
        isLoadingAccount = false
        email = null
        signInMessage = null
        storage.closeAccount()
        showOtherData(storage.load())
        viewModelScope.launch { account.signOut() }
    }

    /** Starts again from nothing. The sync does the same online and on the account's other phones. */
    fun eraseAccountData() {
        if (syncStatus != SyncStatus.SYNCED) return
        notifications.removeAll()
        change(freshData)
    }

    private fun startSync(isNewSignIn: Boolean) {
        val userId = account.userId ?: return
        // Only a sign-in that the student just finished may open another account
        if (!isNewSignIn && storage.openAccountId != userId) return
        // Every account has its own data, so open that before anything is sent online
        if (storage.openAccountId != userId) {
            showOtherData(storage.openAccount(userId))
            // Start with the name from the Google account. A name that is already online wins over it.
            if (data.userName.isBlank()) saveOnPhone(data.copy(userName = account.name.orEmpty()))
        }
        email = account.email ?: "Signed in"
        // Opening the app later does not wait, because the phone has the data. But the app may have been
        // closed before the first load was finished, and then there is no semester yet.
        isLoadingAccount = isNewSignIn || data.semester == null
        sync.start(userId, FirestoreCopy(userId))
    }

    /** For another account: its data on the screens and its reminders, and nothing from the one before. */
    private fun showOtherData(otherData: AppData) {
        notifications.removeAll()
        data = addMissingStyles(otherData)
        scheduler.scheduleNext(data)
        refresh()
    }

    override fun onCleared() = sync.stop()

    /** Puts [item] in the list, as a new one or in the place of the old one. */
    private fun <T> saveItem(list: List<T>, item: T, idOf: (T) -> Int, withId: (T, Int) -> T): List<T> {
        if (idOf(item) == 0) return list + withId(item, newId(list.map(idOf)))
        // Another phone may have deleted it while it was being edited, so then add it again
        if (list.none { idOf(it) == idOf(item) }) return list + item
        return list.map { if (idOf(it) == idOf(item)) item else it }
    }

    /** Every change by the student goes through here: save it on the phone, then online. */
    private fun change(changedData: AppData) {
        saveOnPhone(changedData)
        sync.syncNow() // does nothing when signed out
    }

    private fun saveOnPhone(changedData: AppData) {
        val newData = addMissingStyles(changedData) // a new subject gets its colour and icon here
        data = newData
        storage.save(newData)
        scheduler.scheduleNext(newData)
        refresh()
        if (overdueWork(newData, now).isEmpty()) notifications.removeOverdue()
    }
}
