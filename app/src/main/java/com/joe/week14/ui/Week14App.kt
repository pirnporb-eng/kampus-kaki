package com.joe.week14.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.joe.week14.AppViewModel
import com.joe.week14.R
import com.joe.week14.data.DeadlineType
import com.joe.week14.data.Semester
import com.joe.week14.logic.knownCourses
import com.joe.week14.logic.marksBySubject
import com.joe.week14.logic.styleFor
import com.joe.week14.logic.styleWhileTyping
import com.joe.week14.reminders.FixPage
import kotlinx.coroutines.delay

/** The four screens in the bar at the bottom. */
private enum class Tab(val label: String, val icon: Int) {
    DEADLINES("Deadlines", R.drawable.ic_task),
    TIMETABLE("Timetable", R.drawable.ic_calendar),
    BUS("Bus", R.drawable.ic_bus),
    MARKS("Marks", R.drawable.ic_star),
}

/** The screens that slide in on top of the tabs. NONE means only the tabs are showing. */
private enum class Page { NONE, EDIT_DEADLINE, EDIT_CLASS, EDIT_SUBJECT, SUBJECT_STYLE, EDIT_BUS, BUS_ROUTES, SETTINGS }

/** The big steps of the app. LOADING only shows after signing in. */
private enum class Stage { WELCOME, LOADING, SETUP, MAIN }

/** Decides which screen to show. */
@Composable
fun Week14App(
    viewModel: AppViewModel,
    onAskForNotifications: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onSignIn: () -> Unit,
    onFixPhone: (FixPage) -> Unit,
) {
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            viewModel.refresh()
        }
    }

    var wantsNoAccount by rememberSaveable { mutableStateOf(false) }
    val isSignedIn = viewModel.email != null
    val stage = when {
        viewModel.isLoadingAccount -> Stage.LOADING
        viewModel.data.semester != null -> Stage.MAIN
        isSignedIn || wantsNoAccount || !viewModel.canSync -> Stage.SETUP
        else -> Stage.WELCOME
    }

    fun backToWelcome() {
        wantsNoAccount = false
        if (isSignedIn) viewModel.signOut()
    }

    // The next stage fades in over the one before
    Crossfade(stage, label = "stage") { shownStage ->
        when (shownStage) {
            Stage.WELCOME -> WelcomePage(
                message = viewModel.signInMessage,
                isSigningIn = viewModel.isSigningIn,
                onSignIn = onSignIn,
                onCancelSignIn = viewModel::cancelSignIn,
                onTestSignIn = viewModel::signInForTest,
                onUseWithoutAccount = {
                    viewModel.cancelSignIn()
                    wantsNoAccount = true
                },
            )

            Stage.LOADING -> LoadingPage(
                email = viewModel.email,
                status = viewModel.syncStatus,
                hasPhoneData = viewModel.data.semester != null,
                onTryAgain = viewModel::loadAgain,
                onUsePhoneData = viewModel::useDataOnPhone,
                onBackToWelcome = ::backToWelcome,
            )

            Stage.SETUP -> {
                BackHandler(enabled = wantsNoAccount && !isSignedIn) { backToWelcome() }
                SetupScreen(
                    email = viewModel.email,
                    suggestedName = viewModel.data.userName,
                    syncProblem = if (viewModel.syncStatus.isProblem) statusText(viewModel.syncStatus) else null,
                    onStart = { semester, userName ->
                        viewModel.startSemester(semester, userName)
                        onAskForNotifications()
                    },
                    onBackToWelcome = ::backToWelcome,
                )
            }

            Stage.MAIN -> {
                // There is no semester while this fades away after signing out
                val semester = viewModel.data.semester
                if (semester != null) MainScreens(viewModel, semester, onOpenNotificationSettings, onSignIn, onFixPhone)
            }
        }
    }
}

@Composable
private fun MainScreens(
    viewModel: AppViewModel,
    semester: Semester,
    onOpenNotificationSettings: () -> Unit,
    onSignIn: () -> Unit,
    onFixPhone: (FixPage) -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(Tab.DEADLINES) }
    var page by rememberSaveable { mutableStateOf(Page.NONE) }
    var pagesOpened by rememberSaveable { mutableStateOf(0) } // makes every opened page a fresh one

    // What the open page is about. An id of 0 means "add a new one".
    var editingId by rememberSaveable { mutableStateOf(0) }
    var editingCourse by rememberSaveable { mutableStateOf("") }
    var editingFinalType by rememberSaveable { mutableStateOf(DeadlineType.FINAL_PAPER) }

    fun open(newPage: Page, id: Int = 0) {
        editingId = id
        pagesOpened++
        page = newPage
    }

    fun close() {
        page = Page.NONE
    }

    BackHandler(enabled = page != Page.NONE || tab != Tab.DEADLINES) {
        if (page != Page.NONE) close() else tab = Tab.DEADLINES
    }

    // Remembers where each tab was scrolled to while another screen is showing
    val savedScreens = rememberSaveableStateHolder()

    AnimatedContent(
        targetState = if (page == Page.NONE) page to 0 else page to pagesOpened,
        transitionSpec = { if (targetState.first == Page.NONE) closePage() else openPage() },
        label = "page",
    ) { (shownPage, _) ->
        when (shownPage) {
            Page.NONE -> savedScreens.SaveableStateProvider("tabs") {
                TabScreens(
                    tab = tab,
                    onTabChange = { tab = it },
                    viewModel = viewModel,
                    semester = semester,
                    onOpenNotificationSettings = onOpenNotificationSettings,
                    onOpenDeadline = { id -> open(Page.EDIT_DEADLINE, id) },
                    onOpenClass = { id -> open(Page.EDIT_CLASS, id) },
                    onOpenSubject = { course, finalType ->
                        editingCourse = course
                        editingFinalType = finalType
                        open(Page.EDIT_SUBJECT)
                    },
                    onOpenStyle = { course ->
                        editingCourse = course
                        open(Page.SUBJECT_STYLE)
                    },
                    onOpenBus = { id -> open(Page.EDIT_BUS, id) },
                    onOpenRoutes = { open(Page.BUS_ROUTES) },
                    onOpenSettings = { open(Page.SETTINGS) },
                )
            }

            // "remember" keeps the page the same while it slides away, even after a delete
            Page.EDIT_DEADLINE -> EditScreen(
                existing = remember { viewModel.data.deadlines.find { it.id == editingId } },
                today = viewModel.now.toLocalDate(),
                courses = remember { knownCourses(viewModel.data) },
                styleOf = { course -> styleWhileTyping(viewModel.data, course) },
                onSave = { deadline, style -> viewModel.saveDeadline(deadline, style); close() },
                onDelete = { id -> viewModel.deleteDeadline(id); close() },
                onBack = ::close,
            )

            Page.EDIT_CLASS -> EditClassScreen(
                existing = remember { viewModel.data.classes.find { it.id == editingId } },
                today = viewModel.now.dayOfWeek,
                courses = remember { knownCourses(viewModel.data) },
                styleOf = { course -> styleWhileTyping(viewModel.data, course) },
                onSave = { session, style -> viewModel.saveClass(session, style); close() },
                onDelete = { id -> viewModel.deleteClass(id); close() },
                onBack = ::close,
            )

            Page.EDIT_SUBJECT -> SubjectScreen(
                course = editingCourse,
                startFinalType = editingFinalType,
                subject = remember { marksBySubject(viewModel.data).find { it.course == editingCourse } },
                onSave = { plan -> viewModel.saveSubject(plan); close() },
                onBack = ::close,
            )

            Page.SUBJECT_STYLE -> {
                val style = styleFor(viewModel.data, editingCourse)
                if (style != null) StyleScreen(editingCourse, style, viewModel::saveStyle, onBack = ::close)
            }

            Page.EDIT_BUS -> EditBusScreen(
                existing = remember { viewModel.data.buses.find { it.id == editingId } },
                stops = remember {
                    viewModel.data.buses.flatMap { listOf(it.stop, it.goingTo) }.filter { it.isNotBlank() }.distinct()
                },
                onSave = viewModel::saveBus,
                onDone = ::close,
                onDelete = { id -> viewModel.deleteBus(id); close() },
            )

            Page.BUS_ROUTES -> RoutesScreen(viewModel.data.buses, viewModel::setRoute, onBack = ::close)

            Page.SETTINGS -> SettingsScreen(
                data = viewModel.data,
                semester = semester,
                onNameChange = viewModel::setUserName,
                onSemesterChange = viewModel::setSemester,
                onRemindersChange = viewModel::setReminders,
                onLookChange = viewModel::setLook,
                background = viewModel.background,
                onBackgroundChange = viewModel::chooseBackground,
                onTestNotification = viewModel::sendTestNotification,
                onRealTest = viewModel::sendRealTest,
                updateGroup = { UpdateGroup(viewModel.updater) },
                phoneCheckGroup = { PhoneCheckGroup(viewModel.phoneProblems, viewModel.lastRing, onFixPhone) },
                syncGroup = {
                    SyncGroup(
                        canSync = viewModel.canSync,
                        hasAccountData = viewModel.hasAccountData,
                        email = viewModel.email,
                        status = viewModel.syncStatus,
                        message = viewModel.signInMessage,
                        isSigningIn = viewModel.isSigningIn,
                        onSignIn = onSignIn,
                        onCancelSignIn = viewModel::cancelSignIn,
                        onTestSignIn = viewModel::signInForTest,
                        onSignOut = viewModel::signOut,
                        onErase = viewModel::eraseAccountData,
                    )
                },
                onBack = ::close,
            )
        }
    }
}

@Composable
private fun TabScreens(
    tab: Tab,
    onTabChange: (Tab) -> Unit,
    viewModel: AppViewModel,
    semester: Semester,
    onOpenNotificationSettings: () -> Unit,
    onOpenDeadline: (id: Int) -> Unit,
    onOpenClass: (id: Int) -> Unit,
    onOpenSubject: (course: String, finalType: DeadlineType) -> Unit,
    onOpenStyle: (course: String) -> Unit,
    onOpenBus: (id: Int) -> Unit,
    onOpenRoutes: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val savedTabs = rememberSaveableStateHolder()
    // Large text would break these words in two, so they only grow a little
    val labelSize = with(LocalDensity.current) { (12.dp * fontScale.coerceAtMost(1.15f)).toSp() }
    Scaffold(
        contentWindowInsets = WindowInsets(0), // each tab leaves its own space for the status bar
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
                for (option in Tab.entries) {
                    NavigationBarItem(
                        selected = tab == option,
                        onClick = { onTabChange(option) },
                        icon = { Icon(painterResource(option.icon), contentDescription = null) },
                        label = { Text(option.label, fontSize = labelSize, maxLines = 1, softWrap = false) },
                    )
                }
            }
        },
    ) { padding ->
        Crossfade(tab, Modifier.padding(padding).consumeWindowInsets(padding), label = "tab") { shownTab ->
            savedTabs.SaveableStateProvider(shownTab.name) {
                when (shownTab) {
                    Tab.DEADLINES -> HomeScreen(
                        data = viewModel.data,
                        semester = semester,
                        now = viewModel.now,
                        notificationsAllowed = viewModel.notificationsAllowed,
                        updater = viewModel.updater,
                        onNameChange = viewModel::setUserName,
                        onAdd = { onOpenDeadline(0) },
                        onEdit = { deadline -> onOpenDeadline(deadline.id) },
                        onToggleDone = viewModel::toggleDone,
                        onNewDueDate = viewModel::setDueDate,
                        onMissedChange = viewModel::setMissed,
                        onScheduleChecked = viewModel::confirmScheduleChecked,
                        onOpenSettings = onOpenSettings,
                        onTurnOnNotifications = onOpenNotificationSettings,
                    )

                    Tab.TIMETABLE -> TimetableScreen(
                        data = viewModel.data,
                        today = viewModel.now.dayOfWeek,
                        onAdd = { onOpenClass(0) },
                        onEdit = { session -> onOpenClass(session.id) },
                    )

                    Tab.BUS -> BusScreen(
                        buses = viewModel.data.buses,
                        now = viewModel.now,
                        onAdd = { onOpenBus(0) },
                        onEdit = { bus -> onOpenBus(bus.id) },
                        onToggleReminder = { bus -> viewModel.saveBus(bus.copy(remindMe = !bus.remindMe)) },
                        onChooseRoutes = onOpenRoutes,
                    )

                    Tab.MARKS -> MarksScreen(
                        subjects = marksBySubject(viewModel.data),
                        styleOf = { course -> styleFor(viewModel.data, course) },
                        onChangeStyle = onOpenStyle,
                        onEdit = { deadline -> onOpenDeadline(deadline.id) },
                        onSetGoal = onOpenSubject,
                    )
                }
            }
        }
    }
}
