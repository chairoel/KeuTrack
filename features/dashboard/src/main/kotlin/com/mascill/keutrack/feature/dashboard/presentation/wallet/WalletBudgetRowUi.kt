package com.mascill.keutrack.feature.dashboard.presentation.wallet

import com.mascill.keutrack.core.designsystem.format.CurrencyFormat
import com.mascill.keutrack.core.designsystem.model.KeuTrackProgressTone
import com.mascill.keutrack.core.domain.model.Budget
import com.mascill.keutrack.core.domain.model.Category
import com.mascill.keutrack.core.domain.model.CategoryType
import com.mascill.keutrack.core.domain.model.Transaction
import com.mascill.keutrack.core.domain.model.TransactionType
import kotlin.math.roundToInt

data class WalletBudgetRowUi(
    val categoryId: String,
    val title: String,
    val spentLabel: String,
    val capLabel: String,
    val progress: Float,
    val footnote: String?,
    val tone: WalletBudgetBarTone,
    val muted: Boolean,
    val hasLimit: Boolean,
    val barColorHex: String,
)

data class WalletBudgetCategoryOption(
    val id: String,
    val name: String,
)

data class WalletBudgetSheetState(
    val categoryId: String? = null,
    val categoryLocked: Boolean = false,
    val limitInput: String = "",
    val existingBudgetId: String? = null,
    val errorMessage: String? = null,
)

enum class WalletBudgetBarTone {
    Success,
    Watch,
    Critical,
    Error,
    Neutral,
}

internal fun WalletBudgetBarTone.toProgressTone(): KeuTrackProgressTone =
    when (this) {
        WalletBudgetBarTone.Success -> KeuTrackProgressTone.Success
        WalletBudgetBarTone.Watch -> KeuTrackProgressTone.Warning
        WalletBudgetBarTone.Critical -> KeuTrackProgressTone.Caution
        WalletBudgetBarTone.Error -> KeuTrackProgressTone.Danger
        WalletBudgetBarTone.Neutral -> KeuTrackProgressTone.Primary
    }

internal object WalletBudgetUiMapper {
    private const val SUCCESS_MAX = 0.60f
    private const val WATCH_MAX = 0.75f
    private const val RED_AFTER = 0.90f

    fun expenseOptions(categories: List<Category>): List<WalletBudgetCategoryOption> =
        categories
            .filter { it.type == CategoryType.EXPENSE || it.type == CategoryType.BOTH }
            .map { WalletBudgetCategoryOption(id = it.id, name = it.name) }

    fun toRows(
        walletId: String,
        categories: List<Category>,
        budgets: List<Budget>,
        transactions: List<Transaction>,
    ): List<WalletBudgetRowUi> {
        val walletBudgets =
            budgets.filter { it.walletId == walletId }
        val spentByCategory =
            transactions
                .filter { it.type == TransactionType.EXPENSE && it.walletId == walletId }
                .groupBy { it.categoryId }
                .mapValues { (_, txs) -> txs.sumOf { it.amount } }
        val limitByCategory =
            walletBudgets.associate { it.categoryId to it.limit }
        val categoryIds = spentByCategory.keys + limitByCategory.keys
        if (categoryIds.isEmpty()) return emptyList()
        val categoriesById = categories.associateBy { it.id }
        val monthlyTotal = spentByCategory.values.sum()

        return categoryIds
            .map { categoryId ->
                val category = categoriesById[categoryId]
                val spent = spentByCategory[categoryId] ?: 0L
                val limit = limitByCategory[categoryId] ?: 0L
                toRow(
                    categoryId = categoryId,
                    title = category?.name ?: "Lainnya",
                    spent = spent,
                    limit = limit,
                    monthlyTotal = monthlyTotal,
                    barColorHex = category?.color ?: "#78909C",
                )
            }
            .sortedByDescending { it.progress }
    }

    private fun toRow(
        categoryId: String,
        title: String,
        spent: Long,
        limit: Long,
        monthlyTotal: Long,
        barColorHex: String,
    ): WalletBudgetRowUi {
        val hasLimit = limit > 0L
        val rawProgress =
            when {
                hasLimit -> spent.toFloat() / limit.toFloat()
                monthlyTotal > 0L -> spent.toFloat() / monthlyTotal.toFloat()
                else -> 0f
            }
        val isOverBudget = hasLimit && spent > limit
        val tone =
            if (hasLimit) {
                budgetTone(
                    progress = rawProgress,
                    isOverBudget = isOverBudget || spent * 10L > limit * 9L,
                )
            } else {
                WalletBudgetBarTone.Neutral
            }
        return WalletBudgetRowUi(
            categoryId = categoryId,
            title = title,
            spentLabel = CurrencyFormat.formatIdr(spent),
            capLabel = CurrencyFormat.formatIdr(if (hasLimit) limit else monthlyTotal),
            progress = rawProgress.coerceIn(0f, 1f),
            footnote = footnote(spent = spent, limit = limit, monthlyTotal = monthlyTotal),
            tone = tone,
            muted = !hasLimit,
            hasLimit = hasLimit,
            barColorHex = barColorHex,
        )
    }

    internal fun budgetTone(progress: Float, isOverBudget: Boolean): WalletBudgetBarTone =
        when {
            isOverBudget || progress > RED_AFTER -> WalletBudgetBarTone.Error
            progress <= SUCCESS_MAX -> WalletBudgetBarTone.Success
            progress <= WATCH_MAX -> WalletBudgetBarTone.Watch
            else -> WalletBudgetBarTone.Critical
        }

    private fun footnote(spent: Long, limit: Long, monthlyTotal: Long): String? {
        if (limit > 0L) {
            val progress = spent.toFloat() / limit.toFloat()
            val remaining = (limit - spent).coerceAtLeast(0L)
            val leftPct = ((1f - progress.coerceAtMost(1f)) * 100f).roundToInt().coerceAtLeast(0)
            return when {
                spent > limit -> "Melebihi limit ${CurrencyFormat.formatIdr(spent - limit)}"
                progress > RED_AFTER || spent * 10L > limit * 9L ->
                    "Limit hampir habis ($leftPct% tersisa)"
                progress <= SUCCESS_MAX ->
                    "On track — sisa ${CurrencyFormat.formatIdr(remaining)}"
                progress <= WATCH_MAX ->
                    "Perhatian — sisa ${CurrencyFormat.formatIdr(remaining)}"
                else -> "Mendekati limit ($leftPct% tersisa)"
            }
        }
        if (monthlyTotal <= 0L) return null
        val pct = ((spent.toFloat() / monthlyTotal.toFloat()) * 100f).roundToInt()
        return "$pct% dari pengeluaran wallet"
    }
}
