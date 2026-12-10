package com.ferdyhape.nearly.data.live

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Starts the short precise-tracking session my partner asked for (PRD 04, spec Decision #6). */
@Singleton
class LiveTracker
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        fun start() {
            runCatching { ContextCompat.startForegroundService(context, Intent(context, LiveService::class.java)) }
        }
    }
