package org.onssa.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import org.onssa.utils.AppTheme
import org.onssa.utils.ThemeManager

private val DarkColorScheme = darkColorScheme(
    primary = OnssaGreen,
    secondary = OnssaYellow,
    background = OnssaDarkBackground,
    surface = OnssaDarkSurface,
    onPrimary = Color.White,
    onSecondary = Color.Black,
    onBackground = Color.White,
    onSurface = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = OnssaGreen,
    secondary = OnssaYellow,
    tertiary = Pink40
)

private val OnssaColorScheme = lightColorScheme(
    primary = OnssaGreen,
    secondary = OnssaBlue,
    tertiary = OnssaRed,
    background = Color(0xFFF0F4C3), // Light lime/greenish background
    surface = Color(0xFFE1F5FE),    // Light blueish surface
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    val appTheme by ThemeManager.currentTheme.collectAsState()
    val isDark = isSystemInDarkTheme()

    val colorScheme = when (appTheme) {
        AppTheme.LIGHT -> LightColorScheme
        AppTheme.DARK -> DarkColorScheme
        AppTheme.ONSSA -> OnssaColorScheme
        AppTheme.SYSTEM -> if (isDark) DarkColorScheme else LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
