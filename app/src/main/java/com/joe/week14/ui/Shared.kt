package com.joe.week14.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.joe.week14.logic.Mood

// Small pieces that several screens use.

/** True when the student chose large text in the phone's settings. Then side by side things go under each other. */
@Composable
fun isLargeText(): Boolean = LocalDensity.current.fontScale > 1.2f

/** The "Add ..." button. It shrinks to a "+" while the list is scrolled down, so it hides less of the list. */
@Composable
fun AddButton(label: String, isExpanded: Boolean, onClick: () -> Unit) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        expanded = isExpanded && !isLargeText(),
        icon = { Icon(Icons.Default.Add, contentDescription = label) }, // read aloud for people who cannot see it
        text = { Text(label) },
    )
}

/** A title at the top of a page that stays on one line. */
@Composable
fun OneLineTitle(text: String) = Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)

/** Kaki on a light circle, so the dark arms and legs also show on the dark background. */
@Composable
fun KakiCircle(size: Dp, mood: Mood = Mood.RELAXED) {
    Box(Modifier.size(size).clip(CircleShape).background(Color(0xFFFFE9C7)), Alignment.Center) {
        MascotPicture(mood, taps = 0, Modifier.size(size * 0.75f))
    }
}

/** Shows on a tab that has nothing in it yet. */
@Composable
fun EmptyMessage(text: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 48.dp, start = 12.dp, end = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        KakiCircle(140.dp)
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
