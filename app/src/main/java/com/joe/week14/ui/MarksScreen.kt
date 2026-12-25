package com.joe.week14.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.joe.week14.data.Deadline
import com.joe.week14.data.DeadlineType
import com.joe.week14.data.SubjectPlan
import com.joe.week14.data.SubjectStyle
import com.joe.week14.logic.FinalNeed
import com.joe.week14.logic.SubjectMarks
import com.joe.week14.logic.earnedPercent
import com.joe.week14.logic.finalNeed
import com.joe.week14.logic.gradeFor
import com.joe.week14.logic.neededText
import com.joe.week14.logic.numberText

/** Shows the marks so far in each subject, and what the student needs on the final. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarksScreen(
    subjects: List<SubjectMarks>,
    styleOf: (course: String) -> SubjectStyle?,
    onChangeStyle: (course: String) -> Unit,
    onEdit: (Deadline) -> Unit,
    onSetGoal: (course: String, finalType: DeadlineType) -> Unit,
) {
    Scaffold(topBar = { TopAppBar(title = { Text("Marks", fontWeight = FontWeight.Bold) }) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            if (subjects.isEmpty()) {
                item {
                    EmptyMessage("No subjects yet. Add a deadline or a class with its course, and the course shows up here.")
                }
            }
            items(subjects, key = { it.course }) { subject ->
                SubjectCard(subject, styleOf(subject.course), { onChangeStyle(subject.course) }, onEdit) { finalType -> onSetGoal(subject.course, finalType) }
            }
        }
    }
}

@Composable
private fun SubjectCard(
    subject: SubjectMarks,
    style: SubjectStyle?,
    onChangeStyle: () -> Unit,
    onEdit: (Deadline) -> Unit,
    onSetGoal: (DeadlineType) -> Unit,
) {
    val isLarge = isLargeText()
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceContainerLowest)
            .animateContentSize(softSpring())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier
                    .pressable("Change colour and icon", onChangeStyle)
                    .semantics { contentDescription = "Icon of ${subject.course}" }
            ) { SubjectBadge(style, size = 48.dp) }
            Text(
                subject.course,
                modifier = Modifier.weight(1f),
                style = if (isLarge) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            if (subject.plan != null && !isLarge) GoalButton(subject.plan, onSetGoal)
        }
        if (subject.plan != null && isLarge) GoalButton(subject.plan, onSetGoal)
        Text(marksSoFarText(subject), style = MaterialTheme.typography.titleMedium)
        MarksBar(subject, colorOf(style))

        if (subject.plan == null) {
            FinalQuestion(onSetGoal)
        } else {
            val need = finalNeed(subject)
            if (need != null) NeedText(subject.plan, need)
        }

        if (subject.planned > 100) {
            Text("The weightage adds up to ${numberText(subject.planned)}%. Check your numbers.", color = colors.error)
        } else if (subject.plan != null && subject.planned < 100) {
            Text("${numberText(100 - subject.planned)}% of this subject is not added yet.", color = colors.onSurfaceVariant)
        }
        for (work in subject.work) {
            WorkRow(work) { onEdit(work) }
        }
    }
}

@Composable
private fun GoalButton(plan: SubjectPlan, onSetGoal: (DeadlineType) -> Unit) {
    TextButton(onClick = { onSetGoal(plan.finalType) }) { Text("Change goal") }
}

/** For example "42.5 out of 50 so far (85%, A)". */
private fun marksSoFarText(subject: SubjectMarks): String {
    if (subject.marked <= 0) return "Nothing marked yet"
    if (subject.isFinalMarked && subject.marked >= 100) {
        return "Final result: ${numberText(subject.earned)}, grade ${gradeFor(subject.earned).name}"
    }
    val percent = subject.earned / subject.marked * 100
    return "${numberText(subject.earned)} out of ${numberText(subject.marked)} so far " +
        "(${numberText(percent)}%, ${gradeFor(percent).name})"
}

/** Fills up as marks come in. The thin line shows the target. */
@Composable
private fun MarksBar(subject: SubjectMarks, barColor: Color) {
    val colors = MaterialTheme.colorScheme
    var isShown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { isShown = true } // start empty, then fill
    val earned by animateFloatAsState(
        targetValue = if (isShown) (subject.earned / 100).toFloat().coerceIn(0f, 1f) else 0f,
        animationSpec = softSpring(),
        label = "marks",
    )
    val target = subject.plan?.targetMark
    Canvas(Modifier.fillMaxWidth().padding(vertical = 6.dp).height(10.dp)) {
        val round = CornerRadius(size.height / 2)
        drawRoundRect(colors.surfaceVariant, cornerRadius = round)
        drawRoundRect(barColor, size = Size(size.width * earned.coerceAtLeast(0f), size.height), cornerRadius = round)
        if (target != null) {
            val x = size.width * target / 100
            drawLine(colors.onSurface, Offset(x, 0f), Offset(x, size.height), strokeWidth = 2.dp.toPx())
        }
    }
}

/** Asks how the subject ends. Shown until the student answers. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FinalQuestion(onAnswer: (DeadlineType) -> Unit) {
    Text("Does it end with a final exam or a final assessment?", Modifier.padding(top = 8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { onAnswer(DeadlineType.FINAL_PAPER) }) { Text("Final exam") }
        OutlinedButton(onClick = { onAnswer(DeadlineType.FINAL_ASSESSMENT) }) { Text("Final assessment") }
    }
}

/** The answer to "how much do I need on the final?" */
@Composable
private fun NeedText(plan: SubjectPlan, need: FinalNeed) {
    val gradeName = gradeFor(plan.targetMark.toDouble()).name
    val finalName = plan.finalType.label.lowercase()
    val weight = need.finalWeight

    // "34 of 40 marks (85%)", counted in percent of the whole subject
    fun scoreText(needed: Double) =
        "${neededText(needed)} of ${numberText(weight)} (${neededText(needed / weight * 100)}%)"

    val title: String
    val detail: String
    when {
        need.neededForTarget > weight -> {
            title = "$gradeName is out of reach"
            detail = "Full marks in everything left gives you ${numberText(need.bestPossible)}, " +
                "grade ${gradeFor(need.bestPossible).name}."
        }
        need.neededToBeSafe > weight -> {
            title = "Need at least ${scoreText(need.neededForTarget)} on the $finalName"
            detail = "That only just reaches $gradeName. There is no room for ${numberText(plan.spareMarks)} spare marks."
        }
        need.neededForTarget <= 0 && need.neededToBeSafe <= 0 -> {
            title = "You are on track for $gradeName"
            detail = "You reach ${numberText(need.safeGoal)} even before the $finalName."
        }
        need.neededForTarget <= 0 -> {
            title = "Aim for ${scoreText(need.neededToBeSafe)} on the $finalName"
            detail = "That gives you ${numberText(need.safeGoal)}. You already have enough to just reach $gradeName."
        }
        else -> {
            title = "Aim for ${scoreText(need.neededToBeSafe)} on the $finalName"
            detail = "That gives you ${numberText(need.safeGoal)}, so $gradeName is safe. " +
                "The least you need for $gradeName is ${scoreText(need.neededForTarget)}."
        }
    }
    Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(detail)
        if (need.unmarkedCoursework > 0 && need.neededForTarget <= weight) {
            Text(
                "This assumes you get ${numberText(need.safeGoal)}% in the coursework that is not marked yet " +
                    "(${numberText(need.unmarkedCoursework)}% of the subject).",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun WorkRow(work: Deadline, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val earned = earnedPercent(work)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable("Edit marks", onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("${work.type.label}: ${work.title}", Modifier.weight(1f))
        Text(
            when {
                work.weight == null -> "Add weightage"
                work.isMissed && work.marksGot == null -> "missed, 0 of ${numberText(work.weight)}"
                earned == null -> "worth ${numberText(work.weight)}%"
                else -> "${numberText(earned)} of ${numberText(work.weight)}"
            },
            color = when {
                work.isMissed && work.marksGot == null -> colors.error
                earned == null -> colors.onSurfaceVariant
                else -> colors.primary
            },
        )
    }
}
