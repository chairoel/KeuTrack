package com.mascill.keutrack.feature.dashboard.presentation.wallet

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Scaffold
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import com.mascill.keutrack.core.designsystem.component.KeuTrackButton
import com.mascill.keutrack.core.designsystem.component.KeuTrackCard
import com.mascill.keutrack.core.designsystem.component.KeuTrackCategoryChip
import com.mascill.keutrack.core.designsystem.component.KeuTrackProgressBar
import com.mascill.keutrack.core.designsystem.component.KeuTrackTopBar
import com.mascill.keutrack.core.designsystem.component.snackbar.KeuTrackInlineSnackbar
import com.mascill.keutrack.core.designsystem.model.KeuTrackButtonStyle
import com.mascill.keutrack.core.designsystem.theme.KeuTrackTheme
import com.mascill.keutrack.feature.dashboard.presentation.components.WalletHistoryChip
import com.mascill.keutrack.feature.dashboard.presentation.components.WalletSummaryCardKind

private const val DETAIL_TOP_BAR_PH = 8
private const val DETAIL_CONTENT_PH = 20
private const val DETAIL_CONTENT_PT = 16
private const val DETAIL_SECTION_SPACING = 16
private const val DETAIL_BALANCE_LABEL = "Saldo wallet"
private const val DETAIL_RENAME = "Rename wallet"
private const val DETAIL_ARCHIVE = "Arsipkan wallet"
private const val DETAIL_ARCHIVED_NOTE = "Wallet ini sudah diarsipkan."
private const val DETAIL_ERROR_DISMISS = "Tutup"
private const val DETAIL_CATEGORIES_TITLE = "Kategori wallet"
private const val DETAIL_MANAGE_CATEGORIES = "Kelola kategori"
private const val DETAIL_CHIP_WIDTH = 72
private const val DETAIL_BUDGET_TITLE = "Budget wallet"
private const val DETAIL_BUDGET_ADJUST = "Atur budget wallet"
private const val DETAIL_BUDGET_EMPTY = "Belum ada target di wallet ini."
private const val DETAIL_BUDGET_SPENT_CAP = " / "

@Composable
fun WalletDetailScreen(
    uiState: WalletDetailUIState,
    onBack: () -> Unit,
    onRenameClick: () -> Unit = {},
    onArchiveClick: () -> Unit = {},
    onHistoryClick: () -> Unit = {},
    onManageCategoriesClick: () -> Unit = {},
    onAdjustWalletBudgetClick: () -> Unit = {},
    onWalletBudgetRowClick: (String) -> Unit = {},
    onDismissError: () -> Unit = {},
) {
    val pageBg = KeuTrackTheme.contentColors.pageColor
    val semantic = KeuTrackTheme.semanticColors

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            backgroundColor = pageBg,
            topBar = {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = pageBg,
                    elevation = 4.dp,
                ) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = DETAIL_TOP_BAR_PH.dp, vertical = 4.dp),
                    ) {
                        KeuTrackTopBar(
                            title = uiState.name.ifBlank { "Wallet" },
                            leading = {
                                IconButton(onClick = onBack) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Kembali",
                                    )
                                }
                            },
                            trailing = {
                                if (uiState.typeLabel.isNotBlank()) {
                                    Text(
                                        text = uiState.typeLabel,
                                        style = KeuTrackTheme.typography.bodyBold12,
                                        color = KeuTrackTheme.textColors.body,
                                        modifier = Modifier.padding(end = 12.dp),
                                    )
                                }
                            },
                        )
                    }
                }
            },
        ) { innerPadding ->
            when {
                uiState.isLoading -> {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = semantic.primary)
                    }
                }

                else -> {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .background(pageBg)
                                .padding(innerPadding)
                                .navigationBarsPadding()
                                .verticalScroll(rememberScrollState())
                                .padding(
                                    horizontal = DETAIL_CONTENT_PH.dp,
                                    vertical = DETAIL_CONTENT_PT.dp,
                                ),
                        verticalArrangement = Arrangement.spacedBy(DETAIL_SECTION_SPACING.dp),
                    ) {
                        KeuTrackCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = DETAIL_BALANCE_LABEL,
                                        style = KeuTrackTheme.typography.bodyRegular14,
                                        color = KeuTrackTheme.textColors.body,
                                    )
                                    if (uiState.walletId.isNotBlank()) {
                                        WalletHistoryChip(
                                            kind = WalletSummaryCardKind.Family,
                                            onClick = onHistoryClick,
                                        )
                                    }
                                }
                                Text(
                                    text = uiState.balanceLabel,
                                    style = KeuTrackTheme.typography.headingBold30,
                                    color = KeuTrackTheme.textColors.title,
                                )
                                if (uiState.subtitle.isNotBlank()) {
                                    Text(
                                        text = uiState.subtitle,
                                        style = KeuTrackTheme.typography.bodyRegular14,
                                        color = KeuTrackTheme.textColors.body,
                                    )
                                }
                                if (uiState.isArchived) {
                                    Text(
                                        text = DETAIL_ARCHIVED_NOTE,
                                        style = KeuTrackTheme.typography.bodyRegular14,
                                        color = KeuTrackTheme.textColors.body,
                                    )
                                }
                            }
                        }

                        if (uiState.categories.isNotEmpty()) {
                            WalletCategoriesSection(
                                categories = uiState.categories,
                                canManage = uiState.canManageCategories,
                                onManageClick = onManageCategoriesClick,
                            )
                        }

                        if (uiState.isFamilyWallet) {
                            WalletBudgetSection(
                                rows = uiState.budgetRows,
                                canEdit = uiState.canEditWalletBudgets,
                                onAdjustClick = onAdjustWalletBudgetClick,
                                onRowClick = onWalletBudgetRowClick,
                            )
                        }

                        if (uiState.canManage) {
                            KeuTrackButton(
                                text = DETAIL_RENAME,
                                onClick = onRenameClick,
                                style = KeuTrackButtonStyle.Secondary,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            KeuTrackButton(
                                text = DETAIL_ARCHIVE,
                                onClick = onArchiveClick,
                                style = KeuTrackButtonStyle.Secondary,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }

        uiState.errorMessage?.let { message ->
            KeuTrackInlineSnackbar(
                message = message,
                onDismiss = onDismissError,
                actionLabel = DETAIL_ERROR_DISMISS,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WalletCategoriesSection(
    categories: List<CategoryItemUi>,
    canManage: Boolean,
    onManageClick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = DETAIL_CATEGORIES_TITLE,
            style = KeuTrackTheme.typography.headingBold20,
            color = KeuTrackTheme.textColors.title,
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            categories.forEach { category ->
                KeuTrackCategoryChip(
                    label = category.name,
                    selected = false,
                    onClick = { if (canManage) onManageClick() },
                    icon = categoryIcon(category.iconKey),
                    containerColor = categoryColor(category.colorHex),
                    modifier = Modifier.width(DETAIL_CHIP_WIDTH.dp),
                )
            }
        }
        if (canManage) {
            KeuTrackButton(
                text = DETAIL_MANAGE_CATEGORIES,
                onClick = onManageClick,
                style = KeuTrackButtonStyle.Secondary,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun WalletBudgetSection(
    rows: List<WalletBudgetRowUi>,
    canEdit: Boolean,
    onAdjustClick: () -> Unit,
    onRowClick: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = DETAIL_BUDGET_TITLE,
                style = KeuTrackTheme.typography.headingBold20,
                color = KeuTrackTheme.textColors.title,
            )
        }
        if (rows.isEmpty()) {
            Text(
                text = DETAIL_BUDGET_EMPTY,
                style = KeuTrackTheme.typography.bodyRegular14,
                color = KeuTrackTheme.textColors.body,
            )
        } else {
            rows.forEach { row ->
                WalletBudgetRow(
                    row = row,
                    onClick = if (canEdit) {
                        { onRowClick(row.categoryId) }
                    } else {
                        null
                    },
                )
            }
        }
        if (canEdit) {
            KeuTrackButton(
                text = DETAIL_BUDGET_ADJUST,
                onClick = onAdjustClick,
                style = KeuTrackButtonStyle.Secondary,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun WalletBudgetRow(
    row: WalletBudgetRowUi,
    onClick: (() -> Unit)?,
) {
    val semantic = KeuTrackTheme.semanticColors
    val success = KeuTrackTheme.successColors
    val warning = KeuTrackTheme.warningColors
    val footnoteColor =
        when (row.tone) {
            WalletBudgetBarTone.Success -> success.s500
            WalletBudgetBarTone.Watch,
            WalletBudgetBarTone.Critical,
            -> warning.w700
            WalletBudgetBarTone.Error -> semantic.error
            WalletBudgetBarTone.Neutral -> semantic.onSurfaceVariant
        }

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = row.title,
                style = KeuTrackTheme.typography.bodyBold16,
                color = KeuTrackTheme.textColors.title,
            )
            Text(
                text = row.spentLabel + DETAIL_BUDGET_SPENT_CAP + row.capLabel,
                style = KeuTrackTheme.typography.bodyRegular12,
                color = semantic.onSurfaceVariant,
            )
        }
        KeuTrackProgressBar(
            progress = row.progress,
            isOverLimit = row.hasLimit && row.tone == WalletBudgetBarTone.Error && row.progress >= 1f,
            tone = row.tone.toProgressTone(),
            fillColor = if (row.hasLimit) null else parseBudgetColor(row.barColorHex),
        )
        row.footnote?.let { note ->
            Text(
                text = note,
                style = KeuTrackTheme.typography.bodyBold10,
                color = footnoteColor,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}

private fun parseBudgetColor(hex: String): Color =
    try {
        val normalized = if (hex.startsWith("#")) hex else "#$hex"
        Color(normalized.toColorInt())
    } catch (_: IllegalArgumentException) {
        Color.Unspecified
    }

@Preview(showBackground = true, name = "Wallet detail")
@Composable
private fun WalletDetailScreenPreview() {
    KeuTrackTheme(darkTheme = false) {
        WalletDetailScreen(
            uiState =
                WalletDetailUIState(
                    isLoading = false,
                    walletId = "w-anak",
                    name = "Anak",
                    balanceLabel = "Rp 1.080.000",
                    typeLabel = "Family",
                    subtitle = "Shared · dibuat Sari",
                    isFamilyWallet = true,
                    canManage = true,
                    categories = previewCategories,
                    canManageCategories = true,
                    canEditWalletBudgets = true,
                    budgetRows =
                        listOf(
                            WalletBudgetRowUi(
                                categoryId = "w-anak_cat_makanan",
                                title = "Makanan",
                                spentLabel = "Rp 120.000",
                                capLabel = "Rp 300.000",
                                progress = 0.4f,
                                footnote = "On track — sisa Rp 180.000",
                                tone = WalletBudgetBarTone.Success,
                                hasLimit = true,
                                barColorHex = "#FF7043",
                            ),
                        ),
                ),
            onBack = {},
        )
    }
}

@Preview(
    name = "Wallet detail — Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun WalletDetailScreenDarkPreview() {
    KeuTrackTheme(darkTheme = true) {
        WalletDetailScreen(
            uiState =
                WalletDetailUIState(
                    isLoading = false,
                    walletId = "w-anak",
                    name = "Anak",
                    balanceLabel = "Rp 1.080.000",
                    typeLabel = "Family",
                    subtitle = "Shared · dibuat Sari",
                    isFamilyWallet = true,
                    canManage = false,
                ),
            onBack = {},
        )
    }
}
