package com.mascill.keutrack.feature.transaction.presentation.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class EntryTransactionKind {
    Expense,
    Income,
}

data class NewEntryCategoryUI(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val accent: Color,
    /** Catch-all "Lainnya" category; always kept visible in the two-row grid. */
    val isOther: Boolean = false,
)

data class WalletOptionUi(
    val id: String,
    val name: String,
    val typeLabel: String,
    val familyId: String?,
    val storageLocation: String = "",
)
