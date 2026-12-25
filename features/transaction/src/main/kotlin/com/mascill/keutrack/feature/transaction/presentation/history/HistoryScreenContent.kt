package com.mascill.keutrack.feature.transaction.presentation.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Scaffold
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mascill.keutrack.core.designsystem.component.KeuTrackButton
import com.mascill.keutrack.core.designsystem.component.KeuTrackTopBar
import com.mascill.keutrack.core.designsystem.component.snackbar.KeuTrackInlineSnackbar
import com.mascill.keutrack.core.designsystem.model.KeuTrackButtonStyle
import com.mascill.keutrack.core.designsystem.theme.KeuTrackTheme
import com.mascill.keutrack.core.domain.model.SyncStatus
import com.mascill.keutrack.feature.transaction.presentation.components.DateRangePickerDialogHost
import com.mascill.keutrack.feature.transaction.presentation.components.DeleteTransactionDialog
import com.mascill.keutrack.feature.transaction.presentation.components.HistoryAuthorBar
import com.mascill.keutrack.feature.transaction.presentation.components.HistoryCategoryBar
import com.mascill.keutrack.feature.transaction.presentation.components.HistoryPeriodBar
import com.mascill.keutrack.feature.transaction.presentation.components.HistoryPeriodTotalsRow
import com.mascill.keutrack.feature.transaction.presentation.components.SwipeRevealRow
import com.mascill.keutrack.feature.transaction.presentation.components.TransactionHistoryRow
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryAuthorOption
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryCategoryOption
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryPeriodPreset
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryScope
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryUIState
import com.mascill.keutrack.feature.transaction.presentation.model.TransactionCategoryIcon
import com.mascill.keutrack.feature.transaction.presentation.model.TransactionRowUi
import java.time.LocalDate

private const val HISTORY_FILTERED_EMPTY_TITLE = "Tidak ada transaksi di periode ini"
private const val HISTORY_FILTERED_EMPTY_BODY = "Coba ubah filter tanggal."
private const val HISTORY_FILTERED_EMPTY_CTA = "Ubah ke Semua"
private const val HISTORY_AUTHOR_EMPTY_TITLE = "Tidak ada transaksi dari %s"
private const val HISTORY_AUTHOR_PERIOD_EMPTY_TITLE = "Tidak ada transaksi dari %s di periode ini"
private const val HISTORY_AUTHOR_EMPTY_BODY = "Coba ubah filter penulis."
private const val HISTORY_AUTHOR_PERIOD_EMPTY_BODY = "Coba ubah filter penulis atau tanggal."
private const val HISTORY_CLEAR_AUTHOR_CTA = "Semua penulis"
private const val HISTORY_CATEGORY_EMPTY_TITLE = "Tidak ada transaksi di kategori %s"
private const val HISTORY_CATEGORY_PERIOD_EMPTY_TITLE =
    "Tidak ada transaksi di kategori %s di periode ini"
private const val HISTORY_CATEGORY_AUTHOR_EMPTY_TITLE =
    "Tidak ada transaksi dari %s di kategori %s"
private const val HISTORY_CATEGORY_AUTHOR_PERIOD_EMPTY_TITLE =
    "Tidak ada transaksi dari %s di kategori %s di periode ini"
private const val HISTORY_CATEGORY_EMPTY_BODY = "Coba ubah filter kategori."
private const val HISTORY_CATEGORY_PERIOD_EMPTY_BODY = "Coba ubah filter kategori atau tanggal."
private const val HISTORY_CATEGORY_AUTHOR_EMPTY_BODY = "Coba ubah filter kategori atau penulis."
private const val HISTORY_CATEGORY_AUTHOR_PERIOD_EMPTY_BODY =
    "Coba ubah filter kategori, penulis, atau tanggal."
private const val HISTORY_CLEAR_CATEGORY_CTA = "Semua kategori"
private const val HISTORY_EMPTY_CTA = "Tambah transaksi"
private const val HISTORY_ERROR_DISMISS = "Dismiss"
private const val HISTORY_TOP_BAR_ELEVATION = 4
private const val HISTORY_TOP_BAR_PH = 8
private const val HISTORY_TOP_BAR_PV = 4
private const val HISTORY_CONTENT_PH = 20
private const val HISTORY_CONTENT_PT = 8
private const val HISTORY_CONTENT_PB = 24
private const val HISTORY_ROW_SPACING = 10
private const val HISTORY_EMPTY_SPACING = 12
private const val HISTORY_FILTER_DROPDOWN_GAP = 8

@Composable
internal fun HistoryScreenContent(
    uiState: HistoryUIState,
    title: String,
    emptyTitle: String,
    emptyBody: String,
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
    val pageBg = KeuTrackTheme.contentColors.pageColor
    val semantic = KeuTrackTheme.semanticColors
    val today = LocalDate.now()
    var showCustomRangePicker by remember { mutableStateOf(false) }
    var revealedId by remember { mutableStateOf<String?>(null) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }
    val visibleItemIds = remember(uiState.items) { uiState.items.map { it.id } }
    val isWalletHistory = uiState.scope == HistoryScope.Wallet
    val isPersonalHistory = uiState.scope == HistoryScope.Personal

    LaunchedEffect(visibleItemIds) {
        if (revealedId != null && revealedId !in visibleItemIds) {
            revealedId = null
        }
        if (pendingDeleteId != null && pendingDeleteId !in visibleItemIds) {
            pendingDeleteId = null
        }
    }

    LaunchedEffect(uiState.isDeleting) {
        if (!uiState.isDeleting && pendingDeleteId != null && uiState.errorMessage == null) {
            pendingDeleteId = null
            revealedId = null
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            backgroundColor = pageBg,
            topBar = {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = pageBg,
                    elevation = HISTORY_TOP_BAR_ELEVATION.dp,
                ) {
                    KeuTrackTopBar(
                        title = title,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(
                                    horizontal = HISTORY_TOP_BAR_PH.dp,
                                    vertical = HISTORY_TOP_BAR_PV.dp,
                                ),
                        leading = {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = semantic.onSurface,
                                )
                            }
                        },
                    )
                }
            },
        ) { innerPadding ->
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
            ) {
                HistoryPeriodBar(
                    selectedPreset = uiState.periodPreset,
                    customRangeLabel =
                        uiState.periodSummaryLabel.takeIf {
                            uiState.periodPreset == HistoryPeriodPreset.Custom
                        },
                    rangeError = uiState.periodRangeError,
                    onPresetSelected = { preset ->
                        if (preset == HistoryPeriodPreset.Custom) {
                            showCustomRangePicker = true
                        } else {
                            onPeriodPresetSelected(preset)
                        }
                    },
                    modifier =
                        Modifier.padding(
                            start = HISTORY_CONTENT_PH.dp,
                            end = HISTORY_CONTENT_PH.dp,
                            top = HISTORY_CONTENT_PT.dp,
                        ),
                )
                val showCategoryFilter = uiState.categoryOptions.isNotEmpty()
                val showAuthorFilter = uiState.authorOptions.isNotEmpty()
                if (showCategoryFilter || showAuthorFilter) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = HISTORY_CONTENT_PH.dp,
                                    end = HISTORY_CONTENT_PH.dp,
                                    top = HISTORY_CONTENT_PT.dp,
                                ),
                        horizontalArrangement = Arrangement.spacedBy(HISTORY_FILTER_DROPDOWN_GAP.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        if (showCategoryFilter) {
                            HistoryCategoryBar(
                                options = uiState.categoryOptions,
                                selectedCategoryKey = uiState.categoryKey,
                                onCategorySelected = onCategorySelected,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (showAuthorFilter) {
                            HistoryAuthorBar(
                                options = uiState.authorOptions,
                                selectedUserId = uiState.authorUserId,
                                onAuthorSelected = onAuthorSelected,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                if (!uiState.isLoading) {
                    HistoryPeriodTotalsRow(
                        incomeTotal = uiState.incomeTotal,
                        expenseTotal = uiState.expenseTotal,
                        caption =
                            uiState.periodSummaryLabel.takeIf {
                                uiState.periodPreset != HistoryPeriodPreset.Custom
                            },
                        modifier =
                            Modifier.padding(
                                start = HISTORY_CONTENT_PH.dp,
                                end = HISTORY_CONTENT_PH.dp,
                                top = HISTORY_CONTENT_PT.dp,
                            ),
                    )
                }
                when {
                    uiState.isLoading -> {
                        Box(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = semantic.primary)
                        }
                    }

                    uiState.items.isEmpty() -> {
                        HistoryEmptyContent(
                            uiState = uiState,
                            emptyTitle = emptyTitle,
                            emptyBody = emptyBody,
                            onAddTransaction = onAddTransaction,
                            onClearPeriodFilter = onClearPeriodFilter,
                            onClearAuthorFilter = onClearAuthorFilter,
                            onClearCategoryFilter = onClearCategoryFilter,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        )
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding =
                                PaddingValues(
                                    start = HISTORY_CONTENT_PH.dp,
                                    end = HISTORY_CONTENT_PH.dp,
                                    top = HISTORY_CONTENT_PT.dp,
                                    bottom = HISTORY_CONTENT_PB.dp,
                                ),
                            verticalArrangement = Arrangement.spacedBy(HISTORY_ROW_SPACING.dp),
                        ) {
                            items(uiState.items, key = { it.id }) { row ->
                                SwipeRevealRow(
                                    revealed = revealedId == row.id,
                                    enabled = row.canEdit,
                                    onRevealedChange = { open ->
                                        revealedId =
                                            if (open) {
                                                row.id
                                            } else {
                                                revealedId.takeUnless { it == row.id }
                                            }
                                    },
                                    onEdit = {
                                        revealedId = null
                                        onTransactionClick(row.id)
                                    },
                                    onDelete = { pendingDeleteId = row.id },
                                ) { contentShape ->
                                    TransactionHistoryRow(
                                        row = row,
                                        shape = contentShape,
                                        chipLabel =
                                            when {
                                                isPersonalHistory -> ""
                                                isWalletHistory -> row.authorName
                                                else -> row.walletLabel
                                            },
                                        authorBelowDate =
                                            if (isWalletHistory || isPersonalHistory) {
                                                ""
                                            } else {
                                                row.authorName
                                            },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        uiState.errorMessage?.let { message ->
            KeuTrackInlineSnackbar(
                message = message,
                onDismiss = onDismissError,
                actionLabel = HISTORY_ERROR_DISMISS,
            )
        }
    }

    DateRangePickerDialogHost(
        visible = showCustomRangePicker,
        startDate = uiState.customFrom,
        endDate = uiState.customTo,
        onRangeSelected = { from, to ->
            onCustomRangeConfirmed(from, to)
            showCustomRangePicker = false
        },
        onDismiss = { showCustomRangePicker = false },
        maxDate = today,
    )

    pendingDeleteId?.let { deleteId ->
        DeleteTransactionDialog(
            isBusy = uiState.isDeleting,
            onDismiss = { pendingDeleteId = null },
            onConfirm = { onDeleteConfirmed(deleteId) },
        )
    }
}

@Composable
private fun HistoryEmptyContent(
    uiState: HistoryUIState,
    emptyTitle: String,
    emptyBody: String,
    onAddTransaction: () -> Unit,
    onClearPeriodFilter: () -> Unit,
    onClearAuthorFilter: () -> Unit,
    onClearCategoryFilter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val typography = KeuTrackTheme.typography
    val textColors = KeuTrackTheme.textColors
    val copy = historyEmptyCopy(uiState, emptyTitle, emptyBody)
    val hasFilterCta = copy.showClearPeriod || copy.showClearAuthor || copy.showClearCategory
    val firstClearTop = (HISTORY_EMPTY_SPACING * 2).dp
    val nextClearTop = HISTORY_EMPTY_SPACING.dp
    Column(
        modifier = modifier.padding(horizontal = HISTORY_CONTENT_PH.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = copy.title,
            style = typography.headingBold20,
            color = textColors.title,
            textAlign = TextAlign.Center,
        )
        Text(
            text = copy.body,
            style = typography.bodyRegular14,
            color = textColors.body,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = HISTORY_EMPTY_SPACING.dp),
        )
        if (copy.showClearPeriod) {
            KeuTrackButton(
                text = HISTORY_FILTERED_EMPTY_CTA,
                onClick = onClearPeriodFilter,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = firstClearTop),
            )
        }
        if (copy.showClearCategory) {
            KeuTrackButton(
                text = HISTORY_CLEAR_CATEGORY_CTA,
                onClick = onClearCategoryFilter,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = if (copy.showClearPeriod) nextClearTop else firstClearTop),
            )
        }
        if (copy.showClearAuthor) {
            KeuTrackButton(
                text = HISTORY_CLEAR_AUTHOR_CTA,
                onClick = onClearAuthorFilter,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(
                            top =
                                if (copy.showClearPeriod || copy.showClearCategory) {
                                    nextClearTop
                                } else {
                                    firstClearTop
                                },
                        ),
            )
        }
        KeuTrackButton(
            text = HISTORY_EMPTY_CTA,
            onClick = onAddTransaction,
            style = if (hasFilterCta) KeuTrackButtonStyle.Tertiary else KeuTrackButtonStyle.Primary,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        top = if (hasFilterCta) {
                            HISTORY_EMPTY_SPACING.dp
                        } else {
                            (HISTORY_EMPTY_SPACING * 2).dp
                        },
                    ),
        )
    }
}

private data class HistoryEmptyCopy(
    val title: String,
    val body: String,
    val showClearPeriod: Boolean,
    val showClearAuthor: Boolean,
    val showClearCategory: Boolean,
)

private fun historyEmptyCopy(
    uiState: HistoryUIState,
    emptyTitle: String,
    emptyBody: String,
): HistoryEmptyCopy {
    val period = uiState.hasActivePeriodFilter
    val author = uiState.hasActiveAuthorFilter
    val category = uiState.hasActiveCategoryFilter
    val authorLabel = uiState.selectedAuthorLabel
    val categoryLabel = uiState.selectedCategoryLabel
    return when {
        category && author && period ->
            HistoryEmptyCopy(
                title = HISTORY_CATEGORY_AUTHOR_PERIOD_EMPTY_TITLE.format(authorLabel, categoryLabel),
                body = HISTORY_CATEGORY_AUTHOR_PERIOD_EMPTY_BODY,
                showClearPeriod = true,
                showClearAuthor = true,
                showClearCategory = true,
            )
        category && author ->
            HistoryEmptyCopy(
                title = HISTORY_CATEGORY_AUTHOR_EMPTY_TITLE.format(authorLabel, categoryLabel),
                body = HISTORY_CATEGORY_AUTHOR_EMPTY_BODY,
                showClearPeriod = false,
                showClearAuthor = true,
                showClearCategory = true,
            )
        category && period ->
            HistoryEmptyCopy(
                title = HISTORY_CATEGORY_PERIOD_EMPTY_TITLE.format(categoryLabel),
                body = HISTORY_CATEGORY_PERIOD_EMPTY_BODY,
                showClearPeriod = true,
                showClearAuthor = false,
                showClearCategory = true,
            )
        category ->
            HistoryEmptyCopy(
                title = HISTORY_CATEGORY_EMPTY_TITLE.format(categoryLabel),
                body = HISTORY_CATEGORY_EMPTY_BODY,
                showClearPeriod = false,
                showClearAuthor = false,
                showClearCategory = true,
            )
        period && author ->
            HistoryEmptyCopy(
                title = HISTORY_AUTHOR_PERIOD_EMPTY_TITLE.format(authorLabel),
                body = HISTORY_AUTHOR_PERIOD_EMPTY_BODY,
                showClearPeriod = true,
                showClearAuthor = true,
                showClearCategory = false,
            )
        period ->
            HistoryEmptyCopy(
                title = HISTORY_FILTERED_EMPTY_TITLE,
                body = HISTORY_FILTERED_EMPTY_BODY,
                showClearPeriod = true,
                showClearAuthor = false,
                showClearCategory = false,
            )
        author ->
            HistoryEmptyCopy(
                title = HISTORY_AUTHOR_EMPTY_TITLE.format(authorLabel),
                body = HISTORY_AUTHOR_EMPTY_BODY,
                showClearPeriod = false,
                showClearAuthor = true,
                showClearCategory = false,
            )
        else ->
            HistoryEmptyCopy(
                title = emptyTitle,
                body = emptyBody,
                showClearPeriod = false,
                showClearAuthor = false,
                showClearCategory = false,
            )
    }
}

internal fun previewCategoryOptions(): List<HistoryCategoryOption> =
    listOf(
        HistoryCategoryOption(key = null, label = "Semua"),
        HistoryCategoryOption(key = "default:cat_makanan", label = "Makanan"),
        HistoryCategoryOption(key = "default:cat_transport", label = "Transport"),
        HistoryCategoryOption(key = "default:cat_gaji", label = "Gaji"),
        HistoryCategoryOption(key = "custom:expense:kopi", label = "Kopi"),
    )

internal fun previewAuthorOptions(): List<HistoryAuthorOption> =
    listOf(
        HistoryAuthorOption(userId = null, label = "Semua"),
        HistoryAuthorOption(userId = "user-1", label = "Saya"),
        HistoryAuthorOption(userId = "user-2", label = "Budi"),
        HistoryAuthorOption(userId = "user-3", label = "Siti"),
    )

internal fun previewHistoryItems(): List<TransactionRowUi> =
    listOf(
        TransactionRowUi(
            id = "1",
            title = "Bakmi GM Restaurant",
            categoryLabel = "Food & Drinks",
            timeLabel = "12:45 PM",
            amountLabel = "IDR 125.000",
            isExpense = true,
            walletLabel = "Dompet Utama",
            categoryIcon = TransactionCategoryIcon.Restaurant,
            syncStatus = SyncStatus.PENDING,
            authorName = "Sari",
        ),
        TransactionRowUi(
            id = "2",
            title = "Salary — March",
            categoryLabel = "Payout",
            timeLabel = "Mar 1",
            amountLabel = "IDR 5.500.000",
            isExpense = false,
            walletLabel = "Dompet Utama",
            categoryIcon = TransactionCategoryIcon.Payout,
            authorName = "Sari",
        ),
        TransactionRowUi(
            id = "3",
            title = "Family groceries",
            categoryLabel = "Shopping",
            timeLabel = "Yesterday",
            amountLabel = "IDR 80.000",
            isExpense = true,
            walletLabel = "Liburan",
            categoryIcon = TransactionCategoryIcon.Shopping,
            canEdit = false,
            authorLabel = "Budi",
            authorName = "Budi",
        ),
    )
