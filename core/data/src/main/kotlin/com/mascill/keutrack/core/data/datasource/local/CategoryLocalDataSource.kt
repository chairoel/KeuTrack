package com.mascill.keutrack.core.data.datasource.local

import com.mascill.keutrack.core.data.db.entity.CategoryEntity
import com.mascill.keutrack.core.domain.model.SyncStatus
import kotlinx.coroutines.flow.Flow

interface CategoryLocalDataSource {
    fun observeAll(): Flow<List<CategoryEntity>>
    fun observeByWalletId(walletId: String): Flow<List<CategoryEntity>>
    suspend fun getById(id: String): CategoryEntity?
    suspend fun getPending(): List<CategoryEntity>
    suspend fun updateSyncStatus(id: String, status: SyncStatus)

    /** Inserts rows whose id does not exist yet. */
    suspend fun insertAll(entities: List<CategoryEntity>)
    suspend fun upsert(entity: CategoryEntity)
}
