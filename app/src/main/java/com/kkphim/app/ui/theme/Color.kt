package com.kkphim.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Bộ màu của app. Mỗi token được chọn theo giao diện sáng/tối của hệ thống,
 * nhờ vậy các màn hình không cần biết mình đang ở chế độ nào.
 */
@Immutable
data class AppColors(
    val background: Color,
    val backgroundSoft: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceHighest: Color,
    val primary: Color,
    val primaryDark: Color,
    val secondary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val outline: Color,
    val error: Color,
)

val DarkAppColors = AppColors(
    background = Color(0xFF070B10),
    backgroundSoft = Color(0xFF0B1119),
    surface = Color(0xFF101823),
    surfaceElevated = Color(0xFF18222F),
    surfaceHighest = Color(0xFF223041),
    primary = Color(0xFFFF4D67),
    primaryDark = Color(0xFFB3263D),
    secondary = Color(0xFFFFC857),
    textPrimary = Color(0xFFF4F7FB),
    textSecondary = Color(0xFF97A5B5),
    outline = Color(0xFF2C3949),
    error = Color(0xFFFF6B6B),
)

val LightAppColors = AppColors(
    background = Color(0xFFF6F7FA),
    backgroundSoft = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFEDF1F6),
    surfaceHighest = Color(0xFFE2E8F0),
    primary = Color(0xFFE63B55),
    primaryDark = Color(0xFFB3263D),
    secondary = Color(0xFFB7791F),
    textPrimary = Color(0xFF101720),
    textSecondary = Color(0xFF5C6B7A),
    outline = Color(0xFFD5DDE6),
    error = Color(0xFFC62828),
)

val LocalAppColors = staticCompositionLocalOf { DarkAppColors }

// Các token cũ được giữ nguyên tên để mọi màn hình tự đổi màu theo theme.
val Ink: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.background

val InkSoft: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.backgroundSoft

val SurfaceDark: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.surface

val SurfaceElevated: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.surfaceElevated

val SurfaceHighest: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.surfaceHighest

val Primary: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.primary

val PrimaryDark: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.primaryDark

val Secondary: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.secondary

val TextPrimary: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.textPrimary

val TextSecondary: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.textSecondary

val Outline: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.outline

val ErrorRed: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.error
