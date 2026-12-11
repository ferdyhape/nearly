package com.ferdyhape.nearly.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.alerts.InboxRepository
import com.ferdyhape.nearly.data.controls.ControlsRepository
import com.ferdyhape.nearly.data.controls.LiveResult
import com.ferdyhape.nearly.data.controls.MyControls
import com.ferdyhape.nearly.ui.components.Toaster
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

/** My pause state and the live request, plus taking the alert mailbox while the map is visible. */
@HiltViewModel
class MapControlsViewModel
    @Inject
    constructor(
        private val controls: ControlsRepository,
        private val inbox: InboxRepository,
        private val toaster: Toaster,
    ) : ViewModel() {
        private val _mine = MutableStateFlow<MyControls?>(null)
        val mine: StateFlow<MyControls?> = _mine.asStateFlow()

        private val _liveUntil = MutableStateFlow<Instant?>(null)

        /** When the running live session ends (drives the countdown); null when none is running. */
        val liveUntil: StateFlow<Instant?> = _liveUntil.asStateFlow()

        private val _liveEndedFrom = MutableStateFlow<Instant?>(null)

        /** The start of a live session that has ended; the screen checks whether a fresh position arrived since. */
        val liveEndedFrom: StateFlow<Instant?> = _liveEndedFrom.asStateFlow()

        private val _busy = MutableStateFlow(false)
        val busy: StateFlow<Boolean> = _busy.asStateFlow()

        fun refresh() {
            viewModelScope.launch {
                controls.controls()?.let { _mine.value = it }
                inbox.pull()
            }
        }

        fun pause(minutes: Int) =
            act(R.string.pause_failed, R.string.toast_paused) {
                controls.pause(minutes)?.also { _mine.value = it }
            }

        fun resume() =
            act(R.string.pause_failed, R.string.toast_resumed) {
                controls.resume()?.also { _mine.value = it }
            }

        fun requestLive() {
            if (_busy.value) return
            _busy.value = true
            viewModelScope.launch {
                val note =
                    when (val result = controls.requestLive()) {
                        is LiveResult.Started -> {
                            trackLive(result.until)
                            R.string.live_started
                        }
                        LiveResult.Ignored -> R.string.live_already
                        LiveResult.PartnerPaused -> R.string.live_partner_paused
                        LiveResult.SelfPaused -> R.string.live_self_paused
                        LiveResult.Failed -> R.string.live_failed
                    }
                say(note)
                _busy.value = false
            }
        }

        private var liveJob: Job? = null

        fun stopLive() {
            if (_busy.value) return
            _busy.value = true
            viewModelScope.launch {
                if (controls.stopLive()) {
                    // A deliberate stop is not "unreachable", so liveEndedFrom stays untouched.
                    liveJob?.cancel()
                    _liveUntil.value = null
                    say(R.string.live_stopped)
                } else {
                    say(R.string.live_stop_failed)
                }
                _busy.value = false
            }
        }

        private fun trackLive(until: Instant?) {
            val start = Instant.now()
            val end = until ?: start.plus(LIVE_CAP)
            _liveUntil.value = end
            _liveEndedFrom.value = null
            liveJob?.cancel()
            liveJob =
                viewModelScope.launch {
                    delay(Duration.between(start, end).toMillis().coerceAtLeast(0))
                    _liveEndedFrom.value = start
                    _liveUntil.value = null
                }
        }

        private fun act(
            failure: Int,
            success: Int,
            block: suspend () -> Any?,
        ) {
            if (_busy.value) return
            _busy.value = true
            viewModelScope.launch {
                if (block() == null) say(failure) else toaster.show(success)
                _busy.value = false
            }
        }

        private fun say(note: Int) = toaster.show(note)

        private companion object {
            val LIVE_CAP: Duration = Duration.ofMinutes(5)
        }
    }
