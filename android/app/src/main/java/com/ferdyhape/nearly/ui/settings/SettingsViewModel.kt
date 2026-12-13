package com.ferdyhape.nearly.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ferdyhape.nearly.data.PairingRepository
import com.ferdyhape.nearly.data.controls.ControlsRepository
import com.ferdyhape.nearly.data.network.SettingsDto
import com.ferdyhape.nearly.data.settings.LocalSettings
import com.ferdyhape.nearly.data.settings.ThemeChoice
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

const val MIN_LOW_BATTERY = 5
const val MAX_LOW_BATTERY = 50

/** Account settings come from the server; phone-only ones from [LocalSettings] (PRD 09). */
@HiltViewModel
class SettingsViewModel
    @Inject
    constructor(
        private val repository: ControlsRepository,
        private val local: LocalSettings,
        private val pairing: PairingRepository,
    ) : ViewModel() {
        private val _account = MutableStateFlow<SettingsDto?>(null)
        val account: StateFlow<SettingsDto?> = _account.asStateFlow()

        private val _failed = MutableStateFlow(false)
        val failed: StateFlow<Boolean> = _failed.asStateFlow()

        private val _radius = MutableStateFlow(local.defaultRadiusM)
        val radius: StateFlow<Int> = _radius.asStateFlow()

        private val _reminder = MutableStateFlow(local.backupReminder)
        val reminder: StateFlow<Boolean> = _reminder.asStateFlow()

        val theme: StateFlow<ThemeChoice> = local.theme

        init {
            load()
        }

        fun load() {
            viewModelScope.launch {
                val loaded = repository.settings()
                _failed.value = loaded == null
                if (loaded != null) {
                    _account.value = loaded
                    local.notifyLive = loaded.notifyLive
                }
            }
        }

        fun signOut(onDone: () -> Unit) {
            viewModelScope.launch {
                pairing.signOut()
                onDone()
            }
        }

        fun change(update: (SettingsDto) -> SettingsDto) {
            val current = _account.value ?: return
            val next = update(current)
            val sane = next.copy(lowBatteryPct = next.lowBatteryPct.coerceIn(MIN_LOW_BATTERY, MAX_LOW_BATTERY))
            _account.value = sane
            viewModelScope.launch {
                val saved = repository.saveSettings(sane)
                if (saved == null) {
                    _account.value = current
                    _failed.value = true
                } else {
                    _failed.value = false
                    _account.value = saved
                    local.notifyLive = saved.notifyLive
                }
            }
        }

        fun setRadius(meters: Int) {
            local.defaultRadiusM = meters
            _radius.value = local.defaultRadiusM
        }

        fun setReminder(on: Boolean) {
            local.backupReminder = on
            _reminder.value = on
        }

        fun setTheme(choice: ThemeChoice) = local.setTheme(choice)
    }
