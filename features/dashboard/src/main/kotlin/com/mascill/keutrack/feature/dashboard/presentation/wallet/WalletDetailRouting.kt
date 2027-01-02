package com.mascill.keutrack.feature.dashboard.presentation.wallet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun WalletDetailRouting(
    onBack: () -> Unit,
    onManageCategories: (String) -> Unit = {},
    onHistoryClick: (String) -> Unit = {},
    viewModel: WalletDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.navigateBack) {
        if (uiState.navigateBack) {
            viewModel.onNavigateBackConsumed()
            onBack()
        }
    }

    WalletDetailScreen(
        uiState = uiState,
        onBack = onBack,
        onHistoryClick = { onHistoryClick(uiState.walletId) },
        onManageCategoriesClick = { onManageCategories(uiState.walletId) },
        onRenameClick = viewModel::onRenameClick,
        onArchiveClick = viewModel::onArchiveClick,
        onAdjustWalletBudgetClick = viewModel::onAdjustWalletBudgetClick,
        onWalletBudgetRowClick = viewModel::onWalletBudgetRowClick,
        onDismissError = viewModel::dismissError,
    )

    if (uiState.showRenameDialog) {
        RenameWalletDialog(
            name = uiState.renameInput,
            storageLocation = uiState.storageLocationInput,
            errorMessage = uiState.renameError,
            isBusy = uiState.isSaving,
            onNameChanged = viewModel::onRenameInputChanged,
            onStorageLocationChanged = viewModel::onStorageLocationInputChanged,
            onDismiss = viewModel::onDismissRename,
            onConfirm = viewModel::onConfirmRename,
        )
    }

    if (uiState.showArchiveDialog) {
        ArchiveWalletDialog(
            walletName = uiState.name,
            isBusy = uiState.isSaving,
            onDismiss = viewModel::onDismissArchive,
            onConfirm = viewModel::onConfirmArchive,
        )
    }

    uiState.budgetSheet?.let { sheet ->
        WalletBudgetTargetSheet(
            walletName = uiState.name,
            sheet = sheet,
            monthLabel = uiState.budgetMonthLabel,
            categories = uiState.budgetCategories,
            isSaving = uiState.isBudgetSaving,
            onCategorySelected = viewModel::onBudgetCategorySelected,
            onLimitChanged = viewModel::onBudgetLimitChanged,
            onSave = viewModel::onSaveWalletBudget,
            onDelete = viewModel::onDeleteWalletBudget,
            onDismiss = viewModel::onDismissBudgetSheet,
        )
    }
}
