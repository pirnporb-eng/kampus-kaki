package com.joe.week14.data

import android.app.UiModeManager
import android.content.Context

/** Light or dark screens. */
enum class Background(val label: String) {
    PHONE("Same as phone"),
    LIGHT("Light"),
    DARK("Dark"),
}

/** Remembers the background. It belongs to this phone only, so it is not in the data that syncs. */
class BackgroundSetting(context: Context) {

    private val preferences = context.getSharedPreferences("background", Context.MODE_PRIVATE)
    private val uiModeManager = context.getSystemService(UiModeManager::class.java)

    fun load(): Background =
        Background.entries.find { it.name == preferences.getString("choice", null) } ?: Background.PHONE

    fun save(background: Background) {
        preferences.edit().putString("choice", background.name).apply()
        // Tells Android too, so the opening screen and the clock at the top match
        uiModeManager.setApplicationNightMode(
            when (background) {
                Background.PHONE -> UiModeManager.MODE_NIGHT_AUTO
                Background.LIGHT -> UiModeManager.MODE_NIGHT_NO
                Background.DARK -> UiModeManager.MODE_NIGHT_YES
            }
        )
    }
}
