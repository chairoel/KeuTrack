package com.mascill.keutrack.core.domain.usecase

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.mascill.keutrack.core.domain.model.Category
import com.mascill.keutrack.core.domain.model.CategoryType
import com.mascill.keutrack.core.domain.repository.CategoryRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test

class GetCategoriesUseCaseTest {

    private val repo = mockk<CategoryRepository>()
    private val useCase = GetCategoriesUseCase(repo)

    @Test
    fun `observes the requested wallet with its filters`() = runTest {
        val categories = listOf(category("w-1_cat_gaji"))
        every {
            repo.observeCategories("w-1", CategoryType.INCOME, true)
        } returns flowOf(categories)

        useCase(
            GetCategoriesUseCase.Params(
                walletId = "w-1",
                type = CategoryType.INCOME,
                includeArchived = true,
            ),
        ).test {
            assertThat(awaitItem()).isEqualTo(categories)
            awaitComplete()
        }
        verify(exactly = 1) { repo.observeCategories("w-1", CategoryType.INCOME, true) }
    }

    @Test
    fun `defaults to all types and hides archived`() = runTest {
        every { repo.observeCategories("w-1", null, false) } returns flowOf(emptyList())

        useCase(GetCategoriesUseCase.Params(walletId = "w-1")).test {
            assertThat(awaitItem()).isEmpty()
            awaitComplete()
        }
    }

    private fun category(id: String) = Category(
        id = id,
        walletId = "w-1",
        name = id,
        icon = "icon",
        color = "#000",
        type = CategoryType.INCOME,
    )
}
