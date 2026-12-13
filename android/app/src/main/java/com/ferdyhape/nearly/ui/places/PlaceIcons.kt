package com.ferdyhape.nearly.ui.places

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.vector.ImageVector

/** The place icons the server accepts (spec Decision #58). A missing or unknown key is the generic pin. */
object PlaceIcons {
    private val all: List<Pair<String, ImageVector>> =
        listOf(
            "home" to Icons.Filled.Home,
            "work" to Icons.Filled.Work,
            "cafe" to Icons.Filled.LocalCafe,
            "food" to Icons.Filled.Restaurant,
            "shop" to Icons.Filled.ShoppingBag,
            "pin" to Icons.Filled.Place,
            "heart" to Icons.Filled.Favorite,
            "star" to Icons.Filled.Star,
            "school" to Icons.Filled.School,
            "hospital" to Icons.Filled.LocalHospital,
            "gym" to Icons.Filled.FitnessCenter,
            "park" to Icons.Filled.Park,
            "car" to Icons.Filled.DirectionsCar,
            "train" to Icons.Filled.Train,
            "flight" to Icons.Filled.Flight,
            "music" to Icons.Filled.MusicNote,
        )

    private const val DEFAULT_COUNT = 6

    val keys: List<String> = all.map { it.first }
    val defaultKeys: List<String> = keys.take(DEFAULT_COUNT)

    fun vector(key: String?): ImageVector = all.firstOrNull { it.first == key }?.second ?: Icons.Filled.Place
}
