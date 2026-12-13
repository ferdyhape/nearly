package com.ferdyhape.nearly.ui.pairing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.AuthException
import com.ferdyhape.nearly.data.PairingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** What went wrong on a sign-in form; each maps to one translated line under the form. */
enum class AuthError(
    val messageRes: Int,
) {
    InvalidInput(R.string.auth_error_invalid_input),
    WrongLogin(R.string.auth_error_wrong_login),
    EmailTaken(R.string.auth_error_email_taken),
    BadCode(R.string.auth_error_bad_code),
    TooSoon(R.string.auth_error_too_soon),
    Unavailable(R.string.auth_error_unavailable),
    GoogleFailed(R.string.auth_error_google),
    Server(R.string.pairing_error_server),
    Network(R.string.pairing_error_network),
}

/** Email sign-in, sign-up, code check and password reset (PRD 01, Decision #62). */
@HiltViewModel
class AuthViewModel
    @Inject
    constructor(
        private val repository: PairingRepository,
    ) : ViewModel() {
        private val _busy = MutableStateFlow(false)
        val busy: StateFlow<Boolean> = _busy.asStateFlow()

        private val _error = MutableStateFlow<AuthError?>(null)
        val error: StateFlow<AuthError?> = _error.asStateFlow()

        fun clearError() {
            _error.value = null
        }

        fun login(
            email: String,
            password: String,
            onSignedIn: () -> Unit,
        ) = run(onSignedIn, Rejected.AsLogin) { repository.login(email, password) }

        /** Asks the server to email a code; [onSent] moves the form to the code step. */
        fun register(
            email: String,
            password: String,
            onSent: () -> Unit,
        ) = run(onSent, Rejected.AsInput) { repository.register(email, password) }

        fun verifyRegister(
            email: String,
            code: String,
            onSignedIn: () -> Unit,
        ) = run(onSignedIn, Rejected.AsCode) { repository.verifyRegister(email, code) }

        /** Signs in with the ID token from the system Google picker. */
        fun google(
            idToken: String,
            onSignedIn: () -> Unit,
        ) = run(onSignedIn, Rejected.AsLogin) { repository.loginWithGoogle(idToken) }

        /** The picker failed for a reason that is not the user backing out. */
        fun googleFailed() {
            _error.value = AuthError.GoogleFailed
        }

        fun forgot(
            email: String,
            onSent: () -> Unit,
        ) = run(onSent, Rejected.AsInput) { repository.forgotPassword(email) }

        fun reset(
            email: String,
            code: String,
            newPassword: String,
            onSignedIn: () -> Unit,
        ) = run(onSignedIn, Rejected.AsCode) { repository.resetPassword(email, code, newPassword) }

        /** A 400 means different things per form, so the caller says which. */
        private enum class Rejected(
            val error: AuthError,
        ) {
            AsInput(AuthError.InvalidInput),
            AsLogin(AuthError.InvalidInput),
            AsCode(AuthError.BadCode),
        }

        /** One request at a time so a double tap cannot submit twice. */
        private fun run(
            onSuccess: () -> Unit,
            rejected: Rejected,
            block: suspend () -> Unit,
        ) {
            if (_busy.value) return
            _busy.value = true
            _error.value = null
            viewModelScope.launch {
                runCatching { block() }
                    .onSuccess { onSuccess() }
                    .onFailure { _error.value = it.toAuthError(rejected.error) }
                _busy.value = false
            }
        }
    }

private fun Throwable.toAuthError(rejected: AuthError): AuthError =
    when (this) {
        AuthException.Rejected -> rejected
        AuthException.BadCredentials -> AuthError.WrongLogin
        AuthException.EmailTaken -> AuthError.EmailTaken
        AuthException.TooSoon -> AuthError.TooSoon
        AuthException.Unavailable -> AuthError.Unavailable
        is AuthException -> AuthError.Server
        else -> AuthError.Network
    }
