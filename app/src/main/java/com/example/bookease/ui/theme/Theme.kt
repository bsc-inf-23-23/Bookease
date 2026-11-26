package com.example.bookease.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val LightColorScheme = lightColorScheme(
    primary = PinkPrimary,
    onPrimary = Color.White,
    primaryContainer = PinkContainer,
    onPrimaryContainer = OnPinkContainer,
    secondary = PinkSecondary,
    onSecondary = Color.White,
    secondaryContainer = SurfaceVariant,
    onSecondaryContainer = OnPinkContainer,
    tertiary = PinkTertiary,
    onTertiary = Color.White,
    background = WhiteBackground,
    onBackground = OnSurfaceText,
    surface = WhiteSurface,
    onSurface = OnSurfaceText,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = OnPinkContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = PinkDarkPrimary,
    onPrimary = Color.Black,
    primaryContainer = PinkDarkContainer,
    onPrimaryContainer = OnPinkDarkContainer,
    secondary = PinkSecondary,
    onSecondary = Color.Black,
    tertiary = PinkTertiary,
    background = Color(0xFF1F1017),
    onBackground = Color(0xFFFFD8E4),
    surface = Color(0xFF28151E),
    onSurface = Color(0xFFFFD8E4)
)

@Composable
fun BookeaseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Set to false to enforce Pink & White brand theme
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
