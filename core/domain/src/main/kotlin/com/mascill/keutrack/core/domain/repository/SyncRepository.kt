package com.mascill.keutrack.core.domain.repository

interface SyncRepository {
    suspend fun syncPendingTransactions()
    suspend fun syncPendingWallets()
    suspend fun syncPendingBudgets()
    suspend fun syncPendingCategories()
    suspend fun syncAll()

    /**
     * Pull shared family wallet(s), their categories + recent transactions into Room.
     * Skips overwrite when a local row for the same id is still PENDING or FAILED.
     * A local SYNCED row missing from the pull snapshot is kept when the remote
     * document still exists.
     */
    suspend fun syncFamilyData(familyId: String)

    /**
     * Pull the signed-in user's personal wallet + recent transactions into Room (Phase 10).
     * Picks the oldest remote PERSONAL wallet as canonical. Skips overwrite when a local
     * row for the same id is still PENDING or FAILED. A local SYNCED row missing from the pull
     * snapshot is kept when the remote document still exists. No-op when [userId] is blank.
     */
    suspend fun syncPersonalData(userId: String)

    /**
     * True when any wallet, budget, category, transaction, or pending-delete outbox
     * row is PENDING or FAILED.
     */
    suspend fun hasPendingSync(): Boolean

    /**
     * Enqueues a background sync via WorkManager.
     *
     * @param force when true, replaces any existing unique sync work so a retry
     * starts promptly (e.g. when a screen opens with unsynced data).
     */
    fun enqueuePendingSync(force: Boolean = false)
}
