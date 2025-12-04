package org.onssa.utils

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppTheme {
    LIGHT, DARK, ONSSA, SYSTEM
}

object ThemeManager {
    private val _currentTheme = MutableStateFlow(AppTheme.SYSTEM)
    val currentTheme: StateFlow<AppTheme> = _currentTheme.asStateFlow()
    
    private val _backgroundImagePath = MutableStateFlow<String?>(null)
    val backgroundImagePath: StateFlow<String?> = _backgroundImagePath.asStateFlow()

    fun loadTheme(context: Context) {
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        val themeName = prefs.getString("selected_theme", AppTheme.SYSTEM.name)
        _currentTheme.value = try {
            AppTheme.valueOf(themeName ?: AppTheme.SYSTEM.name)
        } catch (e: Exception) {
            AppTheme.SYSTEM
        }
        
        val bgPath = prefs.getString("background_image_path", null)
        _backgroundImagePath.value = bgPath
    }

    fun saveTheme(context: Context, theme: AppTheme) {
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        prefs.edit().putString("selected_theme", theme.name).apply()
        _currentTheme.value = theme
    }
    
    fun saveBackgroundImage(context: Context, path: String?) {
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        prefs.edit().putString("background_image_path", path).apply()
        _backgroundImagePath.value = path
    }
}
