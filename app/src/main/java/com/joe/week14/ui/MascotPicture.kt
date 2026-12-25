package com.joe.week14.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import com.joe.week14.logic.Mood
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private val paper = Color(0xFFFFD65C)
private val paperFold = Color(0xFFE3A92B)
private val ink = Color(0xFF3B2A14)
private val cheek = Color(0xFFFF9C7A)
private val tick = Color(0xFF2FAE6B)
private val sweat = Color(0xFF8FD3FF)

/**
 * The mascot: a sticky note with a tick for hair.
 * It is drawn in a square of 100 by 100, so (50, 50) is the middle whatever its real size is.
 */
@Composable
fun MascotPicture(mood: Mood, taps: Int, modifier: Modifier = Modifier) {
    val time = rememberInfiniteTransition(label = "mascot")
    // Goes from 0 to 1 again and again. All the movement comes from this number.
    val beat by time.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(if (mood == Mood.PARTY) 700 else 3200, easing = LinearEasing)),
        label = "beat",
    )
    // Squashes and springs back when the student taps the mascot
    val squash = remember { Animatable(1f) }
    LaunchedEffect(taps) {
        if (taps > 0) {
            squash.snapTo(0.82f)
            squash.animateTo(1f, softSpring())
        }
    }

    Canvas(
        modifier.graphicsLayer {
            scaleY = squash.value
            scaleX = 2f - squash.value
        }
    ) {
        val wave = sin(beat * 2 * PI).toFloat() // smoothly between -1 and 1
        val up = when (mood) {
            Mood.PARTY -> -9f * abs(sin(beat * PI).toFloat()) // jumps
            else -> wave                                      // breathes
        }
        val side = if (mood == Mood.PANIC) sin(beat * 2 * PI * 24).toFloat() * 0.9f else 0f // shakes
        val isBlinking = beat > 0.95f

        scale(size.minDimension / 100f, pivot = Offset.Zero) {
            drawOval(Color.Black.copy(alpha = 0.18f), Offset(28f - up / 2, 91f), Size(44f + up, 6f))
            translate(side, up) {
                drawBody()
                drawArms(mood, wave)
                drawFace(mood, isBlinking)
                if (mood == Mood.PANIC) drawSweat(beat)
            }
        }
    }
}

private fun line(width: Float) = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)

private fun DrawScope.drawBody() {
    // Legs
    drawLine(ink, Offset(41f, 80f), Offset(41f, 91f), 4f, StrokeCap.Round)
    drawLine(ink, Offset(59f, 80f), Offset(59f, 91f), 4f, StrokeCap.Round)
    // The note, with its bottom right corner folded
    val body = Path().apply {
        moveTo(28f, 24f)
        lineTo(72f, 24f)
        quadraticBezierTo(80f, 24f, 80f, 32f)
        lineTo(80f, 68f)
        lineTo(66f, 82f)
        lineTo(28f, 82f)
        quadraticBezierTo(20f, 82f, 20f, 74f)
        lineTo(20f, 32f)
        quadraticBezierTo(20f, 24f, 28f, 24f)
        close()
    }
    drawPath(body, paper)
    val fold = Path().apply {
        moveTo(80f, 68f)
        lineTo(70f, 68f)
        quadraticBezierTo(66f, 68f, 66f, 72f)
        lineTo(66f, 82f)
        close()
    }
    drawPath(fold, paperFold)
    // The tick on its head
    val hair = Path().apply {
        moveTo(41f, 17f)
        lineTo(48f, 24f)
        lineTo(62f, 8f)
    }
    drawPath(hair, tick, style = line(6f))
}

private fun DrawScope.drawArms(mood: Mood, wave: Float) {
    val handHeight = when (mood) {
        Mood.PARTY -> 34f + wave * 4   // up in the air
        Mood.PANIC -> 38f + wave * 2
        Mood.FOCUSED -> 62f
        Mood.RELAXED -> 68f + wave
    }
    drawLine(ink, Offset(20f, 56f), Offset(8f, handHeight), 4f, StrokeCap.Round)
    drawLine(ink, Offset(80f, 56f), Offset(92f, handHeight), 4f, StrokeCap.Round)
}

private fun DrawScope.drawFace(mood: Mood, isBlinking: Boolean) {
    drawCircle(cheek, 4f, Offset(30f, 58f))
    drawCircle(cheek, 4f, Offset(70f, 58f))
    for (x in listOf(38f, 62f)) {
        when {
            // Happy closed eyes, curved up
            mood == Mood.PARTY -> drawCurve(x - 5, 50f, x, 42f, x + 5, 50f)
            // Resting eyes, curved down
            mood == Mood.RELAXED -> drawCurve(x - 5, 46f, x, 52f, x + 5, 46f)
            isBlinking -> drawLine(ink, Offset(x - 4, 48f), Offset(x + 4, 48f), 3f, StrokeCap.Round)
            mood == Mood.PANIC -> {
                drawCircle(Color.White, 8f, Offset(x, 47f))
                drawCircle(ink, 8f, Offset(x, 47f), style = line(2f))
                drawCircle(ink, 2.5f, Offset(x, 47f))
            }
            else -> {
                drawCircle(ink, 5f, Offset(x, 47f))
                drawCircle(Color.White, 1.7f, Offset(x + 1.6f, 45.2f))
            }
        }
    }
    when (mood) {
        Mood.RELAXED -> drawCurve(44f, 61f, 50f, 67f, 56f, 61f)
        Mood.FOCUSED -> drawLine(ink, Offset(45f, 63f), Offset(55f, 63f), 3f, StrokeCap.Round)
        Mood.PANIC -> drawRoundRect(ink, Offset(43f, 61f), Size(14f, 10f), CornerRadius(5f))
        Mood.PARTY -> {
            val mouth = Path().apply {
                moveTo(41f, 58f)
                lineTo(59f, 58f)
                quadraticBezierTo(58f, 72f, 50f, 72f)
                quadraticBezierTo(42f, 72f, 41f, 58f)
                close()
            }
            drawPath(mouth, ink)
        }
    }
}

private fun DrawScope.drawCurve(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
    val curve = Path().apply {
        moveTo(x1, y1)
        quadraticBezierTo(x2, y2, x3, y3)
    }
    drawPath(curve, ink, style = line(3f))
}

/** Two drops that fall and fade. */
private fun DrawScope.drawSweat(beat: Float) {
    for ((index, x) in listOf(14f, 87f).withIndex()) {
        val fall = (beat * 3 + index * 0.5f) % 1f
        drawOval(sweat.copy(alpha = 1f - fall), Offset(x - 2.5f, 18f + fall * 14), Size(5f, 8f))
    }
}
