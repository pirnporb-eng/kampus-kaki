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
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.joe.week14.data.DeadlineType
import com.joe.week14.data.SubjectPlan
import com.joe.week14.logic.SubjectMarks
import com.joe.week14.logic.gradeFor
import com.joe.week14.logic.isNumber
import com.joe.week14.logic.numberText
import com.joe.week14.logic.subjectKey
import com.joe.week14.logic.utemGrades

/** Asks how the subject ends and which grade the student wants. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SubjectScreen(
    course: String,
    startFinalType: DeadlineType,
    subject: SubjectMarks?,
    onSave: (SubjectPlan) -> Unit,
    onBack: () -> Unit,
) {
    val plan = subject?.plan
    val knownWeight = subject?.finalWeight?.takeIf { it > 0 }

    var finalType by rememberSaveable { mutableStateOf(startFinalType) }
    var finalWeight by rememberSaveable { mutableStateOf(numberText(knownWeight)) }
    var targetMark by rememberSaveable { mutableStateOf(plan?.targetMark ?: 80) }
    var spareMarks by rememberSaveable { mutableStateOf(numberText(plan?.spareMarks ?: 5.0)) }

    val weightNumber = finalWeight.toDoubleOrNull()
    val problem = when {
        finalWeight.isBlank() -> null // nothing typed yet, so only keep the button off
        !isNumber(finalWeight) || weightNumber == null || weightNumber <= 0 || weightNumber > 100 ->
            "The final must be worth between 1% and 100%."
        !isNumber(spareMarks) -> "Spare marks must be a number. Use 0 for none."
        else -> null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { OneLineTitle("$course goal") },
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
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("How does this subject end?", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (option in listOf(DeadlineType.FINAL_PAPER, DeadlineType.FINAL_ASSESSMENT)) {
                    FilterChip(
                        selected = finalType == option,
                        onClick = { finalType = option },
                        label = { Text(option.label) },
                    )
                }
            }
            NumberField("${finalType.label} weightage in %", finalWeight, { finalWeight = it })

            Text("Which grade do you want?", style = MaterialTheme.typography.titleMedium)
            Dropdown(
                label = "Target grade",
                selected = gradeFor(targetMark.toDouble()),
                options = utemGrades.filter { it.lowestMark > 0 }, // nobody aims for an E
                textOf = { grade -> "${grade.name} (${grade.lowestMark} and above)" },
                onSelect = { grade -> targetMark = grade.lowestMark },
            )
            NumberField("Spare marks, just in case", spareMarks, { spareMarks = it })

            if (problem != null) {
                Text(problem, color = MaterialTheme.colorScheme.error)
            }
            Button(
                enabled = problem == null && weightNumber != null && isNumber(spareMarks),
                onClick = {
                    onSave(
                        SubjectPlan(
                            key = subjectKey(course),
                            finalType = finalType,
                            finalWeight = finalWeight.toDouble(),
                            targetMark = targetMark,
                            spareMarks = spareMarks.toDouble(),
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save goal") }
        }
    }
}
