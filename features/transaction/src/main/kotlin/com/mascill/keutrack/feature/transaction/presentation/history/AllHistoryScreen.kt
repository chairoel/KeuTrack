package com.mascill.keutrack.feature.transaction.presentation.history

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.mascill.keutrack.core.designsystem.theme.KeuTrackTheme
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryPeriodPreset
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryUIState
import java.time.LocalDate

private const val ALL_HISTORY_TITLE = "Riwayat"
private const val ALL_HISTORY_EMPTY_TITLE = "Belum ada transaksi"
private const val ALL_HISTORY_EMPTY_BODY = "Catat pemasukan atau pengeluaran pertamamu."

@Composable
fun AllHistoryScreen(
    uiState: HistoryUIState,
    onBack: () -> Unit,
    onAddTransaction: () -> Unit,
    onTransactionClick: (String) -> Unit = {},
    onDeleteConfirmed: (String) -> Unit = {},
    onDismissError: () -> Unit = {},
    onPeriodPresetSelected: (HistoryPeriodPreset) -> Unit = {},
    onCustomRangeConfirmed: (LocalDate, LocalDate) -> Unit = { _, _ -> },
    onClearPeriodFilter: () -> Unit = {},
    onAuthorSelected: (String?) -> Unit = {},
    onClearAuthorFilter: () -> Unit = {},
    onCategorySelected: (String?) -> Unit = {},
    onClearCategoryFilter: () -> Unit = {},
) {
    HistoryScreenContent(
        uiState = uiState,
        title = ALL_HISTORY_TITLE,
        emptyTitle = ALL_HISTORY_EMPTY_TITLE,
        emptyBody = ALL_HISTORY_EMPTY_BODY,
        onBack = onBack,
        onAddTransaction = onAddTransaction,
        onTransactionClick = onTransactionClick,
        onDeleteConfirmed = onDeleteConfirmed,
        onDismissError = onDismissError,
        onPeriodPresetSelected = onPeriodPresetSelected,
        onCustomRangeConfirmed = onCustomRangeConfirmed,
        onClearPeriodFilter = onClearPeriodFilter,
        onAuthorSelected = onAuthorSelected,
        onClearAuthorFilter = onClearAuthorFilter,
        onCategorySelected = onCategorySelected,
        onClearCategoryFilter = onClearCategoryFilter,
    )
}

@Preview(showBackground = true)
@Composable
private fun AllHistoryScreenPreview() {
    KeuTrackTheme(darkTheme = false) {
        AllHistoryScreen(
            uiState =
                HistoryUIState(
                    isLoading = false,
                    items = previewHistoryItems(),
                    incomeTotal = 5_500_000L,
                    expenseTotal = 125_000L,
                    categoryOptions = previewCategoryOptions(),
                ),
            onBack = {},
            onAddTransaction = {},
        )
    }
}

@Preview(
    name = "All history — Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AllHistoryScreenDarkPreview() {
    KeuTrackTheme(darkTheme = true) {
        AllHistoryScreen(
            uiState =
                HistoryUIState(
                    isLoading = false,
                    items = previewHistoryItems(),
                    incomeTotal = 5_500_000L,
                    expenseTotal = 125_000L,
                    categoryOptions = previewCategoryOptions(),
                ),
            onBack = {},
            onAddTransaction = {},
        )
    }
}

@Preview(showBackground = true, name = "All history — Empty")
@Composable
private fun AllHistoryEmptyPreview() {
    KeuTrackTheme {
        AllHistoryScreen(
            uiState = HistoryUIState(isLoading = false),
            onBack = {},
            onAddTransaction = {},
        )
    }
}
