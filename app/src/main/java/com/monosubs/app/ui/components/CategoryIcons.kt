package com.monosubs.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Claves de ícono que se guardan en la base -> ícono de Material. Las claves no se renombran nunca. */
val CategoryIconMap: Map<String, ImageVector> = linkedMapOf(
    "restaurant" to Icons.Filled.Restaurant,
    "cafe" to Icons.Filled.LocalCafe,
    "grocery" to Icons.Filled.LocalGroceryStore,
    "bus" to Icons.Filled.DirectionsBus,
    "car" to Icons.Filled.DirectionsCar,
    "flight" to Icons.Filled.Flight,
    "home" to Icons.Filled.Home,
    "bolt" to Icons.Filled.Bolt,
    "phone" to Icons.Filled.PhoneAndroid,
    "health" to Icons.Filled.MedicalServices,
    "fitness" to Icons.Filled.FitnessCenter,
    "movie" to Icons.Filled.Movie,
    "games" to Icons.Filled.SportsEsports,
    "shopping" to Icons.Filled.ShoppingBag,
    "school" to Icons.Filled.School,
    "pets" to Icons.Filled.Pets,
    "work" to Icons.Filled.Work,
    "laptop" to Icons.Filled.Laptop,
    "gift" to Icons.Filled.Redeem,
    "savings" to Icons.Filled.Savings,
    "tv" to Icons.Filled.Tv,
    "music" to Icons.Filled.MusicNote,
    "cloud" to Icons.Filled.Cloud,
    "news" to Icons.Filled.Newspaper,
    "category" to Icons.Filled.Category,
)

fun categoryIcon(key: String?): ImageVector = CategoryIconMap[key] ?: Icons.Filled.Category

/** Círculo con el ícono teñido del color de la categoría. */
@Composable
fun IconAvatar(icon: ImageVector, color: Color, modifier: Modifier = Modifier, size: Dp = 40.dp, contentDescription: String? = null) {
    Box(
        modifier = modifier.size(size).clip(CircleShape).background(color.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = color, modifier = Modifier.size(size * 0.55f))
    }
}
