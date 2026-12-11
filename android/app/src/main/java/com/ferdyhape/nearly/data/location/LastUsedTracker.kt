package com.ferdyhape.nearly.data.location

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** When the phone was last unlocked, if known; replaceable in tests. */
interface LastUsedSource {
    /** Epoch millis of the latest unlock seen, or null if none yet. */
    fun lastUsedMillis(): Long?
}

/**
 * Remembers when the phone was last unlocked, so each shared point can say "phone last used" (PRD 05).
 * It only listens for the unlock broadcast; nothing runs in the background and nothing is sent on its own.
 */
@Singleton
class LastUsedTracker
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : LastUsedSource {
        private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        fun start() {
            val receiver =
                object : BroadcastReceiver() {
                    override fun onReceive(
                        context: Context?,
                        intent: Intent?,
                    ) {
                        prefs.edit().putLong(KEY, System.currentTimeMillis()).apply()
                    }
                }
            context.registerReceiver(receiver, IntentFilter(Intent.ACTION_USER_PRESENT))
        }

        /** Epoch millis of the latest unlock seen, or null if none yet. */
        override fun lastUsedMillis(): Long? = if (prefs.contains(KEY)) prefs.getLong(KEY, 0L) else null

        private companion object {
            const val PREFS = "last_used"
            const val KEY = "unlock_at"
        }
    }
