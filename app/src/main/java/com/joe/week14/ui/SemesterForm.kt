package com.joe.week14.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.joe.week14.data.Semester
import com.joe.week14.data.TEACHING_WEEKS
import com.joe.week14.logic.dateWithYearText
import com.joe.week14.logic.lastTeachingDay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

/** The first screen a new user sees. */
@Composable
fun WelcomeScreen(onStart: (Semester) -> Unit) {
    val thisMonday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    var semester by remember { mutableStateOf(Semester(firstDay = thisMonday)) }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Text("When does Week 1 start?", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Check your university's academic calendar. The app counts W1 to W14 from this date. " +
                    "You can change it later in Settings.",
                style = MaterialTheme.typography.bodyLarge,
            )
            SemesterForm(semester, onChange = { semester = it })
            Button(onClick = { onStart(semester) }, modifier = Modifier.fillMaxWidth()) {
                Text("Start my semester")
            }
        }
    }
}

/** The semester questions. Used on the welcome screen and in Settings. */
@Composable
fun SemesterForm(semester: Semester, onChange: (Semester) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DateButton("Week 1 starts", semester.firstDay, { onChange(semester.copy(firstDay = it)) })

        Text("Mid-semester break", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
