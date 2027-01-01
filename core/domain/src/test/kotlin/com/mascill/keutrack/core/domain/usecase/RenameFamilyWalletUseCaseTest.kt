package com.mascill.keutrack.core.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.mascill.keutrack.core.domain.model.FamilyGroup
import com.mascill.keutrack.core.domain.model.User
import com.mascill.keutrack.core.domain.model.Wallet
import com.mascill.keutrack.core.domain.model.WalletType
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Instant

class RenameFamilyWalletUseCaseTest {

    private val userRepo = FakeUserRepository()
    private val walletRepo = FakeWalletRepository()
    private val familyRepo = FakeFamilyRepository()
    private val useCase = RenameFamilyWalletUseCase(userRepo, walletRepo, familyRepo)

    @Test
    fun `creator can rename own family wallet`() = runTest {
        userRepo.currentUser.value = memberUser()
        walletRepo.walletsById[WALLET_ID] = familyWallet(ownerId = MEMBER_ID)

        val result = useCase(WALLET_ID, "Liburan")

        assertThat(result.exceptionOrNull()).isNull()
        assertThat(result.getOrNull()?.name).isEqualTo("Liburan")
        assertThat(walletRepo.updated).hasSize(1)
        assertThat(walletRepo.updated.first().name).isEqualTo("Liburan")
        assertThat(walletRepo.updated.first().storageLocation).isNull()
    }

    @Test
    fun `creator can update storage location`() = runTest {
        userRepo.currentUser.value = memberUser()
        walletRepo.walletsById[WALLET_ID] =
            familyWallet(ownerId = MEMBER_ID).copy(storageLocation = "Tunai")

        val result = useCase(WALLET_ID, "Anak", "BCA")

        assertThat(result.exceptionOrNull()).isNull()
        assertThat(walletRepo.updated.first().name).isEqualTo("Anak")
        assertThat(walletRepo.updated.first().storageLocation).isEqualTo("BCA")
    }

    @Test
    fun `storage location longer than 10 chars returns failure`() = runTest {
        userRepo.currentUser.value = memberUser()
        walletRepo.walletsById[WALLET_ID] = familyWallet(ownerId = MEMBER_ID)

        val result = useCase(WALLET_ID, "Anak", "B".repeat(11))

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()?.message).contains("Lokasi")
        assertThat(walletRepo.updated).isEmpty()
    }

    @Test
    fun `blank storage location clears existing value`() = runTest {
        userRepo.currentUser.value = memberUser()
        walletRepo.walletsById[WALLET_ID] =
            familyWallet(ownerId = MEMBER_ID).copy(storageLocation = "BCA")

        val result = useCase(WALLET_ID, "Anak", "   ")

        assertThat(result.exceptionOrNull()).isNull()
        assertThat(walletRepo.updated.first().storageLocation).isNull()
    }

    @Test
    fun `family owner can rename another member wallet`() = runTest {
        userRepo.currentUser.value = ownerUser()
        familyRepo.familyById = familyGroup()
        walletRepo.walletsById[WALLET_ID] = familyWallet(ownerId = MEMBER_ID)

        val result = useCase(WALLET_ID, "Rumah")

        assertThat(result.exceptionOrNull()).isNull()
        assertThat(walletRepo.updated.first().name).isEqualTo("Rumah")
    }

    @Test
    fun `other member cannot rename someone else wallet`() = runTest {
        userRepo.currentUser.value = memberUser()
        familyRepo.familyById = familyGroup()
        walletRepo.walletsById[WALLET_ID] = familyWallet(ownerId = OWNER_ID)

        val result = useCase(WALLET_ID, "Rumah")

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()?.message).contains("pembuat")
        assertThat(walletRepo.updated).isEmpty()
    }

    @Test
    fun `personal wallet cannot be renamed`() = runTest {
        userRepo.currentUser.value = ownerUser()
        walletRepo.walletsById[WALLET_ID] =
            familyWallet(ownerId = OWNER_ID).copy(
                type = WalletType.PERSONAL,
                familyId = null,
            )

        val result = useCase(WALLET_ID, "Utama")

        assertThat(result.isFailure).isTrue()
        assertThat(walletRepo.updated).isEmpty()
    }

    private fun ownerUser() = User(
        uid = OWNER_ID,
        displayName = "Irul",
        email = "irul@example.com",
        photoUrl = null,
        familyId = FAMILY_ID,
        familyRole = "owner",
    )

    private fun memberUser() = User(
        uid = MEMBER_ID,
        displayName = "Siti",
        email = "siti@example.com",
        photoUrl = null,
        familyId = FAMILY_ID,
        familyRole = "member",
    )

    private fun familyWallet(ownerId: String) = Wallet(
        id = WALLET_ID,
        ownerId = ownerId,
        familyId = FAMILY_ID,
        name = "Anak",
        type = WalletType.FAMILY,
        balance = 0L,
        createdAt = Instant.parse("2026-08-01T00:00:00Z"),
    )

    private fun familyGroup() = FamilyGroup(
        id = FAMILY_ID,
        name = "Keluarga",
        inviteCode = "ABCD12",
        ownerId = OWNER_ID,
        memberIds = listOf(OWNER_ID, MEMBER_ID),
        createdAt = Instant.parse("2026-08-01T00:00:00Z"),
    )

    private companion object {
        const val OWNER_ID = "user-1"
        const val MEMBER_ID = "user-2"
        const val FAMILY_ID = "fam-1"
        const val WALLET_ID = "w-anak"
    }
}
