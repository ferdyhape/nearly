package com.ferdyhape.nearly.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ferdyhape.nearly.data.location.Fix
import com.ferdyhape.nearly.data.location.LocationSource
import com.ferdyhape.nearly.data.location.PartnerLocationRepository
import com.ferdyhape.nearly.data.location.PartnerLookup
import com.ferdyhape.nearly.data.location.PartnerSpot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface PartnerMapState {
    data object Loading : PartnerMapState

    /** The partner has not shared a position yet. */
    data object Empty : PartnerMapState

    data object Failed : PartnerMapState

    data class Shown(
        val spot: PartnerSpot,
        val own: Fix?,
    ) : PartnerMapState
}

/** Loads the partner's point on demand (screen visible or the user taps refresh); never on a timer. */
@HiltViewModel
class PartnerMapViewModel
    @Inject
    constructor(
        private val repository: PartnerLocationRepository,
        private val source: LocationSource,
    ) : ViewModel() {
        private val _state = MutableStateFlow<PartnerMapState>(PartnerMapState.Loading)
        val state: StateFlow<PartnerMapState> = _state.asStateFlow()

        fun refresh() {
            viewModelScope.launch {
                // A failed reload keeps the point already shown; only a first load can end in Failed.
                val previous = _state.value
                _state.value =
                    when (val lookup = repository.latest()) {
                        is PartnerLookup.Found -> PartnerMapState.Shown(lookup.spot, source.lastKnownFix())
                        PartnerLookup.None -> PartnerMapState.Empty
                        PartnerLookup.Failed ->
                            previous.takeIf { it is PartnerMapState.Shown } ?: PartnerMapState.Failed
                    }
            }
        }
    }
