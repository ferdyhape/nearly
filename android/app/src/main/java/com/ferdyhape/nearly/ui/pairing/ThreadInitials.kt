package com.ferdyhape.nearly.ui.pairing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.ferdyhape.nearly.data.ProfileRepository
import com.ferdyhape.nearly.ui.profile.initialsOf
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** The first letters shown inside the two nodes of the link thread (empty until known). */
data class ThreadInitials(
    val self: String = "",
    val partner: String = "",
)

@HiltViewModel
class ThreadInitialsViewModel
    @Inject
    constructor(
        private val profileRepository: ProfileRepository,
    ) : ViewModel() {
        suspend fun load(withPartner: Boolean): ThreadInitials {
            val me = runCatching { profileRepository.mine().name }.getOrNull().orEmpty()
            val partner = if (withPartner) profileRepository.partnerName().orEmpty() else ""
            return ThreadInitials(initialsOf(me).take(1), initialsOf(partner).take(1))
        }
    }

/** Reads the names once when the thread appears; the partner's only when [withPartner] (linked). */
@Composable
fun rememberThreadInitials(withPartner: Boolean): ThreadInitials {
    val viewModel = hiltViewModel<ThreadInitialsViewModel>()
    val initials by produceState(ThreadInitials(), withPartner) { value = viewModel.load(withPartner) }
    return initials
}
