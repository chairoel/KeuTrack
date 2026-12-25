package com.mascill.keutrack.feature.transaction.presentation.history

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.mascill.keutrack.core.designsystem.theme.KeuTrackTheme
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryPeriodPreset
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryScope
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryUIState
import java.time.LocalDate

private const val WALLET_HISTORY_TITLE = "Riwayat"
private const val WALLET_HISTORY_TITLE_PREFIX = "Riwayat "
private const val WALLET_HISTORY_EMPTY_TITLE = "Belum ada transaksi di wallet ini"
private const val WALLET_HISTORY_EMPTY_BODY =
    "Belum ada transaksi di wallet ini. Gunakan tombol di bawah untuk menambah transaksi."

@Composable
fun WalletHistoryScreen(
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
        title =
            uiState.walletName.takeIf { it.isNotBlank() }?.let { WALLET_HISTORY_TITLE_PREFIX + it }
                ?: WALLET_HISTORY_TITLE,
        emptyTitle = WALLET_HISTORY_EMPTY_TITLE,
        emptyBody = WALLET_HISTORY_EMPTY_BODY,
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
private fun WalletHistoryScreenPreview() {
    KeuTrackTheme(darkTheme = false) {
        WalletHistoryScreen(
            uiState =
                HistoryUIState(
                    isLoading = false,
                    items = previewHistoryItems(),
                    scope = HistoryScope.Wallet,
                    walletName = "Anak",
                    incomeTotal = 5_500_000L,
                    expenseTotal = 125_000L,
                    authorOptions = previewAuthorOptions(),
                    categoryOptions = previewCategoryOptions(),
                ),
            onBack = {},
            onAddTransaction = {},
        )
    }
}

@Preview(
    name = "Wallet history — Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun WalletHistoryScreenDarkPreview() {
    KeuTrackTheme(darkTheme = true) {
        WalletHistoryScreen(
            uiState =
                HistoryUIState(
                    isLoading = false,
                    items = previewHistoryItems(),
                    scope = HistoryScope.Wallet,
                    walletName = "Anak",
                    incomeTotal = 5_500_000L,
                    expenseTotal = 125_000L,
                    authorOptions = previewAuthorOptions(),
                    categoryOptions = previewCategoryOptions(),
                ),
            onBack = {},
            onAddTransaction = {},
        )
    }
}
