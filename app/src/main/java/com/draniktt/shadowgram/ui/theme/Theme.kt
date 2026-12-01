package com.draniktt.shadowgram.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Telegram-like palette: Material3 does not have the chat bubble roles. */
data class TgColors(
    val background: Color,
    val secondaryBackground: Color,
    val surface: Color,
    val header: Color,
    val accent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val divider: Color,
    val bubbleIn: Color,
    val bubbleOut: Color,
    val bubbleOutText: Color,
    val badge: Color,
    val mutedBadge: Color,
    val destructive: Color,
    val online: Color,
    val selected: Color,
    val pinnedBackground: Color,
    /** Chat wallpaper: a soft vertical gradient, like Telegram's default one. */
    val wallpaperTop: Color,
    val wallpaperBottom: Color,
    /** Shadow under a chat bubble. */
    val bubbleShadow: Color,
)

val LightTgColors = TgColors(
    background = Color(0xFFFFFFFF),
    secondaryBackground = Color(0xFFEFEFF4),
    surface = Color(0xFFFFFFFF),
    header = Color(0xFFFFFFFF),
    accent = Color(0xFF3390EC),
    textPrimary = Color(0xFF000000),
    textSecondary = Color(0xFF8E8E93),
    divider = Color(0xFFE4E4E8),
    bubbleIn = Color(0xFFFFFFFF),
    bubbleOut = Color(0xFF3C8FE8),
    bubbleOutText = Color(0xFFFFFFFF),
    badge = Color(0xFF3390EC),
    mutedBadge = Color(0xFF8E8E93),
    destructive = Color(0xFFFF3B30),
    online = Color(0xFF34C759),
    selected = Color(0xFFD9EDFF),
    pinnedBackground = Color(0xFFF7F7FA),
    wallpaperTop = Color(0xFFB8D6EC),
    wallpaperBottom = Color(0xFFE7F1F9),
    bubbleShadow = Color(0x1F000000),
)

val DarkTgColors = TgColors(
    background = Color(0xFF17212B),
    secondaryBackground = Color(0xFF0E1621),
    surface = Color(0xFF1C2733),
    header = Color(0xFF17212B),
    accent = Color(0xFF5EB5F7),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFF7D8B99),
    divider = Color(0xFF101921),
    bubbleIn = Color(0xFF182533),
    bubbleOut = Color(0xFF2B5278),
    bubbleOutText = Color(0xFFFFFFFF),
    badge = Color(0xFF3390EC),
    mutedBadge = Color(0xFF7D8B99),
    destructive = Color(0xFFFF453A),
    online = Color(0xFF30D158),
    selected = Color(0xFF2B5278),
    pinnedBackground = Color(0xFF1A2530),
    wallpaperTop = Color(0xFF0A1620),
    wallpaperBottom = Color(0xFF1B2C3C),
    bubbleShadow = Color(0x33000000),
)

val LocalTgColors = staticCompositionLocalOf { LightTgColors }

object TgTheme {
    val colors: TgColors
        @Composable @ReadOnlyComposable
        get() = LocalTgColors.current
}

private val TgTypography = Typography(
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 17.sp),
    bodyMedium = TextStyle(fontSize = 15.sp),
    bodySmall = TextStyle(fontSize = 13.sp),
    labelSmall = TextStyle(fontSize = 12.sp),
)

@Composable
fun ShadowgramTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (darkTheme) DarkTgColors else LightTgColors
    CompositionLocalProvider(LocalTgColors provides colors) {
        MaterialTheme(
            colorScheme = if (darkTheme) {
                darkColorScheme(
                    primary = colors.accent,
                    onPrimary = Color.White,
                    background = colors.background,
                    onBackground = colors.textPrimary,
                    surface = colors.surface,
                    onSurface = colors.textPrimary,
                    surfaceVariant = colors.secondaryBackground,
                    onSurfaceVariant = colors.textSecondary,
                    error = colors.destructive,
                )
            } else {
                lightColorScheme(
                    primary = colors.accent,
                    onPrimary = Color.White,
                    background = colors.background,
                    onBackground = colors.textPrimary,
                    surface = colors.surface,
                    onSurface = colors.textPrimary,
                    surfaceVariant = colors.secondaryBackground,
                    onSurfaceVariant = colors.textSecondary,
                    error = colors.destructive,
                )
            },
            typography = TgTypography,
            content = content,
        )
    }
}
