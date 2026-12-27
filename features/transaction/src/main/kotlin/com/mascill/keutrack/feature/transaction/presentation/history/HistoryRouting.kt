package com.mascill.keutrack.feature.transaction.presentation.history

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryUIState

@Composable
fun AllHistoryRouting(
    onBack: () -> Unit,
    onAddTransaction: () -> Unit,
    onTransactionClick: (String) -> Unit,
    viewModel: TransactionHistoryViewModel = hiltViewModel(),
) {
    val uiState = rememberHistoryUiState(viewModel)
    AllHistoryScreen(
        uiState = uiState,
        onBack = onBack,
        onAddTransaction = onAddTransaction,
        onTransactionClick = onTransactionClick,
        onDeleteConfirmed = viewModel::onDeleteConfirmed,
        onDismissError = viewModel::dismissNotice,
        onPeriodPresetSelected = viewModel::onPeriodPresetSelected,
        onCustomRangeConfirmed = viewModel::onCustomRangeConfirmed,
        onClearPeriodFilter = viewModel::onClearPeriodFilter,
        onAuthorSelected = viewModel::onAuthorSelected,
        onClearAuthorFilter = viewModel::onClearAuthorFilter,
        onCategorySelected = viewModel::onCategorySelected,
        onClearCategoryFilter = viewModel::onClearCategoryFilter,
    )
}

@Composable
fun PersonalHistoryRouting(
    onBack: () -> Unit,
    onAddTransaction: () -> Unit,
    onTransactionClick: (String) -> Unit,
    viewModel: TransactionHistoryViewModel = hiltViewModel(),
) {
    val uiState = rememberHistoryUiState(viewModel)
    PersonalHistoryScreen(
        uiState = uiState,
        onBack = onBack,
        onAddTransaction = onAddTransaction,
        onTransactionClick = onTransactionClick,
        onDeleteConfirmed = viewModel::onDeleteConfirmed,
        onDismissError = viewModel::dismissNotice,
        onPeriodPresetSelected = viewModel::onPeriodPresetSelected,
        onCustomRangeConfirmed = viewModel::onCustomRangeConfirmed,
        onClearPeriodFilter = viewModel::onClearPeriodFilter,
        onAuthorSelected = viewModel::onAuthorSelected,
        onClearAuthorFilter = viewModel::onClearAuthorFilter,
        onCategorySelected = viewModel::onCategorySelected,
        onClearCategoryFilter = viewModel::onClearCategoryFilter,
    )
}

@Composable
fun FamilyHistoryRouting(
    onBack: () -> Unit,
    onAddTransaction: () -> Unit,
    onTransactionClick: (String) -> Unit,
    viewModel: TransactionHistoryViewModel = hiltViewModel(),
) {
    val uiState = rememberHistoryUiState(viewModel)
    FamilyHistoryScreen(
        uiState = uiState,
        onBack = onBack,
        onAddTransaction = onAddTransaction,
        onTransactionClick = onTransactionClick,
        onDeleteConfirmed = viewModel::onDeleteConfirmed,
        onDismissError = viewModel::dismissNotice,
        onPeriodPresetSelected = viewModel::onPeriodPresetSelected,
        onCustomRangeConfirmed = viewModel::onCustomRangeConfirmed,
        onClearPeriodFilter = viewModel::onClearPeriodFilter,
        onAuthorSelected = viewModel::onAuthorSelected,
        onClearAuthorFilter = viewModel::onClearAuthorFilter,
        onCategorySelected = viewModel::onCategorySelected,
        onClearCategoryFilter = viewModel::onClearCategoryFilter,
    )
}

@Composable
fun WalletHistoryRouting(
    onBack: () -> Unit,
    onAddTransaction: () -> Unit,
    onTransactionClick: (String) -> Unit,
    viewModel: TransactionHistoryViewModel = hiltViewModel(),
) {
    val uiState = rememberHistoryUiState(viewModel)
    WalletHistoryScreen(
        uiState = uiState,
        onBack = onBack,
        onAddTransaction = onAddTransaction,
        onTransactionClick = onTransactionClick,
        onDeleteConfirmed = viewModel::onDeleteConfirmed,
        onDismissError = viewModel::dismissNotice,
        onPeriodPresetSelected = viewModel::onPeriodPresetSelected,
        onCustomRangeConfirmed = viewModel::onCustomRangeConfirmed,
        onClearPeriodFilter = viewModel::onClearPeriodFilter,
        onAuthorSelected = viewModel::onAuthorSelected,
        onClearAuthorFilter = viewModel::onClearAuthorFilter,
        onCategorySelected = viewModel::onCategorySelected,
        onClearCategoryFilter = viewModel::onClearCategoryFilter,
    )
}

@Composable
private fun rememberHistoryUiState(viewModel: TransactionHistoryViewModel): HistoryUIState {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        viewModel.onScreenRendered()
    }
    return uiState
}
