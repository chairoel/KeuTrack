package com.mascill.keutrack.core.domain.usecase

import com.mascill.keutrack.core.domain.model.Category
import com.mascill.keutrack.core.domain.model.DefaultCategories
import com.mascill.keutrack.core.domain.repository.CategoryRepository
import com.mascill.keutrack.core.domain.repository.UserRepository
import com.mascill.keutrack.core.domain.repository.WalletRepository
import kotlinx.coroutines.flow.first
import java.time.Instant
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

/**
 * Archives a category: hidden from pickers, still resolvable by old transactions.
 * "Lainnya" stays so every transaction kind always has at least one category.
 */
class ArchiveCategoryUseCase @Inject constructor(
    private val userRepository: UserRepository,
    private val walletRepository: WalletRepository,
    private val categoryRepository: CategoryRepository,
) {
    suspend operator fun invoke(categoryId: String): Result<Category> =
        try {
            archive(categoryId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    private suspend fun archive(categoryId: String): Result<Category> {
        val user = userRepository.getCurrentUser().first()
            ?: return Result.failure(IllegalStateException("User belum masuk"))
        val category = categoryRepository.getCategoryById(categoryId)
            ?: return Result.failure(IllegalStateException("Kategori tidak ditemukan"))
        if (category.isArchived) {
            return Result.failure(IllegalStateException("Kategori sudah diarsipkan"))
        }
        if (category.defaultKey == DefaultCategories.OTHER_KEY) {
            return Result.failure(IllegalStateException("Kategori Lainnya tidak bisa diarsipkan"))
        }
        val wallet = walletRepository.getWalletById(category.walletId)
            ?: return Result.failure(IllegalStateException("Wallet tidak ditemukan"))
        if (!CategoryAccess.canManage(user, wallet)) {
            return Result.failure(
                IllegalStateException("Anda tidak bisa mengubah kategori wallet ini"),
            )
        }
        val archived = category.copy(archivedAt = Instant.now())
        categoryRepository.saveCategory(archived)
        return Result.success(archived)
    }
}
