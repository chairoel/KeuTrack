package com.mascill.keutrack.core.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.mascill.keutrack.core.domain.model.Budget
import com.mascill.keutrack.core.domain.model.Category
import com.mascill.keutrack.core.domain.model.CategoryType
import com.mascill.keutrack.core.domain.model.FamilyRole
import com.mascill.keutrack.core.domain.model.SyncStatus
import com.mascill.keutrack.core.domain.model.Transaction
import com.mascill.keutrack.core.domain.model.TransactionType
import com.mascill.keutrack.core.domain.model.User
import com.mascill.keutrack.core.domain.model.Wallet
import com.mascill.keutrack.core.domain.model.WalletType
import com.mascill.keutrack.core.domain.repository.BudgetRepository
import com.mascill.keutrack.core.domain.repository.CategoryRepository
import com.mascill.keutrack.core.domain.repository.TransactionRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.time.Instant

class UpsertWalletBudgetUseCaseTest {

    private val userRepo = FakeUserRepository()
    private val walletRepo = FakeWalletRepository()
    private val budgetRepo = mockk<BudgetRepository>()
    private val categoryRepo = mockk<CategoryRepository>()
    private val transactionRepo = mockk<TransactionRepository>()
    private val useCase =
        UpsertWalletBudgetUseCase(userRepo, budgetRepo, walletRepo, categoryRepo, transactionRepo)

    @Before
    fun setUp() {
        userRepo.currentUser.value = owner()
        walletRepo.walletsById[WALLET_ID] = familyWallet()
        coEvery { categoryRepo.getCategoryById(CATEGORY_ID) } returns walletCategory()
        every {
            transactionRepo.observeTransactions(
                walletId = WALLET_ID,
                familyId = null,
                type = TransactionType.EXPENSE,
                categoryId = CATEGORY_ID,
                startDate = null,
                endDate = null,
                limit = 1_000,
                userId = null,
            )
        } returns flowOf(emptyList())
        coEvery { budgetRepo.findWalletBudget(any(), any(), any()) } returns null
        coEvery { budgetRepo.createBudget(any()) } just runs
        coEvery { budgetRepo.updateBudget(any()) } just runs
    }

    @Test
    fun `member is rejected`() = runTest {
        userRepo.currentUser.value = owner(familyRole = FamilyRole.MEMBER.value)

        val result = useCase(params())

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()?.message).contains("pemilik keluarga")
        coVerify(exactly = 0) { budgetRepo.createBudget(any()) }
    }

    @Test
    fun `archived wallet is rejected`() = runTest {
        walletRepo.walletsById[WALLET_ID] =
            familyWallet().copy(archivedAt = Instant.parse("2026-08-01T00:00:00Z"))

        val result = useCase(params())

        assertThat(result.isFailure).isTrue()
        coVerify(exactly = 0) { budgetRepo.createBudget(any()) }
    }

    @Test
    fun `create seeds spent from wallet expenses`() = runTest {
        every {
            transactionRepo.observeTransactions(
                walletId = WALLET_ID,
                familyId = null,
                type = TransactionType.EXPENSE,
                categoryId = CATEGORY_ID,
                startDate = null,
                endDate = null,
                limit = 1_000,
                userId = null,
            )
        } returns flowOf(listOf(walletExpense(amount = 80_000L)))

        val result = useCase(params(limit = 300_000L))

        assertThat(result.isSuccess).isTrue()
        val created = result.getOrNull()
        assertThat(created?.spent).isEqualTo(80_000L)
        assertThat(created?.walletId).isEqualTo(WALLET_ID)
        assertThat(created?.familyId).isEqualTo(FAMILY_ID)
        assertThat(created?.categoryId).isEqualTo(CATEGORY_ID)
        assertThat(created?.syncStatus).isEqualTo(SyncStatus.PENDING)
    }

    @Test
    fun `custom category can get a wallet target`() = runTest {
        coEvery { categoryRepo.getCategoryById("custom-1") } returns
            walletCategory().copy(id = "custom-1", name = "Uang Saku", defaultKey = null, isDefault = false)
        every {
            transactionRepo.observeTransactions(
                walletId = WALLET_ID,
                familyId = null,
                type = TransactionType.EXPENSE,
                categoryId = "custom-1",
                startDate = null,
                endDate = null,
                limit = 1_000,
                userId = null,
            )
        } returns flowOf(emptyList())

        val result = useCase(params(categoryId = "custom-1"))

        assertThat(result.isSuccess).isTrue()
        assertThat(result.getOrNull()?.categoryId).isEqualTo("custom-1")
    }

    @Test
    fun `personal wallet owner can set a wallet target`() = runTest {
        walletRepo.walletsById[WALLET_ID] =
            familyWallet().copy(
                familyId = null,
                name = "Pribadi",
                type = WalletType.PERSONAL,
            )
        userRepo.currentUser.value = owner().copy(familyId = null, familyRole = null)

        val result = useCase(params())

        assertThat(result.isSuccess).isTrue()
        assertThat(result.getOrNull()?.walletId).isEqualTo(WALLET_ID)
        assertThat(result.getOrNull()?.familyId).isNull()
    }

    @Test
    fun `update keeps spent and only changes limit`() = runTest {
        val existing =
            Budget(
                id = "b-existing",
                userId = USER_ID,
                familyId = FAMILY_ID,
                categoryId = CATEGORY_ID,
                limit = 300_000L,
                spent = 80_000L,
                month = MONTH,
                walletId = WALLET_ID,
                createdAt = Instant.parse("2026-08-01T00:00:00Z"),
            )
        coEvery {
            budgetRepo.findWalletBudget(WALLET_ID, CATEGORY_ID, MONTH)
        } returns existing

        val result = useCase(params(limit = 400_000L))

        assertThat(result.isSuccess).isTrue()
        assertThat(result.getOrNull()?.spent).isEqualTo(80_000L)
        assertThat(result.getOrNull()?.limit).isEqualTo(400_000L)
        coVerify { budgetRepo.updateBudget(match { it.id == "b-existing" && it.limit == 400_000L }) }
        coVerify(exactly = 0) { budgetRepo.createBudget(any()) }
    }

    private fun params(
        categoryId: String = CATEGORY_ID,
        limit: Long = 300_000L,
    ) = UpsertWalletBudgetUseCase.Params(
        walletId = WALLET_ID,
        categoryId = categoryId,
        limit = limit,
        month = MONTH,
    )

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

    private fun walletCategory() =
        Category(
            id = CATEGORY_ID,
            walletId = WALLET_ID,
            familyId = FAMILY_ID,
            name = "Makanan",
            icon = "Restaurant",
            color = "#FF7043",
            type = CategoryType.EXPENSE,
            isDefault = true,
            defaultKey = "cat_makanan",
        )

    private fun walletExpense(amount: Long) =
        Transaction(
            id = "tx-$amount",
            walletId = WALLET_ID,
            userId = USER_ID,
            familyId = FAMILY_ID,
            type = TransactionType.EXPENSE,
            amount = amount,
            categoryId = CATEGORY_ID,
            date = Instant.parse("2026-08-15T12:00:00Z"),
            addedByName = "Irul",
        )

    private companion object {
        const val USER_ID = "user-1"
        const val FAMILY_ID = "fam-1"
        const val WALLET_ID = "w-anak"
        const val CATEGORY_ID = "w-anak_cat_makanan"
        const val MONTH = "2026-08"
    }
}
