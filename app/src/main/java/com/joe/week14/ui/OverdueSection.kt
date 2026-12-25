package com.joe.week14.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.joe.week14.data.Deadline
import com.joe.week14.data.SubjectStyle
import com.joe.week14.data.hasMarks
import com.joe.week14.logic.Mood
import com.joe.week14.logic.dueSentence
import com.joe.week14.logic.lateText
import com.joe.week14.logic.numberText
import java.time.LocalDateTime

private val cardShape = RoundedCornerShape(14.dp)

/** The red card above the late work. */
@Composable
fun OverdueSummary(count: Int, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(colors.surfaceContainerLowest)
            .border(BorderStroke(2.dp, colors.error), cardShape)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        KakiCircle(48.dp, Mood.PANIC)
        Column {
            Text(
                "$count overdue",
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.error,
            )
            Text(if (count == 1) "Settle this before anything new." else "Oldest first. Settle these before anything new.")
        }
    }
}

/** One late task, with the three ways to deal with it. Tapping the text opens the edit page. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OverdueCard(
    deadline: Deadline,
    style: SubjectStyle?,
    now: LocalDateTime,
    onEdit: () -> Unit,
    onSubmitted: () -> Unit,
    onNewDueDate: () -> Unit,
    onMissed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val isLateTextBelow = isLargeText() || deadline.title.length > 20 // a long title needs the whole line
    val late = @Composable { Text(lateText(now, deadline.dueAt), fontWeight = FontWeight.Bold, color = colors.error) }

    Column(
        modifier = modifier.fillMaxWidth().clip(cardShape).background(colors.surfaceContainerLowest).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().pressable("Edit", onEdit),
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
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!isLateTextBelow) late()
                }
                if (isLateTextBelow) late()
                val details = listOf(detailText(deadline), dueSentence(now, deadline.dueAt, isExam = false), deadline.note)
                for (line in details.filter { it.isNotBlank() }) {
                    Text(line, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
            }
        }
        // A FlowRow moves a button to the next line when the phone is narrow or the text is large
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
