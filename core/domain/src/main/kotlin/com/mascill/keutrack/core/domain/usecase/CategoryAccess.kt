package com.mascill.keutrack.core.domain.usecase

import com.mascill.keutrack.core.domain.model.User
import com.mascill.keutrack.core.domain.model.Wallet
import com.mascill.keutrack.core.domain.model.WalletType

/**
 * Who may manage a wallet's categories: the owner for a personal wallet, every family
 * member for a family wallet. Archived wallets are read-only.
 */
object CategoryAccess {

    fun canManage(user: User?, wallet: Wallet): Boolean {
        if (user == null || wallet.isArchived) return false
        return when (wallet.type) {
            WalletType.PERSONAL -> wallet.ownerId == user.uid
            WalletType.FAMILY ->
                !wallet.familyId.isNullOrBlank() && wallet.familyId == user.familyId
        }
    }
}

internal const val CATEGORY_NAME_MIN_LENGTH = 2
internal const val CATEGORY_NAME_MAX_LENGTH = 40

internal fun categoryNameError(trimmed: String): String? =
    when {
        trimmed.length < CATEGORY_NAME_MIN_LENGTH ->
            "Nama kategori minimal $CATEGORY_NAME_MIN_LENGTH karakter"
        trimmed.length > CATEGORY_NAME_MAX_LENGTH ->
            "Nama kategori maksimal $CATEGORY_NAME_MAX_LENGTH karakter"
        else -> null
    }
