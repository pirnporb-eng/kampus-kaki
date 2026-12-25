package com.joe.week14.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.joe.week14.R
import com.joe.week14.data.SubjectStyle

// Keep the order of both lists. The saved file remembers each subject's place in them.

val subjectColors = listOf(
    Color(0xFF2F6FDE), // blue
    Color(0xFFC93A77), // pink
    Color(0xFF14808A), // teal
    Color(0xFFC7580C), // orange
    Color(0xFF7B4FD0), // purple
    Color(0xFF2B8553), // green
    Color(0xFFC8372D), // red
    Color(0xFF8A5A2B), // brown
    Color(0xFF4450B8), // indigo
    Color(0xFF52606D), // grey
)

val subjectIcons = listOf(
    R.drawable.ic_book,
    R.drawable.ic_calculator,
    R.drawable.ic_science,
    R.drawable.ic_computer,
    R.drawable.ic_bolt,
    R.drawable.ic_tools,
    R.drawable.ic_language,
    R.drawable.ic_chart,
    R.drawable.ic_palette,
    R.drawable.ic_microscope,
    R.drawable.ic_globe,
    R.drawable.ic_gear,
    R.drawable.ic_mind,
    R.drawable.ic_law,
)

/** Something without a course is grey. */
fun colorOf(style: SubjectStyle?): Color =
    if (style == null) Color(0xFF6B7480) else subjectColors[style.color % subjectColors.size]

/** The round icon that stands for a subject. */
@Composable
fun SubjectBadge(style: SubjectStyle?, size: Dp = 38.dp) {
    val icon = if (style == null) R.drawable.ic_task else subjectIcons[style.icon % subjectIcons.size]
    Box(Modifier.size(size).clip(CircleShape).background(colorOf(style)), Alignment.Center) {
        Icon(painterResource(icon), contentDescription = null, Modifier.size(size * 0.58f), tint = Color.White)
    }
}
