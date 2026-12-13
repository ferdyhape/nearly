package com.ferdyhape.nearly.ui.places

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.controls.Place
import com.ferdyhape.nearly.data.controls.PlacesRepository
import com.ferdyhape.nearly.data.location.LocationSource
import com.ferdyhape.nearly.data.places.GeofenceManager
import com.ferdyhape.nearly.data.settings.LocalSettings
import com.ferdyhape.nearly.ui.components.Toaster
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface PlacesState {
    data object Loading : PlacesState

    data object Failed : PlacesState

    data class Loaded(
        val places: List<Place>,
    ) : PlacesState
}

const val DEFAULT_RADIUS_M = 150
const val MAX_PLACES = 50
const val MAX_NAME = 40

/** The shared list of places: either partner adds, edits or removes (PRD 03 US1). */
@HiltViewModel
class PlacesViewModel
    @Inject
    constructor(
        private val repository: PlacesRepository,
        private val geofences: GeofenceManager,
        private val location: LocationSource,
        private val toaster: Toaster,
        private val settings: LocalSettings,
    ) : ViewModel() {
        val defaultRadiusM: Int get() = settings.defaultRadiusM
        private val _state = MutableStateFlow<PlacesState>(PlacesState.Loading)
        val state: StateFlow<PlacesState> = _state.asStateFlow()

        private val _busy = MutableStateFlow(false)
        val busy: StateFlow<Boolean> = _busy.asStateFlow()

        private val _error = MutableStateFlow<Int?>(null)
        val error: StateFlow<Int?> = _error.asStateFlow()

        init {
            load()
        }

        fun load() {
            viewModelScope.launch {
                val list = repository.places()
                _state.value = list?.let { PlacesState.Loaded(it) } ?: PlacesState.Failed
                list?.let(geofences::register)
            }
        }

        fun dismissError() {
            _error.value = null
        }

        /** Adds the spot where I am now, since the area is centred on a real position. */
        fun addHere(
            name: String,
            radiusM: Int,
            icon: String?,
            onDone: () -> Unit,
        ) = act(onDone, R.string.toast_saved) {
            val fix = (location.currentFix() ?: location.lastKnownFix()) ?: return@act R.string.places_no_location
            failureIf(repository.save(null, name.trim(), fix.latitude, fix.longitude, radiusM, icon))
        }

        fun update(
            place: Place,
            name: String,
            radiusM: Int,
            icon: String?,
            onDone: () -> Unit,
        ) = act(onDone, R.string.toast_saved) {
            failureIf(repository.save(place.id, name.trim(), place.latitude, place.longitude, radiusM, icon))
        }

        fun delete(
            place: Place,
            onDone: () -> Unit,
        ) = act(onDone, R.string.toast_place_deleted) { failureIf(repository.delete(place.id)) }

        private fun failureIf(ok: Boolean): Int? = if (ok) null else R.string.places_failed

        private fun act(
            onDone: () -> Unit,
            success: Int,
            block: suspend () -> Int?,
        ) {
            if (_busy.value) return
            _busy.value = true
            viewModelScope.launch {
                val failure = block()
                _busy.value = false
                if (failure == null) {
                    toaster.show(success)
                    onDone()
                    load()
                } else {
                    _error.value = failure
                }
            }
        }
    }
