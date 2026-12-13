package com.ferdyhape.nearly.data.settings

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

enum class ThemeChoice { Light, Dark, System }

/** The settings that live only on this phone (PRD 09); the per-account ones are on the server. */
@Singleton
class LocalSettings
    @Inject
    constructor(
        @ApplicationContext context: Context,
    ) {
        private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        private val _theme = MutableStateFlow(readTheme())
        val theme: StateFlow<ThemeChoice> = _theme.asStateFlow()

        var defaultRadiusM: Int
            get() = prefs.getInt(KEY_RADIUS, DEFAULT_RADIUS_M).coerceIn(MIN_RADIUS_M, MAX_RADIUS_M)
            set(value) = prefs.edit { putInt(KEY_RADIUS, value.coerceIn(MIN_RADIUS_M, MAX_RADIUS_M)) }

        var backupReminder: Boolean
            get() = prefs.getBoolean(KEY_REMINDER, true)
            set(value) = prefs.edit { putBoolean(KEY_REMINDER, value) }

        /** Mirror of the server's live-request switch, so a phone can hide the alert without a network call. */
        var notifyLive: Boolean
            get() = prefs.getBoolean(KEY_NOTIFY_LIVE, true)
            set(value) = prefs.edit { putBoolean(KEY_NOTIFY_LIVE, value) }

        fun setTheme(choice: ThemeChoice) {
            prefs.edit { putString(KEY_THEME, choice.name) }
            _theme.value = choice
        }

        private fun readTheme(): ThemeChoice =
            prefs.getString(KEY_THEME, null)?.let { runCatching { ThemeChoice.valueOf(it) }.getOrNull() }
                ?: ThemeChoice.Light

        companion object {
            const val DEFAULT_RADIUS_M = 150
            const val MIN_RADIUS_M = 50
            const val MAX_RADIUS_M = 2000

            private const val PREFS = "local_settings"
            private const val KEY_RADIUS = "default_radius_m"
            private const val KEY_REMINDER = "backup_reminder"
            private const val KEY_NOTIFY_LIVE = "notify_live"
            private const val KEY_THEME = "theme"
        }
    }
