package com.mascill.keutrack.core.data.repository

import com.mascill.keutrack.core.data.datasource.local.CategoryLocalDataSource
import com.mascill.keutrack.core.data.datasource.local.WalletLocalDataSource
import com.mascill.keutrack.core.data.db.entity.CategoryEntity
import com.mascill.keutrack.core.data.db.entity.WalletEntity
import com.mascill.keutrack.core.data.mapper.CategoryMapper
import com.mascill.keutrack.core.data.mapper.WalletMapper
import com.mascill.keutrack.core.domain.model.DefaultCategories
import com.mascill.keutrack.core.domain.model.WalletType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Gives a wallet its default categories. Safe to call repeatedly: existing rows (and
 * their renames / archive state) are kept, and seeded rows are SYNCED so one device's
 * seed never overwrites another member's edits remotely.
 */
@Singleton
class CategorySeeder @Inject constructor(
    private val local: CategoryLocalDataSource,
    private val walletLocal: WalletLocalDataSource,
    private val mapper: CategoryMapper,
    private val walletMapper: WalletMapper,
) {

    private val mutex = Mutex()

    suspend fun seed(walletId: String) {
        mutex.withLock {
            val wallet = walletLocal.getById(walletId) ?: return
            seedLocked(wallet)
        }
    }

    suspend fun seedAll() {
        mutex.withLock {
            walletLocal.observeAll().first().forEach { seedLocked(it) }
        }
    }

    private suspend fun seedLocked(entity: WalletEntity) {
        val wallet = walletMapper.toDomain(entity)
        val defaults = DefaultCategories.forWallet(wallet).map(mapper::toEntity)
        if (wallet.type == WalletType.FAMILY) {
            local.insertAll(defaults)
        } else {
            defaults.forEach { claimPersonalDefault(it) }
        }
    }

    /**
     * Personal default ids are shared by every personal wallet this device has seen, so
     * a row may still belong to a replaced wallet or to a previously signed-in account.
     */
    private suspend fun claimPersonalDefault(fresh: CategoryEntity) {
        val existing = local.getById(fresh.id)
        when {
            existing == null -> local.insertAll(listOf(fresh))
            existing.walletId == fresh.walletId -> Unit
            !existing.userId.isNullOrBlank() && existing.userId != fresh.userId ->
                local.upsert(fresh)
            walletLocal.getById(existing.walletId) == null ->
                local.upsert(existing.copy(walletId = fresh.walletId, userId = fresh.userId))
        }
    }
}
