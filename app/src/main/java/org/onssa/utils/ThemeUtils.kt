package org.onssa.utils

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppTheme {
    LIGHT, DARK, ONSSA, SYSTEM
}

data class PersonalizedTheme(
    val name: String,
    val primary: Int,
    val secondary: Int,
    val tertiary: Int
)

object ThemeManager {
    private val _currentTheme = MutableStateFlow<String>(AppTheme.SYSTEM.name)
    val currentTheme: StateFlow<String> = _currentTheme.asStateFlow()

    private val _backgroundImagePath = MutableStateFlow<String?>(null)
    val backgroundImagePath: StateFlow<String?> = _backgroundImagePath.asStateFlow()

    private val _personalizedThemes = MutableStateFlow<List<PersonalizedTheme>>(emptyList())
    val personalizedThemes: StateFlow<List<PersonalizedTheme>> = _personalizedThemes.asStateFlow()

    private val gson = Gson()

    fun loadThemes(context: Context) {
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        val themeName = prefs.getString("selected_theme", AppTheme.SYSTEM.name)!!
        _currentTheme.value = themeName

        val bgPath = prefs.getString("background_image_path", null)
        _backgroundImagePath.value = bgPath

        val themesJson = prefs.getString("personalized_themes", "[]")
        val type = object : TypeToken<List<PersonalizedTheme>>() {}.type
        _personalizedThemes.value = gson.fromJson(themesJson, type)
    }

    fun saveTheme(context: Context, themeName: String) {
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        prefs.edit().putString("selected_theme", themeName).apply()
        _currentTheme.value = themeName
    }

    fun saveBackgroundImage(context: Context, path: String?) {
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        prefs.edit().putString("background_image_path", path).apply()
        _backgroundImagePath.value = path
    }

    fun savePersonalizedTheme(context: Context, theme: PersonalizedTheme) {
        val updatedList = _personalizedThemes.value.toMutableList().apply {
            val index = indexOfFirst { it.name == theme.name }
            if (index != -1) {
                this[index] = theme
            } else {
                add(theme)
            }
        }
        _personalizedThemes.value = updatedList
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        prefs.edit().putString("personalized_themes", gson.toJson(updatedList)).apply()
    }
}
