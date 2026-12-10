package com.ferdyhape.nearly.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ferdyhape.nearly.data.location.Fix
import com.ferdyhape.nearly.data.location.LocationSource
import com.ferdyhape.nearly.data.location.PartnerLocationRepository
import com.ferdyhape.nearly.data.location.PartnerLookup
import com.ferdyhape.nearly.data.location.PartnerSpot
import com.ferdyhape.nearly.data.widget.WidgetUpdater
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
        /** Null while the partner has shared nothing; the map then shows only your own point. */
        val spot: PartnerSpot?,
        val own: Fix?,
        /** True while my partner has paused sharing (spec Decision #33). */
        val partnerPaused: Boolean = false,
    ) : PartnerMapState
}

/** Loads the partner's point on demand: screen visible, refresh tap, or the visible-only light poll. */
@HiltViewModel
class PartnerMapViewModel
    @Inject
    constructor(
        private val repository: PartnerLocationRepository,
        private val source: LocationSource,
        private val widget: WidgetUpdater,
    ) : ViewModel() {
        private val _state = MutableStateFlow<PartnerMapState>(PartnerMapState.Loading)
        val state: StateFlow<PartnerMapState> = _state.asStateFlow()

        private var ownCache: Fix? = null

        /** The system cache ages out after 20 min: fall back to the last point used, then to one reading. */
        private suspend fun ownFix(): Fix? {
            val fix = source.lastKnownFix() ?: ownCache ?: source.currentFix()
            ownCache = fix
            return fix
        }

        fun refresh() {
            viewModelScope.launch {
                // A failed reload keeps the point already shown; only a first load can end in Failed.
                val previous = _state.value
                val lookup = repository.latest()
                _state.value =
                    when (lookup) {
                        is PartnerLookup.Found -> PartnerMapState.Shown(lookup.spot, ownFix())
                        PartnerLookup.Paused -> PartnerMapState.Shown(null, ownFix(), partnerPaused = true)
                        PartnerLookup.None ->
                            ownFix()?.let { PartnerMapState.Shown(null, it) } ?: PartnerMapState.Empty
                        PartnerLookup.Failed ->
                            previous.takeIf { it is PartnerMapState.Shown } ?: PartnerMapState.Failed
                    }
                widget.update(lookup, ownCache)
            }
        }
    }
