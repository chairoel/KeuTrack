package com.mascill.keutrack.feature.dashboard.presentation.model

/**
 * Production UI state for the Dashboard screen.
 * Amounts are stored as [Long] (rupiah); format for display in the UI/mapper layer.
 */
data class DashboardUIState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val userFirstName: String = "",
    val avatarUrl: String? = null,
    val pageTitle: String = "Financial Journal",
    val personalBalance: Long = 0L,
    val familyBalance: Long = 0L,
    val familyMemberInitials: List<String> = emptyList(),
    val familySharedSummary: String = "",
    val monthChangeLabel: String? = null,
    val personalWalletId: String? = null,
    val familyWallets: List<DashboardFamilyWalletRowUi> = emptyList(),
    val isFamilyWalletsExpanded: Boolean = false,
    val isPersonalBalanceVisible: Boolean = true,
    val isFamilyBalanceVisible: Boolean = true,
    val isPersonalWalletSyncing: Boolean = false,
    val isFamilyWalletSyncing: Boolean = false,
    val isRefreshing: Boolean = false,
)

data class DashboardFamilyWalletRowUi(
    val id: String,
    val name: String,
    val balanceLabel: String,
    val storageLocation: String = "",
)
