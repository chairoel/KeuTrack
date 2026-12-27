package com.mascill.keutrack.feature.dashboard.presentation.wallet

import com.mascill.keutrack.core.domain.model.CategoryColors
import com.mascill.keutrack.core.domain.model.CategoryIcons
import com.mascill.keutrack.core.domain.model.CategoryType

data class ManageCategoriesUIState(
    val isLoading: Boolean = true,
    val walletName: String = "",
    val categories: List<CategoryItemUi> = emptyList(),
    val canManage: Boolean = false,
    /** Non-null while the create or edit sheet is open. */
    val editor: CategoryEditorUi? = null,
)

data class CategoryEditorUi(
    /** Null when creating a category. */
    val categoryId: String? = null,
    val name: String = "",
    val type: CategoryType = CategoryType.EXPENSE,
    val icon: String = CategoryIcons.DEFAULT,
    val color: String = CategoryColors.DEFAULT,
    val canArchive: Boolean = false,
    val showArchiveConfirm: Boolean = false,
    val errorMessage: String? = null,
    val isSaving: Boolean = false,
) {
    val isNew: Boolean get() = categoryId == null
}
