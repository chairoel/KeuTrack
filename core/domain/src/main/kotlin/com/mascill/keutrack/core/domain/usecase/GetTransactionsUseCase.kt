package com.mascill.keutrack.core.domain.usecase

import com.mascill.keutrack.core.domain.model.Transaction
import com.mascill.keutrack.core.domain.model.TransactionType
import com.mascill.keutrack.core.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import javax.inject.Inject

class GetTransactionsUseCase @Inject constructor(
    private val transactionRepository: TransactionRepository,
) {
    data class Params(
        val walletId: String? = null,
        val familyId: String? = null,
        val type: TransactionType? = null,
        val categoryId: String? = null,
        val startDate: Instant? = null,
        val endDate: Instant? = null,
        val limit: Int = 50,
        val userId: String? = null,
        val categoryIds: List<String> = emptyList(),
    )

    operator fun invoke(params: Params = Params()): Flow<List<Transaction>> =
        transactionRepository.observeTransactions(
            walletId = params.walletId,
            familyId = params.familyId,
            type = params.type,
            categoryId = params.categoryId,
            startDate = params.startDate,
            endDate = params.endDate,
            limit = params.limit,
            userId = params.userId,
            categoryIds = params.categoryIds,
        )
}
