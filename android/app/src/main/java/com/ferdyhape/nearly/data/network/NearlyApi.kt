package com.ferdyhape.nearly.data.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST

/**
 * The backend's Pairing & Account endpoints (PRD 01), as decided in
 * docs/architecture/01-architecture-overview.md §4. An [com.ferdyhape.nearly.data.network.AuthInterceptor]
 * adds the bearer token to every request that needs one; this interface
 * does not handle auth itself.
 */
interface NearlyApi {
    @POST("accounts")
    suspend fun createAccount(): CreateAccountResponse

    @POST("pairs/links")
    suspend fun createLinkCode(): CreateLinkCodeResponse

    @POST("pairs/links/redeem")
    suspend fun redeemLinkCode(
        @Body request: RedeemLinkCodeRequest,
    ): Response<Unit>

    @GET("pairs/me")
    suspend fun getPair(): Response<PairResponse>

    @DELETE("pairs/me")
    suspend fun unlink(): Response<Unit>

    @POST("devices/recovery")
    suspend fun recoverDevice(
        @Body request: RecoverDeviceRequest,
    ): RecoverDeviceResponse

    @POST("locations")
    suspend fun postLocations(
        @Body request: PostLocationsRequest,
    ): Response<Unit>

    @GET("locations/partner")
    suspend fun getPartnerLocation(): Response<PartnerPointResponse>
}

@Serializable
data class PartnerPointResponse(
    val latitude: Double,
    val longitude: Double,
    @SerialName("accuracy_m") val accuracyM: Float,
    @SerialName("recorded_at") val recordedAt: String,
)

@Serializable
data class PointRequest(
    val latitude: Double,
    val longitude: Double,
    @SerialName("accuracy_m") val accuracyM: Float,
    @SerialName("recorded_at") val recordedAt: String,
)

@Serializable
data class PostLocationsRequest(
    val points: List<PointRequest>,
)

@Serializable
data class CreateAccountResponse(
    @SerialName("device_token") val deviceToken: String,
    @SerialName("recovery_key") val recoveryKey: String,
)

@Serializable
data class CreateLinkCodeResponse(
    val code: String,
    @SerialName("expires_at") val expiresAt: String,
)

@Serializable
data class RedeemLinkCodeRequest(
    val code: String,
)

@Serializable
data class PairResponse(
    @SerialName("pair_id") val pairId: String,
)

@Serializable
data class RecoverDeviceRequest(
    @SerialName("recovery_key") val recoveryKey: String,
)

@Serializable
data class RecoverDeviceResponse(
    @SerialName("device_token") val deviceToken: String,
)
