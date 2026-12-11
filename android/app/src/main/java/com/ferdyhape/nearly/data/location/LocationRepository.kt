package com.ferdyhape.nearly.data.location

import android.util.Log
import com.ferdyhape.nearly.data.network.NearlyApi
import com.ferdyhape.nearly.data.network.PointRequest
import com.ferdyhape.nearly.data.network.PostLocationsRequest
import java.io.IOException
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/** How one collect-and-send run ended. */
enum class SyncResult { Done, RetryLater }

/**
 * Power-saving collection (PRD 02 F5) and offline queue (F6): each run adds
 * one point to the local queue and then sends everything queued, oldest
 * first. A failed send keeps the points for the next run.
 */
@Singleton
class LocationRepository
    @Inject
    constructor(
        private val battery: BatteryReader,
        private val lastUsed: LastUsedSource,
        private val source: LocationSource,
        private val dao: PendingPointDao,
        private val api: NearlyApi,
    ) {
        /** Plain-text outcome of the latest run, shown by the debug "Send location now" button. */
        @Volatile
        var lastReport: String = ""
            private set

        suspend fun collectAndSend(precise: Boolean = false): SyncResult {
            val current = source.currentFix(precise)
            lastReport = if (current == null) "No position from the phone" else "Got a position"
            Log.d(TAG, "fix=${current != null}")
            current?.let { fix ->
                dao.insert(
                    PendingPoint(
                        latitude = fix.latitude,
                        longitude = fix.longitude,
                        accuracyM = fix.accuracyM,
                        recordedAtMillis = fix.timeMillis,
                        batteryPct = battery.percent(),
                        lastUsedAtMillis = lastUsed.lastUsedMillis(),
                    ),
                )
            }
            return flush()
        }

        /** Drops queued points, e.g. after unlinking, so none is sent to a later pair. */
        suspend fun clearQueue() = dao.clear()

        private suspend fun flush(): SyncResult {
            var batch = dao.oldest(BATCH_SIZE)
            while (batch.isNotEmpty()) {
                if (!send(batch)) return SyncResult.RetryLater
                dao.delete(batch.map { it.id })
                batch = dao.oldest(BATCH_SIZE)
            }
            return SyncResult.Done
        }

        /** True when the batch can be dropped: accepted, or rejected as invalid (400). */
        private suspend fun send(batch: List<PendingPoint>): Boolean =
            try {
                val response = api.postLocations(PostLocationsRequest(batch.map { it.toRequest() }))
                Log.d(TAG, "sent ${batch.size} point(s): HTTP ${response.code()}")
                lastReport = "$lastReport; sent ${batch.size} point(s): HTTP ${response.code()}"
                // Not paired (409), signed out (401) or server trouble: keep the points.
                response.isSuccessful || response.code() == BAD_REQUEST
            } catch (e: IOException) {
                Log.d(TAG, "send failed: ${e.javaClass.simpleName}")
                lastReport = "$lastReport; send failed: ${e.javaClass.simpleName}"
                false
            }

        private fun PendingPoint.toRequest() =
            PointRequest(
                latitude = latitude,
                longitude = longitude,
                accuracyM = accuracyM,
                recordedAt = Instant.ofEpochMilli(recordedAtMillis).toString(),
                batteryPct = batteryPct,
                lastUsedAt = lastUsedAtMillis?.let { Instant.ofEpochMilli(it).toString() },
            )

        private companion object {
            const val BATCH_SIZE = 100
            const val BAD_REQUEST = 400
            const val TAG = "NearlyLocation"
        }
    }
