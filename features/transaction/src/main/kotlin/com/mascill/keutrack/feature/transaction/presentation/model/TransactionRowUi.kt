package com.mascill.keutrack.feature.transaction.presentation.model

import com.mascill.keutrack.core.domain.model.SyncStatus

data class TransactionRowUi(
    val id: String,
    val title: String,
    val categoryLabel: String,
    val timeLabel: String,
    val amountLabel: String,
    val isExpense: Boolean,
    val walletLabel: String,
    val categoryIconKey: String,
    val categoryColorHex: String = "#78909C",
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
    val canEdit: Boolean = true,
    val authorLabel: String? = null,
    val authorName: String = "",
)
