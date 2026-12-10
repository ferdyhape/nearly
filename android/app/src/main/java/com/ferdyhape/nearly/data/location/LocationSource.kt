package com.ferdyhape.nearly.data.location

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/** A position as read from the phone. */
data class Fix(
    val latitude: Double,
    val longitude: Double,
    val accuracyM: Float,
    val timeMillis: Long,
)

/** Reads the phone's position once; replaceable in tests. */
interface LocationSource {
    /** The current position, or null when permission is missing or no fix is available. */
    suspend fun currentFix(precise: Boolean = false): Fix?

    /** The newest position the system already holds. Cheap: it never asks the hardware for a new fix. */
    fun lastKnownFix(): Fix?
}

/**
 * One balanced-power reading via FusedLocationProvider (ADR). It never
 * subscribes to continuous updates: the scheduled worker asks once per
 * run, so there is no precise tracking outside live mode (spec Decision #6).
 */
@Singleton
class FusedLocationSource
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : LocationSource {
        @SuppressLint("MissingPermission")
        override suspend fun currentFix(precise: Boolean): Fix? {
            val granted =
                ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_COARSE_LOCATION) ==
                    PackageManager.PERMISSION_GRANTED
            if (!granted) return null

            val client = LocationServices.getFusedLocationProviderClient(context)
            val fused = withTimeoutOrNull(FUSED_TIMEOUT_MS) { fresh(client, precise) ?: recentLast(client) }
            return fused ?: platformLast()
        }

        @SuppressLint("MissingPermission")
        override fun lastKnownFix(): Fix? {
            val granted =
                ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_COARSE_LOCATION) ==
                    PackageManager.PERMISSION_GRANTED
            return if (granted) platformLast() else null
        }

        /** Last resort without Play Services: the freshest cached position the system holds. */
        @SuppressLint("MissingPermission")
        private fun platformLast(): Fix? {
            val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            return manager
                .getProviders(true)
                .mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
                .filter { ageMillis(it) <= MAX_LAST_AGE_MS }
                .minByOrNull { ageMillis(it) }
                ?.toFix()
        }

        @SuppressLint("MissingPermission")
        private suspend fun fresh(
            client: FusedLocationProviderClient,
            precise: Boolean,
        ): Fix? {
            val cancel = CancellationTokenSource()
            return suspendCancellableCoroutine { continuation ->
                continuation.invokeOnCancellation { cancel.cancel() }
                client
                    .getCurrentLocation(
                        if (precise) Priority.PRIORITY_HIGH_ACCURACY else Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                        cancel.token,
                    ).addOnSuccessListener { continuation.resume(it?.toFix()) }
                    .addOnFailureListener { continuation.resume(null) }
            }
        }

        /** A cached position is fine as a fallback only while it is still recent. */
        @SuppressLint("MissingPermission")
        private suspend fun recentLast(client: FusedLocationProviderClient): Fix? =
            suspendCancellableCoroutine { continuation ->
                client.lastLocation
                    .addOnSuccessListener { location ->
                        val ageMs = location?.let { ageMillis(it) } ?: Long.MAX_VALUE
                        continuation.resume(location?.takeIf { ageMs <= MAX_LAST_AGE_MS }?.toFix())
                    }.addOnFailureListener { continuation.resume(null) }
            }

        private fun ageMillis(location: Location): Long =
            (SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos) / NANOS_PER_MS

        private fun Location.toFix() = Fix(latitude, longitude, accuracy, time)

        private companion object {
            const val MAX_LAST_AGE_MS = 20 * 60 * 1000L
            const val NANOS_PER_MS = 1_000_000L
            const val FUSED_TIMEOUT_MS = 15_000L
        }
    }
