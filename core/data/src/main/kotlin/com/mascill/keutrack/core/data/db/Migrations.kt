package com.mascill.keutrack.core.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.mascill.keutrack.core.domain.model.DefaultCategories

val migration1To2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS pending_transaction_deletes (
                id TEXT NOT NULL,
                walletId TEXT NOT NULL,
                userId TEXT NOT NULL,
                familyId TEXT,
                type TEXT NOT NULL,
                amount INTEGER NOT NULL,
                categoryId TEXT NOT NULL,
                dateEpochMs INTEGER NOT NULL,
                queuedAtEpochMs INTEGER NOT NULL,
                syncStatus TEXT NOT NULL,
                PRIMARY KEY(id)
            )
            """.trimIndent(),
        )
    }
}

val migration2To3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE wallets ADD COLUMN archivedAtEpochMs INTEGER")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_wallets_archivedAtEpochMs ON wallets (archivedAtEpochMs)",
        )
    }
}

/**
 * Categories become wallet-scoped.
 *
 * Existing global categories move to the oldest personal wallet (ids unchanged), every
 * family wallet gets its own copy of the defaults (`{walletId}_{defaultKey}`), and
 * family transactions are repointed to their wallet's copy.
 */
val migration3To4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE categories ADD COLUMN walletId TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE categories ADD COLUMN defaultKey TEXT")
        db.execSQL("ALTER TABLE categories ADD COLUMN archivedAtEpochMs INTEGER")
        db.execSQL("ALTER TABLE categories ADD COLUMN syncStatus TEXT NOT NULL DEFAULT 'SYNCED'")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_categories_walletId ON categories (walletId)",
        )
        db.execSQL("UPDATE categories SET defaultKey = id WHERE isDefault = 1")

        val personal =
            "FROM wallets WHERE type = 'personal' ORDER BY createdAtEpochMs ASC LIMIT 1"
        // Without a personal wallet the rows stay unassigned; CategorySeeder claims them.
        db.execSQL(
            """
            UPDATE categories SET
                walletId = COALESCE((SELECT id $personal), ''),
                userId = (SELECT ownerId $personal)
            """.trimIndent(),
        )
        db.execSQL(
            """
            INSERT OR IGNORE INTO categories (
                id, userId, familyId, name, icon, color, type, isDefault,
                walletId, defaultKey, archivedAtEpochMs, syncStatus
            )
            SELECT w.id || '_' || c.id, w.ownerId, w.familyId, c.name, c.icon, c.color, c.type, 1,
                w.id, c.id, NULL, 'SYNCED'
            FROM wallets w CROSS JOIN categories c
            WHERE w.type = 'family' AND c.isDefault = 1 AND c.defaultKey = c.id
            """.trimIndent(),
        )
        val defaultKeys = DefaultCategories.keys.joinToString { "'$it'" }
        db.execSQL(
            """
            UPDATE transactions SET categoryId = walletId || '_' || categoryId
            WHERE familyId IS NOT NULL AND familyId != '' AND categoryId IN ($defaultKeys)
            """.trimIndent(),
        )
    }
}

/**
 * Family budgets become family-scoped: `walletId` is cleared when the row is a
 * default-key target. Wallet budgets keep their wallet id and wallet category id.
 */
val migration4To5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val defaultKeys = DefaultCategories.keys.joinToString { "'$it'" }
        db.execSQL(
            """
            UPDATE budgets SET walletId = NULL
            WHERE familyId IS NOT NULL AND familyId != '' AND categoryId IN ($defaultKeys)
            """.trimIndent(),
        )
    }
}

val migration5To6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE wallets ADD COLUMN storageLocation TEXT")
    }
}
