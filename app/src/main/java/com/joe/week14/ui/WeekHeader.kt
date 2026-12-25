package com.joe.week14.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.joe.week14.R
import com.joe.week14.data.Deadline
import com.joe.week14.data.Semester
import com.joe.week14.data.TEACHING_WEEKS
import com.joe.week14.data.isFinal
import com.joe.week14.logic.Mood
import com.joe.week14.logic.SemesterPosition
import com.joe.week14.logic.countText
import com.joe.week14.logic.countdownText
import com.joe.week14.logic.dateText
import com.joe.week14.logic.firstDayOfWeek
import com.joe.week14.logic.lastTeachingDay
import com.joe.week14.logic.positionOn
import java.time.LocalDate
import java.time.LocalDateTime

/** The two colours behind the top of the home screen. All are dark enough for white text. */
private fun skyColors(hour: Int): Pair<Color, Color> = when (hour) {
    in 5..10 -> Color(0xFF9C3670) to Color(0xFFBF4E2E)  // sunrise
    in 11..16 -> Color(0xFF1B55A5) to Color(0xFF1C7480) // daytime
    in 17..19 -> Color(0xFF54297F) to Color(0xFFB03F68) // sunset
    else -> Color(0xFF0F1738) to Color(0xFF3A2C73)      // night
}

/** The top of the home screen: the week ring, the mascot, the next final and the busy weeks. */
@Composable
fun WeekHeader(
    userName: String,
    onNameChange: (String) -> Unit,
    semester: Semester,
    deadlines: List<Deadline>,
    now: LocalDateTime,
    mood: Mood,
    streak: Int,
    onOpenSettings: () -> Unit,
) {
    val today = now.toLocalDate()
    val sky = skyColors(now.hour)
    val skyTop by animateColorAsState(sky.first, tween(1500), label = "sky top")
    val skyBottom by animateColorAsState(sky.second, tween(1500), label = "sky bottom")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(Brush.linearGradient(listOf(skyTop, skyBottom)))
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Greeting(userName, onNameChange, Modifier.weight(1f))
            if (streak > 0) StreakBadge(streak)
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.White)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            WeekRing(semester, today)
            TalkingMascot(mood, Modifier.weight(1f))
        }
        Column {
            Text(progressText(semester, today), color = Color.White)
            val nextFinal = deadlines
                .filter { it.type.isFinal && !it.isDone && it.dueAt > now }
                .minByOrNull { it.dueAt }
            if (nextFinal != null) {
                val date = dateText(nextFinal.dueAt.toLocalDate())
                Text(
                    "Next final: ${nextFinal.title}, $date (${countdownText(now, nextFinal.dueAt).lowercase()})",
                    color = Color.White,
                )
            }
        }
        WeekBars(semester, deadlines, today)
    }
}

/** The logo, the app's name and "Welcome, Joe". Tapping it changes the name. */
@Composable
private fun Greeting(userName: String, onNameChange: (String) -> Unit, modifier: Modifier) {
    var isEditing by rememberSaveable { mutableStateOf(false) }
    if (isEditing) NameDialog(userName, onSave = onNameChange, onClose = { isEditing = false })

    Row(
        modifier = modifier.pressable("Change your name") { isEditing = true }.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Image(painterResource(R.drawable.ic_logo), contentDescription = null, Modifier.size(44.dp))
        Column(Modifier.weight(1f)) {
            Text("Kampus Kaki", style = MaterialTheme.typography.labelLarge, color = Color.White)
            Text(
                if (userName.isBlank()) "Welcome!" else "Welcome, $userName",
                style = if (isLargeText()) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2, // a long name needs two lines
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun progressText(semester: Semester, today: LocalDate): String {
    val lastDay = dateText(semester.lastTeachingDay())
    return when (val position = semester.positionOn(today)) {
        is SemesterPosition.BeforeStart -> "Week 1 begins ${dateText(semester.firstDay)}"
        is SemesterPosition.Teaching -> {
            val weeksLeft = TEACHING_WEEKS - position.week
            if (weeksLeft == 0) "Last teaching week, ends $lastDay"
            else "${countText(weeksLeft.toLong(), "week")} to go, W14 ends $lastDay"
        }
        is SemesterPosition.OnBreak ->
            "Mid-semester break. W${position.nextWeek} starts ${dateText(semester.firstDayOfWeek(position.nextWeek))}"
        SemesterPosition.Finished -> "Teaching weeks are done. W14 ended $lastDay"
    }
}

/** A flame with the number of submissions in a row that were on time. */
@Composable
private fun StreakBadge(streak: Int) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.22f))
            .padding(start = 8.dp, end = 12.dp, top = 5.dp, bottom = 5.dp)
            .clearAndSetSemantics { contentDescription = "$streak submitted on time in a row" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(painterResource(R.drawable.ic_fire), null, Modifier.size(20.dp), tint = Color(0xFFFFB84D))
        Text("$streak on time", color = Color.White, fontWeight = FontWeight.Bold)
    }
}

/** A ring with 14 parts, one for each week. The parts fill up to the current week. */
@Composable
private fun WeekRing(semester: Semester, today: LocalDate) {
    val position = semester.positionOn(today)
    val weeksFilled = when (position) {
        is SemesterPosition.BeforeStart -> 0
        is SemesterPosition.Teaching -> position.week
        is SemesterPosition.OnBreak -> position.nextWeek - 1
        SemesterPosition.Finished -> TEACHING_WEEKS
    }
    val (small, big, under) = when (position) {
        is SemesterPosition.BeforeStart -> Triple("Starts in", "${position.daysUntilStart}", if (position.daysUntilStart == 1) "day" else "days")
        is SemesterPosition.Teaching -> Triple("Week", "${position.week}", "of $TEACHING_WEEKS")
        is SemesterPosition.OnBreak -> Triple("Next is", "W${position.nextWeek}", "after break")
        SemesterPosition.Finished -> Triple("All", "$TEACHING_WEEKS", "weeks done")
    }

    var isShown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { isShown = true } // start empty, then fill
    val filled by animateFloatAsState(
        targetValue = if (isShown) weeksFilled.toFloat() else 0f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 40f), // slow, so the filling is easy to see
        label = "ring",
    )

    Box(
        Modifier.size(156.dp).clearAndSetSemantics { contentDescription = "$small $big $under" },
        Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val thickness = 13.dp.toPx()
            val part = 360f / TEACHING_WEEKS
            val gap = 8f // degrees between two parts, wide enough for the round ends
            val corner = Offset(thickness / 2, thickness / 2)
            val ringSize = Size(size.width - thickness, size.height - thickness)
            for (week in 0 until TEACHING_WEEKS) {
                val start = -90f + week * part + gap / 2 // -90 degrees is the top of the ring
                val full = part - gap
                val stroke = Stroke(thickness * 0.72f, cap = StrokeCap.Round)
                drawArc(Color.White.copy(alpha = 0.22f), start, full, false, corner, ringSize, style = stroke)
                val amount = (filled - week).coerceIn(0f, 1f)
                if (amount > 0.02f) {
                    val isCurrent = week == weeksFilled - 1 && position is SemesterPosition.Teaching
                    val color = if (isCurrent) Color(0xFFFFD65C) else Color.White
                    drawArc(color, start, full * amount, false, corner, ringSize, style = stroke)
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(small, color = Color.White)
            Text(big, color = Color.White, fontSize = 46.sp, lineHeight = 48.sp, fontWeight = FontWeight.Bold)
            Text(under, color = Color.White)
        }
    }
}

/** The mascot with its speech bubble. Tap it and it says something else. */
@Composable
private fun TalkingMascot(mood: Mood, modifier: Modifier) {
    var taps by remember { mutableStateOf(0) }
    val line = mood.lines[taps % mood.lines.size]

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        AnimatedContent(line, label = "speech") { text ->
            Text(
                text,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black.copy(alpha = 0.22f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                color = Color.White,
                textAlign = TextAlign.Center,
            )
        }
        MascotPicture(
            mood = mood,
            taps = taps,
            modifier = Modifier.size(104.dp).pressable("Make the mascot talk") { taps++ }.semantics { contentDescription = "Kaki the mascot" },
        )
    }
}

/** One bar for each week. A taller bar means more things are due that week. */
@Composable
private fun WeekBars(semester: Semester, deadlines: List<Deadline>, today: LocalDate) {
    var isShown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { isShown = true } // the bars start flat, then grow
    val currentWeek = (semester.positionOn(today) as? SemesterPosition.Teaching)?.week

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        for (week in 1..TEACHING_WEEKS) {
            val start = semester.firstDayOfWeek(week)
            val end = start.plusDays(6)
            val dueCount = deadlines.count { !it.type.isFinal && it.dueAt.toLocalDate() in start..end }
            val isCurrent = week == currentWeek
            val barHeight by animateDpAsState(
                targetValue = if (isShown) (6 + 9 * dueCount.coerceAtMost(4)).dp else 2.dp,
                animationSpec = softSpring(),
                label = "bar",
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clearAndSetSemantics { contentDescription = "Week $week: $dueCount due" },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(barHeight.coerceAtLeast(0.dp))
                        .background(
                            when {
                                isCurrent -> Color(0xFFFFD65C)
                                end < today -> Color.White.copy(alpha = 0.35f) // finished weeks
                                else -> Color.White.copy(alpha = 0.75f)        // weeks to come
                            },
                            RoundedCornerShape(3.dp),
                        )
                )
                Text(
                    "$week",
                    fontSize = with(LocalDensity.current) { 12.dp.toSp() }, // 14 numbers only fit at this size
                    maxLines = 1,
                    softWrap = false,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                    color = Color.White,
                )
            }
        }
    }
}
