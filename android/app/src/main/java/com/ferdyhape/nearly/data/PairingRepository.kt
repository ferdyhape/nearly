package com.ferdyhape.nearly.data

import com.ferdyhape.nearly.data.network.CreateLinkCodeResponse
import com.ferdyhape.nearly.data.network.NearlyApi
import com.ferdyhape.nearly.data.network.RecoverDeviceRequest
import com.ferdyhape.nearly.data.network.RedeemLinkCodeRequest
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

        /** F1: creates a new account and stores its device token. Returns
         * the recovery key, shown to the caller exactly once. */
        suspend fun createAccount(): String {
            val account = api.createAccount()
            tokenStore.deviceToken = account.deviceToken
            return account.recoveryKey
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

        /** F5: adds this device to the account the recovery key belongs to. */
        suspend fun recoverDevice(recoveryKey: String) {
            val result = api.recoverDevice(RecoverDeviceRequest(recoveryKey))
            tokenStore.deviceToken = result.deviceToken
        }

        private companion object {
            const val NOT_FOUND = 404
        }
    }
