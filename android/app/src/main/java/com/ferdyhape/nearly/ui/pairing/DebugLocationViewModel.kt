package com.ferdyhape.nearly.ui.pairing

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ferdyhape.nearly.data.location.LocationRepository
import com.ferdyhape.nearly.ui.theme.Dimens
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DebugLocationViewModel
    @Inject
    constructor(
        private val locationRepository: LocationRepository,
    ) : ViewModel() {
        private val _report = MutableStateFlow<String?>(null)
        val report: StateFlow<String?> = _report.asStateFlow()

        fun sendNow() {
            viewModelScope.launch {
                _report.value = "Working..."
                locationRepository.collectAndSend()
                _report.value = locationRepository.lastReport
            }
        }
    }

/** Development aid, shown in debug builds only: sends one location now and shows the outcome. */
@Composable
fun DebugSendLocation(viewModel: DebugLocationViewModel = hiltViewModel()) {
    val report by viewModel.report.collectAsState()
    OutlinedButton(
        onClick = viewModel::sendNow,
        modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.ButtonHeight),
    ) {
        Text("[debug] Send location now")
    }
    report?.let {
        Text(
            text = it,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
