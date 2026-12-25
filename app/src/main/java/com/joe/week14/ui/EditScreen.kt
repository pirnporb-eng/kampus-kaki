package com.joe.week14.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.joe.week14.data.Deadline
import com.joe.week14.data.DeadlineType
import com.joe.week14.data.SubjectStyle
import com.joe.week14.data.hasMarks
import com.joe.week14.logic.marksProblem
import com.joe.week14.logic.numberText
import com.joe.week14.logic.subjectKey
import java.time.LocalDate
import java.time.LocalTime

/** Adds a new deadline, or changes [existing] when it is not null. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditScreen(
    existing: Deadline?,
    today: LocalDate,
    courses: List<String>, // courses typed before, offered as quick choices
    styleOf: (course: String) -> SubjectStyle?,
    onSave: (Deadline, SubjectStyle?) -> Unit,
    onDelete: (Int) -> Unit,
    onBack: () -> Unit,
) {
    // rememberSaveable keeps what the user typed when the phone is rotated
    var title by rememberSaveable { mutableStateOf(existing?.title ?: "") }
    var course by rememberSaveable { mutableStateOf(existing?.course ?: "") }
    var note by rememberSaveable { mutableStateOf(existing?.note ?: "") }
    var type by rememberSaveable { mutableStateOf(existing?.type ?: DeadlineType.ASSIGNMENT) }
    var date by rememberSaveable { mutableStateOf(existing?.dueAt?.toLocalDate() ?: today.plusWeeks(1)) }
    var time by rememberSaveable { mutableStateOf(existing?.dueAt?.toLocalTime() ?: LocalTime.of(23, 59)) }
    var weight by rememberSaveable { mutableStateOf(numberText(existing?.weight)) }
    var marksGot by rememberSaveable { mutableStateOf(numberText(existing?.marksGot)) }
    var marksTotal by rememberSaveable { mutableStateOf(numberText(existing?.marksTotal)) }
    val marksProblem = if (type.hasMarks) marksProblem(weight, marksGot, marksTotal) else null
    var isAskingToDelete by rememberSaveable { mutableStateOf(false) }

    // The colour and icon picked here. They go back to "nothing picked" when another course is typed
    var pickedColor by rememberSaveable(subjectKey(course)) { mutableStateOf<Int?>(null) }
    var pickedIcon by rememberSaveable(subjectKey(course)) { mutableStateOf<Int?>(null) }
    val style = styleOf(course)?.let { it.copy(color = pickedColor ?: it.color, icon = pickedIcon ?: it.icon) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) "Add deadline" else "Edit deadline") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (existing != null) {
                        IconButton(onClick = { isAskingToDelete = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete")
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Dropdown("Type", type, DeadlineType.entries, { it.label }, { type = it })
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            SuggestField("Course (optional)", course, courses, { course = it })
            StylePicker(style) { pickedColor = it.color; pickedIcon = it.icon }
            DateButton("Date", date, { date = it })
            TimeButton("Time", time, { time = it })
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Venue or note (optional)") },
                modifier = Modifier.fillMaxWidth(),
            )
            SmoothAppear(visible = type.hasMarks) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    NumberField("Weightage in % (optional)", weight, { weight = it })
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        NumberField("Marks you got", marksGot, { marksGot = it }, Modifier.weight(1f))
                        NumberField("Out of", marksTotal, { marksTotal = it }, Modifier.weight(1f))
                    }
                    if (marksProblem != null) {
                        Text(marksProblem, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            Button(
                enabled = title.isNotBlank() && marksProblem == null,
                onClick = {
                    onSave(
                        Deadline(
                            id = existing?.id ?: 0,
                            title = title.trim(),
                            course = course.trim(),
                            type = type,
                            dueAt = date.atTime(time),
                            note = note.trim(),
                            isDone = existing?.isDone ?: false,
                            doneAt = existing?.doneAt,
                            // With another date it is not missed any more
                            isMissed = existing != null && existing.isMissed && existing.dueAt == date.atTime(time),
                            // A tutorial has no marks, so leave these empty for it
                            weight = if (type.hasMarks) weight.toDoubleOrNull() else null,
                            marksGot = if (type.hasMarks) marksGot.toDoubleOrNull() else null,
                            marksTotal = if (type.hasMarks) marksTotal.toDoubleOrNull() else null,
                        ),
                        style,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save deadline") }
        }
    }

    if (isAskingToDelete && existing != null) {
        AlertDialog(
            onDismissRequest = { isAskingToDelete = false },
            title = { Text("Delete this deadline?") },
            text = { Text("\"${existing.title}\" and its reminders will be removed.") },
            confirmButton = { TextButton(onClick = { onDelete(existing.id) }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { isAskingToDelete = false }) { Text("Keep it") } },
        )
    }
}
