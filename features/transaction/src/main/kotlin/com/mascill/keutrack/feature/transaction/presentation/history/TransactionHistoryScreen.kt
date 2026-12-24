package com.mascill.keutrack.feature.transaction.presentation.history

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.tooling.preview.Preview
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
import com.mascill.keutrack.feature.transaction.presentation.components.HistoryPeriodBar
import com.mascill.keutrack.feature.transaction.presentation.components.HistoryPeriodTotalsRow
import com.mascill.keutrack.feature.transaction.presentation.components.SwipeRevealRow
import com.mascill.keutrack.feature.transaction.presentation.components.TransactionHistoryRow
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryAuthorOption
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryPeriodPreset
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryScope
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryUIState
import com.mascill.keutrack.feature.transaction.presentation.model.TransactionCategoryIcon
import com.mascill.keutrack.feature.transaction.presentation.model.TransactionRowUi
import java.time.LocalDate

private const val HISTORY_TITLE = "Riwayat"
private const val HISTORY_PERSONAL_TITLE = "Riwayat Personal"
private const val HISTORY_FAMILY_TITLE = "Riwayat Keluarga"
private const val HISTORY_WALLET_TITLE_PREFIX = "Riwayat "
private const val HISTORY_EMPTY_TITLE = "Belum ada transaksi"
private const val HISTORY_EMPTY_BODY = "Catat pemasukan atau pengeluaran pertamamu."
private const val HISTORY_PERSONAL_EMPTY_TITLE = "Belum ada transaksi personal"
private const val HISTORY_PERSONAL_EMPTY_BODY =
    "Belum ada transaksi di dompet personal. Gunakan tombol di bawah untuk menambah transaksi."
private const val HISTORY_FAMILY_EMPTY_TITLE = "Belum ada transaksi keluarga"
private const val HISTORY_FAMILY_EMPTY_BODY =
    "Belum ada transaksi di dompet keluarga. Gunakan tombol di bawah untuk menambah transaksi bersama."
private const val HISTORY_WALLET_EMPTY_TITLE = "Belum ada transaksi di wallet ini"
private const val HISTORY_WALLET_EMPTY_BODY =
    "Belum ada transaksi di wallet ini. Gunakan tombol di bawah untuk menambah transaksi."
private const val HISTORY_FILTERED_EMPTY_TITLE = "Tidak ada transaksi di periode ini"
private const val HISTORY_FILTERED_EMPTY_BODY = "Coba ubah filter tanggal."
private const val HISTORY_FILTERED_EMPTY_CTA = "Ubah ke Semua"
private const val HISTORY_AUTHOR_EMPTY_TITLE = "Tidak ada transaksi dari %s"
private const val HISTORY_AUTHOR_PERIOD_EMPTY_TITLE = "Tidak ada transaksi dari %s di periode ini"
private const val HISTORY_AUTHOR_EMPTY_BODY = "Coba ubah filter penulis."
private const val HISTORY_AUTHOR_PERIOD_EMPTY_BODY = "Coba ubah filter penulis atau tanggal."
private const val HISTORY_CLEAR_AUTHOR_CTA = "Semua penulis"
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

@Composable
fun TransactionHistoryScreen(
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
) {
    val pageBg = KeuTrackTheme.contentColors.pageColor
    val semantic = KeuTrackTheme.semanticColors
    val typography = KeuTrackTheme.typography
    val textColors = KeuTrackTheme.textColors
    val today = LocalDate.now()
    var showCustomRangePicker by remember { mutableStateOf(false) }
    var revealedId by remember { mutableStateOf<String?>(null) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }
    val visibleItemIds = remember(uiState.items) { uiState.items.map { it.id } }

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
                        title = historyTitle(uiState),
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
                if (uiState.authorOptions.isNotEmpty()) {
                    HistoryAuthorBar(
                        options = uiState.authorOptions,
                        selectedUserId = uiState.authorUserId,
                        onAuthorSelected = onAuthorSelected,
                        modifier =
                            Modifier.padding(
                                start = HISTORY_CONTENT_PH.dp,
                                end = HISTORY_CONTENT_PH.dp,
                                top = HISTORY_CONTENT_PT.dp,
                            ),
                    )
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
                            onAddTransaction = onAddTransaction,
                            onClearPeriodFilter = onClearPeriodFilter,
                            onClearAuthorFilter = onClearAuthorFilter,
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
    onAddTransaction: () -> Unit,
    onClearPeriodFilter: () -> Unit,
    onClearAuthorFilter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val typography = KeuTrackTheme.typography
    val textColors = KeuTrackTheme.textColors
    val copy = historyEmptyCopy(uiState)
    val hasFilterCta = copy.showClearPeriod || copy.showClearAuthor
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
                        .padding(top = (HISTORY_EMPTY_SPACING * 2).dp),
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
                            top = if (copy.showClearPeriod) {
                                HISTORY_EMPTY_SPACING.dp
                            } else {
                                (HISTORY_EMPTY_SPACING * 2).dp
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
)

private fun historyEmptyCopy(uiState: HistoryUIState): HistoryEmptyCopy {
    val period = uiState.hasActivePeriodFilter
    val author = uiState.hasActiveAuthorFilter
    val label = uiState.selectedAuthorLabel
    return when {
        period && author ->
            HistoryEmptyCopy(
                title = HISTORY_AUTHOR_PERIOD_EMPTY_TITLE.format(label),
                body = HISTORY_AUTHOR_PERIOD_EMPTY_BODY,
                showClearPeriod = true,
                showClearAuthor = true,
            )
        period ->
            HistoryEmptyCopy(
                title = HISTORY_FILTERED_EMPTY_TITLE,
                body = HISTORY_FILTERED_EMPTY_BODY,
                showClearPeriod = true,
                showClearAuthor = false,
            )
        author ->
            HistoryEmptyCopy(
                title = HISTORY_AUTHOR_EMPTY_TITLE.format(label),
                body = HISTORY_AUTHOR_EMPTY_BODY,
                showClearPeriod = false,
                showClearAuthor = true,
            )
        else ->
            HistoryEmptyCopy(
                title = historyEmptyTitle(uiState.scope),
                body = historyEmptyBody(uiState.scope),
                showClearPeriod = false,
                showClearAuthor = false,
            )
    }
}

@Preview(showBackground = true)
@Composable
private fun TransactionHistoryScreenPreview() {
    KeuTrackTheme(darkTheme = false) {
        TransactionHistoryScreen(
            uiState =
                HistoryUIState(
                    isLoading = false,
                    items = previewHistoryItems(),
                    incomeTotal = 5_500_000L,
                    expenseTotal = 125_000L,
                ),
            onBack = {},
            onAddTransaction = {},
        )
    }
}

@Preview(
    name = "History — Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun TransactionHistoryScreenDarkPreview() {
    KeuTrackTheme(darkTheme = true) {
        TransactionHistoryScreen(
            uiState =
                HistoryUIState(
                    isLoading = false,
                    items = previewHistoryItems(),
                    incomeTotal = 5_500_000L,
                    expenseTotal = 125_000L,
                ),
            onBack = {},
            onAddTransaction = {},
        )
    }
}

@Preview(showBackground = true, name = "History — Empty")
@Composable
private fun TransactionHistoryEmptyPreview() {
    KeuTrackTheme {
        TransactionHistoryScreen(
            uiState = HistoryUIState(isLoading = false),
            onBack = {},
            onAddTransaction = {},
        )
    }
}

@Preview(showBackground = true, name = "History — Empty filtered")
@Composable
private fun TransactionHistoryEmptyFilteredPreview() {
    KeuTrackTheme {
        TransactionHistoryScreen(
            uiState =
                HistoryUIState(
                    isLoading = false,
                    periodPreset = HistoryPeriodPreset.Last7Days,
                    periodSummaryLabel = "7 hari",
                    hasActivePeriodFilter = true,
                ),
            onBack = {},
            onAddTransaction = {},
        )
    }
}

@Preview(showBackground = true, name = "History — Family authors")
@Composable
private fun TransactionHistoryFamilyAuthorPreview() {
    KeuTrackTheme {
        TransactionHistoryScreen(
            uiState =
                HistoryUIState(
                    isLoading = false,
                    items = previewHistoryItems(),
                    scope = HistoryScope.Family,
                    incomeTotal = 5_500_000L,
                    expenseTotal = 205_000L,
                    authorUserId = "user-2",
                    authorOptions = previewAuthorOptions(),
                    hasActiveAuthorFilter = true,
                ),
            onBack = {},
            onAddTransaction = {},
        )
    }
}

@Preview(showBackground = true, name = "History — Empty author filter")
@Composable
private fun TransactionHistoryEmptyAuthorPreview() {
    KeuTrackTheme {
        TransactionHistoryScreen(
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

private fun historyTitle(uiState: HistoryUIState): String =
    when (uiState.scope) {
        HistoryScope.All -> HISTORY_TITLE
        HistoryScope.Personal -> HISTORY_PERSONAL_TITLE
        HistoryScope.Family -> HISTORY_FAMILY_TITLE
        HistoryScope.Wallet ->
            uiState.walletName.takeIf { it.isNotBlank() }?.let { HISTORY_WALLET_TITLE_PREFIX + it }
                ?: HISTORY_TITLE
    }

private fun historyEmptyTitle(scope: HistoryScope): String =
    when (scope) {
        HistoryScope.All -> HISTORY_EMPTY_TITLE
        HistoryScope.Personal -> HISTORY_PERSONAL_EMPTY_TITLE
        HistoryScope.Family -> HISTORY_FAMILY_EMPTY_TITLE
        HistoryScope.Wallet -> HISTORY_WALLET_EMPTY_TITLE
    }

private fun historyEmptyBody(scope: HistoryScope): String =
    when (scope) {
        HistoryScope.All -> HISTORY_EMPTY_BODY
        HistoryScope.Personal -> HISTORY_PERSONAL_EMPTY_BODY
        HistoryScope.Family -> HISTORY_FAMILY_EMPTY_BODY
        HistoryScope.Wallet -> HISTORY_WALLET_EMPTY_BODY
    }

private fun previewAuthorOptions(): List<HistoryAuthorOption> =
    listOf(
        HistoryAuthorOption(userId = null, label = "Semua"),
        HistoryAuthorOption(userId = "user-1", label = "Saya"),
        HistoryAuthorOption(userId = "user-2", label = "Budi"),
        HistoryAuthorOption(userId = "user-3", label = "Siti"),
    )

private fun previewHistoryItems(): List<TransactionRowUi> =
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
        ),
    )
