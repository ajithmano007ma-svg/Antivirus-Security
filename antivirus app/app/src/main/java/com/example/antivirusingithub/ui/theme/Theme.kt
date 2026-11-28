package com.example.antivirusingithub.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val CybersecurityDarkColorScheme = darkColorScheme(
    primary = CyanAccent,
    onPrimary = DarkSlate,
    primaryContainer = Color(0xFF0369A1),
    onPrimaryContainer = LightSlate,
    secondary = EmeraldAccent,
    onSecondary = DarkSlate,
    secondaryContainer = Color(0xFF047857),
    onSecondaryContainer = LightSlate,
    background = DarkSlate,
    onBackground = LightSlate,
    surface = NavySlate,
    onSurface = LightSlate,
    surfaceContainer = SurfaceDark,
    surfaceContainerLow = NavySlate,
    surfaceContainerHighest = Color(0xFF334155),
    onSurfaceVariant = MediumSlate,
    outline = BorderSlate,
    outlineVariant = Color(0xFF334155)
)

@Composable
fun AntivirusInGitHubTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> CybersecurityDarkColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
