package com.ferdyhape.nearly.data.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.GET

/** Public release description (spec Decision #61). */
interface UpdateApi {
    @GET("app/version")
    suspend fun version(): Response<AppReleaseDto>
}

@Serializable
data class AppReleaseDto(
    val version: String,
    @SerialName("version_code") val versionCode: Int,
    @SerialName("apk_url") val apkUrl: String,
    val sha256: String,
    val notes: String = "",
)
