package com.joe.week14.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.joe.week14.data.AppData
import com.joe.week14.data.AppLook
import com.joe.week14.data.BusLeadTime
import com.joe.week14.data.ClassLeadTime
import com.joe.week14.data.LeadTime
import com.joe.week14.data.ReminderSettings
import com.joe.week14.data.Semester
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    data: AppData,
    semester: Semester,
    onSemesterChange: (Semester) -> Unit,
    onRemindersChange: (ReminderSettings) -> Unit,
    onLookChange: (AppLook) -> Unit,
    onTestNotification: () -> Unit,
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
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(32.dp),
        ) {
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
                    "Finals also get a reminder 2 weeks and 1 week before.",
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (look in AppLook.entries) {
                        FilterChip(
                            selected = data.look == look,
                            onClick = { onLookChange(look) },
                            label = { Text(look.label) },
                        )
                    }
                }
            }

            OutlinedButton(onClick = onTestNotification, modifier = Modifier.fillMaxWidth()) {
                Text("Send a test notification")
            }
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
