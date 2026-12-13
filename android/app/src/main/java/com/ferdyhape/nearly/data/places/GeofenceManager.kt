package com.ferdyhape.nearly.data.places

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.ferdyhape.nearly.data.controls.Place
import com.ferdyhape.nearly.data.controls.PlacesRepository
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Registers the shared places as system geofences (PRD 03). The system raises
 * the arrive and leave events itself, so there is no tracking of ours (spec Decision #6).
 */
@Singleton
class GeofenceManager
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val places: PlacesRepository,
    ) {
        /** Reloads the list from the server and re-registers it. */
        suspend fun syncFromServer() {
            places.places()?.let(::register)
        }

        @SuppressLint("MissingPermission")
        fun register(list: List<Place>) {
            val granted =
                ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION) ==
                    PackageManager.PERMISSION_GRANTED
            if (!granted) return
            // Re-registering with an unchanged list only risks a repeated "arrived"; the
            // boot count is part of the signature because a reboot clears the fences.
            val signature = signature(list)
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (prefs.getString(KEY_SIGNATURE, null) == signature) return
            val client = LocationServices.getGeofencingClient(context)
            client.removeGeofences(pendingIntent())
            if (list.isEmpty()) {
                prefs.edit().putString(KEY_SIGNATURE, signature).apply()
                return
            }
            val fences =
                list.take(MAX_FENCES).map {
                    Geofence
                        .Builder()
                        .setRequestId(it.id)
                        .setCircularRegion(it.latitude, it.longitude, it.radiusM.toFloat())
                        .setExpirationDuration(Geofence.NEVER_EXPIRE)
                        .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_EXIT)
                        .setNotificationResponsiveness(RESPONSIVENESS_MS)
                        .build()
                }
            val request =
                GeofencingRequest
                    .Builder()
                    .setInitialTrigger(0)
                    .addGeofences(fences)
                    .build()
            client
                .addGeofences(request, pendingIntent())
                .addOnSuccessListener { prefs.edit().putString(KEY_SIGNATURE, signature).apply() }
        }

        private fun signature(list: List<Place>): String {
            val boot = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)
            val body = list.take(MAX_FENCES).sortedBy { it.id }.joinToString("|") { "${it.id},${it.latitude},${it.longitude},${it.radiusM}" }
            return "$boot#$body"
        }

        private fun pendingIntent(): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                0,
                Intent(context, GeofenceReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )

        private companion object {
            const val MAX_FENCES = 50
            const val RESPONSIVENESS_MS = 5 * 60 * 1000
            const val PREFS = "geofences"
            const val KEY_SIGNATURE = "signature"
        }
    }
