package com.mascill.keutrack.core.data.repository

import com.google.common.truth.Truth.assertThat
import com.mascill.keutrack.core.data.datasource.local.CategoryLocalDataSource
import com.mascill.keutrack.core.data.datasource.local.WalletLocalDataSource
import com.mascill.keutrack.core.data.db.entity.CategoryEntity
import com.mascill.keutrack.core.data.db.entity.WalletEntity
import com.mascill.keutrack.core.data.mapper.CategoryMapper
import com.mascill.keutrack.core.data.mapper.WalletMapper
import com.mascill.keutrack.core.domain.model.DefaultCategories
import com.mascill.keutrack.core.domain.model.SyncStatus
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Test

class CategorySeederTest {

    private val local = mockk<CategoryLocalDataSource>(relaxed = true)
    private val walletLocal = mockk<WalletLocalDataSource>(relaxed = true)
    private val seeder = CategorySeeder(local, walletLocal, CategoryMapper(), WalletMapper())

    @Test
    fun `family wallet gets its own synced copy of the defaults`() = runTest {
        coEvery { walletLocal.getById("w-fam") } returns wallet("w-fam", "family", "fam-1")
        val inserted = slot<List<CategoryEntity>>()
        coEvery { local.insertAll(capture(inserted)) } returns Unit

        seeder.seed("w-fam")

        val rows = inserted.captured
        assertThat(rows.map { it.id })
            .containsExactlyElementsIn(DefaultCategories.keys.map { "w-fam_$it" })
        assertThat(rows.map { it.walletId }.toSet()).containsExactly("w-fam")
        assertThat(rows.map { it.familyId }.toSet()).containsExactly("fam-1")
        assertThat(rows.map { it.syncStatus }.toSet()).containsExactly(SyncStatus.SYNCED.name)
        coVerify(exactly = 0) { local.upsert(any()) }
    }

    @Test
    fun `personal wallet defaults keep the legacy ids`() = runTest {
        coEvery { walletLocal.getById("w-1") } returns wallet("w-1", "personal", null)
        coEvery { local.getById(any()) } returns null

        seeder.seed("w-1")

        coVerify { local.insertAll(match { it.single().id == "cat_makanan" }) }
        coVerify(exactly = DefaultCategories.templates.size) { local.insertAll(any()) }
    }

    @Test
    fun `renamed default of the same wallet is left alone`() = runTest {
        coEvery { walletLocal.getById("w-1") } returns wallet("w-1", "personal", null)
        coEvery { local.getById(any()) } returns existing(walletId = "w-1", userId = "user-1")

        seeder.seed("w-1")

        coVerify(exactly = 0) { local.insertAll(any()) }
        coVerify(exactly = 0) { local.upsert(any()) }
    }

    @Test
    fun `defaults left by another account are replaced`() = runTest {
        coEvery { walletLocal.getById("w-1") } returns wallet("w-1", "personal", null)
        coEvery { local.getById(any()) } returns existing(walletId = "w-old", userId = "user-2")

        seeder.seed("w-1")

        coVerify { local.upsert(match { it.id == "cat_makanan" && it.name == "Makanan" }) }
    }

    @Test
    fun `defaults of a replaced personal wallet move over and keep their name`() = runTest {
        coEvery { walletLocal.getById("w-1") } returns wallet("w-1", "personal", null)
        coEvery { walletLocal.getById("w-old") } returns null
        coEvery { local.getById(any()) } returns existing(walletId = "w-old", userId = "user-1")

        seeder.seed("w-1")

        coVerify { local.upsert(match { it.walletId == "w-1" && it.name == "Jajan" }) }
    }

    private fun existing(walletId: String, userId: String) =
        CategoryEntity(
            id = "cat_makanan",
            userId = userId,
            familyId = null,
            name = "Jajan",
            icon = "Restaurant",
            color = "#FF7043",
            type = "expense",
            isDefault = true,
            walletId = walletId,
            defaultKey = "cat_makanan",
            archivedAtEpochMs = null,
            syncStatus = SyncStatus.SYNCED.name,
        )

    private fun wallet(id: String, type: String, familyId: String?) =
        WalletEntity(
            id = id,
            ownerId = "user-1",
            familyId = familyId,
            name = id,
            type = type,
            balance = 0L,
            currency = "IDR",
            icon = "Wallet",
            color = "#000000",
            syncStatus = SyncStatus.SYNCED.name,
            createdAtEpochMs = 0L,
            archivedAtEpochMs = null,
        )
}
