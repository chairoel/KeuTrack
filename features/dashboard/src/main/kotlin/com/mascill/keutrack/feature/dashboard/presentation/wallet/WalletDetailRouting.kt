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
        onRenameClick = viewModel::onRenameClick,
        onArchiveClick = viewModel::onArchiveClick,
        onManageCategoriesClick = { onManageCategories(uiState.walletId) },
        onDismissError = viewModel::dismissError,
    )

    if (uiState.showRenameDialog) {
        RenameWalletDialog(
            name = uiState.renameInput,
            errorMessage = uiState.renameError,
            isBusy = uiState.isSaving,
            onNameChanged = viewModel::onRenameInputChanged,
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
}
