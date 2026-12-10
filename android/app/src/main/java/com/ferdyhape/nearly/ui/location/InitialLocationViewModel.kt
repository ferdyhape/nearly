package com.ferdyhape.nearly.ui.location

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.ferdyhape.nearly.data.location.LocationScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class InitialLocationViewModel
    @Inject
    constructor(
        private val scheduler: LocationScheduler,
    ) : ViewModel() {
        fun sendNow() = scheduler.syncNow()
    }

/** Sends one position as soon as the account is linked and access is granted, so no button is needed. */
@Composable
fun InitialLocationSend(
    enabled: Boolean,
    viewModel: InitialLocationViewModel = hiltViewModel(),
) {
    LaunchedEffect(enabled) { if (enabled) viewModel.sendNow() }
}
