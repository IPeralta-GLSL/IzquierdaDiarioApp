package com.laizquierdadiario.feed.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val UpvoteOrange = Color(0xFFFF4500)
val DownvoteBlue = Color(0xFF7193FF)
val BrandRed = Color(0xFFDA532C)

private val DarkScheme = darkColorScheme(
    primary = UpvoteOrange,
    onPrimary = Color.White,
    secondary = DownvoteBlue,
    onSecondary = Color.White,
    background = Color(0xFF030303),
    onBackground = Color(0xFFD7DADC),
    surface = Color(0xFF161617),
    onSurface = Color(0xFFD7DADC),
    surfaceVariant = Color(0xFF1A1A1B),
    onSurfaceVariant = Color(0xFF818384),
    outline = Color(0xFF2F2F31),
    error = Color(0xFFFF585B),
    onError = Color.White
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFFD93A00),
    onPrimary = Color.White,
    secondary = Color(0xFF0079D3),
    onSecondary = Color.White,
    background = Color(0xFFF6F7F8),
    onBackground = Color(0xFF1A1A1B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1A1B),
    surfaceVariant = Color(0xFFF2F3F5),
    onSurfaceVariant = Color(0xFF7C7C7C),
    outline = Color(0xFFE3E5E8),
    error = Color(0xFFEA0027),
    onError = Color.White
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
