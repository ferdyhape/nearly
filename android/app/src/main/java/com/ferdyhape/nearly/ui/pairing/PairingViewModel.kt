package com.ferdyhape.nearly.ui.pairing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.PairingException
import com.ferdyhape.nearly.data.PairingRepository
import com.ferdyhape.nearly.data.ProfileRepository
import com.ferdyhape.nearly.data.location.LocationRepository
import com.ferdyhape.nearly.data.location.LocationScheduler
import com.ferdyhape.nearly.ui.components.Toaster
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Screen state for the Pairing & Account module (PRD 01, F1–F5). */
sealed interface PairingUiState {
    data object Loading : PairingUiState

    /** The first read failed (network or server); the screen offers a retry. */
    data object LoadFailed : PairingUiState

    data object NoAccount : PairingUiState

    /** The server no longer recognizes this device (mockup "unauth"). */
    data object Unrecognized : PairingUiState

    data class ShowRecoveryKey(
        val recoveryKey: String,
    ) : PairingUiState

    /** The account has no name yet; the profile step comes before linking. */
    data object NeedsProfile : PairingUiState

    data class NotPaired(
        val linkCode: String? = null,
        val linkCodeExpiresAt: String? = null,
    ) : PairingUiState

    data class Paired(
        val pairId: String,
    ) : PairingUiState
}

/** What went wrong; the screen maps each to a translated message. */
enum class PairingError { InvalidOrUsedCode, AlreadyPaired, Unauthorized, Server, Network }

/** A field the error should appear under, instead of a snackbar. */
enum class PairingField { LinkCode, RecoveryKey }

data class FieldError(
    val field: PairingField,
    val error: PairingError,
)

@HiltViewModel
class PairingViewModel
    @Inject
    constructor(
        private val repository: PairingRepository,
        private val profileRepository: ProfileRepository,
        private val locationScheduler: LocationScheduler,
        private val locationRepository: LocationRepository,
        private val toaster: Toaster,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow<PairingUiState>(PairingUiState.Loading)
        val uiState: StateFlow<PairingUiState> = _uiState.asStateFlow()

        private val _error = MutableStateFlow<PairingError?>(null)
        val error: StateFlow<PairingError?> = _error.asStateFlow()

        private val _fieldError = MutableStateFlow<FieldError?>(null)
        val fieldError: StateFlow<FieldError?> = _fieldError.asStateFlow()

        private val _busy = MutableStateFlow(false)
        val busy: StateFlow<Boolean> = _busy.asStateFlow()

        init {
            refresh()
            viewModelScope.launch {
                // Collection runs only while paired; unlinking drops queued points.
                _uiState.collect { state ->
                    when (state) {
                        is PairingUiState.Paired -> locationScheduler.start()
                        is PairingUiState.NotPaired -> {
                            locationScheduler.stop()
                            locationRepository.clearQueue()
                        }
                        else -> Unit
                    }
                }
            }
        }

        /** Re-reads whether this device is paired; also how this screen
         * returns to [PairingUiState.NotPaired] after F2/F4 succeed. */
        fun refresh() {
            viewModelScope.launch {
                if (_uiState.value is PairingUiState.LoadFailed) _uiState.value = PairingUiState.Loading
                if (!repository.hasAccount) {
                    _uiState.value = PairingUiState.NoAccount
                    return@launch
                }
                runCatching {
                    val pairId = repository.currentPairId()
                    when {
                        pairId != null -> PairingUiState.Paired(pairId)
                        profileRepository.mine().name.isBlank() -> PairingUiState.NeedsProfile
                        else -> PairingUiState.NotPaired()
                    }
                }.onSuccess { _uiState.value = it }
                    .onFailure {
                        _uiState.value =
                            if (it === PairingException.Unauthorized) {
                                PairingUiState.Unrecognized
                            } else {
                                PairingUiState.LoadFailed
                            }
                    }
            }
        }

        /** One quiet check while the link code is on screen: moves to
         * [PairingUiState.Paired] once the partner has redeemed it. Network
         * errors are ignored here; the next tick retries. */
        suspend fun checkRedeemed() {
            runCatching { repository.currentPairId() }
                .getOrNull()
                ?.let { _uiState.value = PairingUiState.Paired(it) }
        }

        /** One quiet check while the paired screen is visible: returns to
         * [PairingUiState.NotPaired] once the partner has unlinked. Network
         * errors are ignored here; the next tick retries. */
        suspend fun checkStillPaired() {
            val result = runCatching { repository.currentPairId() }
            if (result.isSuccess && result.getOrNull() == null) {
                _uiState.value = PairingUiState.NotPaired()
            }
        }

        fun createAccount() =
            act {
                _uiState.value = PairingUiState.ShowRecoveryKey(repository.createAccount())
            }

        /** The user has confirmed they saved the recovery key elsewhere;
         * it is never shown again. The profile step comes next (PRD 01 US2). */
        fun confirmRecoveryKeySaved() = refresh()

        fun createLinkCode() =
            act {
                val result = repository.createLinkCode()
                _uiState.value = PairingUiState.NotPaired(result.code, result.expiresAt)
            }

        fun redeemLinkCode(code: String) =
            act(PairingField.LinkCode) {
                repository.redeemLinkCode(code)
                refresh()
            }

        fun unlink() =
            act {
                repository.unlink()
                refresh()
            }

        fun recoverDevice(recoveryKey: String) =
            act(PairingField.RecoveryKey) {
                repository.recoverDevice(recoveryKey)
                toaster.show(R.string.toast_account_restored)
                refresh()
            }

        /** Clears the snackbar error, or the error under [field] while the user edits it. */
        fun dismissError(field: PairingField? = null) {
            if (field == null) {
                _error.value = null
            } else if (_fieldError.value?.field == field) {
                _fieldError.value = null
            }
        }

        /** Runs one user action at a time so a double tap cannot submit twice.
         * A failure shows under [field] when it is about that input, else as a snackbar. */
        private fun act(
            field: PairingField? = null,
            block: suspend () -> Unit,
        ) {
            if (_busy.value) return
            _busy.value = true
            _error.value = null
            _fieldError.value = null
            viewModelScope.launch {
                runCatching { block() }.onFailure { t ->
                    val error = t.toPairingError()
                    val inline = error != PairingError.Network && error != PairingError.Server
                    if (field != null && inline) _fieldError.value = FieldError(field, error) else _error.value = error
                }
                _busy.value = false
            }
        }
    }

private fun Throwable.toPairingError(): PairingError =
    when (this) {
        PairingException.InvalidOrUsedCode -> PairingError.InvalidOrUsedCode
        PairingException.AlreadyPaired -> PairingError.AlreadyPaired
        PairingException.Unauthorized -> PairingError.Unauthorized
        is PairingException -> PairingError.Server
        else -> PairingError.Network
    }
