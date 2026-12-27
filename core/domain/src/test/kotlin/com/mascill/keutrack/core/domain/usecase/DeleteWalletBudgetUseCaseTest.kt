package com.mascill.keutrack.core.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.mascill.keutrack.core.domain.model.Budget
import com.mascill.keutrack.core.domain.model.FamilyRole
import com.mascill.keutrack.core.domain.model.User
import com.mascill.keutrack.core.domain.model.Wallet
import com.mascill.keutrack.core.domain.model.WalletType
import com.mascill.keutrack.core.domain.repository.BudgetRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.time.Instant

class DeleteWalletBudgetUseCaseTest {

    private val userRepo = FakeUserRepository()
    private val budgetRepo = mockk<BudgetRepository>()
    private val walletRepo = FakeWalletRepository()
    private val useCase = DeleteWalletBudgetUseCase(userRepo, budgetRepo, walletRepo)

    @Before
    fun setUp() {
        userRepo.currentUser.value = owner()
        walletRepo.walletsById[WALLET_ID] = familyWallet()
        coEvery { budgetRepo.getBudgetById(BUDGET_ID) } returns walletBudget()
        coEvery { budgetRepo.deleteBudget(any()) } just runs
    }

    @Test
    fun `member is rejected`() = runTest {
        userRepo.currentUser.value = owner(familyRole = FamilyRole.MEMBER.value)

        val result = useCase(BUDGET_ID)

        assertThat(result.isFailure).isTrue()
        coVerify(exactly = 0) { budgetRepo.deleteBudget(any()) }
    }

    @Test
    fun `owner deletes wallet budget`() = runTest {
        val result = useCase(BUDGET_ID)

        assertThat(result.isSuccess).isTrue()
        coVerify(exactly = 1) { budgetRepo.deleteBudget(BUDGET_ID) }
    }

    @Test
    fun `refuses to delete family scope budget`() = runTest {
        coEvery { budgetRepo.getBudgetById(BUDGET_ID) } returns
            walletBudget().copy(walletId = null, categoryId = "cat_makanan")

        val result = useCase(BUDGET_ID)

        assertThat(result.isFailure).isTrue()
        coVerify(exactly = 0) { budgetRepo.deleteBudget(any()) }
    }

    private fun owner(
        familyRole: String? = FamilyRole.OWNER.value,
    ) = User(
        uid = USER_ID,
        displayName = "Irul",
        email = "irul@example.com",
        photoUrl = null,
        familyId = FAMILY_ID,
        familyRole = familyRole,
    )

    private fun walletBudget() =
        Budget(
            id = BUDGET_ID,
            userId = USER_ID,
            familyId = FAMILY_ID,
            categoryId = "w-anak_cat_makanan",
            limit = 300_000L,
            spent = 80_000L,
            month = "2026-08",
            walletId = WALLET_ID,
            createdAt = Instant.parse("2026-08-01T00:00:00Z"),
        )

    private fun familyWallet() =
        Wallet(
            id = WALLET_ID,
            ownerId = USER_ID,
            familyId = FAMILY_ID,
            name = "Anak",
            type = WalletType.FAMILY,
            balance = 0L,
            createdAt = Instant.parse("2026-01-01T00:00:00Z"),
        )

    private companion object {
        const val USER_ID = "user-1"
        const val FAMILY_ID = "fam-1"
        const val WALLET_ID = "w-anak"
        const val BUDGET_ID = "b-wallet"
    }
}
