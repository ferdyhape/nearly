package com.ferdyhape.nearly.ui.map

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ferdyhape.nearly.data.ProfileRepository
import com.ferdyhape.nearly.data.location.Fix
import com.ferdyhape.nearly.data.location.LocationSource
import com.ferdyhape.nearly.data.location.PartnerLocationRepository
import com.ferdyhape.nearly.data.location.PartnerLookup
import com.ferdyhape.nearly.data.location.PartnerSpot
import com.ferdyhape.nearly.data.widget.WidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
        /** Empty until the partner's name has loaded; the screen then falls back to a generic label. */
        val partnerName: String = "",
        /** The partner's photo, or null: the map pin and the sheet then show their initial. */
        val partnerPhoto: Bitmap? = null,
        /** My own name and photo, shown on my map point and card; blank/null until loaded or when unset. */
        val ownName: String = "",
        val ownPhoto: Bitmap? = null,
    ) : PartnerMapState
}

private const val LIVE_RETRY_MS = 1_000L

/** Loads the partner's point on demand: screen visible, refresh tap, or the visible-only light poll. */
@HiltViewModel
class PartnerMapViewModel
    @Inject
    constructor(
        private val repository: PartnerLocationRepository,
        private val source: LocationSource,
        private val widget: WidgetUpdater,
        private val profile: ProfileRepository,
    ) : ViewModel() {
        private val _state = MutableStateFlow<PartnerMapState>(PartnerMapState.Loading)
        val state: StateFlow<PartnerMapState> = _state.asStateFlow()

        private var ownCache: Fix? = null
        private var partnerName: String = ""
        private var partnerPhoto: Bitmap? = null
        private var partnerPhotoVersion: Long = -1

        /** Re-reads the partner's name and photo on every refresh; the photo only downloads when its version changed. */
        private suspend fun refreshPartnerProfile() {
            val partner = profile.partner() ?: return
            partnerName = partner.name
            if (partner.photoVersion == partnerPhotoVersion) return
            val bitmap =
                if (partner.photoVersion == 0L) {
                    null
                } else {
                    profile.partnerPhoto()?.let { jpeg ->
                        withContext(Dispatchers.Default) { BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size) }
                    } ?: return
                }
            partnerPhoto = bitmap
            partnerPhotoVersion = partner.photoVersion
        }

        private var ownName: String = ""
        private var ownPhoto: Bitmap? = null
        private var ownPhotoVersion: Long = -1

        /** Same as the partner's: the name every refresh, the photo only when its version changed; failures keep what was shown. */
        private suspend fun refreshOwnProfile() {
            val mine = runCatching { profile.mine() }.getOrNull() ?: return
            ownName = mine.name
            if (mine.photoVersion == ownPhotoVersion) return
            val bitmap =
                if (mine.photoVersion == 0L) {
                    null
                } else {
                    val jpeg = runCatching { profile.myPhoto() }.getOrNull() ?: return
                    withContext(Dispatchers.Default) { BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size) }
                }
            ownPhoto = bitmap
            ownPhotoVersion = mine.photoVersion
        }

        /** The system cache ages out after 20 min: fall back to the last point used, then to one reading. */
        private suspend fun ownFix(): Fix? {
            val fix = source.lastKnownFix() ?: ownCache ?: source.currentFix()
            ownCache = fix
            return fix
        }

        private val _refreshing = MutableStateFlow(false)
        val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

        private val _refreshFailed = MutableStateFlow(false)

        /** True when the last reload failed but an older point is still on screen. */
        val refreshFailed: StateFlow<Boolean> = _refreshFailed.asStateFlow()

        private var liveBusy = false

        /**
         * Light reload for the live countdown: only the point, no profile, never stacking, and the
         * state changes only when a new point arrived.
         */
        fun refreshLive() {
            if (liveBusy) return
            val previous = _state.value as? PartnerMapState.Shown ?: return
            liveBusy = true
            viewModelScope.launch {
                try {
                    val lookup = repository.latest()
                    if (lookup is PartnerLookup.Found && lookup.spot != previous.spot) {
                        _state.value = previous.copy(spot = lookup.spot)
                    }
                } finally {
                    liveBusy = false
                }
            }
        }

        /** Runs while the map is visible during live: the stream when the server has one, else a 1 s poll. */
        suspend fun followLive() {
            while (true) {
                val streamed =
                    repository.followStream { spot ->
                        (_state.value as? PartnerMapState.Shown)?.let { _state.value = it.copy(spot = spot) }
                    }
                delay(LIVE_RETRY_MS)
                if (!streamed) refreshLive()
            }
        }

        fun refresh() {
            viewModelScope.launch {
                _refreshing.value = true
                // A failed reload keeps the point already shown; only a first load can end in Failed.
                val previous = _state.value
                val lookup = repository.latest()
                _refreshFailed.value = lookup == PartnerLookup.Failed && previous is PartnerMapState.Shown
                refreshPartnerProfile()
                refreshOwnProfile()
                val name = partnerName
                val photo = partnerPhoto
                val fresh =
                    when (lookup) {
                        is PartnerLookup.Found ->
                            PartnerMapState.Shown(lookup.spot, ownFix(), partnerName = name, partnerPhoto = photo)
                        PartnerLookup.Paused ->
                            PartnerMapState.Shown(
                                null,
                                ownFix(),
                                partnerPaused = true,
                                partnerName = name,
                                partnerPhoto = photo,
                            )
                        PartnerLookup.None ->
                            ownFix()?.let {
                                PartnerMapState.Shown(null, it, partnerName = name, partnerPhoto = photo)
                            } ?: PartnerMapState.Empty
                        PartnerLookup.Failed ->
                            previous.takeIf { it is PartnerMapState.Shown } ?: PartnerMapState.Failed
                    }
                _state.value =
                    if (fresh is PartnerMapState.Shown) fresh.copy(ownName = ownName, ownPhoto = ownPhoto) else fresh
                widget.update(lookup, ownCache)
                _refreshing.value = false
            }
        }
    }
