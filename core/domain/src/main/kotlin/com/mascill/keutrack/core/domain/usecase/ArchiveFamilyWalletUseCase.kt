package com.mascill.keutrack.core.domain.usecase

import com.mascill.keutrack.core.domain.model.Wallet
import com.mascill.keutrack.core.domain.model.WalletType
import com.mascill.keutrack.core.domain.repository.FamilyRepository
import com.mascill.keutrack.core.domain.repository.UserRepository
import com.mascill.keutrack.core.domain.repository.WalletRepository
import kotlinx.coroutines.flow.first
import java.time.Instant
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

class ArchiveFamilyWalletUseCase @Inject constructor(
    private val userRepository: UserRepository,
    private val walletRepository: WalletRepository,
    private val familyRepository: FamilyRepository,
) {
    suspend operator fun invoke(walletId: String): Result<Wallet> {
        val user = userRepository.getCurrentUser().first()
            ?: return Result.failure(IllegalStateException("User belum masuk"))

        return try {
            val wallet = walletRepository.getWalletById(walletId)
                ?: return Result.failure(IllegalStateException("Wallet tidak ditemukan"))
            if (wallet.type != WalletType.FAMILY) {
                return Result.failure(IllegalStateException("Wallet personal tidak bisa diarsipkan"))
            }
            if (wallet.isArchived) {
                return Result.failure(IllegalStateException("Wallet sudah diarsipkan"))
            }
            if (!canManageFamilyWallet(user.uid, wallet)) {
                return Result.failure(
                    IllegalStateException("Hanya pembuat wallet atau pemilik keluarga yang bisa mengarsipkan"),
                )
            }
            val archived = wallet.copy(archivedAt = Instant.now())
            walletRepository.updateWallet(archived)
            Result.success(archived)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun canManageFamilyWallet(uid: String, wallet: Wallet): Boolean {
        if (wallet.ownerId == uid) return true
        val familyId = wallet.familyId?.takeIf { it.isNotBlank() } ?: return false
        val family = familyRepository.getFamilyById(familyId) ?: return false
        return family.ownerId == uid
    }
}
