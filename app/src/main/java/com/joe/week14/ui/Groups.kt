package com.joe.week14.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

private val corner = 14.dp

/** One row of a rounded group. Only the first and last rows get round corners. */
@Composable
fun GroupRow(index: Int, size: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val top = if (index == 0) corner else 0.dp
    val bottom = if (index == size - 1) corner else 0.dp
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(top, top, bottom, bottom))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
    ) {
        content()
        if (index < size - 1) {
            HorizontalDivider(Modifier.padding(start = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}
