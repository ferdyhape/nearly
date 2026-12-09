package com.ferdyhape.nearly.data.location

import com.ferdyhape.nearly.data.network.NearlyApi
import java.io.IOException
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** The partner's latest shared position (PRD 02 F2). */
data class PartnerSpot(
    val latitude: Double,
    val longitude: Double,
    val accuracyM: Float,
    val recordedAt: Instant,
)

sealed interface PartnerLookup {
    data class Found(
        val spot: PartnerSpot,
    ) : PartnerLookup

    /** The partner has not shared a position yet (HTTP 404). */
    data object None : PartnerLookup

    data object Failed : PartnerLookup
}

/** Fetches the partner's latest point once, on demand. It never polls. */
@Singleton
class PartnerLocationRepository
    @Inject
    constructor(
        private val api: NearlyApi,
    ) {
        suspend fun latest(): PartnerLookup =
            try {
                val response = api.getPartnerLocation()
                val body = response.body()
                val recordedAt = body?.let { runCatching { Instant.parse(it.recordedAt) }.getOrNull() }
                when {
                    response.code() == NOT_FOUND -> PartnerLookup.None
                    body == null || recordedAt == null -> PartnerLookup.Failed
                    else -> PartnerLookup.Found(PartnerSpot(body.latitude, body.longitude, body.accuracyM, recordedAt))
                }
            } catch (_: IOException) {
                PartnerLookup.Failed
            }

        private companion object {
            const val NOT_FOUND = 404
        }
    }

/** Marks a position older than this as "old" (PRD 02: stale label after 30 minutes). */
const val STALE_AFTER_MINUTES = 30L

private const val EARTH_RADIUS_M = 6_371_000.0
private const val DEGREES_TO_RADIANS = Math.PI / 180.0

/** Great-circle distance in metres between two points. */
fun distanceMeters(
    fromLat: Double,
    fromLng: Double,
    toLat: Double,
    toLng: Double,
): Double {
    val dLat = (toLat - fromLat) * DEGREES_TO_RADIANS
    val dLng = (toLng - fromLng) * DEGREES_TO_RADIANS
    val a =
        sin(dLat / 2) *
            sin(dLat / 2) +
            cos(fromLat * DEGREES_TO_RADIANS) *
            cos(toLat * DEGREES_TO_RADIANS) *
            sin(dLng / 2) *
            sin(dLng / 2)
    return EARTH_RADIUS_M * 2 * atan2(sqrt(a), sqrt(1 - a))
}
