package com.mascill.keutrack.core.domain.usecase

import com.mascill.keutrack.core.domain.model.Category
import com.mascill.keutrack.core.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * All categories (every wallet, archived included) for labelling existing transactions.
 * Pickers use [GetCategoriesUseCase].
 */
class ObserveCategoryLookupUseCase @Inject constructor(
    private val categoryRepository: CategoryRepository,
) {
    operator fun invoke(): Flow<List<Category>> = categoryRepository.observeCategoryLookup()
}
