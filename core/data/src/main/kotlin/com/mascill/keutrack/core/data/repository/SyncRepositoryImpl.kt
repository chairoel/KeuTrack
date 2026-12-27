package com.mascill.keutrack.core.data.repository

import com.mascill.keutrack.core.common.utils.PeriodBounds
import com.mascill.keutrack.core.data.datasource.firestore.BudgetFirestoreDataSource
import com.mascill.keutrack.core.data.datasource.firestore.CategoryFirestoreDataSource
import com.mascill.keutrack.core.data.datasource.firestore.CategorySummaryFirestoreDataSource
import com.mascill.keutrack.core.data.datasource.firestore.TransactionFirestoreDataSource
import com.mascill.keutrack.core.data.datasource.firestore.WalletFirestoreDataSource
import com.mascill.keutrack.core.data.datasource.local.BudgetLocalDataSource
import com.mascill.keutrack.core.data.datasource.local.CategoryLocalDataSource
import com.mascill.keutrack.core.data.datasource.local.CategorySummaryLocalDataSource
import com.mascill.keutrack.core.data.datasource.local.TransactionLocalDataSource
import com.mascill.keutrack.core.data.datasource.local.WalletLocalDataSource
import com.mascill.keutrack.core.data.datasource.local.findBudgetsForExpense
import com.mascill.keutrack.core.data.datasource.local.normalizeFamilyBudgetWalletId
import com.mascill.keutrack.core.data.db.entity.BudgetEntity
import com.mascill.keutrack.core.data.db.entity.PendingTransactionDeleteEntity
import com.mascill.keutrack.core.data.db.entity.TransactionEntity
import com.mascill.keutrack.core.data.mapper.BudgetMapper
import com.mascill.keutrack.core.data.mapper.CategoryMapper
import com.mascill.keutrack.core.data.mapper.CategorySummaryMapper
import com.mascill.keutrack.core.data.mapper.TransactionMapper
import com.mascill.keutrack.core.data.mapper.WalletMapper
import com.mascill.keutrack.core.data.sync.SyncScheduler
import com.mascill.keutrack.core.domain.model.Category
import com.mascill.keutrack.core.domain.model.CategoryBreakdown
import com.mascill.keutrack.core.domain.model.CategorySummary
import com.mascill.keutrack.core.domain.model.DefaultCategories
import com.mascill.keutrack.core.domain.model.SyncStatus
import com.mascill.keutrack.core.domain.model.Transaction
import com.mascill.keutrack.core.domain.model.TransactionType
import com.mascill.keutrack.core.domain.model.WalletType
import com.mascill.keutrack.core.domain.repository.PeriodPreferencesRepository
import com.mascill.keutrack.core.domain.repository.SyncRepository
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

@Singleton
class SyncRepositoryImpl @Inject constructor(
    private val transactionLocal: TransactionLocalDataSource,
    private val walletLocal: WalletLocalDataSource,
    private val budgetLocal: BudgetLocalDataSource,
    private val summaryLocal: CategorySummaryLocalDataSource,
    private val transactionRemote: TransactionFirestoreDataSource,
    private val walletRemote: WalletFirestoreDataSource,
    private val budgetRemote: BudgetFirestoreDataSource,
    private val summaryRemote: CategorySummaryFirestoreDataSource,
    private val transactionMapper: TransactionMapper,
    private val walletMapper: WalletMapper,
    private val budgetMapper: BudgetMapper,
    private val summaryMapper: CategorySummaryMapper,
    private val syncScheduler: SyncScheduler,
    private val periodPreferences: PeriodPreferencesRepository,
    private val categoryLocal: CategoryLocalDataSource,
    private val categoryRemote: CategoryFirestoreDataSource,
    private val categoryMapper: CategoryMapper,
    private val categorySeeder: CategorySeeder,
) : SyncRepository {

    override suspend fun syncPendingWallets() {
        try {
            var hasFailure = false
            walletLocal.getPending().forEach { entity ->
                try {
                    walletRemote.upsertWallet(walletMapper.toDomain(entity))
                    val hasPendingTx =
                        transactionLocal.getPending().any { it.walletId == entity.id }
                    if (!hasPendingTx) {
                        walletLocal.updateSyncStatus(entity.id, SyncStatus.SYNCED)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    walletLocal.updateSyncStatus(entity.id, SyncStatus.FAILED)
                    hasFailure = true
                }
            }
            if (hasFailure) throw IllegalStateException("One or more wallets failed to sync")
        } catch (e: CancellationException) {
            throw e
        }
    }

    override suspend fun syncPendingBudgets() {
        try {
            var hasFailure = false
            budgetLocal.getPending().forEach { entity ->
                try {
                    budgetRemote.upsertBudget(budgetMapper.toDomain(entity))
                    budgetLocal.updateSyncStatus(entity.id, SyncStatus.SYNCED)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    budgetLocal.updateSyncStatus(entity.id, SyncStatus.FAILED)
                    hasFailure = true
                }
            }
            if (hasFailure) throw IllegalStateException("One or more budgets failed to sync")
        } catch (e: CancellationException) {
            throw e
        }
    }

    override suspend fun syncPendingCategories() {
        try {
            var hasFailure = false
            categoryLocal.getPending().forEach { entity ->
                try {
                    categoryRemote.upsertCategory(categoryMapper.toDomain(entity))
                    categoryLocal.updateSyncStatus(entity.id, SyncStatus.SYNCED)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    categoryLocal.updateSyncStatus(entity.id, SyncStatus.FAILED)
                    hasFailure = true
                }
            }
            if (hasFailure) throw IllegalStateException("One or more categories failed to sync")
        } catch (e: CancellationException) {
            throw e
        }
    }

    override suspend fun syncPendingTransactions() {
        try {
            var hasFailure = false
            val cycleStartDay = periodPreferences.observe().first().cycleStartDay
            val pendingDeletes = transactionLocal.getPendingDeletes()
            val outboxIds = pendingDeletes.map { it.id }.toSet()

            pendingDeletes.forEach { pending ->
                try {
                    pushPendingDelete(pending, cycleStartDay)
                    transactionLocal.removePendingDelete(pending.id)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    transactionLocal.updateDeleteSyncStatus(pending.id, SyncStatus.FAILED)
                    hasFailure = true
                }
            }

            transactionLocal.getPending().forEach { entity ->
                if (entity.id in outboxIds) return@forEach
                try {
                    pushPendingUpsert(entity, cycleStartDay)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    transactionLocal.updateSyncStatus(entity.id, SyncStatus.FAILED)
                    hasFailure = true
                }
            }
            if (hasFailure) throw IllegalStateException("One or more transactions failed to sync")
        } catch (e: CancellationException) {
            throw e
        }
    }

    override suspend fun syncAll() {
        try {
            // Wallets/budgets first so remote docs exist before transaction increments.
            syncPendingWallets()
            syncPendingBudgets()
            syncPendingTransactions()
            // Last: transactions do not depend on category documents.
            syncPendingCategories()
        } catch (e: CancellationException) {
            throw e
        }
    }

    override suspend fun syncFamilyData(familyId: String) {
        try {
            if (familyId.isBlank()) return

            val outboxIds = transactionLocal.getPendingDeletes().map { it.id }.toSet()
            val remoteWallets = walletRemote.getByFamilyId(familyId)
            val remoteTransactions =
                transactionRemote.getByFamilyId(familyId, limit = FAMILY_TX_PULL_LIMIT)

            upsertPulledTransactions(remoteTransactions, outboxIds)
            val sweep = sweepOrphanTransactions(
                localCandidates = transactionLocal.getByFamilyId(familyId),
                pulled = remoteTransactions,
                outboxIds = outboxIds,
                reverseSummary = true,
                remapFamilyCategory = true,
            )
            val pendingWalletIds =
                transactionLocal.getPending().map { it.walletId }.toSet()
            val pulledForBalance = remoteTransactions + sweep.retained

            remoteWallets.forEach { wallet ->
                val existing = walletLocal.getById(wallet.id)
                if (existing != null && existing.syncStatus == SyncStatus.PENDING.name) {
                    return@forEach
                }
                if (wallet.id in pendingWalletIds) {
                    return@forEach
                }
                val computedBalance =
                    pulledForBalance
                        .filter { it.walletId == wallet.id }
                        .distinctBy { it.id }
                        .sumOf { walletDeltaFor(it) }
                walletLocal.upsert(
                    walletMapper.toEntity(
                        wallet.copy(
                            balance = computedBalance,
                            syncStatus = SyncStatus.SYNCED,
                        ),
                    ),
                )
                if (wallet.balance != computedBalance) {
                    try {
                        walletRemote.setBalance(wallet.id, computedBalance)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // Local is already corrected; remote can catch up on the next pull.
                    }
                }
            }

            remoteWallets.forEach { categorySeeder.seed(it.id) }
            pullCategories(
                fetch = { categoryRemote.getByFamilyId(familyId) },
                accept = { it.familyId == familyId },
            )

            hydrateFamilyBudgets(familyId)
        } catch (e: CancellationException) {
            throw e
        }
    }

    override suspend fun syncPersonalData(userId: String) {
        try {
            if (userId.isBlank()) return

            val remoteWallets = walletRemote.getByOwnerId(userId)
                .filter { it.type == WalletType.PERSONAL }
            if (remoteWallets.isEmpty()) return

            val canonical = remoteWallets.minBy { it.createdAt }
            val remoteTxs = transactionRemote.getByUserId(userId, limit = PERSONAL_TX_PULL_LIMIT)
                .filter { it.walletId == canonical.id }
            val pendingTxs = transactionLocal.getPending()
            val pendingWalletIds = pendingTxs.map { it.walletId }.toSet()
            val outboxIds = transactionLocal.getPendingDeletes().map { it.id }.toSet()

            walletLocal.getByType(WalletType.PERSONAL.value)
                .filter { it.id != canonical.id && it.id !in pendingWalletIds }
                .forEach { extra -> walletLocal.delete(extra.id) }

            val upsertedTxs = mutableListOf<Transaction>()
            remoteTxs.forEach { transaction ->
                if (transaction.id in outboxIds) return@forEach
                val existingTx = transactionLocal.getById(transaction.id)
                if (existingTx != null && isUnsyncedLocal(existingTx.syncStatus)) {
                    return@forEach
                }
                val synced = transaction.copy(syncStatus = SyncStatus.SYNCED)
                transactionLocal.upsert(transactionMapper.toEntity(synced))
                upsertedTxs += synced
            }

            val sweep = sweepOrphanTransactions(
                localCandidates = transactionLocal.getByWalletId(canonical.id),
                pulled = remoteTxs,
                outboxIds = outboxIds,
                reverseSummary = false,
                remapFamilyCategory = false,
            )
            upsertedTxs += sweep.retained

            val pendingWalletIdsAfterSweep =
                transactionLocal.getPending().map { it.walletId }.toSet()
            val existing = walletLocal.getById(canonical.id)
            if (existing?.syncStatus != SyncStatus.PENDING.name &&
                canonical.id !in pendingWalletIdsAfterSweep
            ) {
                val computed = (remoteTxs + sweep.retained)
                    .distinctBy { it.id }
                    .sumOf { walletDeltaFor(it) }
                walletLocal.upsert(
                    walletMapper.toEntity(
                        canonical.copy(
                            balance = computed,
                            syncStatus = SyncStatus.SYNCED,
                        ),
                    ),
                )
                if (canonical.balance != computed) {
                    try {
                        walletRemote.setBalance(canonical.id, computed)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // Local is already corrected; remote can catch up on the next pull.
                    }
                }
            }

            categorySeeder.seed(canonical.id)
            pullCategories(
                fetch = { categoryRemote.getByUserId(userId) },
                accept = { it.familyId.isNullOrBlank() && it.walletId == canonical.id },
            )

            val pendingCanonicalTxs = transactionLocal.getPending()
                .filter { it.walletId == canonical.id }
                .map(transactionMapper::toDomain)
            val cycleStartDay = periodPreferences.observe().first().cycleStartDay
            rebuildPersonalSummaries(
                userId = userId,
                transactions = (upsertedTxs + pendingCanonicalTxs).distinctBy { it.id },
                extraPeriods = sweep.deleted.map { monthKey(it, cycleStartDay) }.toSet(),
            )
        } catch (e: CancellationException) {
            throw e
        }
    }

    override suspend fun hasPendingSync(): Boolean =
        walletLocal.getPending().isNotEmpty() ||
            budgetLocal.getPending().isNotEmpty() ||
            categoryLocal.getPending().isNotEmpty() ||
            transactionLocal.getPending().isNotEmpty() ||
            transactionLocal.getPendingDeletes().isNotEmpty()

    override fun enqueuePendingSync(force: Boolean) {
        syncScheduler.enqueueSync(force = force)
    }

    private suspend fun pushPendingDelete(
        pending: PendingTransactionDeleteEntity,
        cycleStartDay: Int,
    ) {
        val remote = transactionRemote.getById(pending.id)
        val expected = remote ?: pending.toExpectedTransaction()
        val month = monthKey(expected, cycleStartDay)
        val budgets = budgetMatches(expected, month)
        transactionRemote.deleteTransactionWithReverse(
            transactionId = pending.id,
            expected = expected,
            budgetIds = budgets.map { it.id },
            budgetDelta = budgetDeltaFor(expected, budgets, sign = -1),
            walletDelta = -walletDeltaFor(expected),
            summaries = summariesFor(expected, oldMonth = month, newMonth = null),
        )
    }

    private suspend fun pushPendingUpsert(
        entity: TransactionEntity,
        cycleStartDay: Int,
    ) {
        val local = transactionMapper.toDomain(entity)
        val remote = transactionRemote.getById(local.id)
        val oldMonth = remote?.let { monthKey(it, cycleStartDay) }
        val newMonth = monthKey(local, cycleStartDay)
        val oldBudgets = if (remote != null && oldMonth != null) {
            budgetMatches(remote, oldMonth)
        } else {
            emptyList()
        }
        val matchedNewBudgets = budgetMatches(local, newMonth)
        // A budget created after this expense already seeded the amount.
        val newBudgets =
            if (remote == null) {
                matchedNewBudgets.filter { budget ->
                    budget.createdAtEpochMs < entity.createdAtEpochMs
                }
            } else {
                matchedNewBudgets
            }

        transactionRemote.upsertTransactionWithSideEffects(
            transaction = local,
            remoteSnapshot = remote,
            oldWalletId = remote?.walletId,
            oldWalletDelta = remote?.let { -walletDeltaFor(it) } ?: 0L,
            newWalletDelta = walletDeltaFor(local),
            oldBudgetIds = oldBudgets.map { it.id },
            oldBudgetDelta = budgetDeltaFor(remote, oldBudgets, sign = -1),
            newBudgetIds = newBudgets.map { it.id },
            newBudgetDelta = budgetDeltaFor(local, newBudgets, sign = +1),
            summaries = summariesFor(local, oldMonth, newMonth),
        )
        transactionLocal.updateSyncStatus(entity.id, SyncStatus.SYNCED)
        walletLocal.updateSyncStatus(local.walletId, SyncStatus.SYNCED)
    }

    private fun PendingTransactionDeleteEntity.toExpectedTransaction(): Transaction =
        Transaction(
            id = id,
            walletId = walletId,
            userId = userId,
            familyId = familyId,
            type = TransactionType.fromValue(type),
            amount = amount,
            categoryId = categoryId,
            note = null,
            date = Instant.ofEpochMilli(dateEpochMs),
            addedByName = "",
            syncStatus = SyncStatus.PENDING,
            createdAt = Instant.ofEpochMilli(queuedAtEpochMs),
        )

    private fun walletDeltaFor(transaction: Transaction): Long =
        when (transaction.type) {
            TransactionType.INCOME -> transaction.amount
            TransactionType.EXPENSE -> -transaction.amount
        }

    private suspend fun upsertPulledTransactions(
        remoteTransactions: List<Transaction>,
        outboxIds: Set<String>,
    ) {
        remoteTransactions.forEach { transaction ->
            if (transaction.id in outboxIds) return@forEach
            val existing = transactionLocal.getById(transaction.id)
            if (existing != null && isUnsyncedLocal(existing.syncStatus)) {
                return@forEach
            }
            transactionLocal.upsert(
                transactionMapper.toEntity(
                    transaction.copy(
                        // Older family documents still carry the unscoped default id.
                        categoryId = DefaultCategories.scopedId(
                            categoryId = transaction.categoryId,
                            walletId = transaction.walletId,
                            familyId = transaction.familyId,
                        ),
                        syncStatus = SyncStatus.SYNCED,
                    ),
                ),
            )
        }
    }

    /**
     * Best effort: a category pull failure (offline, rules not published yet) must not
     * block wallet, transaction, or budget hydration. Unsynced local edits win.
     */
    private suspend fun pullCategories(
        fetch: suspend () -> List<Category>,
        accept: (Category) -> Boolean,
    ) {
        try {
            fetch().filter(accept).forEach { remote ->
                val existing = categoryLocal.getById(remote.id)
                if (existing != null && isUnsyncedLocal(existing.syncStatus)) return@forEach
                categoryLocal.upsert(categoryMapper.toEntity(remote))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Seeded defaults stay usable until the next pull.
        }
    }

    private suspend fun sweepOrphanTransactions(
        localCandidates: List<TransactionEntity>,
        pulled: List<Transaction>,
        outboxIds: Set<String>,
        reverseSummary: Boolean,
        remapFamilyCategory: Boolean,
    ): SweepResult {
        val remoteIds = pulled.map { it.id }.toSet()
        val oldestPulled = pulled.minByOrNull { it.date }?.date
        val deleted = mutableListOf<Transaction>()
        val retained = mutableListOf<Transaction>()
        localCandidates
            .filter { it.syncStatus == SyncStatus.SYNCED.name }
            .filter { it.id !in remoteIds }
            .filter { it.id !in outboxIds }
            .filter { entity ->
                val date = Instant.ofEpochMilli(entity.dateEpochMs)
                oldestPulled == null || !date.isBefore(oldestPulled)
            }
            .forEach { entity ->
                val confirmed = confirmRemoteTransaction(entity, remapFamilyCategory)
                if (confirmed != null) {
                    retained += confirmed
                } else {
                    val old = transactionMapper.toDomain(entity)
                    reverseLocalOrphan(old, reverseSummary)
                    deleted += old
                }
            }
        return SweepResult(deleted = deleted, retained = retained)
    }

    /**
     * A pull snapshot can miss a document that still exists remotely, for example
     * when this device pushed the row after the query started. Keep the local row
     * unless [TransactionFirestoreDataSource.getById] confirms the document is gone.
     * If the confirm read fails, keep the local row.
     */
    private suspend fun confirmRemoteTransaction(
        entity: TransactionEntity,
        remapFamilyCategory: Boolean,
    ): Transaction? {
        val remote =
            try {
                transactionRemote.getById(entity.id)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                return transactionMapper.toDomain(entity)
            } ?: return null

        val synced =
            remote.copy(
                categoryId =
                    if (remapFamilyCategory) {
                        DefaultCategories.scopedId(
                            categoryId = remote.categoryId,
                            walletId = remote.walletId,
                            familyId = remote.familyId,
                        )
                    } else {
                        remote.categoryId
                    },
                syncStatus = SyncStatus.SYNCED,
            )
        transactionLocal.upsert(transactionMapper.toEntity(synced))
        return synced
    }

    private data class SweepResult(
        val deleted: List<Transaction>,
        val retained: List<Transaction>,
    )

    private suspend fun reverseLocalOrphan(
        old: Transaction,
        reverseSummary: Boolean,
    ) {
        val cycleStartDay = periodPreferences.observe().first().cycleStartDay
        val month = monthKey(old, cycleStartDay)
        val budgets = budgetMatches(old, month)
        transactionLocal.applyDeletedTransactionAtomically(
            id = old.id,
            walletId = old.walletId,
            walletDelta = -walletDeltaFor(old),
            budgetIds = budgets.map { it.id },
            budgetDelta = budgetDeltaFor(old, budgets, sign = -1),
            summaryUpsert = if (reverseSummary) {
                summaryMapper.toEntity(summaryAfterReverse(old, month))
            } else {
                null
            },
            pendingDelete = null,
        )
    }

    private suspend fun summaryAfterReverse(
        transaction: Transaction,
        month: String,
    ): CategorySummary {
        val base = summaryLocal.getByPeriod(month, transaction.userId)
            ?.let(summaryMapper::toDomain)
            ?: CategorySummary(
                period = month,
                userId = transaction.userId,
                familyId = transaction.familyId,
                totalIncome = 0L,
                totalExpense = 0L,
                byCategory = emptyMap(),
            )
        return summaryAfterDelta(base, transaction, sign = -1)
    }

    private fun summaryAfterDelta(
        base: CategorySummary,
        transaction: Transaction,
        sign: Int,
    ): CategorySummary {
        val incomeDelta =
            if (transaction.type == TransactionType.INCOME) transaction.amount * sign else 0L
        val expenseDelta =
            if (transaction.type == TransactionType.EXPENSE) transaction.amount * sign else 0L
        val existingBreakdown = base.byCategory[transaction.categoryId]
            ?: CategoryBreakdown(
                name = transaction.categoryId,
                totalExpense = 0L,
                totalIncome = 0L,
                transactionCount = 0,
            )
        val updatedBreakdown = existingBreakdown.copy(
            totalExpense = existingBreakdown.totalExpense + expenseDelta,
            totalIncome = existingBreakdown.totalIncome + incomeDelta,
            transactionCount = (existingBreakdown.transactionCount + sign).coerceAtLeast(0),
        )
        val byCategory = base.byCategory + (transaction.categoryId to updatedBreakdown)
        val totalExpense = base.totalExpense + expenseDelta
        val topExpenseCategoryId = byCategory
            .maxByOrNull { it.value.totalExpense }
            ?.takeIf { it.value.totalExpense > 0 }
            ?.key
        return base.copy(
            totalIncome = base.totalIncome + incomeDelta,
            totalExpense = totalExpense,
            byCategory = byCategory,
            topExpenseCategoryId = topExpenseCategoryId,
        )
    }

    private suspend fun rebuildPersonalSummaries(
        userId: String,
        transactions: List<Transaction>,
        extraPeriods: Set<String> = emptySet(),
    ) {
        val cycleStartDay = periodPreferences.observe().first().cycleStartDay
        val grouped = transactions.groupBy { monthKey(it, cycleStartDay) }
        val periods = grouped.keys + extraPeriods
        if (periods.isEmpty()) return
        periods.forEach { period ->
            val periodTxs = grouped[period].orEmpty()
            var totalIncome = 0L
            var totalExpense = 0L
            val byCategory = mutableMapOf<String, CategoryBreakdown>()
            periodTxs.forEach { tx ->
                val existing = byCategory[tx.categoryId] ?: CategoryBreakdown(
                    name = tx.categoryId,
                    totalExpense = 0L,
                    totalIncome = 0L,
                    transactionCount = 0,
                )
                when (tx.type) {
                    TransactionType.INCOME -> {
                        totalIncome += tx.amount
                        byCategory[tx.categoryId] = existing.copy(
                            totalIncome = existing.totalIncome + tx.amount,
                            transactionCount = existing.transactionCount + 1,
                        )
                    }
                    TransactionType.EXPENSE -> {
                        totalExpense += tx.amount
                        byCategory[tx.categoryId] = existing.copy(
                            totalExpense = existing.totalExpense + tx.amount,
                            transactionCount = existing.transactionCount + 1,
                        )
                    }
                }
            }
            val topExpenseCategoryId = byCategory
                .maxByOrNull { it.value.totalExpense }
                ?.takeIf { it.value.totalExpense > 0 }
                ?.key
            summaryLocal.upsert(
                summaryMapper.toEntity(
                    CategorySummary(
                        period = period,
                        userId = userId,
                        familyId = null,
                        totalIncome = totalIncome,
                        totalExpense = totalExpense,
                        byCategory = byCategory,
                        topExpenseCategoryId = topExpenseCategoryId,
                    ),
                ),
            )
        }
    }

    private suspend fun budgetMatches(transaction: Transaction, month: String): List<BudgetEntity> =
        findBudgetsForExpense(
            budgetLocal = budgetLocal,
            categoryLocal = categoryLocal,
            walletLocal = walletLocal,
            transaction = transaction,
            month = month,
        )

    private fun budgetDeltaFor(
        transaction: Transaction?,
        budgets: List<BudgetEntity>,
        sign: Int,
    ): Long =
        if (transaction != null &&
            transaction.type == TransactionType.EXPENSE &&
            budgets.isNotEmpty()
        ) {
            transaction.amount * sign
        } else {
            0L
        }

    private suspend fun summariesFor(
        local: Transaction,
        oldMonth: String?,
        newMonth: String?,
    ): List<CategorySummary> =
        listOfNotNull(oldMonth, newMonth)
            .distinct()
            .map { period ->
                summaryLocal.getByPeriod(period, local.userId)
                    ?.let(summaryMapper::toDomain)
                    ?: CategorySummary(
                        period = period,
                        userId = local.userId,
                        familyId = local.familyId,
                        totalIncome = 0L,
                        totalExpense = 0L,
                        byCategory = emptyMap(),
                    )
            }

    private fun monthKey(transaction: Transaction, cycleStartDay: Int): String {
        val date = transaction.date.atZone(ZoneId.systemDefault()).toLocalDate()
        return PeriodBounds.periodKey(date, cycleStartDay)
    }

    private suspend fun hydrateFamilyBudgets(familyId: String) {
        val remoteBudgets =
            familyBudgetMonths().flatMap { month ->
                budgetRemote.getByFamilyId(familyId, month)
            }
        remoteBudgets.forEach { budget ->
            if (budget.familyId != familyId) return@forEach
            val existing = budgetLocal.getById(budget.id)
            if (existing != null && isUnsyncedLocal(existing.syncStatus)) {
                return@forEach
            }
            budgetLocal.upsert(
                budgetMapper.toEntity(
                    budget.copy(
                        walletId = normalizeFamilyBudgetWalletId(
                            familyId = budget.familyId,
                            walletId = budget.walletId,
                            categoryId = budget.categoryId,
                        ),
                        syncStatus = SyncStatus.SYNCED,
                    ),
                ),
            )
        }
    }

    private fun familyBudgetMonths(): List<String> {
        val current = YearMonth.now()
        return listOf(current.toString(), current.minusMonths(1).toString())
    }

    private fun isUnsyncedLocal(status: String): Boolean =
        status == SyncStatus.PENDING.name || status == SyncStatus.FAILED.name

    private companion object {
        const val FAMILY_TX_PULL_LIMIT = 200
        const val PERSONAL_TX_PULL_LIMIT = 200
    }
}
