package com.ferdyhape.nearly.data

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Holds the one secret this app keeps across restarts: the device's bearer
 * token (PRD 01, F1/F5). There is no password to store, and the recovery
 * key is shown once and never persisted here — forcing it to actually be
 * backed up, matching spec Decision #22's intent.
 */
@Singleton
class TokenStore
    @Inject
    constructor(
        @ApplicationContext context: Context,
    ) {
        private val prefs by lazy {
            val masterKey = MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
            EncryptedSharedPreferences.create(
                context,
                "nearly_secrets",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
        }

        var deviceToken: String?
            get() = prefs.getString(KEY_DEVICE_TOKEN, null)
            set(value) = prefs.edit().putString(KEY_DEVICE_TOKEN, value).apply()

        fun clearDeviceToken() = prefs.edit().remove(KEY_DEVICE_TOKEN).apply()

        private companion object {
            const val KEY_DEVICE_TOKEN = "device_token"
        }
    }
