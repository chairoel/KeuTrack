package com.mascill.keutrack.feature.transaction.presentation.history

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.mascill.keutrack.core.designsystem.theme.KeuTrackTheme
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryPeriodPreset
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryScope
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryUIState
import java.time.LocalDate

private const val FAMILY_HISTORY_TITLE = "Riwayat Keluarga"
private const val FAMILY_HISTORY_EMPTY_TITLE = "Belum ada transaksi keluarga"
private const val FAMILY_HISTORY_EMPTY_BODY =
    "Belum ada transaksi di dompet keluarga. Gunakan tombol di bawah untuk menambah transaksi bersama."

@Composable
fun FamilyHistoryScreen(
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
        title = FAMILY_HISTORY_TITLE,
        emptyTitle = FAMILY_HISTORY_EMPTY_TITLE,
        emptyBody = FAMILY_HISTORY_EMPTY_BODY,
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
private fun FamilyHistoryScreenPreview() {
    KeuTrackTheme(darkTheme = false) {
        FamilyHistoryScreen(
            uiState =
                HistoryUIState(
                    isLoading = false,
                    items = previewHistoryItems(),
                    scope = HistoryScope.Family,
                    incomeTotal = 5_500_000L,
                    expenseTotal = 205_000L,
                    authorOptions = previewAuthorOptions(),
                    categoryOptions = previewCategoryOptions(),
                ),
            onBack = {},
            onAddTransaction = {},
        )
    }
}

@Preview(
    name = "Family history — Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun FamilyHistoryScreenDarkPreview() {
    KeuTrackTheme(darkTheme = true) {
        FamilyHistoryScreen(
            uiState =
                HistoryUIState(
                    isLoading = false,
                    items = previewHistoryItems(),
                    scope = HistoryScope.Family,
                    incomeTotal = 5_500_000L,
                    expenseTotal = 205_000L,
                    authorOptions = previewAuthorOptions(),
                    categoryOptions = previewCategoryOptions(),
                ),
            onBack = {},
            onAddTransaction = {},
        )
    }
}

@Preview(showBackground = true, name = "Family history — Empty author filter")
@Composable
private fun FamilyHistoryEmptyAuthorPreview() {
    KeuTrackTheme {
        FamilyHistoryScreen(
            uiState =
                HistoryUIState(
                    isLoading = false,
                    scope = HistoryScope.Family,
                    authorUserId = "user-2",
                    authorOptions = previewAuthorOptions(),
                    hasActiveAuthorFilter = true,
                ),
            onBack = {},
            onAddTransaction = {},
        )
    }
}
