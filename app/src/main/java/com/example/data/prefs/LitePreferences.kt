package com.example.data.prefs

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class TelegramWebEngine(val key: String, val label: String, val url: String) {
    WEB_K("k", "Web K", "https://web.telegram.org/k/"),
    WEB_A("a", "Web A", "https://web.telegram.org/a/");

    companion object {
        fun fromKey(key: String?): TelegramWebEngine =
            entries.firstOrNull { it.key == key } ?: WEB_K
    }
}

enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "Система"),
    LIGHT("light", "Світла"),
    DARK("dark", "Темна");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

data class LiteSettings(
    val webEngine: TelegramWebEngine = TelegramWebEngine.WEB_K,
    val disableAnimations: Boolean = true,
    val blockImages: Boolean = false,
    val amoledBlack: Boolean = false,
    val fullScreenMode: Boolean = false,
    val textZoomPercent: Int = 100,
    val themeMode: ThemeMode = ThemeMode.SYSTEM
)

class LitePreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readAll())
    val settings: StateFlow<LiteSettings> = _settings.asStateFlow()

    private fun readAll(): LiteSettings = LiteSettings(
        webEngine = TelegramWebEngine.fromKey(prefs.getString(KEY_ENGINE, TelegramWebEngine.WEB_K.key)),
        disableAnimations = prefs.getBoolean(KEY_DISABLE_ANIM, true),
        blockImages = prefs.getBoolean(KEY_BLOCK_IMAGES, false),
        amoledBlack = prefs.getBoolean(KEY_AMOLED, false),
        fullScreenMode = prefs.getBoolean(KEY_FULLSCREEN, false),
        textZoomPercent = prefs.getInt(KEY_TEXT_ZOOM, 100).coerceIn(80, 140),
        themeMode = ThemeMode.fromKey(prefs.getString(KEY_THEME, ThemeMode.SYSTEM.key))
    )

    private inline fun update(block: SharedPreferences.Editor.() -> Unit) {
        prefs.edit().apply(block).apply()
        _settings.value = readAll()
    }

    fun setWebEngine(engine: TelegramWebEngine) = update { putString(KEY_ENGINE, engine.key) }
    fun setDisableAnimations(value: Boolean) = update { putBoolean(KEY_DISABLE_ANIM, value) }
    fun setBlockImages(value: Boolean) = update { putBoolean(KEY_BLOCK_IMAGES, value) }
    fun setAmoledBlack(value: Boolean) = update { putBoolean(KEY_AMOLED, value) }
    fun setFullScreenMode(value: Boolean) = update { putBoolean(KEY_FULLSCREEN, value) }
    fun setTextZoomPercent(value: Int) = update { putInt(KEY_TEXT_ZOOM, value.coerceIn(80, 140)) }
    fun setThemeMode(mode: ThemeMode) = update { putString(KEY_THEME, mode.key) }

    companion object {
        private const val PREFS_NAME = "litegram_web_prefs"
        private const val KEY_ENGINE = "web_engine"
        private const val KEY_DISABLE_ANIM = "disable_animations"
        private const val KEY_BLOCK_IMAGES = "block_images"
        private const val KEY_AMOLED = "amoled_black"
        private const val KEY_FULLSCREEN = "fullscreen_mode"
        private const val KEY_TEXT_ZOOM = "text_zoom"
        private const val KEY_THEME = "theme_mode"
    }
}
