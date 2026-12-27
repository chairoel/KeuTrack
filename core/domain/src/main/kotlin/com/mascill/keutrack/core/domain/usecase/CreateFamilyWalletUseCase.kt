package com.mascill.keutrack.core.domain.usecase

import com.mascill.keutrack.core.domain.model.SyncStatus
import com.mascill.keutrack.core.domain.model.Wallet
import com.mascill.keutrack.core.domain.model.WalletType
import com.mascill.keutrack.core.domain.repository.UserRepository
import com.mascill.keutrack.core.domain.repository.WalletRepository
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

class CreateFamilyWalletUseCase @Inject constructor(
    private val userRepository: UserRepository,
    private val walletRepository: WalletRepository,
) {
    suspend operator fun invoke(name: String): Result<Wallet> {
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
        val familyId = user.familyId?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Buat atau gabung keluarga dulu"))

        return try {
            val wallet =
                Wallet(
                    id = UUID.randomUUID().toString(),
                    ownerId = user.uid,
                    familyId = familyId,
                    name = trimmed,
                    type = WalletType.FAMILY,
                    balance = 0L,
                    currency = "IDR",
                    syncStatus = SyncStatus.PENDING,
                    createdAt = Instant.now(),
                )
            walletRepository.createWallet(wallet)
            Result.success(wallet)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private companion object {
        const val MIN_NAME_LENGTH = 2
        const val MAX_NAME_LENGTH = 40
    }
}
