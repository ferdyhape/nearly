package com.ferdyhape.nearly.data.places

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ferdyhape.nearly.data.network.PlaceEventRequest
import com.ferdyhape.nearly.data.network.PlacesApi
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@EntryPoint
@InstallIn(SingletonComponent::class)
interface GeofenceEntryPoint {
    fun placesApi(): PlacesApi
}

private fun transitionName(transition: Int): String? =
    when (transition) {
        Geofence.GEOFENCE_TRANSITION_ENTER -> "arrive"
        Geofence.GEOFENCE_TRANSITION_EXIT -> "leave"
        else -> null
    }

/** Forwards the system's arrive and leave transitions to the server, which tells the partner. */
class GeofenceReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val event = GeofencingEvent.fromIntent(intent)
        val kind = event?.takeIf { !it.hasError() }?.let { transitionName(it.geofenceTransition) } ?: return
        val ids = event.triggeringGeofences.orEmpty().map { it.requestId }
        val entry = EntryPointAccessors.fromApplication(context.applicationContext, GeofenceEntryPoint::class.java)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // A lost event is not retried; the system raises the next transition itself.
                ids.forEach { runCatching { entry.placesApi().placeEvent(PlaceEventRequest(it, kind)) } }
            } finally {
                pending.finish()
            }
        }
    }
}
