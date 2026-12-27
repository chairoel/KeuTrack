package com.mascill.keutrack.core.data.repository

import com.mascill.keutrack.core.data.datasource.local.CategoryLocalDataSource
import com.mascill.keutrack.core.data.mapper.CategoryMapper
import com.mascill.keutrack.core.data.sync.SyncScheduler
import com.mascill.keutrack.core.domain.model.Category
import com.mascill.keutrack.core.domain.model.CategoryType
import com.mascill.keutrack.core.domain.model.SyncStatus
import com.mascill.keutrack.core.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import javax.inject.Inject
import javax.inject.Singleton

/** Categories are local-first and belong to a wallet. */
@Singleton
class CategoryRepositoryImpl @Inject constructor(
    private val local: CategoryLocalDataSource,
    private val mapper: CategoryMapper,
    private val seeder: CategorySeeder,
    private val syncScheduler: SyncScheduler,
) : CategoryRepository {

    override fun observeCategories(
        walletId: String,
        type: CategoryType?,
        includeArchived: Boolean,
    ): Flow<List<Category>> =
        local.observeByWalletId(walletId)
            .onStart { seeder.seed(walletId) }
            .map { entities ->
                entities.map(mapper::toDomain).filter { category ->
                    (includeArchived || !category.isArchived) &&
                        (type == null || category.type == type || category.type == CategoryType.BOTH)
                }
            }

    override fun observeCategoryLookup(): Flow<List<Category>> =
        local.observeAll()
            .onStart { seeder.seedAll() }
            .map { entities -> entities.map(mapper::toDomain) }

    override suspend fun getCategoryById(id: String): Category? =
        local.getById(id)?.let(mapper::toDomain)

    override suspend fun saveCategory(category: Category) {
        local.upsert(mapper.toEntity(category.copy(syncStatus = SyncStatus.PENDING)))
        syncScheduler.enqueueSync()
    }
}
