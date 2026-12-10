package com.ferdyhape.nearly.data.location

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.ferdyhape.nearly.data.alerts.InboxRepository
import com.ferdyhape.nearly.data.places.GeofenceManager
import com.ferdyhape.nearly.data.widget.WidgetUpdater
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface LocationWorkerEntryPoint {
    fun locationRepository(): LocationRepository

    fun inboxRepository(): InboxRepository

    fun geofenceManager(): GeofenceManager

    fun partnerLocationRepository(): PartnerLocationRepository

    fun locationSource(): LocationSource

    fun widgetUpdater(): WidgetUpdater
}

/** The ~15-minute power-saving run (PRD 02 F5, spec Decision #23). */
class LocationWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val entry = EntryPointAccessors.fromApplication(applicationContext, LocationWorkerEntryPoint::class.java)
        entry.locationRepository().collectAndSend()
        entry.inboxRepository().pull()
        entry.geofenceManager().syncFromServer()
        entry.widgetUpdater().update(entry.partnerLocationRepository().latest(), entry.locationSource().lastKnownFix())
        // A failed send keeps its points; the next periodic run retries, so
        // there are no extra wake-ups.
        return Result.success()
    }
}
