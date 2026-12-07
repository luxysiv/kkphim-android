package com.kkphim.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private fun scheme(
    colors: AppColors,
    dark: Boolean,
) = if (dark) {
    darkColorScheme(
        primary = colors.primary,
        onPrimary = Color.White,
        primaryContainer = colors.primaryDark,
        onPrimaryContainer = colors.textPrimary,
        secondary = colors.secondary,
        onSecondary = colors.background,
        background = colors.background,
        onBackground = colors.textPrimary,
        surface = colors.surface,
        onSurface = colors.textPrimary,
        surfaceVariant = colors.surfaceElevated,
        onSurfaceVariant = colors.textSecondary,
        surfaceTint = colors.primary,
        outline = colors.outline,
        outlineVariant = colors.outline,
        error = colors.error,
        onError = Color.White,
    )
} else {
    lightColorScheme(
        primary = colors.primary,
        onPrimary = Color.White,
        primaryContainer = colors.primaryDark,
        onPrimaryContainer = Color.White,
        secondary = colors.secondary,
        onSecondary = Color.White,
        background = colors.background,
        onBackground = colors.textPrimary,
        surface = colors.surface,
        onSurface = colors.textPrimary,
        surfaceVariant = colors.surfaceElevated,
        onSurfaceVariant = colors.textSecondary,
        surfaceTint = colors.primary,
        outline = colors.outline,
        outlineVariant = colors.outline,
        error = colors.error,
        onError = Color.White,
    )
}

@Composable
fun KKPhimTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkAppColors else LightAppColors
    CompositionLocalProvider(LocalAppColors provides colors) {
        MaterialTheme(
            colorScheme = scheme(colors, darkTheme),
            typography = AppTypography,
            content = content,
        )
    }
}
