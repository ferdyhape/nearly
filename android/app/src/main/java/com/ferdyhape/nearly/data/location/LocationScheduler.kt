package com.ferdyhape.nearly.data.location

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** Starts and stops the periodic collection; it runs only while paired. */
@Singleton
class LocationScheduler
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        fun start() {
            val request = PeriodicWorkRequestBuilder<LocationWorker>(INTERVAL_MINUTES, TimeUnit.MINUTES).build()
            WorkManager
                .getInstance(context)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        fun stop() {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }

        private companion object {
            const val WORK_NAME = "nearly_location_collection"
            const val INTERVAL_MINUTES = 15L
        }
    }
