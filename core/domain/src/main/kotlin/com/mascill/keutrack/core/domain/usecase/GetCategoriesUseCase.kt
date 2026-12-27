package com.mascill.keutrack.core.domain.usecase

import com.mascill.keutrack.core.domain.model.Category
import com.mascill.keutrack.core.domain.model.CategoryType
import com.mascill.keutrack.core.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetCategoriesUseCase @Inject constructor(
    private val categoryRepository: CategoryRepository,
) {
    data class Params(
        val walletId: String,
        val type: CategoryType? = null,
        val includeArchived: Boolean = false,
    )

    operator fun invoke(params: Params): Flow<List<Category>> =
        categoryRepository.observeCategories(
            walletId = params.walletId,
            type = params.type,
            includeArchived = params.includeArchived,
        )
}
