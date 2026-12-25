package com.joe.week14.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import com.joe.week14.data.AppLook

// Material spreads letters apart a little. Normal spacing looks cleaner.
private val tightTypography = Typography().run {
    copy(
        titleMedium = titleMedium.copy(letterSpacing = 0.sp),
        bodyLarge = bodyLarge.copy(letterSpacing = 0.sp),
        bodyMedium = bodyMedium.copy(letterSpacing = 0.sp),
    )
}

/** Uses the look the student picked, in light or dark to match the phone. */
@Composable
fun Week14Theme(look: AppLook, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = colorsFor(look, isSystemInDarkTheme()),
        typography = tightTypography,
        content = content,
    )
}

private fun colorsFor(look: AppLook, dark: Boolean): ColorScheme = when (look) {
    AppLook.NAVY ->
        if (dark) darkLook(Color(0xFFA9C7F0), Color(0xFF10294A), Color(0xFF101418), Color(0xFF1C2229))
        else lightLook(Color(0xFF1F3A5F), Color(0xFFDCE6F3), Color(0xFFF0F3F7), Color(0xFFE4EAF1))
    AppLook.FOREST ->
        if (dark) darkLook(Color(0xFF9BD3AE), Color(0xFF0C3820), Color(0xFF101512), Color(0xFF1B231E))
        else lightLook(Color(0xFF23573A), Color(0xFFD7EBDD), Color(0xFFF0F5F1), Color(0xFFE1EBE4))
    AppLook.BERRY ->
        if (dark) darkLook(Color(0xFFF0B1C8), Color(0xFF4A1029), Color(0xFF171113), Color(0xFF261C20))
        else lightLook(Color(0xFF7D2248), Color(0xFFF6DCE5), Color(0xFFF8F1F4), Color(0xFFF0E3E8))
}

private fun lightLook(main: Color, soft: Color, page: Color, panel: Color) = lightColorScheme(
    primary = main,
    onPrimary = Color.White,
    primaryContainer = soft,
    onPrimaryContainer = main,
    secondaryContainer = soft,
    onSecondaryContainer = main,
    background = page,
    surface = page,
    surfaceContainerLowest = Color.White, // the rounded groups
    surfaceVariant = panel,
    surfaceContainer = panel,
    surfaceContainerHigh = panel,
    surfaceContainerHighest = panel,
    surfaceTint = main,
    outlineVariant = Color(0xFFCDD2D6), // finished weeks
    tertiary = main,
    tertiaryContainer = soft,
    onTertiaryContainer = main,
)

private fun darkLook(main: Color, onMain: Color, page: Color, panel: Color) = darkColorScheme(
    primary = main,
    onPrimary = onMain,
    primaryContainer = onMain,
    onPrimaryContainer = main,
    secondaryContainer = onMain,
    onSecondaryContainer = main,
    background = page,
    surface = page,
    surfaceContainerLowest = panel, // the rounded groups
    surfaceVariant = Color(0xFF353B42),
    surfaceContainer = panel,
    surfaceContainerHigh = panel,
    surfaceContainerHighest = panel,
    outlineVariant = Color(0xFF454A4E), // finished weeks
    surfaceTint = main,
    tertiary = main,
    tertiaryContainer = onMain,
    onTertiaryContainer = main,
)
