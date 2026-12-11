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

/** Saved places and arrive/leave events (PRD 03). */
interface PlacesApi {
    @GET("places")
    suspend fun places(): Response<PlacesResponse>

    @POST("places")
    suspend fun addPlace(
        @Body place: PlaceDto,
    ): Response<PlaceDto>

    @PUT("places/{id}")
    suspend fun updatePlace(
        @Path("id") id: String,
        @Body place: PlaceDto,
    ): Response<PlaceDto>

    @DELETE("places/{id}")
    suspend fun deletePlace(
        @Path("id") id: String,
    ): Response<Unit>

    @POST("places/events")
    suspend fun placeEvent(
        @Body event: PlaceEventRequest,
    ): Response<Unit>
}

@Serializable
data class PlaceDto(
    val id: String = "",
    val name: String,
    val latitude: Double,
    val longitude: Double,
    @SerialName("radius_m") val radiusM: Int = 150,
    val icon: String? = null,
    @SerialName("created_by_me") val createdByMe: Boolean = false,
)

@Serializable
data class PlacesResponse(
    val places: List<PlaceDto> = emptyList(),
)

@Serializable
data class PlaceEventRequest(
    @SerialName("place_id") val placeId: String,
    val event: String,
)
