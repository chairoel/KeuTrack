package com.mascill.keutrack.core.data.datasource.local

import com.mascill.keutrack.core.data.db.dao.CategoryDao
import com.mascill.keutrack.core.data.db.entity.CategoryEntity
import com.mascill.keutrack.core.domain.model.SyncStatus
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class CategoryLocalDataSourceImpl @Inject constructor(
    private val dao: CategoryDao,
) : CategoryLocalDataSource {

    override fun observeAll(): Flow<List<CategoryEntity>> = dao.observeAll()

    override fun observeByWalletId(walletId: String): Flow<List<CategoryEntity>> =
        dao.observeByWalletId(walletId)

    override suspend fun getById(id: String): CategoryEntity? = dao.getById(id)

    override suspend fun getPending(): List<CategoryEntity> = dao.getPending()

    override suspend fun updateSyncStatus(id: String, status: SyncStatus) {
        dao.updateSyncStatus(id, status.name)
    }

    override suspend fun insertAll(entities: List<CategoryEntity>) {
        dao.insertAll(entities)
    }

    override suspend fun upsert(entity: CategoryEntity) {
        dao.upsert(entity)
    }
}
