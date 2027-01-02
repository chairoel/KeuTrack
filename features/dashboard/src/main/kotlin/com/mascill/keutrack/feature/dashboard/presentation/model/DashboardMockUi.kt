package com.mascill.keutrack.feature.dashboard.presentation.model

import com.mascill.keutrack.core.domain.model.SyncStatus

data class TransactionRowUi(
    val title: String,
    val categoryLabel: String,
    val timeLabel: String,
    val amountLabel: String,
    val isExpense: Boolean,
    val walletLabel: String,
    val categoryIconKey: String,
    val categoryColorHex: String = "#78909C",
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
) {
    val isLocalOnly: Boolean
        get() = syncStatus != SyncStatus.SYNCED
}

/** Preview-only mock content — not used as a runtime data source. */
data class DashboardMockContent(
    val userFirstName: String,
    val avatar: String?,
    val pageTitle: String,
    val personalBalanceLabel: String,
    val personalBalanceAmount: String,
    val personalMonthChangeLabel: String,
    val familyBalanceLabel: String,
    val familyBalanceAmount: String,
    val familySharedSummary: String,
    val transactions: List<TransactionRowUi>,
)

val DefaultDashboardMockContent =
    DashboardMockContent(
        avatar = "",
        userFirstName = "Adhi",
        pageTitle = "Financial Journal",
        personalBalanceLabel = "Current Balance",
        personalBalanceAmount = "IDR 12.450.000",
        personalMonthChangeLabel = "+2.4% this month",
        familyBalanceLabel = "Available Shared",
        familyBalanceAmount = "IDR 45.820.500",
        familySharedSummary = "Shared with 4 people",
        transactions =
            listOf(
                TransactionRowUi(
                    title = "Bakmi GM Restaurant",
                    categoryLabel = "Food & Drinks",
                    timeLabel = "12:45 PM",
                    amountLabel = "IDR 125.000",
                    isExpense = true,
                    walletLabel = "Personal",
                    categoryIconKey = "Restaurant",
                    categoryColorHex = "#FF7043",
                    syncStatus = SyncStatus.PENDING,
                ),
                TransactionRowUi(
                    title = "GoRide — Office",
                    categoryLabel = "Transport",
                    timeLabel = "Yesterday",
                    amountLabel = "IDR 34.000",
                    isExpense = true,
                    walletLabel = "Personal",
                    categoryIconKey = "DirectionsCar",
                    categoryColorHex = "#42A5F5",
                ),
                TransactionRowUi(
                    title = "Salary — March",
                    categoryLabel = "Payout",
                    timeLabel = "Mar 1",
                    amountLabel = "IDR 5.500.000",
                    isExpense = false,
                    walletLabel = "Personal",
                    categoryIconKey = "Payments",
                    categoryColorHex = "#66BB6A",
                ),
                TransactionRowUi(
                    title = "PLN Token",
                    categoryLabel = "Utilities",
                    timeLabel = "Mar 2",
                    amountLabel = "IDR 200.000",
                    isExpense = true,
                    walletLabel = "Family",
                    categoryIconKey = "Receipt",
                    categoryColorHex = "#AB47BC",
                    syncStatus = SyncStatus.FAILED,
                ),
            ),
    )

/** Preview helper: mock content → production [DashboardUIState]. */
fun DashboardMockContent.toPreviewUiState(): DashboardUIState =
    DashboardUIState(
        isLoading = false,
        userFirstName = userFirstName,
        avatarUrl = avatar,
        pageTitle = pageTitle,
        personalBalance = 12_450_000L,
        familyBalance = 45_820_500L,
        familyMemberInitials = listOf("A", "B", "C", "D"),
        familySharedSummary = familySharedSummary,
        monthChangeLabel = personalMonthChangeLabel,
        personalWalletId = "w-personal",
        familyWallets =
            listOf(
                DashboardFamilyWalletRowUi(
                    id = "w-rumah",
                    name = "Rumah",
                    balanceLabel = "Rp 2.100.000",
                    storageLocation = "BCA",
                ),
                DashboardFamilyWalletRowUi(
                    id = "w-anak",
                    name = "Anak",
                    balanceLabel = "Rp 1.080.000",
                    storageLocation = "Tunai",
                ),
            ),
        isFamilyWalletsExpanded = true,
    )
