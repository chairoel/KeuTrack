package com.mascill.keutrack.feature.dashboard.presentation.wallet

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Scaffold
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mascill.keutrack.core.designsystem.component.KeuTrackButton
import com.mascill.keutrack.core.designsystem.component.KeuTrackCard
import com.mascill.keutrack.core.designsystem.component.KeuTrackProgressBar
import com.mascill.keutrack.core.designsystem.component.KeuTrackTopBar
import com.mascill.keutrack.core.designsystem.component.parseCategoryColor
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
private const val DETAIL_ARCHIVED_NOTE = "Wallet ini sudah diarsipkan."
private const val DETAIL_ERROR_DISMISS = "Tutup"
private const val DETAIL_MENU = "Opsi wallet"
private const val DETAIL_MANAGE_CATEGORIES = "Kelola kategori"
private const val DETAIL_RENAME = "Ubah wallet"
private const val DETAIL_ARCHIVE = "Arsipkan wallet"
private const val DETAIL_BUDGET_TITLE = "Budget wallet"
private const val DETAIL_BUDGET_ADJUST = "Atur"
private const val DETAIL_BUDGET_EMPTY =
    "Belum ada pengeluaran per kategori. Catat transaksi, atau atur target dulu."
private const val DETAIL_BUDGET_EMPTY_CTA = "Atur target"
private const val DETAIL_BUDGET_SPENT_CAP = " / "
private const val DETAIL_BUDGET_SECTION_PH = 24
private const val DETAIL_BUDGET_SECTION_PV = 24
private const val DETAIL_BUDGET_ROW_SPACING = 24
private const val DETAIL_BUDGET_ROW_INNER = 8
private const val DETAIL_BUDGET_FOOTNOTE_PT = 4
private const val DETAIL_BUDGET_MUTED_ALPHA = 0.8f
private const val DETAIL_MENU_ICON = 20
private const val DETAIL_MENU_ICON_GAP = 12

@Composable
fun WalletDetailScreen(
    uiState: WalletDetailUIState,
    onBack: () -> Unit,
    onHistoryClick: () -> Unit = {},
    onManageCategoriesClick: () -> Unit = {},
    onRenameClick: () -> Unit = {},
    onArchiveClick: () -> Unit = {},
    onAdjustWalletBudgetClick: () -> Unit = {},
    onWalletBudgetRowClick: (String) -> Unit = {},
    onDismissError: () -> Unit = {},
) {
    val pageBg = KeuTrackTheme.contentColors.pageColor
    val semantic = KeuTrackTheme.semanticColors
    var menuExpanded by remember { mutableStateOf(false) }
    val showMenu = uiState.canManageCategories || uiState.canManage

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
                                if (showMenu) {
                                    Box {
                                        IconButton(onClick = { menuExpanded = true }) {
                                            Icon(
                                                imageVector = Icons.Filled.MoreVert,
                                                contentDescription = DETAIL_MENU,
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = menuExpanded,
                                            onDismissRequest = { menuExpanded = false },
                                        ) {
                                            if (uiState.canManageCategories) {
                                                DropdownMenuItem(
                                                    onClick = {
                                                        menuExpanded = false
                                                        onManageCategoriesClick()
                                                    },
                                                ) {
                                                    WalletMenuItem(
                                                        icon = Icons.Outlined.Category,
                                                        text = DETAIL_MANAGE_CATEGORIES,
                                                    )
                                                }
                                            }
                                            if (uiState.canManage) {
                                                DropdownMenuItem(
                                                    onClick = {
                                                        menuExpanded = false
                                                        onRenameClick()
                                                    },
                                                ) {
                                                    WalletMenuItem(
                                                        icon = Icons.Outlined.Edit,
                                                        text = DETAIL_RENAME,
                                                    )
                                                }
                                                DropdownMenuItem(
                                                    onClick = {
                                                        menuExpanded = false
                                                        onArchiveClick()
                                                    },
                                                ) {
                                                    WalletMenuItem(
                                                        icon = Icons.Outlined.Archive,
                                                        text = DETAIL_ARCHIVE,
                                                    )
                                                }
                                            }
                                        }
                                    }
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
                                            kind =
                                                if (uiState.isFamilyWallet) {
                                                    WalletSummaryCardKind.Family
                                                } else {
                                                    WalletSummaryCardKind.Personal
                                                },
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
                                if (uiState.storageLocation.isNotBlank()) {
                                    Text(
                                        text = uiState.storageLocation,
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

                        WalletBudgetSection(
                            rows = uiState.budgetRows,
                            canEdit = uiState.canEditWalletBudgets,
                            onAdjustClick = onAdjustWalletBudgetClick,
                            onRowClick = onWalletBudgetRowClick,
                        )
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

@Composable
private fun WalletMenuItem(
    icon: ImageVector,
    text: String,
) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = KeuTrackTheme.textColors.title,
        modifier = Modifier.size(DETAIL_MENU_ICON.dp),
    )
    Spacer(modifier = Modifier.width(DETAIL_MENU_ICON_GAP.dp))
    Text(
        text = text,
        style = KeuTrackTheme.typography.bodyRegular14,
        color = KeuTrackTheme.textColors.title,
    )
}

@Composable
private fun WalletBudgetSection(
    rows: List<WalletBudgetRowUi>,
    canEdit: Boolean,
    onAdjustClick: () -> Unit,
    onRowClick: (String) -> Unit,
) {
    val semantic = KeuTrackTheme.semanticColors
    val shapes = KeuTrackTheme.shapeTokens
    val effects = KeuTrackTheme.effectTokens
    val typography = KeuTrackTheme.typography
    val textColors = KeuTrackTheme.textColors
    val shape = RoundedCornerShape(shapes.radiusXl)

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .border(
                    width = effects.ghostBorderWidth,
                    color = effects.ghostBorderColor,
                    shape = shape,
                )
                .background(semantic.surfaceContainerLow)
                .padding(
                    horizontal = DETAIL_BUDGET_SECTION_PH.dp,
                    vertical = DETAIL_BUDGET_SECTION_PV.dp,
                ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = DETAIL_BUDGET_TITLE,
                style = typography.headingBold20,
                color = textColors.title,
            )
            if (canEdit) {
                Text(
                    text = DETAIL_BUDGET_ADJUST,
                    style = typography.bodyBold16,
                    color = semantic.primary,
                    modifier = Modifier.clickable(onClick = onAdjustClick),
                )
            }
        }
        Spacer(modifier = Modifier.height(DETAIL_BUDGET_ROW_SPACING.dp))
        if (rows.isEmpty()) {
            Text(
                text = DETAIL_BUDGET_EMPTY,
                style = typography.bodyRegular14,
                color = semantic.onSurfaceVariant,
            )
            if (canEdit) {
                Spacer(modifier = Modifier.height(DETAIL_BUDGET_ROW_SPACING.dp))
                KeuTrackButton(
                    text = DETAIL_BUDGET_EMPTY_CTA,
                    onClick = onAdjustClick,
                    style = KeuTrackButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(DETAIL_BUDGET_ROW_SPACING.dp)) {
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
        }
    }
}

@Composable
private fun WalletBudgetRow(
    row: WalletBudgetRowUi,
    onClick: (() -> Unit)?,
) {
    val semantic = KeuTrackTheme.semanticColors
    val typography = KeuTrackTheme.typography
    val textColors = KeuTrackTheme.textColors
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
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .then(if (row.muted) Modifier.alpha(DETAIL_BUDGET_MUTED_ALPHA) else Modifier),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = row.title,
                style = typography.bodyBold16,
                color = textColors.title,
            )
            Text(
                text = row.spentLabel + DETAIL_BUDGET_SPENT_CAP + row.capLabel,
                style = typography.bodyRegular12,
                color = semantic.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(DETAIL_BUDGET_ROW_INNER.dp))
        KeuTrackProgressBar(
            progress = row.progress,
            isOverLimit = row.hasLimit && row.tone == WalletBudgetBarTone.Error && row.progress >= 1f,
            tone = row.tone.toProgressTone(),
            fillColor = if (row.hasLimit) null else parseCategoryColor(row.barColorHex),
        )
        row.footnote?.let { note ->
            Text(
                text = note,
                style = typography.bodyBold10,
                color = footnoteColor,
                modifier = Modifier.padding(top = DETAIL_BUDGET_FOOTNOTE_PT.dp),
            )
        }
    }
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
                    storageLocation = "BCA",
                    balanceLabel = "Rp 1.080.000",
                    typeLabel = "Family",
                    subtitle = "Shared · dibuat Sari",
                    isFamilyWallet = true,
                    canManage = true,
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
                                muted = false,
                                hasLimit = true,
                                barColorHex = "#FF7043",
                            ),
                            WalletBudgetRowUi(
                                categoryId = "w-anak_cat_transport",
                                title = "Transport",
                                spentLabel = "Rp 80.000",
                                capLabel = "Rp 200.000",
                                progress = 0.4f,
                                footnote = "40% dari pengeluaran wallet",
                                tone = WalletBudgetBarTone.Neutral,
                                muted = true,
                                hasLimit = false,
                                barColorHex = "#42A5F5",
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
                    canManageCategories = true,
                ),
            onBack = {},
        )
    }
}
