package com.ferdyhape.nearly.data.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT

/**
 * The backend's Pairing & Account endpoints (PRD 01), as decided in
 * docs/architecture/01-architecture-overview.md §4. An [com.ferdyhape.nearly.data.network.AuthInterceptor]
 * adds the bearer token to every request that needs one; this interface
 * does not handle auth itself.
 */
interface NearlyApi {
    @POST("auth/register")
    suspend fun register(
        @Body request: AuthRequest,
    ): Response<Unit>

    @POST("auth/register/verify")
    suspend fun verifyRegister(
        @Body request: AuthRequest,
    ): Response<TokenResponse>

    @POST("auth/login")
    suspend fun login(
        @Body request: AuthRequest,
    ): Response<TokenResponse>

    @POST("auth/google")
    suspend fun googleSignIn(
        @Body request: GoogleRequest,
    ): Response<TokenResponse>

    @POST("auth/password/forgot")
    suspend fun forgotPassword(
        @Body request: AuthRequest,
    ): Response<Unit>

    @POST("auth/password/reset")
    suspend fun resetPassword(
        @Body request: AuthRequest,
    ): Response<TokenResponse>

    @POST("auth/logout")
    suspend fun logout(): Response<Unit>

    @GET("accounts/me")
    suspend fun getAccount(): Response<AccountResponse>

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

    @POST("locations")
    suspend fun postLocations(
        @Body request: PostLocationsRequest,
    ): Response<Unit>

    @GET("locations/partner")
    suspend fun getPartnerLocation(): Response<PartnerPointResponse>
}

/** Profile endpoints (PRD 01 US2); kept apart from [NearlyApi] to keep each interface small. */
interface ProfileApi {
    @GET("profile/partner")
    suspend fun getPartner(): Response<ProfileResponse>

    @GET("profile/me")
    suspend fun getProfile(): ProfileResponse

    @PUT("profile/me")
    suspend fun setName(
        @Body request: SetNameRequest,
    ): Response<Unit>

    @PUT("profile/photo")
    suspend fun setPhoto(
        @Body photo: RequestBody,
    ): Response<Unit>

    @DELETE("profile/photo")
    suspend fun deletePhoto(): Response<Unit>

    @GET("profile/me/photo")
    suspend fun getMyPhoto(): Response<ResponseBody>

    @GET("profile/partner/photo")
    suspend fun getPartnerPhoto(): Response<ResponseBody>
}

@Serializable
data class ProfileResponse(
    val name: String = "",
    @SerialName("photo_version") val photoVersion: Long = 0,
)

@Serializable
data class SetNameRequest(
    val name: String,
)

@Serializable
data class PartnerPointResponse(
    val paused: Boolean = false,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    @SerialName("accuracy_m") val accuracyM: Float = 0f,
    @SerialName("recorded_at") val recordedAt: String? = null,
    @SerialName("battery_pct") val batteryPct: Int? = null,
    @SerialName("last_used_at") val lastUsedAt: String? = null,
    val address: String = "",
    @SerialName("place_name") val placeName: String = "",
    @SerialName("live_until") val liveUntil: String? = null,
    val movement: String = "",
    @SerialName("stationary_since") val stationarySince: String? = null,
)

@Serializable
data class PointRequest(
    val latitude: Double,
    val longitude: Double,
    @SerialName("accuracy_m") val accuracyM: Float,
    @SerialName("recorded_at") val recordedAt: String,
    @SerialName("battery_pct") val batteryPct: Int? = null,
    @SerialName("last_used_at") val lastUsedAt: String? = null,
)

@Serializable
data class PostLocationsRequest(
    val points: List<PointRequest>,
)

@Serializable
data class AuthRequest(
    val email: String,
    val password: String? = null,
    val code: String? = null,
    @SerialName("new_password") val newPassword: String? = null,
)

@Serializable
data class GoogleRequest(
    @SerialName("id_token") val idToken: String,
)

@Serializable
data class TokenResponse(
    @SerialName("device_token") val deviceToken: String,
)

@Serializable
data class AccountResponse(
    val email: String = "",
    @SerialName("has_password") val hasPassword: Boolean = false,
    @SerialName("has_google") val hasGoogle: Boolean = false,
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
