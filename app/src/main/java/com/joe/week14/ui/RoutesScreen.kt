package com.joe.week14.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.joe.week14.data.Bus
import com.joe.week14.logic.BusRoute
import com.joe.week14.logic.BusType
import com.joe.week14.logic.routeName

/** Turns whole UTeM routes on and off. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutesScreen(buses: List<Bus>, onChange: (BusRoute, Boolean) -> Unit, onBack: () -> Unit) {
    val routesInUse = buses.map { routeName(it) }.toSet()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Choose routes") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            for (type in BusType.entries) {
                val routes = BusRoute.all.filter { it.type == type }
                Column(Modifier.padding(bottom = 12.dp)) {
                    Text(type.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        type.about,
                        modifier = Modifier.padding(top = 2.dp, bottom = 10.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    routes.forEachIndexed { index, route ->
                        GroupRow(index, routes.size) {
                            RouteRow(route, isOn = route.name in routesInUse, onChange = { onChange(route, it) })
                        }
                    }
                }
            }
            Text(
                "Turning a route off also removes any changes you made to its times and bells.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RouteRow(route: BusRoute, isOn: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = isOn, role = Role.Switch, onValueChange = onChange)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(route.name, Modifier.weight(1f).padding(end = 12.dp))
        Switch(checked = isOn, onCheckedChange = null)
    }
}
