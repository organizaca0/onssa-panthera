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
    primary = OnssaLightGreen,
    secondary = OnssaSecondary,
    background = Color(0xFF1C1C1E),
    surface = Color(0xFF2C2C2E),
    onPrimary = Color.Black,
    onSecondary = Color.Black,
    onBackground = Color.White,
    onSurface = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = OnssaPrimary,
    secondary = OnssaSecondary,
    tertiary = OnssaTertiary,
    background = Color.White,
    surface = Color(0xFFF7F7F7),
    onPrimary = OnssaDarkText,
    onSecondary = OnssaDarkText,
    onBackground = OnssaDarkText,
    onSurface = OnssaDarkText
)

private val OnssaColorScheme = lightColorScheme(
    primary = OnssaPrimary,
    secondary = OnssaSecondary,
    tertiary = OnssaTertiary,
    background = OnssaBackground,
    surface = OnssaLightBlue,
    onPrimary = OnssaDarkText,
    onSecondary = OnssaDarkText,
    onTertiary = OnssaDarkText,
    onBackground = OnssaDarkText,
    onSurface = OnssaDarkText,
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    val currentThemeName by ThemeManager.currentTheme.collectAsState()
    val personalizedThemes by ThemeManager.personalizedThemes.collectAsState()
    val isDark = isSystemInDarkTheme()

    val colorScheme = when {
        currentThemeName == AppTheme.LIGHT.name -> LightColorScheme
        currentThemeName == AppTheme.DARK.name -> DarkColorScheme
        currentThemeName == AppTheme.ONSSA.name -> OnssaColorScheme
        currentThemeName == AppTheme.SYSTEM.name -> if (isDark) DarkColorScheme else LightColorScheme
        else -> {
            personalizedThemes.find { it.name == currentThemeName }?.let {
                lightColorScheme(
                    primary = Color(it.primary),
                    secondary = Color(it.secondary),
                    tertiary = Color(it.tertiary)
                )
            } ?: if (isDark) DarkColorScheme else LightColorScheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
