package com.joe.week14.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.joe.week14.data.Bus
import com.joe.week14.logic.timeText
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

/** Adds a bus, or changes [existing] when it is not null. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditBusScreen(
    existing: Bus?,
    stops: List<String>, // stops typed before, offered as quick choices
    onSave: (Bus) -> Unit,
    onDone: () -> Unit,
    onDelete: (Int) -> Unit,
) {
    var stop by rememberSaveable { mutableStateOf(existing?.stop ?: "") }
    var goingTo by rememberSaveable { mutableStateOf(existing?.goingTo ?: "") }
    var days by rememberSaveable { mutableStateOf(existing?.days ?: DayOfWeek.entries.take(5).toSet()) } // Mon to Fri
    var time by rememberSaveable { mutableStateOf(existing?.time ?: LocalTime.of(8, 0)) }
    var until by rememberSaveable { mutableStateOf(existing?.until) }
    var note by rememberSaveable { mutableStateOf(existing?.note ?: "") }
    var remindMe by rememberSaveable { mutableStateOf(existing?.remindMe ?: true) }
    var lastSaved by rememberSaveable { mutableStateOf("") }
    val untilIsWrong = until.let { it != null && it <= time }
    val isReady = stop.isNotBlank() && days.isNotEmpty() && !untilIsWrong

    fun save() = onSave(Bus(existing?.id ?: 0, stop.trim(), goingTo.trim(), days, time, until, note.trim(), remindMe))

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) "Add bus" else "Edit bus") },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (existing != null) {
                        IconButton(onClick = { onDelete(existing.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete this bus")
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
            SuggestField("Pickup stop", stop, stops, { stop = it })
            SuggestField("Going to (optional)", goingTo, stops, { goingTo = it })
            TimeButton("Pickup time", time, { time = it })
            until?.let { end ->
                TimeButton("Buses run until", end, { until = it })
                if (untilIsWrong) Text("This must be later than the pickup time.", color = MaterialTheme.colorScheme.error)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (day in DayOfWeek.entries) {
                    FilterChip(
                        selected = day in days,
                        onClick = { days = if (day in days) days - day else days + day },
                        label = { Text(day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)) },
                    )
                }
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(value = remindMe, role = Role.Switch, onValueChange = { remindMe = it })
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Remind me before this bus", Modifier.weight(1f).padding(end = 12.dp))
                Switch(checked = remindMe, onCheckedChange = null)
            }
            Button(enabled = isReady, onClick = { save(); onDone() }, modifier = Modifier.fillMaxWidth()) {
                Text("Save bus")
            }
            if (existing == null) {
                // Keeps the stop and days, so a long bus schedule is quick to type in
                OutlinedButton(
                    enabled = isReady,
                    onClick = { save(); lastSaved = timeText(time) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Save and add another time") }
                if (lastSaved.isNotEmpty()) {
                    Text("Saved the $lastSaved bus. Pick the next time.", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
