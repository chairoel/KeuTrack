package com.mascill.keutrack.feature.transaction.presentation.model

import java.time.LocalDate

enum class HistoryScope {
    All,
    Personal,
    Family,
    Wallet,
}

data class HistoryUIState(
    val isLoading: Boolean = true,
    val items: List<TransactionRowUi> = emptyList(),
    val errorMessage: String? = null,
    val scope: HistoryScope = HistoryScope.All,
    val periodPreset: HistoryPeriodPreset = HistoryPeriodPreset.CurrentMonth,
    val customFrom: LocalDate? = null,
    val customTo: LocalDate? = null,
    val periodSummaryLabel: String = HistoryPeriodLabels.summary(HistoryPeriodPreset.CurrentMonth),
    val hasActivePeriodFilter: Boolean = true,
    val periodRangeError: String? = null,
    val incomeTotal: Long = 0L,
    val expenseTotal: Long = 0L,
    val isDeleting: Boolean = false,
    val authorUserId: String? = null,
    val authorOptions: List<HistoryAuthorOption> = emptyList(),
    val hasActiveAuthorFilter: Boolean = false,
    val categoryKey: String? = null,
    val categoryOptions: List<HistoryCategoryOption> = emptyList(),
    val hasActiveCategoryFilter: Boolean = false,
    val walletName: String = "",
) {
    val selectedAuthorLabel: String
        get() = authorOptions.firstOrNull { it.userId == authorUserId }?.label.orEmpty()

    val selectedCategoryLabel: String
        get() = categoryOptions.firstOrNull { it.key == categoryKey }?.label.orEmpty()
}
