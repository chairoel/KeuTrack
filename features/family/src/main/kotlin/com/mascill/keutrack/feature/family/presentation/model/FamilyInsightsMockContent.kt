package com.mascill.keutrack.feature.family.presentation.model

import com.mascill.keutrack.core.designsystem.model.KeuTrackProgressTone

enum class FamilyBudgetBarTone {
    Success,
    Watch,
    Critical,
    Error,
    Neutral,
}

fun FamilyBudgetBarTone.toProgressTone(): KeuTrackProgressTone =
    when (this) {
        FamilyBudgetBarTone.Success -> KeuTrackProgressTone.Success
        FamilyBudgetBarTone.Watch -> KeuTrackProgressTone.Warning
        FamilyBudgetBarTone.Critical -> KeuTrackProgressTone.Caution
        FamilyBudgetBarTone.Error -> KeuTrackProgressTone.Danger
        FamilyBudgetBarTone.Neutral -> KeuTrackProgressTone.Primary
    }

internal const val DEFAULT_BUDGET_BAR_COLOR = "#78909C"

data class FamilySpendSegment(
    val label: String,
    val detail: String,
    val fraction: Float,
)

data class FamilyBudgetRowUi(
    val categoryId: String,
    val title: String,
    val spentLabel: String,
    val capLabel: String,
    val progress: Float,
    val footnote: String?,
    val tone: FamilyBudgetBarTone,
    val muted: Boolean,
    val hasLimit: Boolean,
    val barColorHex: String = DEFAULT_BUDGET_BAR_COLOR,
    val canSetTarget: Boolean = true,
)

/** Preview-only mock content — not used as a runtime data source. */
data class FamilyInsightsMockContent(
    val monthlyTotalExpense: Long,
    val spendSegments: List<FamilySpendSegment>,
    val budgetRows: List<FamilyBudgetRowUi>,
    val insightTitle: String,
    val insightBody: String,
    val insightCtaLabel: String,
    val showJoinBanner: Boolean = false,
    val hasFamilyWallet: Boolean = true,
)

val DefaultFamilyInsightsMockContent =
    FamilyInsightsMockContent(
        monthlyTotalExpense = 4_850_000L,
        spendSegments =
            listOf(
                FamilySpendSegment(
                    label = "Siti",
                    detail = "65% • Rp 3.152.000",
                    fraction = 0.65f,
                ),
                FamilySpendSegment(
                    label = "Budi",
                    detail = "35% • Rp 1.698.000",
                    fraction = 0.35f,
                ),
            ),
        budgetRows =
            listOf(
                FamilyBudgetRowUi(
                    categoryId = "cat_household",
                    title = "Household",
                    spentLabel = "Rp 1.200.000",
                    capLabel = "Rp 2.000.000",
                    progress = 0.6f,
                    footnote = "On track — sisa Rp 800.000",
                    tone = FamilyBudgetBarTone.Success,
                    muted = false,
                    hasLimit = true,
                    barColorHex = "#FFA726",
                ),
                FamilyBudgetRowUi(
                    categoryId = "cat_education",
                    title = "Education",
                    spentLabel = "Rp 950.000",
                    capLabel = "Rp 1.000.000",
                    progress = 0.95f,
                    footnote = "Limit hampir habis (5% tersisa)",
                    tone = FamilyBudgetBarTone.Error,
                    muted = false,
                    hasLimit = true,
                    barColorHex = "#26A69A",
                ),
                FamilyBudgetRowUi(
                    categoryId = "cat_leisure",
                    title = "Shared Leisure",
                    spentLabel = "Rp 450.000",
                    capLabel = "Rp 800.000",
                    progress = 0.56f,
                    footnote = "9% dari pengeluaran keluarga",
                    tone = FamilyBudgetBarTone.Neutral,
                    muted = true,
                    hasLimit = false,
                    barColorHex = "#EC407A",
                ),
            ),
        insightTitle = "Saving Together",
        insightBody =
            "Pengeluaran keluarga turun 12% dibanding bulan lalu. " +
                "Pertahankan kebiasaan baik ini bersama!",
        insightCtaLabel = "Atur Target",
        showJoinBanner = false,
        hasFamilyWallet = true,
    )

/** Preview helper: mock content → production [FamilyUIState]. */
fun FamilyInsightsMockContent.toPreviewUiState(): FamilyUIState =
    FamilyUIState(
        isLoading = false,
        showJoinBanner = showJoinBanner,
        hasFamilyWallet = hasFamilyWallet,
        familyWalletId = if (hasFamilyWallet) "preview-family-wallet" else null,
        monthlyTotalExpense = monthlyTotalExpense,
        spendSegments = spendSegments,
        budgetRows = budgetRows,
        insightTitle = insightTitle,
        insightBody = insightBody,
        insightCtaLabel = insightCtaLabel,
        showInsightCard = insightBody.isNotBlank(),
        canEditBudgets = hasFamilyWallet,
        familyWallets =
            if (hasFamilyWallet) {
                listOf(
                    FamilyWalletRowUi("preview-family-wallet", "Rumah", "Rp 2.100.000", "BCA"),
                    FamilyWalletRowUi("preview-family-wallet-2", "Anak", "Rp 1.080.000", "Tunai"),
                )
            } else {
                emptyList()
            },
        budgetMonthLabel = "Agustus 2026",
        selectedMonthLabel = "Agustus 2026",
        canSelectNextMonth = false,
        canSelectPreviousMonth = true,
        expenseCategories =
            budgetRows.map { FamilyBudgetCategoryOption(id = it.categoryId, name = it.title) },
    )
