package com.mascill.keutrack.core.domain.model

import java.time.Instant

data class Category(
    val id: String,
    /** Wallet that owns this category. */
    val walletId: String,
    val userId: String? = null,
    val familyId: String? = null,
    val name: String,
    val icon: String,
    val color: String,
    val type: CategoryType,
    val isDefault: Boolean = false,
    /** Stable key of a default category (`cat_makanan`); null for custom categories. */
    val defaultKey: String? = null,
    val archivedAt: Instant? = null,
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
) {
    val isArchived: Boolean get() = archivedAt != null
}
