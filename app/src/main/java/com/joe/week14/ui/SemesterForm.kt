package com.joe.week14.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.joe.week14.R
import com.joe.week14.data.Semester
import com.joe.week14.data.TEACHING_WEEKS
import com.joe.week14.logic.dateWithYearText
import com.joe.week14.logic.lastTeachingDay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

/** The questions for an account without data, or for someone who uses the app without an account. */
@Composable
fun SetupScreen(
    email: String?, // null without an account
    suggestedName: String,
    syncProblem: String?,
    onStart: (semester: Semester, userName: String) -> Unit,
    onBackToWelcome: () -> Unit, // also signs out
) {
    val thisMonday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    var userName by rememberSaveable { mutableStateOf(suggestedName) }
    var semester by remember { mutableStateOf(Semester(firstDay = thisMonday)) }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding() // makes room for the keyboard
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppIcon()
                Text(
                    "Set up\nKampus Kaki",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            NameField(userName, onChange = { userName = it })
            Text("When does Week 1 start?", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Check your university's academic calendar. The app counts W1 to W14 from this date. " +
                    "You can change it later in Settings.",
                style = MaterialTheme.typography.bodyLarge,
            )
            SemesterForm(semester, onChange = { semester = it })
            Button(onClick = { onStart(semester, userName) }, modifier = Modifier.fillMaxWidth()) {
                Text("Start my semester")
            }
            if (syncProblem != null) Text(syncProblem, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (email != null) Text("Signed in as $email", color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = onBackToWelcome, modifier = Modifier.fillMaxWidth()) {
                Text(if (email != null) "Use another account" else "Back")
            }
        }
    }
}

/** The semester questions. Used for the setup and in Settings. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SemesterForm(semester: Semester, onChange: (Semester) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DateButton("Week 1 starts", semester.firstDay, { onChange(semester.copy(firstDay = it)) })

        Text("Mid-semester break", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (weeks in 0..2) {
                FilterChip(
                    selected = semester.breakWeeks == weeks,
                    onClick = { onChange(semester.copy(breakWeeks = weeks)) },
                    label = { Text(listOf("None", "1 week", "2 weeks")[weeks]) },
                )
            }
        }
        if (semester.breakWeeks > 0) {
            Text("The break comes after W${semester.breakAfterWeek}")
            Slider(
                value = semester.breakAfterWeek.toFloat(),
                onValueChange = { onChange(semester.copy(breakAfterWeek = it.roundToInt())) },
                valueRange = 1f..(TEACHING_WEEKS - 1f),
                steps = TEACHING_WEEKS - 3,
            )
        }
        Text(
            "W14 ends ${dateWithYearText(semester.lastTeachingDay())}",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The app's icon with round corners, like on the phone's home screen. */
@Composable
private fun AppIcon() {
    Box(Modifier.size(88.dp).clip(RoundedCornerShape(22.dp))) {
        Image(painterResource(R.drawable.ic_launcher_background), contentDescription = null, Modifier.fillMaxSize())
        // The phone shows only the middle of an icon, so make it bigger to look the same here
        Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = null, Modifier.fillMaxSize().scale(1.5f))
    }
}
