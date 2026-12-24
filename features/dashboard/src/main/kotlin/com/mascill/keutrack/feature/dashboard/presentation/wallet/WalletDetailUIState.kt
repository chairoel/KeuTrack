package com.mascill.keutrack.feature.dashboard.presentation.wallet

data class WalletDetailUIState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val walletId: String = "",
    val name: String = "",
    val balanceLabel: String = "",
    val typeLabel: String = "",
    val subtitle: String = "",
    val isFamilyWallet: Boolean = false,
    val isArchived: Boolean = false,
    val canManage: Boolean = false,
    /** Active categories of this wallet. */
    val categories: List<CategoryItemUi> = emptyList(),
    val canManageCategories: Boolean = false,
    val budgetRows: List<WalletBudgetRowUi> = emptyList(),
    val budgetCategories: List<WalletBudgetCategoryOption> = emptyList(),
    val canEditWalletBudgets: Boolean = false,
    val budgetMonthLabel: String = "",
    val budgetSheet: WalletBudgetSheetState? = null,
    val isBudgetSaving: Boolean = false,
    val showRenameDialog: Boolean = false,
    val showArchiveDialog: Boolean = false,
    val renameInput: String = "",
    val renameError: String? = null,
    val isSaving: Boolean = false,
    val navigateBack: Boolean = false,
)
