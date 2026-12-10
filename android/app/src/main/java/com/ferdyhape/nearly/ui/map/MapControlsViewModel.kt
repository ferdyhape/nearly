package com.ferdyhape.nearly.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.alerts.InboxRepository
import com.ferdyhape.nearly.data.controls.ControlsRepository
import com.ferdyhape.nearly.data.controls.LiveResult
import com.ferdyhape.nearly.data.controls.MyControls
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** My pause state and the live request, plus taking the alert mailbox while the map is visible. */
@HiltViewModel
class MapControlsViewModel
    @Inject
    constructor(
        private val controls: ControlsRepository,
        private val inbox: InboxRepository,
    ) : ViewModel() {
        private val _mine = MutableStateFlow<MyControls?>(null)
        val mine: StateFlow<MyControls?> = _mine.asStateFlow()

        private val _message = MutableStateFlow<Int?>(null)

        /** A short string-resource note about the last action; clears itself. */
        val message: StateFlow<Int?> = _message.asStateFlow()

        private val _busy = MutableStateFlow(false)
        val busy: StateFlow<Boolean> = _busy.asStateFlow()

        fun refresh() {
            viewModelScope.launch {
                controls.controls()?.let { _mine.value = it }
                inbox.pull()
            }
        }

        fun pause(minutes: Int) = act(R.string.pause_failed) { controls.pause(minutes)?.also { _mine.value = it } }

        fun resume() = act(R.string.pause_failed) { controls.resume()?.also { _mine.value = it } }

        fun requestLive() {
            if (_busy.value) return
            _busy.value = true
            viewModelScope.launch {
                val note =
                    when (controls.requestLive()) {
                        is LiveResult.Started -> R.string.live_started
                        LiveResult.Ignored -> R.string.live_already
                        LiveResult.PartnerPaused -> R.string.live_partner_paused
                        LiveResult.SelfPaused -> R.string.live_self_paused
                        LiveResult.Failed -> R.string.live_failed
                    }
                say(note)
                _busy.value = false
            }
        }

        private fun act(
            failure: Int,
            block: suspend () -> Any?,
        ) {
            if (_busy.value) return
            _busy.value = true
            viewModelScope.launch {
                if (block() == null) say(failure)
                _busy.value = false
            }
        }

        private suspend fun say(note: Int) {
            _message.value = note
            delay(NOTE_MS)
            _message.value = null
        }

        private companion object {
            const val NOTE_MS = 4_000L
        }
    }
