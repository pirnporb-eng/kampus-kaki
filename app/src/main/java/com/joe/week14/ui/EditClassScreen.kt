package com.joe.week14.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.FilterChip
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
import com.joe.week14.data.ClassSession
import com.joe.week14.data.SubjectStyle
import com.joe.week14.logic.subjectKey
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

/** Adds a class to the timetable, or changes [existing] when it is not null. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditClassScreen(
    existing: ClassSession?,
    today: DayOfWeek,
    courses: List<String>, // courses typed before, offered as quick choices
    styleOf: (course: String) -> SubjectStyle?,
    onSave: (ClassSession, SubjectStyle?) -> Unit,
    onDelete: (Int) -> Unit,
    onBack: () -> Unit,
) {
    var course by rememberSaveable { mutableStateOf(existing?.course ?: "") }
    var room by rememberSaveable { mutableStateOf(existing?.room ?: "") }
    var day by rememberSaveable { mutableStateOf(existing?.day ?: today) }
    var startsAt by rememberSaveable { mutableStateOf(existing?.startsAt ?: LocalTime.of(9, 0)) }
    var endsAt by rememberSaveable { mutableStateOf(existing?.endsAt ?: LocalTime.of(10, 0)) }
    var isAskingToDelete by rememberSaveable { mutableStateOf(false) }
    val timesAreWrong = endsAt <= startsAt

    // The colour and icon picked here. They go back to "nothing picked" when another course is typed
    var pickedColor by rememberSaveable(subjectKey(course)) { mutableStateOf<Int?>(null) }
    var pickedIcon by rememberSaveable(subjectKey(course)) { mutableStateOf<Int?>(null) }
    val style = styleOf(course)?.let { it.copy(color = pickedColor ?: it.color, icon = pickedIcon ?: it.icon) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) "Add class" else "Edit class") },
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
            SuggestField("Course", course, courses, { course = it })
            StylePicker(style) { pickedColor = it.color; pickedIcon = it.icon }
            OutlinedTextField(
                value = room,
                onValueChange = { room = it },
                label = { Text("Room (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (option in DayOfWeek.entries) {
                    FilterChip(
                        selected = day == option,
                        onClick = { day = option },
                        label = { Text(option.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)) },
                    )
                }
            }
            TimeButton("Starts", startsAt, { startsAt = it })
            TimeButton("Ends", endsAt, { endsAt = it })
            if (timesAreWrong) {
                Text("The class must end after it starts.", color = MaterialTheme.colorScheme.error)
            }
            Button(
                enabled = course.isNotBlank() && !timesAreWrong,
                onClick = {
                    onSave(ClassSession(existing?.id ?: 0, course.trim(), day, startsAt, endsAt, room.trim()), style)
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save class") }
        }
    }

    if (isAskingToDelete && existing != null) {
        AlertDialog(
            onDismissRequest = { isAskingToDelete = false },
            title = { Text("Delete this class?") },
            text = { Text("${existing.course} will be removed from your timetable.") },
            confirmButton = { TextButton(onClick = { onDelete(existing.id) }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { isAskingToDelete = false }) { Text("Keep it") } },
        )
    }
}
