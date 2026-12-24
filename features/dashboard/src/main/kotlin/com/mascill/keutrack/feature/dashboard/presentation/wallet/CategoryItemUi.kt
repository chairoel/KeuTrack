package com.mascill.keutrack.feature.dashboard.presentation.wallet

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.graphics.toColorInt
import com.mascill.keutrack.core.domain.model.Category
import com.mascill.keutrack.core.domain.model.CategoryType
import com.mascill.keutrack.core.domain.model.DefaultCategories

data class CategoryItemUi(
    val id: String,
    val name: String,
    val iconKey: String,
    val colorHex: String,
    val type: CategoryType,
    val isDefault: Boolean,
    val canArchive: Boolean,
)

/** Defaults first in catalog order, then custom categories by name. */
internal fun List<Category>.toCategoryItems(): List<CategoryItemUi> {
    val order = DefaultCategories.templates.map { it.key }
    return sortedWith(
        compareBy<Category> { category ->
            order.indexOf(category.defaultKey).takeIf { it >= 0 } ?: order.size
        }.thenBy { it.name.lowercase() },
    ).map { category ->
        CategoryItemUi(
            id = category.id,
            name = category.name,
            iconKey = category.icon,
            colorHex = category.color,
            type = category.type,
            isDefault = category.isDefault,
            canArchive = category.defaultKey != DefaultCategories.OTHER_KEY,
        )
    }
}

internal fun categoryIcon(iconKey: String): ImageVector =
    when (iconKey) {
        "Restaurant" -> Icons.Outlined.Restaurant
        "DirectionsCar" -> Icons.Outlined.DirectionsCar
        "Receipt" -> Icons.Outlined.Receipt
        "Payments" -> Icons.Outlined.Payments
        "School" -> Icons.Outlined.School
        "Movie" -> Icons.Outlined.Movie
        "LocalHospital" -> Icons.Outlined.LocalHospital
        "ShoppingCart" -> Icons.Outlined.ShoppingCart
        "TrendingUp" -> Icons.AutoMirrored.Filled.TrendingUp
        else -> Icons.Outlined.MoreHoriz
    }

internal fun categoryColor(hex: String): Color =
    try {
        Color(hex.toColorInt())
    } catch (_: IllegalArgumentException) {
        Color.Unspecified
    }

internal val previewCategories: List<CategoryItemUi> =
    listOf(
        CategoryItemUi("cat_makanan", "Makanan", "Restaurant", "#FF7043", CategoryType.EXPENSE, true, true),
        CategoryItemUi("cat_gaji", "Gaji", "Payments", "#66BB6A", CategoryType.INCOME, true, true),
        CategoryItemUi("custom", "Oleh-oleh", "MoreHoriz", "#78909C", CategoryType.EXPENSE, false, true),
        CategoryItemUi("cat_lainnya", "Lainnya", "MoreHoriz", "#78909C", CategoryType.BOTH, true, false),
    )
