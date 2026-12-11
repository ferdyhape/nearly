package com.ferdyhape.nearly.data

import com.ferdyhape.nearly.data.network.ProfileApi
import com.ferdyhape.nearly.data.network.SetNameRequest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Singleton

/** The signed-in user's name and photo (PRD 01 US2). A ViewModel never calls [ProfileApi] directly. */
data class Profile(
    val name: String,
    /** Changes whenever the photo does; 0 means no photo. */
    val photoVersion: Long,
)

@Singleton
class ProfileRepository
    @Inject
    constructor(
        private val api: ProfileApi,
    ) {
        suspend fun mine(): Profile {
            val profile = api.getProfile()
            return Profile(profile.name, profile.photoVersion)
        }

        /** The partner's name, or null when they have none or it can't load. */
        suspend fun partnerName(): String? = partner()?.name?.takeIf { it.isNotBlank() }

        /** The partner's profile, or null when there is no partner or it can't load (keep what was shown). */
        suspend fun partner(): Profile? =
            runCatching { api.getPartner().body() }.getOrNull()?.let { Profile(it.name, it.photoVersion) }

        /** The JPEG bytes of the partner's photo, or null when there is none or it can't load. */
        suspend fun partnerPhoto(): ByteArray? =
            runCatching { api.getPartnerPhoto().takeIf { it.isSuccessful }?.body()?.bytes() }.getOrNull()

        suspend fun saveName(name: String) {
            val response = api.setName(SetNameRequest(name))
            if (!response.isSuccessful) throw ProfileException.from(response.code(), forPhoto = false)
        }

        suspend fun savePhoto(jpeg: ByteArray) {
            val response = api.setPhoto(jpeg.toRequestBody("image/jpeg".toMediaType()))
            if (!response.isSuccessful) throw ProfileException.from(response.code(), forPhoto = true)
        }

        suspend fun removePhoto() {
            val response = api.deletePhoto()
            if (!response.isSuccessful) throw ProfileException.from(response.code(), forPhoto = true)
        }

        /** The JPEG bytes of the user's own photo, or null when there is none. */
        suspend fun myPhoto(): ByteArray? {
            val response = api.getMyPhoto()
            if (response.code() == NOT_FOUND) return null
            if (!response.isSuccessful) throw ProfileException.from(response.code(), forPhoto = true)
            return response.body()?.bytes()
        }

        private companion object {
            const val NOT_FOUND = 404
        }
    }
