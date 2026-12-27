package com.mascill.keutrack.core.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.mascill.keutrack.core.domain.model.Category
import com.mascill.keutrack.core.domain.model.CategoryType
import com.mascill.keutrack.core.domain.model.DefaultCategories
import com.mascill.keutrack.core.domain.model.SyncStatus
import com.mascill.keutrack.core.domain.model.User
import com.mascill.keutrack.core.domain.model.Wallet
import com.mascill.keutrack.core.domain.model.WalletType
import com.mascill.keutrack.core.domain.repository.CategoryRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.time.Instant

class CategoryManagementUseCaseTest {

    private val userRepo = FakeUserRepository()
    private val walletRepo = FakeWalletRepository()
    private val categoryRepo = mockk<CategoryRepository>(relaxUnitFun = true)

    private val create = CreateCategoryUseCase(userRepo, walletRepo, categoryRepo)
    private val rename = RenameCategoryUseCase(userRepo, walletRepo, categoryRepo)
    private val archive = ArchiveCategoryUseCase(userRepo, walletRepo, categoryRepo)

    private val familyWallet = wallet("w-fam", WalletType.FAMILY, familyId = "fam-1")
    private val personalWallet = wallet("w-me", WalletType.PERSONAL)

    @Before
    fun setUp() {
        userRepo.currentUser.value = user(uid = "member", familyId = "fam-1")
        walletRepo.walletsById[familyWallet.id] = familyWallet
        walletRepo.walletsById[personalWallet.id] = personalWallet
    }

    @Test
    fun `member adds a custom category to a family wallet`() = runTest {
        val result = create("w-fam", "  Uang Saku ", CategoryType.EXPENSE)

        val category = result.getOrThrow()
        assertThat(category.name).isEqualTo("Uang Saku")
        assertThat(category.walletId).isEqualTo("w-fam")
        assertThat(category.familyId).isEqualTo("fam-1")
        assertThat(category.userId).isEqualTo("owner")
        assertThat(category.defaultKey).isNull()
        assertThat(category.syncStatus).isEqualTo(SyncStatus.PENDING)
        coVerify { categoryRepo.saveCategory(category) }
    }

    @Test
    fun `non owner cannot touch a personal wallet`() = runTest {
        val result = create("w-me", "Kopi", CategoryType.EXPENSE)

        assertThat(result.isFailure).isTrue()
        coVerify(exactly = 0) { categoryRepo.saveCategory(any()) }
    }

    @Test
    fun `user outside the family is rejected`() = runTest {
        userRepo.currentUser.value = user(uid = "stranger", familyId = "fam-2")

        assertThat(create("w-fam", "Kopi", CategoryType.EXPENSE).isFailure).isTrue()
    }

    @Test
    fun `archived wallet is read only`() = runTest {
        walletRepo.walletsById["w-fam"] = familyWallet.copy(archivedAt = Instant.EPOCH)

        assertThat(create("w-fam", "Kopi", CategoryType.EXPENSE).isFailure).isTrue()
    }

    @Test
    fun `name length is validated`() = runTest {
        assertThat(create("w-fam", "K", CategoryType.EXPENSE).isFailure).isTrue()
        assertThat(create("w-fam", "K".repeat(41), CategoryType.EXPENSE).isFailure).isTrue()
    }

    @Test
    fun `renaming a default keeps its default key`() = runTest {
        coEvery { categoryRepo.getCategoryById("w-fam_cat_makanan") } returns
            default("cat_makanan")

        val renamed = rename("w-fam_cat_makanan", "Jajan").getOrThrow()

        assertThat(renamed.name).isEqualTo("Jajan")
        assertThat(renamed.defaultKey).isEqualTo("cat_makanan")
        assertThat(renamed.id).isEqualTo("w-fam_cat_makanan")
    }

    @Test
    fun `archive marks the category instead of deleting it`() = runTest {
        coEvery { categoryRepo.getCategoryById("w-fam_cat_makanan") } returns
            default("cat_makanan")

        val archived = archive("w-fam_cat_makanan").getOrThrow()

        assertThat(archived.isArchived).isTrue()
        coVerify { categoryRepo.saveCategory(archived) }
    }

    @Test
    fun `Lainnya cannot be archived`() = runTest {
        coEvery { categoryRepo.getCategoryById("w-fam_cat_lainnya") } returns
            default(DefaultCategories.OTHER_KEY)

        assertThat(archive("w-fam_cat_lainnya").isFailure).isTrue()
        coVerify(exactly = 0) { categoryRepo.saveCategory(any()) }
    }

    private fun default(key: String): Category =
        DefaultCategories.forWallet(familyWallet).first { it.defaultKey == key }

    private fun user(uid: String, familyId: String?) = User(
        uid = uid,
        displayName = uid,
        email = "$uid@example.com",
        photoUrl = null,
        familyId = familyId,
        familyRole = null,
    )

    private fun wallet(id: String, type: WalletType, familyId: String? = null) = Wallet(
        id = id,
        ownerId = "owner",
        familyId = familyId,
        name = id,
        type = type,
        balance = 0L,
    )
}
