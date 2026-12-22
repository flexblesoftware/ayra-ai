package com.ayrashahid.android.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AyraDarkScheme = darkColorScheme(
    primary = AyraIris,
    onPrimary = AyraBgDeep,
    secondary = AyraAqua,
    onSecondary = AyraBgDeep,
    tertiary = AyraRose,
    background = AyraBgDeep,
    onBackground = AyraTextPrimary,
    surface = AyraBgCard,
    onSurface = AyraTextPrimary,
    surfaceVariant = AyraBgCardAlt,
    onSurfaceVariant = AyraTextSecondary,
    error = AyraDanger,
    outline = AyraBorder
)

@Composable
fun AyraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AyraDarkScheme,
        typography = AyraTypography,
        content = content
    )
}
