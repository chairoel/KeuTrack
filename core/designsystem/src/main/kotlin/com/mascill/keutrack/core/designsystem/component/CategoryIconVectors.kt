package com.mascill.keutrack.core.designsystem.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.TwoWheeler
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.Work
import androidx.compose.ui.graphics.vector.ImageVector

/** Resolves a stored category icon key to a Material icon. Unknown keys fall back to Lainnya. */
fun categoryIconVector(iconKey: String?): ImageVector =
    when (iconKey) {
        "Restaurant" -> Icons.Outlined.Restaurant
        "LocalCafe" -> Icons.Outlined.LocalCafe
        "DirectionsCar" -> Icons.Outlined.DirectionsCar
        "TwoWheeler" -> Icons.Outlined.TwoWheeler
        "LocalGasStation" -> Icons.Outlined.LocalGasStation
        "ShoppingCart" -> Icons.Outlined.ShoppingCart
        "Checkroom" -> Icons.Outlined.Checkroom
        "Home" -> Icons.Outlined.Home
        "Receipt" -> Icons.Outlined.Receipt
        "PhoneAndroid" -> Icons.Outlined.PhoneAndroid
        "School" -> Icons.Outlined.School
        "MenuBook" -> Icons.AutoMirrored.Outlined.MenuBook
        "Movie" -> Icons.Outlined.Movie
        "SportsEsports" -> Icons.Outlined.SportsEsports
        "LocalHospital" -> Icons.Outlined.LocalHospital
        "FitnessCenter" -> Icons.Outlined.FitnessCenter
        "Spa" -> Icons.Outlined.Spa
        "ChildCare" -> Icons.Outlined.ChildCare
        "Pets" -> Icons.Outlined.Pets
        "CardGiftcard" -> Icons.Outlined.CardGiftcard
        "Flight" -> Icons.Outlined.Flight
        "Work" -> Icons.Outlined.Work
        "Payments" -> Icons.Outlined.Payments
        "Savings" -> Icons.Outlined.Savings
        "AccountBalance" -> Icons.Outlined.AccountBalance
        "TrendingUp" -> Icons.AutoMirrored.Filled.TrendingUp
        "VolunteerActivism" -> Icons.Outlined.VolunteerActivism
        "Handyman" -> Icons.Outlined.Handyman
        "Cake" -> Icons.Outlined.Cake
        else -> Icons.Outlined.MoreHoriz
    }
