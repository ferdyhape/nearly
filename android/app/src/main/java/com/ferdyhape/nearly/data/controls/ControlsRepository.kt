package com.ferdyhape.nearly.data.controls

import com.ferdyhape.nearly.data.network.ControlsApi
import com.ferdyhape.nearly.data.network.ControlsResponse
import com.ferdyhape.nearly.data.network.DEFAULT_RETENTION_DAYS
import com.ferdyhape.nearly.data.network.PauseRequest
import com.ferdyhape.nearly.data.network.RetentionRequest
import java.io.IOException
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/** My own sharing state (PRD 08, PRD 04). */
data class MyControls(
    val paused: Boolean,
    val pausedUntil: Instant?,
    val liveUntil: Instant?,
    val retentionDays: Int = DEFAULT_RETENTION_DAYS,
)

sealed interface LiveResult {
    data class Started(
        val until: Instant?,
    ) : LiveResult

    /** A session was already running; the request was ignored (spec Decision #38). */
    data object Ignored : LiveResult

    data object PartnerPaused : LiveResult

    data object SelfPaused : LiveResult

    data object Failed : LiveResult
}

/** One recorded position, for the trail (PRD 06). */
data class TrailPoint(
    val latitude: Double,
    val longitude: Double,
    val time: Instant,
)

/** Places, pause, live and history calls. Network trouble becomes null or false, never a crash. */
@Singleton
class ControlsRepository
    @Inject
    constructor(
        private val api: ControlsApi,
    ) {
        suspend fun controls(): MyControls? = call { api.controls() }?.body()?.toControls()

        suspend fun pause(minutes: Int): MyControls? = call { api.pause(PauseRequest(minutes)) }?.body()?.toControls()

        suspend fun resume(): MyControls? = call { api.resume() }?.body()?.toControls()

        suspend fun requestLive(): LiveResult {
            val response = call { api.requestLive() } ?: return LiveResult.Failed
            return when {
                response.code() == LOCKED -> LiveResult.PartnerPaused
                response.code() == CONFLICT -> LiveResult.SelfPaused
                !response.isSuccessful -> LiveResult.Failed
                response.body()?.started == true -> LiveResult.Started(response.body()?.liveUntil?.toInstant())
                else -> LiveResult.Ignored
            }
        }

        /** The trail of [mine] (me) or my partner over the last [hours] hours; null on failure or while paused. */
        suspend fun history(
            mine: Boolean,
            hours: Int,
        ): List<TrailPoint>? {
            val response = call { api.history(if (mine) "me" else "partner", hours) } ?: return null
            return response.body()?.points?.mapNotNull { p ->
                p.recordedAt?.toInstant()?.let { TrailPoint(p.latitude, p.longitude, it) }
            }
        }

        suspend fun setRetention(days: Int): MyControls? =
            call { api.setRetention(RetentionRequest(days)) }?.takeIf { it.isSuccessful }?.body()?.toControls()

        suspend fun deleteMyData(): Boolean = call { api.deleteMyData() }?.isSuccessful == true

        private suspend fun <T> call(block: suspend () -> retrofit2.Response<T>): retrofit2.Response<T>? =
            try {
                block()
            } catch (_: IOException) {
                null
            }

        private fun ControlsResponse.toControls(): MyControls {
            val live = liveUntil?.toInstant()
            return MyControls(paused, until?.toInstant(), live, retentionDays)
        }

        private fun String.toInstant(): Instant? = runCatching { Instant.parse(this) }.getOrNull()

        private companion object {
            const val CONFLICT = 409
            const val LOCKED = 423
        }
    }
