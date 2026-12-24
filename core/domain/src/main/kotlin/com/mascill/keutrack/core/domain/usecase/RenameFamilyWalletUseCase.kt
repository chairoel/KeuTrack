package com.mascill.keutrack.core.domain.usecase

import com.mascill.keutrack.core.domain.model.Wallet
import com.mascill.keutrack.core.domain.model.WalletType
import com.mascill.keutrack.core.domain.repository.FamilyRepository
import com.mascill.keutrack.core.domain.repository.UserRepository
import com.mascill.keutrack.core.domain.repository.WalletRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

class RenameFamilyWalletUseCase @Inject constructor(
    private val userRepository: UserRepository,
    private val walletRepository: WalletRepository,
    private val familyRepository: FamilyRepository,
) {
    suspend operator fun invoke(walletId: String, name: String): Result<Wallet> {
        val trimmed = name.trim()
        if (trimmed.length < MIN_NAME_LENGTH) {
            return Result.failure(
                IllegalArgumentException("Nama wallet minimal $MIN_NAME_LENGTH karakter"),
            )
        }
        if (trimmed.length > MAX_NAME_LENGTH) {
            return Result.failure(
                IllegalArgumentException("Nama wallet maksimal $MAX_NAME_LENGTH karakter"),
            )
        }

        val user = userRepository.getCurrentUser().first()
            ?: return Result.failure(IllegalStateException("User belum masuk"))

        return try {
            val wallet = walletRepository.getWalletById(walletId)
                ?: return Result.failure(IllegalStateException("Wallet tidak ditemukan"))
            if (wallet.type != WalletType.FAMILY) {
                return Result.failure(IllegalStateException("Hanya wallet keluarga yang bisa diubah"))
            }
            if (wallet.isArchived) {
                return Result.failure(IllegalStateException("Wallet arsip tidak bisa diubah"))
            }
            if (!canManageFamilyWallet(user.uid, wallet)) {
                return Result.failure(
                    IllegalStateException("Hanya pembuat wallet atau pemilik keluarga yang bisa mengubah"),
                )
            }
            val updated = wallet.copy(name = trimmed)
            walletRepository.updateWallet(updated)
            Result.success(updated)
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

    private companion object {
        const val MIN_NAME_LENGTH = 2
        const val MAX_NAME_LENGTH = 40
    }
}
