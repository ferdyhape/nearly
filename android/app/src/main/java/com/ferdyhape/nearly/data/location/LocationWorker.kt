package com.ferdyhape.nearly.data.location

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface LocationWorkerEntryPoint {
    fun locationRepository(): LocationRepository
}

/** The ~15-minute power-saving run (PRD 02 F5, spec Decision #23). */
class LocationWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        EntryPointAccessors
            .fromApplication(applicationContext, LocationWorkerEntryPoint::class.java)
            .locationRepository()
            .collectAndSend()
        // A failed send keeps its points; the next periodic run retries, so
        // there are no extra wake-ups.
        return Result.success()
    }
}
