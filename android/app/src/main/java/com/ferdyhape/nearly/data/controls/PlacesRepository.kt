package com.ferdyhape.nearly.data.controls

import com.ferdyhape.nearly.data.network.PlaceDto
import com.ferdyhape.nearly.data.network.PlacesApi
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** A saved place of the pair (PRD 03). */
data class Place(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val radiusM: Int,
    val icon: String? = null,
    val createdByMe: Boolean = false,
)

/** Places calls. Network trouble becomes null or false, never a crash. */
@Singleton
class PlacesRepository
    @Inject
    constructor(
        private val api: PlacesApi,
    ) {
        suspend fun places(): List<Place>? =
            try {
                api
                    .places()
                    .body()
                    ?.places
                    ?.map { Place(it.id, it.name, it.latitude, it.longitude, it.radiusM, it.icon, it.createdByMe) }
            } catch (_: IOException) {
                null
            }

        suspend fun save(
            id: String?,
            name: String,
            latitude: Double,
            longitude: Double,
            radiusM: Int,
            icon: String?,
        ): Boolean {
            val dto = PlaceDto(name = name, latitude = latitude, longitude = longitude, radiusM = radiusM, icon = icon)
            return try {
                (if (id == null) api.addPlace(dto) else api.updatePlace(id, dto)).isSuccessful
            } catch (_: IOException) {
                false
            }
        }

        suspend fun delete(id: String): Boolean =
            try {
                api.deletePlace(id).isSuccessful
            } catch (_: IOException) {
                false
            }
    }
