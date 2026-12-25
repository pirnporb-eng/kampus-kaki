package com.joe.week14.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.random.Random

private class Piece(
    val startX: Float,    // 0 is the left side of the screen, 1 is the right side
    val sideways: Float,  // how far it drifts
    val jump: Float,      // how high it flies before it falls
    val spin: Float,
    val color: Color,
)

private val confettiColors = listOf(
    Color(0xFFFFD65C), Color(0xFFFF7A8A), Color(0xFF5CC8FF), Color(0xFF6FDB9A), Color(0xFFB79BFF),
)

/** Throws confetti up from the bottom each time [bursts] goes up by one. */
@Composable
fun Confetti(bursts: Int, modifier: Modifier = Modifier) {
    val progress = remember { Animatable(1f) } // 1 means finished, so nothing is drawn
    val pieces = remember(bursts) {
        List(70) {
            Piece(
                startX = 0.2f + Random.nextFloat() * 0.6f,
                sideways = Random.nextFloat() - 0.5f,
                jump = 0.55f + Random.nextFloat() * 0.75f,
                spin = Random.nextFloat() * 1080f - 540f,
                color = confettiColors.random(),
            )
        }
    }
    LaunchedEffect(bursts) {
        if (bursts > 0) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(2200, easing = LinearEasing))
        }
    }

    Canvas(modifier) {
        val t = progress.value
        if (t >= 1f) return@Canvas
        val pieceSize = Size(7.dp.toPx(), 12.dp.toPx())
        for (piece in pieces) {
            // Like a ball thrown in the air: up at first, then gravity (t * t) pulls it down
            val height = piece.jump * 3f * t - 3.4f * t * t
            val x = size.width * (piece.startX + piece.sideways * t)
            val y = size.height * (1f - height)
            val fade = ((1f - t) * 4).coerceAtMost(1f)
            rotate(piece.spin * t, pivot = Offset(x, y)) {
                drawRect(piece.color.copy(alpha = fade), Offset(x, y), pieceSize)
            }
        }
    }
}
