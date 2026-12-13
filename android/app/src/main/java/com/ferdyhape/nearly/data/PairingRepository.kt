package com.ferdyhape.nearly.data

import com.ferdyhape.nearly.data.network.AuthRequest
import com.ferdyhape.nearly.data.network.CreateLinkCodeResponse
import com.ferdyhape.nearly.data.network.GoogleRequest
import com.ferdyhape.nearly.data.network.NearlyApi
import com.ferdyhape.nearly.data.network.RedeemLinkCodeRequest
import com.ferdyhape.nearly.data.network.TokenResponse
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

/** Talks to the Pairing & Account endpoints and to [TokenStore]; a
 * ViewModel never calls [NearlyApi] directly. */
@Singleton
class PairingRepository
    @Inject
    constructor(
        private val api: NearlyApi,
        private val tokenStore: TokenStore,
    ) {
        val hasAccount: Boolean
            get() = tokenStore.deviceToken != null

        /** Sign-in step 1 of a new account: the server emails a 6-digit code. */
        suspend fun register(
            email: String,
            password: String,
        ) = check(api.register(AuthRequest(email = email, password = password)))

        /** Step 2: the emailed code creates the account and signs this device in. */
        suspend fun verifyRegister(
            email: String,
            code: String,
        ) = store(api.verifyRegister(AuthRequest(email = email, code = code)))

        suspend fun login(
            email: String,
            password: String,
        ) = store(api.login(AuthRequest(email = email, password = password)))

        /** Signs in (or creates the account) with a Google ID token the server verifies. */
        suspend fun loginWithGoogle(idToken: String) = store(api.googleSignIn(GoogleRequest(idToken)))

        /** Always succeeds for a well-formed email, known or not. */
        suspend fun forgotPassword(email: String) = check(api.forgotPassword(AuthRequest(email = email)))

        /** Sets the new password; every older device is signed out and this one signs in. */
        suspend fun resetPassword(
            email: String,
            code: String,
            newPassword: String,
        ) = store(api.resetPassword(AuthRequest(email = email, code = code, newPassword = newPassword)))

        /** Signs this device out; the token is dropped even if the server cannot be reached. */
        suspend fun signOut() {
            runCatching { api.logout() }
            tokenStore.clearDeviceToken()
        }

        /** The signed-in email, or null when it cannot be read. */
        suspend fun email(): String? = runCatching { api.getAccount().body()?.email }.getOrNull()

        /** The server no longer knows this device. */
        fun forgetDevice() = tokenStore.clearDeviceToken()

        private fun check(response: Response<Unit>) {
            if (!response.isSuccessful) throw AuthException.from(response.code())
        }

        private fun store(response: Response<TokenResponse>) {
            val token = response.body()?.deviceToken
            if (!response.isSuccessful || token == null) throw AuthException.from(response.code())
            tokenStore.deviceToken = token
        }

        /** F2 (creator's half): a code for the partner to redeem. */
        suspend fun createLinkCode(): CreateLinkCodeResponse = api.createLinkCode()

        /** F2 (redeemer's half). */
        suspend fun redeemLinkCode(code: String) {
            val response = api.redeemLinkCode(RedeemLinkCodeRequest(code))
            if (!response.isSuccessful) throw PairingException.from(response.code())
        }

        /** F3: this device's own pair, or null once unlinked or if never paired. */
        suspend fun currentPairId(): String? {
            val response = api.getPair()
            if (response.code() == NOT_FOUND) return null
            if (!response.isSuccessful) throw PairingException.from(response.code())
            return response.body()?.pairId
        }

        /** F4. */
        suspend fun unlink() {
            val response = api.unlink()
            if (!response.isSuccessful && response.code() != NOT_FOUND) {
                throw PairingException.from(response.code())
            }
        }

        private companion object {
            const val NOT_FOUND = 404
        }
    }
