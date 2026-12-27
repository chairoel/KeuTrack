package com.mascill.keutrack.core.domain.repository

import com.mascill.keutrack.core.domain.model.Category
import com.mascill.keutrack.core.domain.model.CategoryType
import kotlinx.coroutines.flow.Flow

interface CategoryRepository {

    /** Categories of one wallet. A [type] filter also keeps `BOTH` categories. */
    fun observeCategories(
        walletId: String,
        type: CategoryType? = null,
        includeArchived: Boolean = false,
    ): Flow<List<Category>>

    /**
     * Every category of every wallet, archived included. Only for resolving the label
     * of an existing transaction; pickers must use [observeCategories].
     */
    fun observeCategoryLookup(): Flow<List<Category>>

    suspend fun getCategoryById(id: String): Category?

    /** Writes [category] locally as PENDING and schedules a sync. */
    suspend fun saveCategory(category: Category)
}
