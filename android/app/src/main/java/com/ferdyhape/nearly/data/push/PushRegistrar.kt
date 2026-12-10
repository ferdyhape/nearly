package com.ferdyhape.nearly.data.push

import android.content.Context
import com.ferdyhape.nearly.data.network.PushApi
import com.ferdyhape.nearly.data.network.PushTokenRequest
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

/**
 * Tells the server which FCM token wakes this phone (spec Decision #7). The token only wakes the
 * phone so it pulls its inbox; it never carries content. It is sent again only when it changes.
 */
@Singleton
class PushRegistrar
    @Inject
    constructor(
        @ApplicationContext context: Context,
        private val api: PushApi,
    ) {
        private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        /** Registers the current token if the server does not have it yet; safe to call often. */
        suspend fun registerIfNeeded() {
            val token = currentToken() ?: return
            if (prefs.getString(KEY_SENT, null) == token) return
            send(token)
        }

        /** Called when FCM issues a new token. */
        suspend fun onNewToken(token: String) = send(token)

        private suspend fun send(token: String) {
            try {
                if (api.setPushToken(PushTokenRequest(token)).isSuccessful) {
                    prefs.edit().putString(KEY_SENT, token).apply()
                }
            } catch (_: IOException) {
                // Offline or not signed in yet: the next call retries.
            }
        }

        private suspend fun currentToken(): String? =
            suspendCoroutine { cont ->
                FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                    cont.resume(if (task.isSuccessful) task.result else null)
                }
            }

        private companion object {
            const val PREFS = "push"
            const val KEY_SENT = "sent_token"
        }
    }
