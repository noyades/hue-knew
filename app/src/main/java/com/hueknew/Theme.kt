package com.hueknew

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Ink = Color(0xFF14161C)
private val Mist = Color(0xFFF1F3F7)

val Category.color: Color
    get() = when (this) {
        Category.BLUE -> Color(0xFF1F66D1)
        Category.YELLOW -> Color(0xFFFFD02E)
        Category.BROWN -> Color(0xFF7A4A2B)
        Category.PINK -> Color(0xFFF272AE)
        Category.PURPLE -> Color(0xFF6B3FA0)
        Category.ORANGE -> Color(0xFFF58220)
    }

val Category.usesDarkText: Boolean
    get() = this == Category.YELLOW || this == Category.PINK || this == Category.ORANGE

/** Text color that stays readable on top of [color]. */
val Category.onColor: Color get() = if (usesDarkText) Ink else Color.White

@Composable
fun HueKnewTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) {
        darkColorScheme(
            primary = Mist, onPrimary = Ink,
            background = Ink, onBackground = Mist,
            surface = Ink, onSurface = Mist, onSurfaceVariant = Color(0xFFB4BAC8),
            surfaceContainerHigh = Color(0xFF242833), outline = Color(0xFF7C8496),
        )
    } else {
        lightColorScheme(
            primary = Ink, onPrimary = Mist,
            background = Mist, onBackground = Ink,
            surface = Mist, onSurface = Ink, onSurfaceVariant = Color(0xFF515868),
            surfaceContainerHigh = Color.White, outline = Color(0xFF747C8E),
        )
    }
    MaterialTheme(colorScheme = colors, content = content)
}
