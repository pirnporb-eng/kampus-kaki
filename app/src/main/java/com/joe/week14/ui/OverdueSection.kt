package com.joe.week14.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.joe.week14.data.Deadline
import com.joe.week14.data.Semester
import com.joe.week14.data.SubjectStyle
import com.joe.week14.data.hasMarks
import com.joe.week14.logic.numberText
import java.time.LocalDateTime

/**
 * One late task. It looks like the other rows. A tap opens the three ways to deal with it, and then the
 * pencil takes the place of the tick box, because "Submitted" does the same as the tick.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OverdueRow(
    deadline: Deadline,
    style: SubjectStyle?,
    semester: Semester,
    now: LocalDateTime,
    isOpened: Boolean,
    onTap: () -> Unit,
    onEdit: () -> Unit,
    onSubmitted: () -> Unit,
    onNewDueDate: () -> Unit,
    onMissed: () -> Unit,
) {
    DeadlineRow(
        deadline = deadline,
        style = style,
        semester = semester,
        now = now,
        onClick = onTap,
        onToggle = onSubmitted,
        clickLabel = if (isOpened) "Hide the choices" else "Show the choices",
        onEdit = if (isOpened) onEdit else null,
    )
    SmoothAppear(visible = isOpened) {
        // A FlowRow moves a button to the next line when the phone is narrow or the text is large
        FlowRow(
            modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val padding = PaddingValues(horizontal = 10.dp) // small, so the three fit next to each other
            Button(onSubmitted, contentPadding = padding) { Text("Submitted") }
            OutlinedButton(onNewDueDate, contentPadding = padding) { Text("New due date") }
            OutlinedButton(onMissed, contentPadding = padding) { Text("Missed it") }
        }
    }
}

/** For when the lecturer gives more time. It starts at tomorrow, with the same time as before. */
@Composable
fun NewDueDateDialog(deadline: Deadline, now: LocalDateTime, onSave: (LocalDateTime) -> Unit, onClose: () -> Unit) {
    var date by rememberSaveable { mutableStateOf(now.toLocalDate().plusDays(1)) }
    var time by rememberSaveable { mutableStateOf(deadline.dueAt.toLocalTime()) }
    val dueAt = date.atTime(time)

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("New due date") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${deadline.title} goes back to \"Coming up\", and its reminders start again.")
                DateButton("Date", date, { date = it })
                TimeButton("Time", time, { time = it })
                if (dueAt <= now) Text("Pick a time that is still to come.", color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(dueAt) }, enabled = dueAt > now) { Text("Save") } },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } },
    )
}

/** Says what "Missed it" does before it happens. */
@Composable
fun MissedDialog(deadline: Deadline, onConfirm: () -> Unit, onClose: () -> Unit) {
    val marks = when {
        !deadline.type.hasMarks || deadline.marksGot != null -> ""
        deadline.weight == null -> " Without a weightage, it does not change your marks."
        else -> " It counts as 0 of ${numberText(deadline.weight)}% in your marks, until you type in marks for it."
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Missed it?") },
        text = { Text("Kaki stops reminding you about ${deadline.title}.$marks You can undo this in the Missed list.") },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Yes, missed it") } },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } },
    )
}
