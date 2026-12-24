package com.mascill.keutrack.core.data.datasource.local

import com.mascill.keutrack.core.data.db.entity.BudgetEntity
import com.mascill.keutrack.core.domain.model.DefaultCategories

internal suspend fun BudgetLocalDataSource.findBudgetForExpense(
    month: String,
    categoryId: String,
    familyId: String?,
): BudgetEntity? {
    val familyKey = familyId?.takeIf { it.isNotBlank() }
    // Budgets store the default key; transactions carry the wallet's own category id.
    val budgetCategoryId = DefaultCategories.budgetKey(categoryId)
    return if (familyKey != null) {
        getByMonthCategoryAndFamily(month, budgetCategoryId, familyKey)
    } else {
        getByMonthCategoryPersonal(month, budgetCategoryId)
    }
}
