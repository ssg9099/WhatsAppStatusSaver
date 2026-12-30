package com.statussaver.whatsapp.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF22C55E),
    background = Color(0xFF101418),
    surface = Color(0xFF1B222B),
    surfaceVariant = Color(0xFF252F3B),
    onPrimary = Color(0xFF101418),
    onBackground = Color(0xFFFFFFFF),
    onSurface = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0xFFAAB4C5)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF10733B),
    primaryContainer = Color(0xFFD4F5DF),
    onPrimaryContainer = Color(0xFF063B20),
    outlineVariant = Color(0xFFD3DCE3),
    background = Color(0xFFF5F7F9),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE8EDF1),
    onPrimary = Color(0xFFFFFFFF),
    onBackground = Color(0xFF17202A),
    onSurface = Color(0xFF17202A),
    onSurfaceVariant = Color(0xFF536273)
)

@Composable
fun WhatsAppStatusSaverTheme(
    isDarkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (isDarkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !isDarkTheme
                isAppearanceLightNavigationBars = !isDarkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
