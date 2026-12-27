package com.mascill.keutrack.feature.dashboard.presentation.wallet

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.mascill.keutrack.core.designsystem.component.categoryIconVector
import com.mascill.keutrack.core.designsystem.component.parseCategoryColor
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

internal data class CategorySectionUi(
    val type: CategoryType,
    val categories: List<CategoryItemUi>,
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

/** Expense first, then income, then categories that apply to both. Empty groups are omitted. */
internal fun List<CategoryItemUi>.toCategorySections(): List<CategorySectionUi> =
    listOf(CategoryType.EXPENSE, CategoryType.INCOME, CategoryType.BOTH).mapNotNull { type ->
        val items = filter { it.type == type }
        if (items.isEmpty()) {
            null
        } else {
            CategorySectionUi(type = type, categories = items)
        }
    }

internal fun categoryIcon(iconKey: String): ImageVector = categoryIconVector(iconKey)

internal fun categoryColor(hex: String): Color = parseCategoryColor(hex)

internal val previewCategories: List<CategoryItemUi> =
    listOf(
        CategoryItemUi("cat_makanan", "Makanan", "Restaurant", "#FF7043", CategoryType.EXPENSE, true, true),
        CategoryItemUi("cat_gaji", "Gaji", "Payments", "#66BB6A", CategoryType.INCOME, true, true),
        CategoryItemUi("custom", "Oleh-oleh", "MoreHoriz", "#78909C", CategoryType.EXPENSE, false, true),
        CategoryItemUi("cat_lainnya", "Lainnya", "MoreHoriz", "#78909C", CategoryType.BOTH, true, false),
    )
