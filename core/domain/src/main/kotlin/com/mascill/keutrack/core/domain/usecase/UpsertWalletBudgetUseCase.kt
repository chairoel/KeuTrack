package com.mascill.keutrack.core.domain.usecase

import com.mascill.keutrack.core.domain.model.Budget
import com.mascill.keutrack.core.domain.model.BudgetPeriod
import com.mascill.keutrack.core.domain.model.CategoryType
import com.mascill.keutrack.core.domain.model.FamilyRole
import com.mascill.keutrack.core.domain.model.SyncStatus
import com.mascill.keutrack.core.domain.model.Transaction
import com.mascill.keutrack.core.domain.model.TransactionType
import com.mascill.keutrack.core.domain.model.WalletType
import com.mascill.keutrack.core.domain.repository.BudgetRepository
import com.mascill.keutrack.core.domain.repository.CategoryRepository
import com.mascill.keutrack.core.domain.repository.TransactionRepository
import com.mascill.keutrack.core.domain.repository.UserRepository
import com.mascill.keutrack.core.domain.repository.WalletRepository
import kotlinx.coroutines.flow.first
import java.time.DateTimeException
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

class UpsertWalletBudgetUseCase @Inject constructor(
    private val userRepository: UserRepository,
    private val budgetRepository: BudgetRepository,
    private val walletRepository: WalletRepository,
    private val categoryRepository: CategoryRepository,
    private val transactionRepository: TransactionRepository,
) {
    data class Params(
        val walletId: String,
        val categoryId: String,
        val limit: Long,
        val month: String,
        val periodStart: Instant? = null,
        val periodEnd: Instant? = null,
    )

    suspend operator fun invoke(params: Params): Result<Budget> {
        if (params.limit <= 0L) {
            return Result.failure(IllegalArgumentException("Limit harus lebih dari 0"))
        }
        if (params.walletId.isBlank() || params.categoryId.isBlank()) {
            return Result.failure(IllegalArgumentException("Kategori wajib dipilih"))
        }

        val user = userRepository.getCurrentUser().first()
            ?: return Result.failure(IllegalStateException("User belum masuk"))

        val wallet = walletRepository.getWalletById(params.walletId)
            ?: return Result.failure(IllegalStateException("Wallet tidak ditemukan"))
        if (wallet.isArchived) {
            return Result.failure(IllegalStateException("Wallet yang diarsipkan tidak bisa diatur targetnya"))
        }

        val familyId = user.familyId?.takeIf { it.isNotBlank() }
        when (wallet.type) {
            WalletType.PERSONAL -> {
                if (wallet.ownerId != user.uid) {
                    return Result.failure(
                        IllegalStateException("Hanya pemilik wallet yang bisa mengatur target"),
                    )
                }
            }
            WalletType.FAMILY -> {
                if (familyId == null) {
                    return Result.failure(IllegalStateException("Buat atau gabung keluarga dulu"))
                }
                if (FamilyRole.fromValue(user.familyRole.orEmpty()) != FamilyRole.OWNER) {
                    return Result.failure(
                        IllegalStateException("Hanya pemilik keluarga yang bisa mengatur target"),
                    )
                }
                if (wallet.familyId != familyId) {
                    return Result.failure(
                        IllegalStateException("Budget wallet hanya untuk wallet keluarga"),
                    )
                }
            }
        }

        val category = categoryRepository.getCategoryById(params.categoryId)
            ?: return Result.failure(IllegalStateException("Kategori tidak ditemukan"))
        if (category.walletId != wallet.id) {
            return Result.failure(IllegalStateException("Kategori ini bukan milik wallet tersebut"))
        }
        if (category.type == CategoryType.INCOME) {
            return Result.failure(IllegalArgumentException("Target hanya untuk kategori pengeluaran"))
        }
        if (!isValidMonth(params.month)) {
            return Result.failure(IllegalArgumentException("Format bulan tidak valid"))
        }

        return try {
            val existing =
                budgetRepository.findWalletBudget(
                    walletId = wallet.id,
                    categoryId = category.id,
                    month = params.month,
                )
            if (existing != null) {
                val updated = existing.copy(limit = params.limit)
                budgetRepository.updateBudget(updated)
                Result.success(updated)
            } else {
                val created =
                    Budget(
                        id = UUID.randomUUID().toString(),
                        userId = user.uid,
                        familyId = if (wallet.type == WalletType.FAMILY) familyId else null,
                        categoryId = category.id,
                        limit = params.limit,
                        spent = seedSpent(
                            walletId = wallet.id,
                            categoryId = category.id,
                            month = params.month,
                            periodStart = params.periodStart,
                            periodEnd = params.periodEnd,
                        ),
                        period = BudgetPeriod.MONTHLY,
                        month = params.month,
                        walletId = wallet.id,
                        syncStatus = SyncStatus.PENDING,
                    )
                budgetRepository.createBudget(created)
                Result.success(created)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun seedSpent(
        walletId: String,
        categoryId: String,
        month: String,
        periodStart: Instant?,
        periodEnd: Instant?,
    ): Long =
        transactionRepository
            .observeTransactions(
                walletId = walletId,
                type = TransactionType.EXPENSE,
                categoryId = categoryId,
                startDate = periodStart,
                endDate = periodEnd,
                limit = SEED_TX_LIMIT,
            )
            .first()
            .filter { tx ->
                if (periodStart != null && periodEnd != null) {
                    !tx.date.isBefore(periodStart) && !tx.date.isAfter(periodEnd)
                } else {
                    tx.toMonthKey() == month
                }
            }
            .sumOf { it.amount }

    private fun Transaction.toMonthKey(): String =
        YearMonth.from(date.atZone(ZoneId.systemDefault())).toString()

    private fun isValidMonth(month: String): Boolean =
        try {
            YearMonth.parse(month)
            true
        } catch (_: DateTimeException) {
            false
        }

    private companion object {
        const val SEED_TX_LIMIT = 1_000
    }
}
