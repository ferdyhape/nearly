package com.ferdyhape.nearly.data.push

import com.ferdyhape.nearly.data.alerts.InboxRepository
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

/** Reacts to the content-free wake-up from the server by pulling the inbox (spec Decision #7). */
@AndroidEntryPoint
class NearlyMessagingService : FirebaseMessagingService() {
    @Inject lateinit var inbox: InboxRepository

    @Inject lateinit var registrar: PushRegistrar

    override fun onMessageReceived(message: RemoteMessage) {
        // A high-priority message gets about 20 seconds of work.
        runBlocking { withTimeoutOrNull(PULL_TIMEOUT_MS) { inbox.pull() } }
    }

    override fun onNewToken(token: String) {
        runBlocking { withTimeoutOrNull(PULL_TIMEOUT_MS) { registrar.onNewToken(token) } }
    }

    private companion object {
        const val PULL_TIMEOUT_MS = 15_000L
    }
}
