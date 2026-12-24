package com.mascill.keutrack.feature.dashboard.presentation.wallet

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mascill.keutrack.core.designsystem.component.KeuTrackButton
import com.mascill.keutrack.core.designsystem.component.KeuTrackCard
import com.mascill.keutrack.core.designsystem.component.KeuTrackCategoryChip
import com.mascill.keutrack.core.designsystem.component.KeuTrackTopBar
import com.mascill.keutrack.core.designsystem.component.snackbar.KeuTrackInlineSnackbar
import com.mascill.keutrack.core.designsystem.model.KeuTrackButtonStyle
import com.mascill.keutrack.core.designsystem.theme.KeuTrackTheme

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

@Composable
fun WalletDetailScreen(
    uiState: WalletDetailUIState,
    onBack: () -> Unit,
    onRenameClick: () -> Unit = {},
    onArchiveClick: () -> Unit = {},
    onManageCategoriesClick: () -> Unit = {},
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
                                Text(
                                    text = DETAIL_BALANCE_LABEL,
                                    style = KeuTrackTheme.typography.bodyRegular14,
                                    color = KeuTrackTheme.textColors.body,
                                )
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

@Preview(showBackground = true, name = "Wallet detail")
@Composable
private fun WalletDetailScreenPreview() {
    KeuTrackTheme(darkTheme = false) {
        WalletDetailScreen(
            uiState =
                WalletDetailUIState(
                    isLoading = false,
                    name = "Anak",
                    balanceLabel = "Rp 1.080.000",
                    typeLabel = "Family",
                    subtitle = "Shared · dibuat Sari",
                    isFamilyWallet = true,
                    canManage = true,
                    categories = previewCategories,
                    canManageCategories = true,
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
