package com.joe.week14.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.joe.week14.data.SubjectStyle

/** Lets the student change the colour and icon of a subject. Every tap is saved right away. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StyleScreen(course: String, style: SubjectStyle, onChange: (SubjectStyle) -> Unit, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(course) },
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
            SubjectBadge(style, size = 96.dp)
            Text("Colour", style = MaterialTheme.typography.titleMedium)
            FlowRow {
                subjectColors.forEachIndexed { index, color ->
                    Choice("Colour ${index + 1}", style.color == index, { onChange(style.copy(color = index)) }) {
                        Box(Modifier.size(38.dp).clip(CircleShape).background(color))
                    }
                }
            }
            Text("Icon", style = MaterialTheme.typography.titleMedium)
            FlowRow {
                subjectIcons.indices.forEach { index ->
                    Choice("Icon ${index + 1}", style.icon == index, { onChange(style.copy(icon = index)) }) {
                        SubjectBadge(style.copy(icon = index))
                    }
                }
            }
        }
    }
}

/** One round choice. The chosen one has a ring around it. */
@Composable
private fun Choice(name: String, isChosen: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    val ring = if (isChosen) MaterialTheme.colorScheme.onSurface else Color.Transparent
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .selectable(isChosen, onClick = onClick)
            .padding(3.dp)
            .border(2.dp, ring, CircleShape)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) { content() }
}
