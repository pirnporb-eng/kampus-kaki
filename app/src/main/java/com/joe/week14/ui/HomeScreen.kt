package com.joe.week14.ui

import android.app.Activity
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.joe.week14.data.AppData
import com.joe.week14.data.Deadline
import com.joe.week14.data.Semester
import com.joe.week14.data.SubjectStyle
import com.joe.week14.data.isExam
import com.joe.week14.data.isFinal
import com.joe.week14.data.isOpen
import com.joe.week14.logic.Mood
import com.joe.week14.logic.SemesterPosition
import com.joe.week14.logic.countdownText
import com.joe.week14.logic.dateText
import com.joe.week14.logic.isScheduleCheckDue
import com.joe.week14.logic.lateText
import com.joe.week14.logic.moodFor
import com.joe.week14.logic.numberText
import com.joe.week14.logic.onTimeStreak
import com.joe.week14.logic.overdueWork
import com.joe.week14.logic.positionOn
import com.joe.week14.logic.styleFor
import com.joe.week14.logic.timeText
import com.joe.week14.update.Updater
import kotlinx.coroutines.delay
import java.time.LocalDateTime

@Composable
fun HomeScreen(
    data: AppData,
    semester: Semester,
    now: LocalDateTime,
    notificationsAllowed: Boolean,
    updater: Updater,
    onNameChange: (String) -> Unit,
    onAdd: () -> Unit,
    onEdit: (Deadline) -> Unit,
    onToggleDone: (Deadline) -> Unit,
    onNewDueDate: (Deadline, LocalDateTime) -> Unit,
    onMissedChange: (Deadline, isMissed: Boolean) -> Unit,
    onScheduleChecked: () -> Unit,
    onOpenSettings: () -> Unit,
    onTurnOnNotifications: () -> Unit,
) {
    // Split the deadlines into the groups shown on the screen
    val notDone = data.deadlines.filter { it.isOpen }.sortedBy { it.dueAt }
    val overdue = overdueWork(data, now)
    val finishedExams = notDone.filter { it.dueAt <= now && it.type.isExam }
    val upcoming = notDone.filter { it.dueAt > now && !it.type.isFinal }
    val finals = notDone.filter { it.dueAt > now && it.type.isFinal }
    val missed = data.deadlines.filter { it.isMissed }.sortedByDescending { it.dueAt }
    val done = data.deadlines.filter { it.isDone }.sortedByDescending { it.dueAt }

    // Each tick starts a burst of confetti and makes the mascot celebrate for a moment
    var bursts by remember { mutableStateOf(0) }
    var isCelebrating by remember { mutableStateOf(false) }
    LaunchedEffect(bursts) {
        if (bursts > 0) {
            isCelebrating = true
            delay(3500)
            isCelebrating = false
        }
    }
    val toggleDone: (Deadline) -> Unit = { deadline ->
        if (!deadline.isDone) bursts++
        onToggleDone(deadline)
    }

    // The overdue task that shows its buttons, or null when none does
    var openedId by rememberSaveable { mutableStateOf<Int?>(null) }

    // The overdue task that a dialog is asking about, or null when no dialog is open
    var newDateId by rememberSaveable { mutableStateOf<Int?>(null) }
    var missedId by rememberSaveable { mutableStateOf<Int?>(null) }
    overdue.find { it.id == newDateId }?.let { deadline ->
        NewDueDateDialog(deadline, now, { onNewDueDate(deadline, it); newDateId = null }, { newDateId = null })
    }
    overdue.find { it.id == missedId }?.let { deadline ->
        MissedDialog(deadline, { onMissedChange(deadline, true); missedId = null }, { missedId = null })
    }

    val listState = rememberLazyListState()
    val isHeaderVisible by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }
    StatusBarIcons(areWhite = isHeaderVisible || isSystemInDarkTheme())

    Scaffold(
        contentWindowInsets = WindowInsets(0), // the coloured header goes up behind the status bar
        floatingActionButton = {
            AddButton("Add deadline", isExpanded = isHeaderVisible, onAdd)
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 96.dp), // so the Add button never covers the last row
            ) {
                item {
                    WeekHeader(
                        userName = data.userName,
                        onNameChange = onNameChange,
                        semester = semester,
                        deadlines = data.deadlines,
                        now = now,
                        mood = if (isCelebrating) Mood.PARTY else moodFor(data, now),
                        streak = onTimeStreak(data, now),
                        onOpenSettings = onOpenSettings,
                    )
                }
                item {
                    SmoothAppear(visible = !notificationsAllowed) {
                        MessageCard(
                            title = "Notifications are off",
                            text = "The app cannot remind you about deadlines until you allow them.",
                            button = "Turn on notifications",
                            onClick = onTurnOnNotifications,
                        )
                    }
                }
                item {
                    SmoothAppear(visible = updater.isOnHomeScreen) { UpdateCard(updater) }
                }
                item {
                    SmoothAppear(visible = isScheduleCheckDue(data, now)) {
                        MessageCard(
                            title = "Update your schedule",
                            text = "Did your lecturers give you anything new this week? Add it now, then mark your schedule as up to date.",
                            button = "It's up to date",
                            onClick = onScheduleChecked,
                        )
                    }
                }
                if (data.deadlines.isEmpty()) {
                    item {
                        Text(
                            "Nothing here yet. Add your first assignment, quiz, lab report or final exam.",
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                overdueSection(
                    overdue, data, semester, now, openedId,
                    onTap = { openedId = if (openedId == it.id) null else it.id },
                    onEdit = onEdit,
                    onSubmitted = toggleDone,
                    onNewDueDate = { newDateId = it.id },
                    onMissed = { missedId = it.id },
                )
                deadlineSection("Finished? Tick it off", finishedExams, data, semester, now, onEdit, toggleDone)
                deadlineSection("Coming up", upcoming, data, semester, now, onEdit, toggleDone)
                deadlineSection("Finals", finals, data, semester, now, onEdit, toggleDone)
                deadlineSection("Missed", missed, data, semester, now, onEdit) { onMissedChange(it, false) }
                deadlineSection("Done", done, data, semester, now, onEdit, toggleDone)
            }

            // Keeps the clock readable when the list scrolls behind it
            if (!isHeaderVisible) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsTopHeight(WindowInsets.statusBars)
                        .background(MaterialTheme.colorScheme.background)
                )
            }
            Confetti(bursts, Modifier.fillMaxSize())
        }
    }
}

/** White clock and battery icons on the coloured header, and the normal ones everywhere else. */
@Composable
private fun StatusBarIcons(areWhite: Boolean) {
    val view = LocalView.current
    val isDark = isSystemInDarkTheme()
    DisposableEffect(areWhite, isDark) {
        val window = (view.context as Activity).window
        val bars = WindowCompat.getInsetsController(window, view)
        bars.isAppearanceLightStatusBars = !areWhite
        onDispose { bars.isAppearanceLightStatusBars = !isDark }
    }
}

/** The late work, oldest first. Shows nothing when nothing is late. */
private fun LazyListScope.overdueSection(
    overdue: List<Deadline>,
    data: AppData,
    semester: Semester,
    now: LocalDateTime,
    openedId: Int?,
    onTap: (Deadline) -> Unit,
    onEdit: (Deadline) -> Unit,
    onSubmitted: (Deadline) -> Unit,
    onNewDueDate: (Deadline) -> Unit,
    onMissed: (Deadline) -> Unit,
) = section("Overdue", overdue) { deadline ->
    OverdueRow(
        deadline = deadline,
        style = styleFor(data, deadline.course),
        semester = semester,
        now = now,
        isOpened = deadline.id == openedId,
        onTap = { onTap(deadline) },
        onEdit = { onEdit(deadline) },
        onSubmitted = { onSubmitted(deadline) },
        onNewDueDate = { onNewDueDate(deadline) },
        onMissed = { onMissed(deadline) },
    )
}

/** Rows that open the edit page. [onToggle] is the tick box, or Undo for missed work. */
private fun LazyListScope.deadlineSection(
    title: String,
    deadlines: List<Deadline>,
    data: AppData,
    semester: Semester,
    now: LocalDateTime,
    onEdit: (Deadline) -> Unit,
    onToggle: (Deadline) -> Unit,
) = section(title, deadlines) { deadline ->
    DeadlineRow(deadline, styleFor(data, deadline.course), semester, now, { onEdit(deadline) }, { onToggle(deadline) })
}

/** A heading with its rows. Shows nothing when the list is empty. */
@OptIn(ExperimentalFoundationApi::class)
private fun LazyListScope.section(title: String, deadlines: List<Deadline>, row: @Composable (Deadline) -> Unit) {
    if (deadlines.isEmpty()) return
    item(key = title) {
        Text(
            title,
            modifier = Modifier
                .animateItemPlacement(softSpring(IntOffset.VisibilityThreshold))
                .padding(start = 20.dp, top = 28.dp, bottom = 8.dp)
                .semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
    }
    itemsIndexed(deadlines, key = { _, deadline -> deadline.id }) { index, deadline ->
        // Rows glide to their new place when a deadline is ticked, added or removed
        val rowModifier = Modifier
            .animateItemPlacement(softSpring(IntOffset.VisibilityThreshold))
            .padding(horizontal = 20.dp)
        GroupRow(index, deadlines.size, rowModifier) { row(deadline) }
    }
}

/** For example "Lab report, CHM101, 10%". Parts that are not known are left out. */
private fun detailText(deadline: Deadline): String {
    val weight = if (deadline.weight == null) "" else "${numberText(deadline.weight)}%"
    return listOf(deadline.type.label, deadline.course, weight).filter { it.isNotBlank() }.joinToString(", ")
}

/** With [onEdit], a pencil takes the place of the tick box. */
@Composable
fun DeadlineRow(
    deadline: Deadline,
    style: SubjectStyle?,
    semester: Semester,
    now: LocalDateTime,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    clickLabel: String = "Edit",
    onEdit: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val dueDate = deadline.dueAt.toLocalDate()
    val position = semester.positionOn(dueDate)
    val weekText = if (position is SemesterPosition.Teaching) "W${position.week}, " else ""

    val isOverdue = deadline.isOpen && deadline.dueAt <= now && !deadline.type.isExam

    val isCountdownBelow = isLargeText() || deadline.title.length > 20 // a long title needs the whole line
    val countdown = @Composable {
        if (!deadline.isDone) {
            Text(
                when {
                    deadline.isMissed -> "Missed"
                    isOverdue -> lateText(now, deadline.dueAt)
                    else -> countdownText(now, deadline.dueAt, deadline.type.isExam)
                },
                fontWeight = FontWeight.Bold,
                color = if (deadline.isMissed || isOverdue) colors.error else colors.primary,
            )
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(clickLabel, onClick)
            .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SubjectBadge(style)
        Column(Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    deadline.title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (deadline.isDone) TextDecoration.LineThrough else null,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!isCountdownBelow) countdown()
            }
            if (isCountdownBelow) countdown()
            Text(
                detailText(deadline),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            Text(
                "$weekText${dateText(dueDate)}, ${timeText(deadline.dueAt.toLocalTime())}",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            if (deadline.note.isNotBlank()) {
                Text(deadline.note, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
        }
        if (deadline.isMissed) {
            TextButton(onClick = onToggle) { Text("Undo") }
        } else if (onEdit != null) {
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "Edit ${deadline.title}", tint = colors.primary)
            }
        } else {
            Checkbox(
                checked = deadline.isDone,
                onCheckedChange = { onToggle() },
                modifier = Modifier.semantics { contentDescription = "Mark ${deadline.title} as done" },
                colors = CheckboxDefaults.colors(checkedColor = colorOf(style), checkmarkColor = Color.White),
            )
        }
    }
}

@Composable
private fun MessageCard(title: String, text: String, button: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(text)
            Button(onClick = onClick) { Text(button) }
        }
    }
}
