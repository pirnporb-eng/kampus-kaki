package com.joe.week14.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.joe.week14.data.AppData
import com.joe.week14.data.AppLook
import com.joe.week14.data.Background
import com.joe.week14.data.BusLeadTime
import com.joe.week14.data.CheckIn
import com.joe.week14.data.ClassLeadTime
import com.joe.week14.data.LeadTime
import com.joe.week14.data.ReminderSettings
import com.joe.week14.data.Semester
import com.joe.week14.reminders.REAL_TEST_SECONDS
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    data: AppData,
    semester: Semester,
    onNameChange: (String) -> Unit,
    onSemesterChange: (Semester) -> Unit,
    onRemindersChange: (ReminderSettings) -> Unit,
    onLookChange: (AppLook) -> Unit,
    background: Background,
    onBackgroundChange: (Background) -> Unit,
    onTestNotification: () -> Unit,
    onRealTest: () -> Unit,
    syncGroup: @Composable () -> Unit,
    phoneCheckGroup: @Composable () -> Unit,
    updateGroup: @Composable () -> Unit,
    onBack: () -> Unit,
) {
    val reminders = data.reminders

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding() // makes room for the keyboard
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(32.dp),
        ) {
            SettingsGroup("Your name") { NameRow(data.userName, onNameChange) }

            SettingsGroup("Online sync") { syncGroup() }

            SettingsGroup("Semester") {
                SemesterForm(semester, onSemesterChange)
            }

            SettingsGroup("Remind me about each deadline") {
                for (leadTime in LeadTime.entries) {
                    val isOn = leadTime in reminders.leadTimes
                    val changed = if (isOn) reminders.leadTimes - leadTime else reminders.leadTimes + leadTime
                    CheckRow(leadTime.label, isOn) { onRemindersChange(reminders.copy(leadTimes = changed)) }
                }
                Text(
                    "Finals also get a reminder 2 weeks and 1 week before. Between 10 PM and 7 AM, reminders come at 10 PM instead.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SettingsGroup("Remind me about each class") {
                for (leadTime in ClassLeadTime.entries) {
                    val isOn = leadTime in reminders.classLeadTimes
                    val changed = if (isOn) reminders.classLeadTimes - leadTime else reminders.classLeadTimes + leadTime
                    CheckRow(leadTime.label, isOn) { onRemindersChange(reminders.copy(classLeadTimes = changed)) }
                }
                Text(
                    "Only during W1 to W14, not in the mid-semester break.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SettingsGroup("Remind me about each bus") {
                for (leadTime in BusLeadTime.entries) {
                    val isOn = leadTime in reminders.busLeadTimes
                    val changed = if (isOn) reminders.busLeadTimes - leadTime else reminders.busLeadTimes + leadTime
                    CheckRow(leadTime.label, isOn) { onRemindersChange(reminders.copy(busLeadTimes = changed)) }
                }
                Text(
                    "Only for buses with the bell on, during W1 to W14.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SettingsGroup("Daily check-ins") {
                Text(
                    "A short summary of your classes and what is due next.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                CheckInRows(reminders.checkIns) { onRemindersChange(reminders.copy(checkIns = it)) }
            }

            SettingsGroup("Overdue reminder") {
                Text(
                    "Once a day, only while something is overdue. It stops when you have dealt with it.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                DailyTimeRow("Every day", reminders.overdue) { onRemindersChange(reminders.copy(overdue = it)) }
            }

            SettingsGroup("Style of reminders") {
                CheckRow("Add a joke at the end", reminders.isFunny) {
                    onRemindersChange(reminders.copy(isFunny = !reminders.isFunny))
                }
            }

            SettingsGroup("Weekly \"update your schedule\" reminder") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (day in DayOfWeek.entries) {
                        FilterChip(
                            selected = reminders.weeklyDay == day,
                            onClick = { onRemindersChange(reminders.copy(weeklyDay = day)) },
                            label = { Text(day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)) },
                        )
                    }
                }
                TimeButton("Time", reminders.weeklyTime, { onRemindersChange(reminders.copy(weeklyTime = it)) })
            }

            SettingsGroup("Look") {
                Text("Background")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (choice in Background.entries) {
                        FilterChip(
                            selected = background == choice,
                            onClick = { onBackgroundChange(choice) },
                            label = { Text(choice.label) },
                        )
                    }
                }
                Text("Colour")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (look in AppLook.entries) {
                        FilterChip(
                            selected = data.look == look,
                            onClick = { onLookChange(look) },
                            label = { Text(look.label) },
                        )
                    }
                }
            }

            SettingsGroup("Will reminders ring?") { phoneCheckGroup() }

            SettingsGroup("Test notifications") {
                TestButtons(onTestNotification, onRealTest)
            }

            SettingsGroup("App version") { updateGroup() }
        }
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) { content() }
    }
}

/** A checkbox with its label. Tapping anywhere on the row works. */
@Composable
private fun CheckRow(label: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(label)
    }
}

/** A simple test that shows at once, and a real one that uses the student's own reminders. */
@Composable
private fun TestButtons(onTestNotification: () -> Unit, onRealTest: () -> Unit) {
    var isComing by remember { mutableStateOf(false) }
    if (isComing) {
        LaunchedEffect(Unit) {
            delay(REAL_TEST_SECONDS * 1000L)
            isComing = false
        }
    }

    OutlinedButton(onClick = onTestNotification, modifier = Modifier.fillMaxWidth()) {
        Text("Simple test now")
    }
    OutlinedButton(
        onClick = { onRealTest(); isComing = true },
        enabled = !isComing,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(if (isComing) "Coming. Lock your phone now!" else "Real reminder in $REAL_TEST_SECONDS seconds")
    }
    Text(
        "The real test sends your own next deadline, class and bus reminder and check-in, and what is overdue now, with the " +
            "same words as on the real day. Your normal reminders will still come.",
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun NameRow(userName: String, onNameChange: (String) -> Unit) {
    var isEditing by rememberSaveable { mutableStateOf(false) }
    if (isEditing) NameDialog(userName, onSave = onNameChange, onClose = { isEditing = false })
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(userName.ifBlank { "No name yet" }, Modifier.weight(1f))
        TextButton(onClick = { isEditing = true }) { Text("Change") }
    }
}

/** Each check-in has a time and a switch. */
@Composable
private fun CheckInRows(checkIns: List<CheckIn>, onChange: (List<CheckIn>) -> Unit) {
    checkIns.forEachIndexed { index, checkIn ->
        DailyTimeRow("Check-in ${index + 1}", checkIn) { changed ->
            onChange(checkIns.toMutableList().also { it[index] = changed })
        }
    }
}

/** A time that can be changed, with a switch to turn it off. */
@Composable
private fun DailyTimeRow(name: String, daily: CheckIn, onChange: (CheckIn) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TimeButton(name, daily.time, { onChange(daily.copy(time = it)) }, Modifier.weight(1f))
        Switch(
            checked = daily.isOn,
            onCheckedChange = { onChange(daily.copy(isOn = it)) },
            modifier = Modifier.semantics { contentDescription = name },
        )
    }
}
