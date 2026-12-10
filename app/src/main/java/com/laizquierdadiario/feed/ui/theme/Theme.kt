package com.laizquierdadiario.feed.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val PortalRed = Color(0xFFA1344E)
val PortalRedBright = Color(0xFFC75570)
val InkBlack = Color(0xFF141619)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

private val LightScheme = lightColorScheme(
    primary = PortalRed,
    onPrimary = Color.White,
    secondary = PortalRed,
    onSecondary = Color.White,
    background = Color(0xFFFFFFFF),
    onBackground = InkBlack,
    surface = Color(0xFFFFFFFF),
    onSurface = InkBlack,
    surfaceVariant = Color(0xFFF4F4F5),
    onSurfaceVariant = Color(0xFF5F6368),
    outline = Color(0xFFE4E4E7),
    error = Color(0xFFB3261E),
    onError = Color.White
)

private val DarkScheme = darkColorScheme(
    primary = PortalRedBright,
    onPrimary = Color.White,
    secondary = PortalRedBright,
    onSecondary = Color.White,
    background = Color(0xFF101012),
    onBackground = Color(0xFFEDEDED),
    surface = Color(0xFF1A1A1C),
    onSurface = Color(0xFFEDEDED),
    surfaceVariant = Color(0xFF232326),
    onSurfaceVariant = Color(0xFF9A9AA0),
    outline = Color(0xFF2E2E32),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410)
)

@Composable
fun AppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        content = content
    )
}
