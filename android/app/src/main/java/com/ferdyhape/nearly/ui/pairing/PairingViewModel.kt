package com.ferdyhape.nearly.ui.pairing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ferdyhape.nearly.data.PairingException
import com.ferdyhape.nearly.data.PairingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Screen state for the Pairing & Account module (PRD 01, F1–F5). */
sealed interface PairingUiState {
    data object Loading : PairingUiState

    data object NoAccount : PairingUiState

    data class ShowRecoveryKey(
        val recoveryKey: String,
    ) : PairingUiState

    data class NotPaired(
        val linkCode: String? = null,
        val linkCodeExpiresAt: String? = null,
    ) : PairingUiState

    data class Paired(
        val pairId: String,
    ) : PairingUiState
}

@HiltViewModel
class PairingViewModel
    @Inject
    constructor(
        private val repository: PairingRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow<PairingUiState>(PairingUiState.Loading)
        val uiState: StateFlow<PairingUiState> = _uiState.asStateFlow()

        private val _errorMessage = MutableStateFlow<String?>(null)
        val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

        init {
            refresh()
        }

        /** Re-reads whether this device is paired; also how this screen
         * returns to [PairingUiState.NotPaired] after F2/F4 succeed. */
        fun refresh() {
            viewModelScope.launch {
                if (!repository.hasAccount) {
                    _uiState.value = PairingUiState.NoAccount
                    return@launch
                }
                runCatching { repository.currentPairId() }
                    .onSuccess { pairId ->
                        _uiState.value =
                            if (pairId != null) {
                                PairingUiState.Paired(pairId)
                            } else {
                                PairingUiState.NotPaired()
                            }
                    }.onFailure(::showError)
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

        fun createAccount() {
            viewModelScope.launch {
                runCatching { repository.createAccount() }
                    .onSuccess { recoveryKey -> _uiState.value = PairingUiState.ShowRecoveryKey(recoveryKey) }
                    .onFailure(::showError)
            }
        }

        /** The user has confirmed they saved the recovery key elsewhere;
         * it is never shown again. */
        fun confirmRecoveryKeySaved() {
            _uiState.value = PairingUiState.NotPaired()
        }

        fun createLinkCode() {
            viewModelScope.launch {
                runCatching { repository.createLinkCode() }
                    .onSuccess { result ->
                        _uiState.value = PairingUiState.NotPaired(result.code, result.expiresAt)
                    }.onFailure(::showError)
            }
        }

        fun redeemLinkCode(code: String) {
            viewModelScope.launch {
                runCatching { repository.redeemLinkCode(code) }
                    .onSuccess { refresh() }
                    .onFailure(::showError)
            }
        }

        fun unlink() {
            viewModelScope.launch {
                runCatching { repository.unlink() }
                    .onSuccess { refresh() }
                    .onFailure(::showError)
            }
        }

        fun recoverDevice(recoveryKey: String) {
            viewModelScope.launch {
                runCatching { repository.recoverDevice(recoveryKey) }
                    .onSuccess { refresh() }
                    .onFailure(::showError)
            }
        }

        fun dismissError() {
            _errorMessage.value = null
        }

        private fun showError(t: Throwable) {
            _errorMessage.value =
                when (t) {
                    is PairingException -> t.message
                    else -> "Couldn't reach the server. Check your connection and try again."
                }
        }
    }
