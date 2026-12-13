package com.ferdyhape.nearly.data.location

import com.ferdyhape.nearly.BuildConfig
import com.ferdyhape.nearly.data.network.NearlyApi
import com.ferdyhape.nearly.data.network.PartnerPointResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.time.Instant
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.coroutineContext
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
    val batteryPct: Int? = null,
    val lastUsed: Instant? = null,
    val address: String = "",
    val placeName: String = "",
    val liveUntil: Instant? = null,
    val moving: Boolean = false,
    val stationarySince: Instant? = null,
)

sealed interface PartnerLookup {
    data class Found(
        val spot: PartnerSpot,
    ) : PartnerLookup

    /** The partner paused sharing; nothing else is known (PRD 08). */
    data object Paused : PartnerLookup

    /** The partner has not shared a position yet (HTTP 404). */
    data object None : PartnerLookup

    data object Failed : PartnerLookup
}

/** Fetches the partner's latest point once, on demand; during live it can also follow the optional stream. */
@Singleton
class PartnerLocationRepository
    @Inject
    constructor(
        private val api: NearlyApi,
        private val client: OkHttpClient,
        private val json: Json,
    ) {
        @Volatile private var streamMissing = false

        /**
         * Follows the server's live stream (Decision #59) and calls [onSpot] for each new point.
         * Returns false at once when the server has no stream (cached until restart) so the caller
         * keeps polling; returns true when a stream ran and then ended.
         */
        suspend fun followStream(onSpot: (PartnerSpot) -> Unit): Boolean {
            if (streamMissing) return false
            return withContext(Dispatchers.IO) {
                val request = Request.Builder().url(BuildConfig.BASE_URL + "locations/partner/stream").build()
                val call = client.newBuilder().readTimeout(STREAM_READ_TIMEOUT_S, TimeUnit.SECONDS).build().newCall(request)
                val job = coroutineContext[Job]
                val handle = job?.invokeOnCompletion { call.cancel() }
                try {
                    call.execute().use { response ->
                        if (response.code == NOT_FOUND) {
                            streamMissing = true
                            return@withContext false
                        }
                        val source = response.body?.source() ?: return@withContext false
                        if (!response.isSuccessful) return@withContext false
                        while (true) {
                            val line = source.readUtf8Line() ?: break
                            if (!line.startsWith("data: ")) continue
                            val body = runCatching { json.decodeFromString<PartnerPointResponse>(line.removePrefix("data: ")) }.getOrNull()
                            val at = body?.recordedAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
                            if (body != null && !body.paused && at != null) onSpot(body.toSpot(at))
                        }
                    }
                    true
                } catch (_: IOException) {
                    false
                } finally {
                    handle?.dispose()
                }
            }
        }

        suspend fun latest(): PartnerLookup =
            try {
                val response = api.getPartnerLocation()
                val body = response.body()
                val recordedAt = body?.recordedAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
                when {
                    response.code() == NOT_FOUND -> PartnerLookup.None
                    body == null -> PartnerLookup.Failed
                    body.paused -> PartnerLookup.Paused
                    recordedAt == null -> PartnerLookup.Failed
                    else -> PartnerLookup.Found(body.toSpot(recordedAt))
                }
            } catch (_: IOException) {
                PartnerLookup.Failed
            }

        private fun PartnerPointResponse.toSpot(recordedAt: Instant) =
            PartnerSpot(
                latitude = latitude,
                longitude = longitude,
                accuracyM = accuracyM,
                recordedAt = recordedAt,
                batteryPct = batteryPct,
                lastUsed = lastUsedAt?.let { runCatching { Instant.parse(it) }.getOrNull() },
                address = address,
                placeName = placeName,
                liveUntil = liveUntil?.let { runCatching { Instant.parse(it) }.getOrNull() },
                moving = movement == "moving",
                stationarySince = stationarySince?.let { runCatching { Instant.parse(it) }.getOrNull() },
            )

        private companion object {
            const val NOT_FOUND = 404
            const val STREAM_READ_TIMEOUT_S = 70L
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
