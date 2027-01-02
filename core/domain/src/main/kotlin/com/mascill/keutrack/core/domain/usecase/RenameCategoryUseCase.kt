package com.mascill.keutrack.core.domain.usecase

import com.mascill.keutrack.core.domain.model.Category
import com.mascill.keutrack.core.domain.model.CategoryColors
import com.mascill.keutrack.core.domain.model.CategoryIcons
import com.mascill.keutrack.core.domain.model.CategoryType
import com.mascill.keutrack.core.domain.repository.CategoryRepository
import com.mascill.keutrack.core.domain.repository.UserRepository
import com.mascill.keutrack.core.domain.repository.WalletRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

/** Renames a category. `defaultKey` is kept so family budgets still match. */
class RenameCategoryUseCase @Inject constructor(
    private val userRepository: UserRepository,
    private val walletRepository: WalletRepository,
    private val categoryRepository: CategoryRepository,
) {
    suspend operator fun invoke(
        categoryId: String,
        name: String,
        icon: String? = null,
        color: String? = null,
        type: CategoryType? = null,
    ): Result<Category> {
        val trimmed = name.trim()
        categoryNameError(trimmed)?.let { return Result.failure(IllegalArgumentException(it)) }

        return try {
            val user = userRepository.getCurrentUser().first()
                ?: return Result.failure(IllegalStateException("User belum masuk"))
            val category = categoryRepository.getCategoryById(categoryId)
                ?: return Result.failure(IllegalStateException("Kategori tidak ditemukan"))
            if (category.isArchived) {
                return Result.failure(IllegalStateException("Kategori arsip tidak bisa diubah"))
            }
            val wallet = walletRepository.getWalletById(category.walletId)
                ?: return Result.failure(IllegalStateException("Wallet tidak ditemukan"))
            if (!CategoryAccess.canManage(user, wallet)) {
                return Result.failure(
                    IllegalStateException("Anda tidak bisa mengubah kategori wallet ini"),
                )
            }
            val renamed =
                category.copy(
                    name = trimmed,
                    icon = icon?.let(CategoryIcons::normalize) ?: category.icon,
                    color = color?.let(CategoryColors::normalize) ?: category.color,
                    type = type ?: category.type,
                )
            categoryRepository.saveCategory(renamed)
            Result.success(renamed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
