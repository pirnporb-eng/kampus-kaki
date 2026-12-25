package com.joe.week14.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset

// All the app's movement is here. A spring slows down naturally, like a real object.
// Android turns these off by itself when the user removes animations in the phone's settings.

private const val STIFFNESS = 320f

/** Pages slide without bouncing. */
private val pageSpring = spring(dampingRatio = 1f, stiffness = STIFFNESS, visibilityThreshold = IntOffset.VisibilityThreshold)

/** Small things, such as rows and bars, bounce a tiny bit. */
fun <T> softSpring(threshold: T? = null) = spring(dampingRatio = 0.8f, stiffness = STIFFNESS, visibilityThreshold = threshold)

/** A new page comes in from the right and covers the old one, which moves a little to the left. */
fun openPage(): ContentTransform =
    slideInHorizontally(pageSpring) { width -> width } togetherWith
        slideOutHorizontally(pageSpring) { width -> -width / 3 }

/** The opposite: the page leaves to the right and shows the old one under it. */
fun closePage(): ContentTransform =
    (slideInHorizontally(pageSpring) { width -> -width / 3 } togetherWith
        slideOutHorizontally(pageSpring) { width -> width })
        .apply { targetContentZIndex = -1f } // keep the leaving page on top

/** A tap that makes the item shrink a little while the finger is down. */
fun Modifier.pressable(label: String, onClick: () -> Unit): Modifier = composed {
    val touches = remember { MutableInteractionSource() }
    val isPressed by touches.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.96f else 1f, softSpring(), label = "press")
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(touches, indication = null, onClickLabel = label, onClick = onClick)
}

/** Opens and closes its content smoothly instead of making the screen jump. */
@Composable
fun SmoothAppear(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(softSpring()) + fadeIn(),
        exit = shrinkVertically(spring(stiffness = STIFFNESS)) + fadeOut(),
    ) { content() }
}
