package com.mascill.keutrack.core.domain.usecase

import com.mascill.keutrack.core.domain.model.Category
import com.mascill.keutrack.core.domain.model.CategoryColors
import com.mascill.keutrack.core.domain.model.CategoryIcons
import com.mascill.keutrack.core.domain.model.CategoryType
import com.mascill.keutrack.core.domain.model.SyncStatus
import com.mascill.keutrack.core.domain.model.WalletType
import com.mascill.keutrack.core.domain.repository.CategoryRepository
import com.mascill.keutrack.core.domain.repository.UserRepository
import com.mascill.keutrack.core.domain.repository.WalletRepository
import kotlinx.coroutines.flow.first
import java.util.UUID
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

class CreateCategoryUseCase @Inject constructor(
    private val userRepository: UserRepository,
    private val walletRepository: WalletRepository,
    private val categoryRepository: CategoryRepository,
) {
    suspend operator fun invoke(
        walletId: String,
        name: String,
        type: CategoryType,
        icon: String = CategoryIcons.DEFAULT,
        color: String = CategoryColors.DEFAULT,
    ): Result<Category> {
        val trimmed = name.trim()
        categoryNameError(trimmed)?.let { return Result.failure(IllegalArgumentException(it)) }

        return try {
            val user = userRepository.getCurrentUser().first()
                ?: return Result.failure(IllegalStateException("User belum masuk"))
            val wallet = walletRepository.getWalletById(walletId)
                ?: return Result.failure(IllegalStateException("Wallet tidak ditemukan"))
            if (!CategoryAccess.canManage(user, wallet)) {
                return Result.failure(
                    IllegalStateException("Anda tidak bisa mengubah kategori wallet ini"),
                )
            }
            val category =
                Category(
                    id = UUID.randomUUID().toString(),
                    walletId = wallet.id,
                    userId = wallet.ownerId,
                    familyId = wallet.familyId.takeIf { wallet.type == WalletType.FAMILY },
                    name = trimmed,
                    icon = CategoryIcons.normalize(icon),
                    color = CategoryColors.normalize(color),
                    type = type,
                    syncStatus = SyncStatus.PENDING,
                )
            categoryRepository.saveCategory(category)
            Result.success(category)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
