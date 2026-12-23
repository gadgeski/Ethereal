package com.gadgeski.ethereal.settings

import android.content.SharedPreferences
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.core.content.edit
import com.gadgeski.ethereal.ui.theme.EtherealTheme

class SettingsActivity : ComponentActivity() {
    companion object {
        const val PREFS_NAME = "ethereal_prefs"
        const val KEY_SELECTED_THEME = "selected_theme"
        const val KEY_SHUFFLE_ENABLED = "shuffle_enabled"
        const val KEY_LAST_SHUFFLE_DAY = "last_shuffle_day"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dark = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = dark, navigationBarStyle = dark)
        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        fun current() = WallpaperTheme.fromName(prefs.getString(KEY_SELECTED_THEME, null))
        fun shuffling() = prefs.getBoolean(KEY_SHUFFLE_ENABLED, false)
        setContent {
            var selected by remember { mutableStateOf(current()) }
            var shuffle by remember { mutableStateOf(shuffling()) }
            // The service may change the wallpaper while settings are open.
            DisposableEffect(prefs) {
                val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
                    selected = current()
                    shuffle = shuffling()
                }
                prefs.registerOnSharedPreferenceChangeListener(listener)
                onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
            }
            EtherealTheme(darkTheme = true, dynamicColor = false) {
                ThemeGallery(selected, shuffle, onPick = { theme ->
                    if (theme != selected) prefs.edit {
                        putString(KEY_SELECTED_THEME, theme.name)
                        putBoolean(KEY_SHUFFLE_ENABLED, false)
                    }
                }, onShuffle = { enabled ->
                    prefs.edit { putBoolean(KEY_SHUFFLE_ENABLED, enabled) }
                }, onClose = { finish() })
            }
        }
    }
}
