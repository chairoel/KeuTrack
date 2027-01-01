package com.mascill.keutrack.core.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.mascill.keutrack.core.domain.model.SyncStatus
import com.mascill.keutrack.core.domain.model.User
import com.mascill.keutrack.core.domain.model.WalletType
import kotlinx.coroutines.test.runTest
import org.junit.Test

class CreateFamilyWalletUseCaseTest {

    private val userRepo = FakeUserRepository()
    private val walletRepo = FakeWalletRepository()
    private val useCase = CreateFamilyWalletUseCase(userRepo, walletRepo)

    @Test
    fun `name shorter than 2 chars returns failure`() = runTest {
        userRepo.currentUser.value = signedInUser()

        val result = useCase("A")

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()?.message).contains("minimal")
        assertThat(walletRepo.created).isEmpty()
    }

    @Test
    fun `name longer than 40 chars returns failure`() = runTest {
        userRepo.currentUser.value = signedInUser()

        val result = useCase("A".repeat(41))

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()?.message).contains("maksimal")
        assertThat(walletRepo.created).isEmpty()
    }

    @Test
    fun `user not in family returns failure`() = runTest {
        userRepo.currentUser.value = signedInUser(familyId = null)

        val result = useCase("Anak")

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()?.message).contains("keluarga")
        assertThat(walletRepo.created).isEmpty()
    }

    @Test
    fun `member can create family wallet`() = runTest {
        userRepo.currentUser.value = signedInUser()

        val result = useCase("  Anak  ")

        assertThat(result.exceptionOrNull()).isNull()
        val wallet = result.getOrNull()
        assertThat(wallet).isNotNull()
        assertThat(wallet!!.name).isEqualTo("Anak")
        assertThat(wallet.storageLocation).isNull()
        assertThat(wallet.ownerId).isEqualTo(USER_ID)
        assertThat(wallet.familyId).isEqualTo(FAMILY_ID)
        assertThat(wallet.type).isEqualTo(WalletType.FAMILY)
        assertThat(wallet.balance).isEqualTo(0L)
        assertThat(wallet.syncStatus).isEqualTo(SyncStatus.PENDING)
        assertThat(walletRepo.created).hasSize(1)
    }

    @Test
    fun `storage location is trimmed and stored`() = runTest {
        userRepo.currentUser.value = signedInUser()

        val result = useCase(name = "Liburan", storageLocation = "  BCA  ")

        assertThat(result.exceptionOrNull()).isNull()
        assertThat(result.getOrNull()?.storageLocation).isEqualTo("BCA")
    }

    @Test
    fun `storage location longer than 10 chars returns failure`() = runTest {
        userRepo.currentUser.value = signedInUser()

        val result = useCase(name = "Liburan", storageLocation = "B".repeat(11))

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()?.message).contains("Lokasi")
        assertThat(walletRepo.created).isEmpty()
    }

    private fun signedInUser(familyId: String? = FAMILY_ID) = User(
        uid = USER_ID,
        displayName = "Siti",
        email = "siti@example.com",
        photoUrl = null,
        familyId = familyId,
        familyRole = "member",
    )

    private companion object {
        const val USER_ID = "user-2"
        const val FAMILY_ID = "fam-1"
    }
}
