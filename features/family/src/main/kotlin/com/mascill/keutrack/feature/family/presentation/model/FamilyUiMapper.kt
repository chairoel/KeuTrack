package com.mascill.keutrack.feature.family.presentation.model

import com.mascill.keutrack.core.common.utils.FinancePeriod
import com.mascill.keutrack.core.common.utils.PeriodBounds
import com.mascill.keutrack.core.common.utils.PeriodLabels
import com.mascill.keutrack.core.designsystem.format.CurrencyFormat
import com.mascill.keutrack.core.domain.model.Budget
import com.mascill.keutrack.core.domain.model.Category
import com.mascill.keutrack.core.domain.model.CategoryType
import com.mascill.keutrack.core.domain.model.DefaultCategories
import com.mascill.keutrack.core.domain.model.FamilyGroup
import com.mascill.keutrack.core.domain.model.FamilyRole
import com.mascill.keutrack.core.domain.model.Transaction
import com.mascill.keutrack.core.domain.model.TransactionType
import com.mascill.keutrack.core.domain.model.User
import com.mascill.keutrack.core.domain.model.Wallet
import com.mascill.keutrack.core.domain.usecase.WalletSummary
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

internal object FamilyUiMapper {

    internal const val MONTH_LOOK_BACK_LIMIT = 24L
    private const val TOP_SPEND_SEGMENTS = 5
    private const val HISTORY_LIMIT = 5
    private const val BUDGET_SUCCESS_MAX = 0.60f
    private const val BUDGET_WATCH_MAX = 0.75f
    private const val BUDGET_RED_AFTER = 0.90f
    private const val DEFAULT_ADDED_BY = "Anggota"
    private const val INSIGHT_TITLE = "Saving Together"
    private const val INSIGHT_CTA = "Atur Target"
    private val BUDGET_MONTH_FORMATTER =
        DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("id-ID"))

    fun toUiState(
        user: User?,
        familyGroup: FamilyGroup?,
        walletSummary: WalletSummary,
        selectedMonthTxs: List<Transaction>,
        priorMonthTxs: List<Transaction>,
        budgets: List<Budget>,
        categoriesById: Map<String, Category>,
        selectedPeriod: FinancePeriod,
        cycleStartDay: Int,
        today: LocalDate = LocalDate.now(),
    ): FamilyUIState {
        val familyWallet = resolveFamilyWallet(user, walletSummary)
        val currentMonthTxs =
            selectedMonthTxs.filter {
                selectedPeriod.contains(it.date.atZone(ZoneId.systemDefault()).toLocalDate())
            }
        val insightTxs =
            currentMonthTxs.filter { tx ->
                tx.walletId !in walletSummary.archivedFamilyWalletIds
            }
        val priorPeriod = selectedPeriod.minusPeriods(1)
        val priorTxs =
            priorMonthTxs.filter {
                priorPeriod.contains(it.date.atZone(ZoneId.systemDefault()).toLocalDate()) &&
                    it.walletId !in walletSummary.archivedFamilyWalletIds
            }
        val currentExpense = insightTxs.expenseTotal()
        val priorExpense = priorTxs.expenseTotal()
        val insight = savingTogetherInsight(currentExpense, priorExpense)
        val monthLabel = PeriodLabels.format(selectedPeriod, cycleStartDay)
        val currentPeriod = PeriodBounds.containing(today, cycleStartDay)
        val isCurrentPeriod = selectedPeriod.contains(today)

        return FamilyUIState(
            isLoading = false,
            errorMessage = null,
            showJoinBanner = user?.familyId.isNullOrBlank(),
            hasFamilyWallet = familyWallet != null,
            familyWalletId = familyWallet?.id,
            familyName = familyGroup?.name,
            inviteCode = familyGroup?.inviteCode,
            monthlyTotalExpense = currentExpense,
            spendSegments =
                toSpendSegmentsFromTransactions(
                    transactions = insightTxs,
                    memberNamesByUserId = familyGroup?.memberNames.orEmpty(),
                ),
            budgetRows =
                toBudgetRows(
                    budgets =
                        filterSharedBudgets(
                            budgets = budgets,
                            familyId = user?.familyId,
                        ),
                    transactions = insightTxs,
                    categoriesById = categoriesById,
                ),
            historyRows =
                toHistoryRows(
                    transactions = currentMonthTxs.take(HISTORY_LIMIT),
                    categoriesById = categoriesById,
                ),
            insightTitle = insight?.title.orEmpty(),
            insightBody = insight?.body.orEmpty(),
            insightCtaLabel = insight?.ctaLabel.orEmpty(),
            showInsightCard = insight != null,
            canEditBudgets =
                canEditBudgets(
                    user = user,
                    hasFamilyWallet = familyWallet != null,
                    isCurrentCalendarMonth = isCurrentPeriod,
                ),
            budgetMonthLabel = monthLabel,
            selectedMonthLabel = monthLabel,
            canSelectNextMonth = selectedPeriod.start.isBefore(currentPeriod.start),
            canSelectPreviousMonth =
                selectedPeriod.start.isAfter(
                    currentPeriod.minusPeriods(MONTH_LOOK_BACK_LIMIT).start,
                ),
            expenseCategories = toExpenseCategoryOptions(),
            familyWallets = toFamilyWalletRows(walletSummary.familyWallets),
        )
    }

    fun resolveFamilyWallet(user: User?, walletSummary: WalletSummary): Wallet? {
        val familyId = user?.familyId
        val active =
            if (!familyId.isNullOrBlank()) {
                walletSummary.familyWallets.filter { it.familyId == familyId }
            } else {
                walletSummary.familyWallets
            }
        return active.minByOrNull { it.createdAt }
    }

    fun toFamilyWalletRows(wallets: List<Wallet>): List<FamilyWalletRowUi> =
        wallets.map { wallet ->
            FamilyWalletRowUi(
                id = wallet.id,
                name = wallet.name,
                balanceLabel = CurrencyFormat.formatIdr(wallet.balance),
            )
        }

    /** Donut legend: monthly family expense grouped by member, not category. */
    fun toSpendSegmentsFromTransactions(
        transactions: List<Transaction>,
        memberNamesByUserId: Map<String, String> = emptyMap(),
    ): List<FamilySpendSegment> {
        val expenses = transactions.filter { it.type == TransactionType.EXPENSE }
        val total = expenses.sumOf { it.amount }
        if (total <= 0L) return emptyList()

        return expenses
            .groupBy { memberKey(it) }
            .map { (key, txs) ->
                val amount = txs.sumOf { it.amount }
                amount to resolveMemberLabel(key, txs, memberNamesByUserId)
            }
            .sortedByDescending { it.first }
            .take(TOP_SPEND_SEGMENTS)
            .map { (amount, name) ->
                val pct = (amount.toFloat() / total.toFloat()) * 100f
                FamilySpendSegment(
                    label = name,
                    detail =
                        String.format(
                            Locale.forLanguageTag("id-ID"),
                            "%.0f%% • %s",
                            pct,
                            CurrencyFormat.formatIdr(amount),
                        ),
                    fraction = amount.toFloat() / total.toFloat(),
                )
            }
    }

    /**
     * Shared Budgets: one row per category from this month's family expenses.
     * Budget limits overlay progress when a shared budget exists for that category.
     * A default category is one row across all family wallets. Custom categories
     * stay on the wallet budget and do not appear here.
     */
    fun toBudgetRows(
        budgets: List<Budget>,
        categoriesById: Map<String, Category>,
        transactions: List<Transaction> = emptyList(),
    ): List<FamilyBudgetRowUi> {
        val spentByCategory =
            transactions
                .filter { it.type == TransactionType.EXPENSE }
                .groupBy { DefaultCategories.budgetKey(it.categoryId) }
                .filterKeys { it in DefaultCategories.keys }
                .mapValues { (_, txs) -> txs.sumOf { it.amount } }
        val familyBudgets = budgets.filter { it.walletId.isNullOrBlank() }
        val limitByCategory =
            familyBudgets
                .groupBy { it.categoryId }
                .mapValues { (_, categoryBudgets) -> categoryBudgets.sumOf { it.limit } }
        val spentFromBudget =
            familyBudgets
                .groupBy { it.categoryId }
                .mapValues { (_, categoryBudgets) -> categoryBudgets.sumOf { it.spent } }
        val monthlyTotal = spentByCategory.values.sum()
        val categoryIds = spentByCategory.keys + limitByCategory.keys
        if (categoryIds.isEmpty()) return emptyList()

        return categoryIds
            .map { categoryId ->
                val spent = spentByCategory[categoryId] ?: spentFromBudget[categoryId] ?: 0L
                val limit = limitByCategory[categoryId] ?: 0L
                // Family targets use the catalog name, not one wallet's rename.
                val template = DefaultCategories.template(categoryId)
                val category = categoriesById[categoryId]
                toCategoryBudgetRow(
                    categoryId = categoryId,
                    title = template?.name ?: category?.name ?: "Lainnya",
                    spent = spent,
                    limit = limit,
                    monthlyTotal = monthlyTotal,
                    barColorHex = template?.color ?: category?.color ?: DEFAULT_BUDGET_BAR_COLOR,
                )
            }
            .sortedByDescending { it.progress }
    }

    fun toHistoryRows(
        transactions: List<Transaction>,
        categoriesById: Map<String, Category>,
    ): List<FamilyHistoryRowUi> =
        transactions.map { tx ->
            val category = categoriesById[tx.categoryId]
            val categoryName = category?.name ?: "Lainnya"
            val title = tx.note?.takeIf { it.isNotBlank() } ?: categoryName
            FamilyHistoryRowUi(
                title = title,
                subtitle = categoryName,
                amountLabel = CurrencyFormat.formatIdr(tx.amount),
                categoryIcon = iconKeyToHistoryIcon(category?.icon),
                addedByLabel = tx.addedByName.ifBlank { DEFAULT_ADDED_BY },
            )
        }

    fun canEditBudgets(
        user: User?,
        hasFamilyWallet: Boolean,
        isCurrentCalendarMonth: Boolean = true,
    ): Boolean {
        val familyId = user?.familyId
        return !familyId.isNullOrBlank() &&
            FamilyRole.fromValue(user?.familyRole.orEmpty()) == FamilyRole.OWNER &&
            hasFamilyWallet &&
            isCurrentCalendarMonth
    }

    fun formatBudgetMonth(month: YearMonth): String =
        month.format(BUDGET_MONTH_FORMATTER)

    /** Family targets exist for default categories only, never a wallet's custom ones. */
    private fun toExpenseCategoryOptions(): List<FamilyBudgetCategoryOption> =
        DefaultCategories.templates
            .filter { it.type == CategoryType.EXPENSE }
            .sortedBy { it.name.lowercase(Locale.forLanguageTag("id-ID")) }
            .map { FamilyBudgetCategoryOption(id = it.key, name = it.name) }

    fun filterSharedBudgets(
        budgets: List<Budget>,
        familyId: String?,
    ): List<Budget> =
        budgets.filter { budget ->
            !familyId.isNullOrBlank() &&
                budget.familyId == familyId &&
                budget.walletId.isNullOrBlank()
        }

    fun savingTogetherInsight(
        currentExpense: Long,
        priorExpense: Long,
    ): FamilyInsightCopy? {
        if (priorExpense <= 0L) return null
        val delta = currentExpense - priorExpense
        val pct = (delta.toDouble() / abs(priorExpense).toDouble()) * 100.0
        val pctRounded = pct.roundToInt()
        val body =
            when {
                pctRounded < 0 ->
                    "Pengeluaran keluarga turun ${abs(pctRounded)}% dibanding bulan lalu. " +
                        "Pertahankan kebiasaan baik ini bersama!"
                pctRounded > 0 ->
                    "Pengeluaran keluarga naik $pctRounded% dibanding bulan lalu. " +
                        "Cek shared budgets untuk menyesuaikan target."
                else ->
                    "Pengeluaran keluarga relatif sama dengan bulan lalu. " +
                        "Tetap pantau shared budgets agar on track."
            }
        return FamilyInsightCopy(
            title = INSIGHT_TITLE,
            body = body,
            ctaLabel = INSIGHT_CTA,
        )
    }

    fun iconKeyToHistoryIcon(iconKey: String?): FamilyHistoryCategoryIcon =
        when (iconKey) {
            "Restaurant" -> FamilyHistoryCategoryIcon.Restaurant
            "DirectionsCar" -> FamilyHistoryCategoryIcon.Transport
            "Receipt", "ReceiptLong", "ElectricBolt" -> FamilyHistoryCategoryIcon.Utilities
            "Payments" -> FamilyHistoryCategoryIcon.Payout
            "School" -> FamilyHistoryCategoryIcon.School
            "Movie" -> FamilyHistoryCategoryIcon.Entertainment
            "LocalHospital" -> FamilyHistoryCategoryIcon.Health
            "ShoppingCart" -> FamilyHistoryCategoryIcon.Shopping
            "TrendingUp" -> FamilyHistoryCategoryIcon.Investment
            else -> FamilyHistoryCategoryIcon.Other
        }

    private fun List<Transaction>.expenseTotal(): Long =
        filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }

    private fun java.time.Instant.toYearMonth(): YearMonth =
        YearMonth.from(atZone(ZoneId.systemDefault()).toLocalDate())

    private fun memberKey(tx: Transaction): String =
        tx.userId.ifBlank { tx.addedByName.ifBlank { DEFAULT_ADDED_BY } }

    private fun resolveMemberLabel(
        key: String,
        txs: List<Transaction>,
        memberNamesByUserId: Map<String, String>,
    ): String {
        val fromTx = txs.maxByOrNull { it.date }?.addedByName?.takeIf { it.isNotBlank() }
        if (!fromTx.isNullOrBlank()) return fromTx
        return memberNamesByUserId[key]?.takeIf { it.isNotBlank() } ?: DEFAULT_ADDED_BY
    }

    private fun toCategoryBudgetRow(
        categoryId: String,
        title: String,
        spent: Long,
        limit: Long,
        monthlyTotal: Long,
        barColorHex: String,
    ): FamilyBudgetRowUi {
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
                FamilyBudgetBarTone.Neutral
            }
        return FamilyBudgetRowUi(
            canSetTarget = categoryId in DefaultCategories.keys,
            categoryId = categoryId,
            title = title,
            spentLabel = CurrencyFormat.formatIdr(spent),
            capLabel = CurrencyFormat.formatIdr(if (hasLimit) limit else monthlyTotal),
            progress = rawProgress.coerceIn(0f, 1f),
            footnote = budgetFootnote(spent = spent, limit = limit, monthlyTotal = monthlyTotal),
            tone = tone,
            muted = !hasLimit,
            hasLimit = hasLimit,
            barColorHex = barColorHex,
        )
    }

    internal fun budgetTone(progress: Float, isOverBudget: Boolean): FamilyBudgetBarTone =
        when {
            isOverBudget || progress > BUDGET_RED_AFTER -> FamilyBudgetBarTone.Error
            progress <= BUDGET_SUCCESS_MAX -> FamilyBudgetBarTone.Success
            progress <= BUDGET_WATCH_MAX -> FamilyBudgetBarTone.Watch
            else -> FamilyBudgetBarTone.Critical
        }

    private fun budgetFootnote(spent: Long, limit: Long, monthlyTotal: Long): String? {
        if (limit > 0L) {
            val progress = spent.toFloat() / limit.toFloat()
            val remaining = (limit - spent).coerceAtLeast(0L)
            val leftPct = ((1f - progress.coerceAtMost(1f)) * 100f).roundToInt().coerceAtLeast(0)
            return when {
                spent > limit -> "Melebihi limit ${CurrencyFormat.formatIdr(spent - limit)}"
                progress > BUDGET_RED_AFTER || spent * 10L > limit * 9L ->
                    "Limit hampir habis ($leftPct% tersisa)"
                progress <= BUDGET_SUCCESS_MAX ->
                    "On track — sisa ${CurrencyFormat.formatIdr(remaining)}"
                progress <= BUDGET_WATCH_MAX ->
                    "Perhatian — sisa ${CurrencyFormat.formatIdr(remaining)}"
                else -> "Mendekati limit ($leftPct% tersisa)"
            }
        }
        if (monthlyTotal <= 0L) return null
        val pct = ((spent.toFloat() / monthlyTotal.toFloat()) * 100f).roundToInt()
        return "$pct% dari pengeluaran keluarga"
    }
}

internal data class FamilyInsightCopy(
    val title: String,
    val body: String,
    val ctaLabel: String,
)
