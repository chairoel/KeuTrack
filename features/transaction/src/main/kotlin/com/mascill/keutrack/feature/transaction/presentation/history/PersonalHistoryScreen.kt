package com.mascill.keutrack.feature.transaction.presentation.history

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.mascill.keutrack.core.designsystem.theme.KeuTrackTheme
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryPeriodPreset
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryScope
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryUIState
import java.time.LocalDate

private const val PERSONAL_HISTORY_TITLE = "Riwayat Personal"
private const val PERSONAL_HISTORY_EMPTY_TITLE = "Belum ada transaksi personal"
private const val PERSONAL_HISTORY_EMPTY_BODY =
    "Belum ada transaksi di dompet personal. Gunakan tombol di bawah untuk menambah transaksi."

@Composable
fun PersonalHistoryScreen(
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
        title = PERSONAL_HISTORY_TITLE,
        emptyTitle = PERSONAL_HISTORY_EMPTY_TITLE,
        emptyBody = PERSONAL_HISTORY_EMPTY_BODY,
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
private fun PersonalHistoryScreenPreview() {
    KeuTrackTheme(darkTheme = false) {
        PersonalHistoryScreen(
            uiState =
                HistoryUIState(
                    isLoading = false,
                    items = previewHistoryItems(),
                    scope = HistoryScope.Personal,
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
    name = "Personal history — Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun PersonalHistoryScreenDarkPreview() {
    KeuTrackTheme(darkTheme = true) {
        PersonalHistoryScreen(
            uiState =
                HistoryUIState(
                    isLoading = false,
                    items = previewHistoryItems(),
                    scope = HistoryScope.Personal,
                    incomeTotal = 5_500_000L,
                    expenseTotal = 125_000L,
                    categoryOptions = previewCategoryOptions(),
                ),
            onBack = {},
            onAddTransaction = {},
        )
    }
}

@Preview(showBackground = true, name = "Personal history — Empty category filter")
@Composable
private fun PersonalHistoryEmptyCategoryPreview() {
    KeuTrackTheme {
        PersonalHistoryScreen(
            uiState =
                HistoryUIState(
                    isLoading = false,
                    scope = HistoryScope.Personal,
                    categoryKey = "default:cat_makanan",
                    categoryOptions = previewCategoryOptions(),
                    hasActiveCategoryFilter = true,
                ),
            onBack = {},
            onAddTransaction = {},
        )
    }
}
