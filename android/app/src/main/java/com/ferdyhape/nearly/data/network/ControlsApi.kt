package com.ferdyhape.nearly.data.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Inbox, pause, live and history endpoints (PRD 03, 04, 06, 08). */
interface ControlsApi {
    @GET("inbox")
    suspend fun inbox(): Response<InboxResponse>

    @DELETE("inbox")
    suspend fun ackInbox(
        @Query("up_to") upTo: Long,
    ): Response<Unit>

    @GET("controls")
    suspend fun controls(): Response<ControlsResponse>

    @PUT("controls/pause")
    suspend fun pause(
        @Body request: PauseRequest,
    ): Response<ControlsResponse>

    @DELETE("controls/pause")
    suspend fun resume(): Response<ControlsResponse>

    @POST("live")
    suspend fun requestLive(): Response<LiveResponse>

    @GET("locations/history")
    suspend fun history(
        @Query("who") who: String,
        @Query("hours") hours: Int,
    ): Response<HistoryResponse>

    @DELETE("locations/me")
    suspend fun deleteMyData(): Response<Unit>
}

@Serializable
data class InboxItemDto(
    val id: Long,
    val kind: String,
    val body: String = "",
)

@Serializable
data class InboxResponse(
    val items: List<InboxItemDto> = emptyList(),
)

@Serializable
data class ControlsResponse(
    val paused: Boolean = false,
    val until: String? = null,
    @SerialName("live_until") val liveUntil: String? = null,
)

@Serializable
data class PauseRequest(
    val minutes: Int,
)

@Serializable
data class LiveResponse(
    val started: Boolean = false,
    @SerialName("live_until") val liveUntil: String? = null,
)

@Serializable
data class HistoryResponse(
    val points: List<PartnerPointResponse> = emptyList(),
)
