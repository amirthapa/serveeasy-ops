package com.serveasy.ops.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme =
    lightColorScheme(
        primary = Blue40,
        secondary = BlueGrey40,
        tertiary = Orange40,
        primaryContainer = Blue80,
        secondaryContainer = BlueGrey80,
        tertiaryContainer = Orange80,
    )

private val DarkColorScheme =
    darkColorScheme(
        primary = Blue80,
        secondary = BlueGrey80,
        tertiary = Orange80,
        primaryContainer = Blue40,
        secondaryContainer = BlueGrey40,
        tertiaryContainer = Orange40,
    )

/**
 * App-wide Material 3 theme.
 *
 * Dynamic color is intentionally disabled so that status colours
 * (Pending=amber, Confirmed=blue, InProgress=orange, etc.) remain
 * consistent across all Android versions and device manufacturers.
 */
@Composable
fun ServeEasyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}
