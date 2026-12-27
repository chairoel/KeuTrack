package com.mascill.keutrack.core.data.datasource.local

import com.mascill.keutrack.core.data.db.entity.BudgetEntity
import com.mascill.keutrack.core.domain.model.DefaultCategories
import com.mascill.keutrack.core.domain.model.Transaction
import com.mascill.keutrack.core.domain.model.TransactionType

/**
 * Budgets that an expense should increment or reverse.
 *
 * Personal expenses match the legacy personal budget (`walletId` null) and the
 * wallet-scope budget (`walletId` + wallet category id). Family expenses may match
 * both the family-scope budget (`walletId` null, keyed by `defaultKey`) and the
 * wallet-scope budget. Archived wallets match nothing so their spend stays out of
 * active progress.
 */
internal suspend fun findBudgetsForExpense(
    budgetLocal: BudgetLocalDataSource,
    categoryLocal: CategoryLocalDataSource,
    walletLocal: WalletLocalDataSource,
    transaction: Transaction,
    month: String,
): List<BudgetEntity> {
    if (transaction.type != TransactionType.EXPENSE) return emptyList()

    val familyKey = transaction.familyId?.takeIf { it.isNotBlank() }
    if (familyKey == null) {
        val personalKey = DefaultCategories.budgetKey(transaction.categoryId)
        return listOfNotNull(
            budgetLocal.getByMonthCategoryPersonal(month, personalKey),
            budgetLocal.getByMonthWalletAndCategory(
                month = month,
                walletId = transaction.walletId,
                categoryId = transaction.categoryId,
            ),
        ).distinctBy { it.id }
    }

    val wallet = walletLocal.getById(transaction.walletId)
    if (wallet?.archivedAtEpochMs != null) return emptyList()

    val defaultKey =
        categoryLocal.getById(transaction.categoryId)?.defaultKey
            ?: DefaultCategories.keyOf(transaction.categoryId)
    val familyCategoryId = defaultKey ?: transaction.categoryId

    return listOfNotNull(
        budgetLocal.getByMonthCategoryAndFamily(month, familyCategoryId, familyKey),
        budgetLocal.getByMonthWalletAndCategory(
            month = month,
            walletId = transaction.walletId,
            categoryId = transaction.categoryId,
        ),
    ).distinctBy { it.id }
}

internal fun normalizeFamilyBudgetWalletId(
    familyId: String?,
    walletId: String?,
    categoryId: String,
): String? =
    if (!familyId.isNullOrBlank() && categoryId in DefaultCategories.keys) {
        null
    } else {
        walletId
    }
