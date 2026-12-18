package com.example.khlink.core.designsystem.theme

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

enum class AppTheme { SYSTEM, LIGHT, DARK }

/**
 * Хранит выбранную тему между запусками.
 * Используется и корнем приложения (для применения темы), и экраном профиля.
 */
@Singleton
class ThemeController @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences("khlink_theme", Context.MODE_PRIVATE)

    private val _mode = MutableStateFlow(
        runCatching {
            AppTheme.valueOf(prefs.getString(KEY_THEME, AppTheme.SYSTEM.name).orEmpty())
        }.getOrDefault(AppTheme.SYSTEM)
    )
    val mode = _mode.asStateFlow()

    fun setMode(value: AppTheme) {
        prefs.edit().putString(KEY_THEME, value.name).apply()
        _mode.value = value
    }

    private companion object {
        const val KEY_THEME = "theme_mode"
    }
}
