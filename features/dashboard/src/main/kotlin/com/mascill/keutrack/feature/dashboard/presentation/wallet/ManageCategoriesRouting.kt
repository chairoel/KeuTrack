package com.mascill.keutrack.feature.dashboard.presentation.wallet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun ManageCategoriesRouting(
    onBack: () -> Unit,
    viewModel: ManageCategoriesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ManageCategoriesScreen(
        uiState = uiState,
        onBack = onBack,
        onAddClick = viewModel::onAddClick,
        onCategoryClick = viewModel::onCategoryClick,
    )

    val editor = uiState.editor ?: return
    CategoryEditorSheet(
        editor = editor,
        onNameChanged = viewModel::onNameChanged,
        onTypeChanged = viewModel::onTypeChanged,
        onIconChanged = viewModel::onIconChanged,
        onColorChanged = viewModel::onColorChanged,
        onSave = viewModel::onSave,
        onArchiveClick = viewModel::onArchiveClick,
        onDismiss = viewModel::onDismissEditor,
    )

    if (editor.showArchiveConfirm) {
        ArchiveCategoryDialog(
            categoryName = editor.name,
            onDismiss = viewModel::onDismissArchive,
            onConfirm = viewModel::onConfirmArchive,
        )
    }
}
