package com.ferdyhape.nearly.data.alerts

import com.ferdyhape.nearly.data.live.LiveTracker
import com.ferdyhape.nearly.data.network.ControlsApi
import com.ferdyhape.nearly.data.push.PushRegistrar
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Takes the mailbox the server holds for me (it is deleted once taken, never a log: spec Decision #14),
 * shows each message as a notification and starts a live session when my partner asked for one.
 */
@Singleton
class InboxRepository
    @Inject
    constructor(
        private val api: ControlsApi,
        private val notifier: AlertNotifier,
        private val live: LiveTracker,
        private val push: PushRegistrar,
    ) {
        suspend fun pull() {
            push.registerIfNeeded()
            try {
                val items =
                    api
                        .inbox()
                        .body()
                        ?.items
                        .orEmpty()
                if (items.isEmpty()) return
                items.forEach { notifier.show(it.kind, it.body, it.id.toInt()) }
                if (items.any { it.kind == "live" }) live.start()
                api.ackInbox(items.maxOf { it.id })
            } catch (_: IOException) {
                // Offline: the server keeps the messages for the next pull.
            }
        }
    }
