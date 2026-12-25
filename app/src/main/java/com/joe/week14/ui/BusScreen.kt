package com.joe.week14.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.joe.week14.R
import com.joe.week14.data.Bus
import com.joe.week14.logic.BUS_SCHEDULE_NAME
import com.joe.week14.logic.UpcomingBus
import com.joe.week14.logic.busTimeText
import com.joe.week14.logic.busCountdownText
import com.joe.week14.logic.nextBus
import com.joe.week14.logic.routeName
import com.joe.week14.logic.timeText
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.util.Locale

/** Pick a route and a day. Each direction shows its next bus and all of its times. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusScreen(
    buses: List<Bus>,
    now: LocalDateTime,
    onAdd: () -> Unit,
    onEdit: (Bus) -> Unit,
    onToggleReminder: (Bus) -> Unit,
    onChooseRoutes: () -> Unit,
) {
    val routes = buses.map { routeName(it) }.distinct()
    var pickedRoute by rememberSaveable { mutableStateOf("") }
    var pickedDay by rememberSaveable { mutableStateOf<DayOfWeek?>(null) } // null means today
    val route = if (pickedRoute in routes) pickedRoute else routes.firstOrNull()
    val day = pickedDay ?: now.dayOfWeek

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bus", fontWeight = FontWeight.Bold) },
                actions = { TextButton(onClick = onChooseRoutes) { Text("Choose routes") } },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAdd,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add bus") },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
        ) {
            if (route == null) {
                item {
                    Text(
                        "No buses yet. Choose a UTeM route, or add your own pickup time.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                return@LazyColumn
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Dropdown("Route", route, routes, { it }, { pickedRoute = it })
                    Dropdown(
                        label = "Day",
                        selected = day,
                        options = DayOfWeek.entries,
                        textOf = { if (it == now.dayOfWeek) "Today (${dayName(it)})" else dayName(it) },
                        onSelect = { pickedDay = if (it == now.dayOfWeek) null else it },
                    )
                }
            }

            // One part for each direction, such as Satria to KT and then KT to Satria
            val directions = buses.filter { routeName(it) == route }.groupBy { it.stop to it.goingTo }
            for ((direction, all) in directions) {
                val (from, to) = direction
                val thatDay = all.filter { day in it.days }.sortedBy { it.time }
                item(key = "$from>$to") {
                    DirectionHeader(if (to.isBlank()) "From $from" else "$from to $to", nextBus(all, now), now)
                }
                if (thatDay.isEmpty()) {
                    item {
                        GroupRow(0, 1) { Text("No buses on ${dayName(day)}.", Modifier.padding(16.dp)) }
                    }
                }
                itemsIndexed(thatDay, key = { _, bus -> bus.id }) { index, bus ->
                    val hasLeft = day == now.dayOfWeek && (bus.until ?: bus.time) <= now.toLocalTime()
                    GroupRow(index, thatDay.size) {
                        BusRow(bus, hasLeft, { onEdit(bus) }, { onToggleReminder(bus) })
                    }
                }
            }
            item {
                Text(
                    "Tap a bell to be reminded before that bus. $BUS_SCHEDULE_NAME",
                    modifier = Modifier.padding(top = 20.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun dayName(day: DayOfWeek): String = day.getDisplayName(TextStyle.FULL, Locale.ENGLISH)

/** The direction with a big countdown to its next bus. */
@Composable
private fun DirectionHeader(title: String, next: UpcomingBus?, now: LocalDateTime) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp, bottom = 10.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(colors.primary)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(painterResource(R.drawable.ic_bus), null, Modifier.size(36.dp), tint = colors.onPrimary)
        Column {
            Text(title, color = colors.onPrimary, fontWeight = FontWeight.Bold)
            if (next != null) {
                val isRunning = next.leavesAt <= now // only for a time such as 7:15 to 8:30
                Text(
                    if (isRunning) "Running now" else busCountdownText(now, next.leavesAt),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onPrimary,
                )
                val until = next.bus.until
                val isToday = next.leavesAt.toLocalDate() == now.toLocalDate()
                Text(
                    when {
                        isRunning && until != null -> "Buses come until ${timeText(until)}"
                        isToday -> "Next bus: ${busTimeText(next.bus)}"
                        else -> "Next bus: ${dayName(next.leavesAt.dayOfWeek)}, ${busTimeText(next.bus)}"
                    },
                    color = colors.onPrimary,
                )
            }
        }
    }
}

@Composable
private fun BusRow(bus: Bus, hasLeft: Boolean, onClick: () -> Unit, onToggleReminder: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().pressable("Edit", onClick).padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                if (hasLeft) "${busTimeText(bus)} (left)" else busTimeText(bus),
                style = MaterialTheme.typography.titleMedium,
                color = if (hasLeft) colors.onSurfaceVariant else colors.onSurface,
            )
            if (bus.note.isNotBlank()) Text(bus.note, color = colors.onSurfaceVariant)
        }
        IconToggleButton(checked = bus.remindMe, onCheckedChange = { onToggleReminder() }) {
            Icon(
                painterResource(if (bus.remindMe) R.drawable.ic_bell else R.drawable.ic_bell_off),
                contentDescription = "Remind me about the ${busTimeText(bus)} bus",
                tint = if (bus.remindMe) colors.primary else colors.onSurfaceVariant,
            )
        }
    }
}
