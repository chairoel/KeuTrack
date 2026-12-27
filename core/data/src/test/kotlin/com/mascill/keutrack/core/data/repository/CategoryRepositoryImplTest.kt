package com.mascill.keutrack.core.data.repository

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.mascill.keutrack.core.data.datasource.local.CategoryLocalDataSource
import com.mascill.keutrack.core.data.db.entity.CategoryEntity
import com.mascill.keutrack.core.data.mapper.CategoryMapper
import com.mascill.keutrack.core.data.sync.SyncScheduler
import com.mascill.keutrack.core.domain.model.Category
import com.mascill.keutrack.core.domain.model.CategoryType
import com.mascill.keutrack.core.domain.model.SyncStatus
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test

class CategoryRepositoryImplTest {

    private val local = mockk<CategoryLocalDataSource>(relaxed = true)
    private val seeder = mockk<CategorySeeder>(relaxed = true)
    private val syncScheduler = mockk<SyncScheduler>(relaxed = true)
    private val repo = CategoryRepositoryImpl(local, CategoryMapper(), seeder, syncScheduler)

    @Test
    fun `observeCategories seeds the wallet and hides archived rows`() = runTest {
        every { local.observeByWalletId("w-1") } returns
            flowOf(listOf(entity("a"), entity("b", archivedAt = 1L)))

        repo.observeCategories("w-1").test {
            assertThat(awaitItem().map { it.id }).containsExactly("a")
            awaitComplete()
        }

        coVerify { seeder.seed("w-1") }
    }

    @Test
    fun `observeCategories keeps archived rows on request and filters type with BOTH`() = runTest {
        every { local.observeByWalletId("w-1") } returns
            flowOf(
                listOf(
                    entity("expense", archivedAt = 1L),
                    entity("income", type = "income"),
                    entity("both", type = "both"),
                ),
            )

        repo.observeCategories("w-1", CategoryType.EXPENSE, includeArchived = true).test {
            assertThat(awaitItem().map { it.id }).containsExactly("expense", "both")
            awaitComplete()
        }
    }

    @Test
    fun `observeCategoryLookup seeds every wallet`() = runTest {
        every { local.observeAll() } returns flowOf(listOf(entity("a", archivedAt = 1L)))

        repo.observeCategoryLookup().test {
            assertThat(awaitItem().single().isArchived).isTrue()
            awaitComplete()
        }

        coVerify { seeder.seedAll() }
    }

    @Test
    fun `saveCategory stores a pending row and enqueues sync`() = runTest {
        repo.saveCategory(
            Category(
                id = "c-1",
                walletId = "w-1",
                name = "Oleh-oleh",
                icon = "MoreHoriz",
                color = "#000000",
                type = CategoryType.EXPENSE,
            ),
        )

        coVerify { local.upsert(match { it.syncStatus == SyncStatus.PENDING.name }) }
        verify { syncScheduler.enqueueSync() }
    }

    private fun entity(
        id: String,
        type: String = "expense",
        archivedAt: Long? = null,
    ) = CategoryEntity(
        id = id,
        userId = "user-1",
        familyId = null,
        name = id,
        icon = "icon",
        color = "#000",
        type = type,
        isDefault = false,
        walletId = "w-1",
        defaultKey = null,
        archivedAtEpochMs = archivedAt,
        syncStatus = SyncStatus.SYNCED.name,
    )
}
