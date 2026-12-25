package com.joe.week14.ui

import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.joe.week14.data.AppData
import com.joe.week14.data.ClassSession
import com.joe.week14.data.SubjectStyle
import com.joe.week14.logic.styleFor
import com.joe.week14.logic.timeText
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

/** The weekly timetable, one group for each day that has classes. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun TimetableScreen(
    data: AppData,
    today: DayOfWeek,
    onAdd: () -> Unit,
    onEdit: (ClassSession) -> Unit,
) {
    val classes = data.classes
    val listState = rememberLazyListState()
    val isAtTop by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0 } }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Timetable", fontWeight = FontWeight.Bold) }) },
        floatingActionButton = {
            AddButton("Add class", isExpanded = isAtTop, onAdd)
        },
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
        ) {
            if (classes.isEmpty()) {
                item { EmptyMessage("No classes yet. Add each class once and it repeats every week.") }
            }
            for (day in DayOfWeek.entries) {
                val classesThatDay = classes.filter { it.day == day }.sortedBy { it.startsAt }
                if (classesThatDay.isEmpty()) continue
                item {
                    val dayName = day.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                    Text(
                        if (day == today) "$dayName (today)" else dayName,
                        modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (day == today) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                }
                itemsIndexed(classesThatDay, key = { _, session -> session.id }) { index, session ->
                    GroupRow(index, classesThatDay.size, Modifier.animateItemPlacement(softSpring(IntOffset.VisibilityThreshold))) {
                        ClassRow(session, styleFor(data, session.course)) { onEdit(session) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassRow(session: ClassSession, style: SubjectStyle?, onClick: () -> Unit) {
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier.fillMaxWidth().pressable("Edit", onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val isLarge = isLargeText()
        if (!isLarge) {
            Column(Modifier.width(80.dp)) {
                Text(timeText(session.startsAt))
                Text(timeText(session.endsAt), color = quiet)
            }
        }
        SubjectBadge(style)
        Column(Modifier.weight(1f)) {
            if (isLarge) Text("${timeText(session.startsAt)} to ${timeText(session.endsAt)}")
            Text(session.course, style = MaterialTheme.typography.titleMedium)
            if (session.room.isNotBlank()) Text(session.room, color = quiet)
        }
    }
}
