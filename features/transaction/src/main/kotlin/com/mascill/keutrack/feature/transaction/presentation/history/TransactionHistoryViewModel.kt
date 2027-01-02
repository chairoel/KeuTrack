package com.mascill.keutrack.feature.transaction.presentation.history

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mascill.keutrack.core.common.utils.CommonDispatcher
import com.mascill.keutrack.core.common.utils.PeriodBounds
import com.mascill.keutrack.core.domain.model.Category
import com.mascill.keutrack.core.domain.model.DefaultCategories
import com.mascill.keutrack.core.domain.model.FamilyGroup
import com.mascill.keutrack.core.domain.model.PeriodTotals
import com.mascill.keutrack.core.domain.model.TransactionWriteResult
import com.mascill.keutrack.core.domain.model.Wallet
import com.mascill.keutrack.core.domain.model.WalletType
import com.mascill.keutrack.core.domain.repository.FamilyRepository
import com.mascill.keutrack.core.domain.repository.UserRepository
import com.mascill.keutrack.core.domain.repository.WalletRepository
import com.mascill.keutrack.core.domain.usecase.DeleteTransactionUseCase
import com.mascill.keutrack.core.domain.usecase.GetPeriodTotalsUseCase
import com.mascill.keutrack.core.domain.usecase.GetTransactionsUseCase
import com.mascill.keutrack.core.domain.usecase.GetWalletSummaryUseCase
import com.mascill.keutrack.core.domain.usecase.ObserveCategoryLookupUseCase
import com.mascill.keutrack.core.domain.usecase.ObservePeriodPreferencesUseCase
import com.mascill.keutrack.core.domain.usecase.RetryPendingSyncUseCase
import com.mascill.keutrack.core.domain.usecase.WalletSummary
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryAuthorOption
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryCategoryOption
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryPeriod
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryPeriodLabels
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryPeriodPreset
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryScope
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryUIState
import com.mascill.keutrack.feature.transaction.presentation.model.TransactionUiMapper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TransactionHistoryViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val userRepository: UserRepository,
    private val familyRepository: FamilyRepository,
    private val walletRepository: WalletRepository,
    private val getTransactions: GetTransactionsUseCase,
    private val getPeriodTotals: GetPeriodTotalsUseCase,
    private val observeCategoryLookup: ObserveCategoryLookupUseCase,
    private val getWalletSummary: GetWalletSummaryUseCase,
    private val retryPendingSync: RetryPendingSyncUseCase,
    private val deleteTransaction: DeleteTransactionUseCase,
    observePeriodPreferences: ObservePeriodPreferencesUseCase,
    private val dispatcher: CommonDispatcher,
) : ViewModel() {

    private val scopedWalletId = readWalletId(savedStateHandle)
    private val scope = readHistoryScope(savedStateHandle)
    private val period = MutableStateFlow(readPeriod(savedStateHandle))
    private val selectedUserId = MutableStateFlow(readAuthor(savedStateHandle))
    private val selectedCategoryKey = MutableStateFlow(readCategory(savedStateHandle))
    private val periodRangeError = MutableStateFlow<String?>(null)
    private val noticeMessage = MutableStateFlow<String?>(null)
    private val isDeleting = MutableStateFlow(false)
    private val cycleStartDay = observePeriodPreferences().map { it.cycleStartDay }
    private val periodContext =
        combine(period, cycleStartDay) { selection, startDay -> selection to startDay }
    private val walletFlow =
        if (scope == HistoryScope.Wallet && scopedWalletId.isNotBlank()) {
            walletRepository.observeWalletById(scopedWalletId)
        } else {
            flowOf(null)
        }
    private val authorContext =
        combine(
            userRepository.getCurrentUser(),
            familyRepository.observeCurrentFamily(),
            selectedUserId,
            walletFlow,
        ) { user, family, selected, wallet ->
            val options = buildAuthorOptions(scope, family, user?.uid, wallet)
            val effective = effectiveAuthorId(selected, options)
            if (selected != effective) {
                persistAuthor(effective)
            }
            AuthorContext(options = options, userId = effective)
        }
    private val categoryContext =
        combine(
            observeCategoryLookup(),
            getWalletSummary(),
            walletFlow,
            userRepository.getCurrentUser(),
            selectedCategoryKey,
        ) { categories, summary, wallet, user, selected ->
            val options =
                buildCategoryOptions(
                    scope = scope,
                    categories = categories,
                    summary = summary,
                    wallet = wallet,
                    familyId = user?.familyId,
                    scopedWalletId = scopedWalletId,
                )
            val effective = effectiveCategoryKey(selected, options)
            if (selected != effective) {
                persistCategory(effective)
            }
            val categoryIds =
                options.firstOrNull { it.key == effective }?.categoryIds.orEmpty()
            CategoryContext(
                options = options,
                key = effective,
                categoryIds = categoryIds,
            )
        }

    private val queryContext =
        when (scope) {
            HistoryScope.Family -> {
                combine(
                    userRepository.getCurrentUser(),
                    periodContext,
                    authorContext,
                    categoryContext,
                ) { user, context, author, category ->
                    val familyId = user?.familyId
                    val (selection, startDay) = context
                    HistoryQuery(
                        familyId = familyId,
                        userId = author.userId,
                        categoryIds = category.categoryIds,
                        period = selection,
                        cycleStartDay = startDay,
                        canQuery = !familyId.isNullOrBlank(),
                        familyLimit = true,
                    )
                }
            }

            HistoryScope.Personal -> {
                combine(getWalletSummary(), periodContext, categoryContext) { summary, context, category ->
                    val walletId = summary.personalWallet?.id
                    val (selection, startDay) = context
                    HistoryQuery(
                        walletId = walletId,
                        categoryIds = category.categoryIds,
                        period = selection,
                        cycleStartDay = startDay,
                        canQuery = !walletId.isNullOrBlank(),
                    )
                }
            }

            HistoryScope.Wallet -> {
                combine(
                    walletFlow,
                    periodContext,
                    authorContext,
                    categoryContext,
                ) { wallet, context, author, category ->
                    val (selection, startDay) = context
                    val isFamily = wallet?.type == WalletType.FAMILY
                    HistoryQuery(
                        walletId = scopedWalletId,
                        userId = if (isFamily) author.userId else null,
                        categoryIds = category.categoryIds,
                        period = selection,
                        cycleStartDay = startDay,
                        canQuery = scopedWalletId.isNotBlank(),
                        familyLimit = isFamily,
                    )
                }
            }

            HistoryScope.All -> {
                combine(periodContext, authorContext, categoryContext) { context, author, category ->
                    val (selection, startDay) = context
                    HistoryQuery(
                        userId = author.userId,
                        categoryIds = category.categoryIds,
                        period = selection,
                        cycleStartDay = startDay,
                        canQuery = true,
                    )
                }
            }
        }

    private val transactionsFlow =
        queryContext.flatMapLatest { query ->
            if (!query.canQuery) {
                flowOf(emptyList())
            } else {
                getTransactions(
                    transactionParams(
                        period = query.period,
                        cycleStartDay = query.cycleStartDay,
                        walletId = query.walletId,
                        familyId = query.familyId,
                        userId = query.userId,
                        familyLimit = query.familyLimit,
                        categoryIds = query.categoryIds,
                    ),
                )
            }
        }

    private val totalsFlow =
        queryContext.flatMapLatest { query ->
            if (!query.canQuery) {
                flowOf(PeriodTotals())
            } else {
                getPeriodTotals(
                    periodTotalsParams(
                        period = query.period,
                        cycleStartDay = query.cycleStartDay,
                        walletId = query.walletId,
                        familyId = query.familyId,
                        userId = query.userId,
                        categoryIds = query.categoryIds,
                    ),
                )
            }
        }

    val uiState: StateFlow<HistoryUIState> =
        combine(
            combine(transactionsFlow, totalsFlow) { transactions, totals ->
                transactions to totals
            },
            combine(userRepository.getCurrentUser(), periodRangeError, noticeMessage) {
                    user,
                    rangeError,
                    notice,
                ->
                Triple(user?.uid, rangeError, notice)
            },
            observeCategoryLookup(),
            combine(getWalletSummary(), walletFlow) { summary, wallet -> summary to wallet },
            combine(
                combine(periodContext, isDeleting) { context, deleting -> context to deleting },
                authorContext,
                categoryContext,
            ) { periodDeleting, author, category ->
                Triple(periodDeleting, author, category)
            },
        ) { listAndTotals, userContext, categories, walletContext, periodDeletingAuthorCategory ->
            val (transactions, totals) = listAndTotals
            val (currentUserId, rangeError, notice) = userContext
            val (walletSummary, scopedWallet) = walletContext
            val (periodDeleting, author, category) = periodDeletingAuthorCategory
            val (context, deleting) = periodDeleting
            val (selection, startDay) = context
            val categoriesById = categories.associateBy { it.id }
            val walletsById = TransactionUiMapper.mapWallets(walletSummary)
            HistoryUIState(
                isLoading = false,
                items =
                    TransactionUiMapper.toTransactionRows(
                        transactions = transactions,
                        categoriesById = categoriesById,
                        walletsById = walletsById,
                        currentUserId = currentUserId,
                        archivedFamilyWalletIds = walletSummary.archivedFamilyWalletIds,
                    ),
                errorMessage = notice,
                scope = scope,
                periodPreset = selection.preset,
                customFrom = selection.customFrom,
                customTo = selection.customTo,
                periodSummaryLabel =
                    HistoryPeriodLabels.summary(
                        preset = selection.preset,
                        customFrom = selection.customFrom,
                        customTo = selection.customTo,
                        cycleStartDay = startDay,
                    ),
                hasActivePeriodFilter = selection.hasActiveFilter,
                periodRangeError = rangeError,
                incomeTotal = totals.incomeTotal,
                expenseTotal = totals.expenseTotal,
                isDeleting = deleting,
                authorUserId = author.userId,
                authorOptions = author.options,
                hasActiveAuthorFilter = author.userId != null,
                categoryKey = category.key,
                categoryOptions = category.options,
                hasActiveCategoryFilter = category.key != null,
                walletName = scopedWallet?.name.orEmpty(),
            )
        }.catch { e ->
            emit(
                HistoryUIState(
                    isLoading = false,
                    errorMessage = e.message ?: ERR_LOAD_FAILED,
                    scope = scope,
                ),
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HistoryUIState(scope = scope),
        )

    fun onScreenRendered() {
        viewModelScope.launch(dispatcher.io) {
            try {
                retryPendingSync()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Best-effort; rows already show local sync badges.
            }
        }
    }

    fun onPeriodPresetSelected(preset: HistoryPeriodPreset) {
        if (preset == HistoryPeriodPreset.Custom) return
        applyPeriod(HistoryPeriod(preset = preset))
    }

    fun onCustomRangeConfirmed(from: LocalDate, to: LocalDate) {
        val today = LocalDate.now()
        val clampedFrom = minOf(from, today)
        val clampedTo = minOf(to, today)
        if (clampedFrom.isAfter(clampedTo)) {
            periodRangeError.value = ERR_INVALID_RANGE
            return
        }
        applyPeriod(
            HistoryPeriod(
                preset = HistoryPeriodPreset.Custom,
                customFrom = clampedFrom,
                customTo = clampedTo,
            ),
        )
    }

    fun onClearPeriodFilter() {
        applyPeriod(HistoryPeriod(preset = HistoryPeriodPreset.All))
    }

    fun onAuthorSelected(userId: String?) {
        val normalized = userId?.trim()?.takeIf { it.isNotBlank() }
        selectedUserId.value = normalized
        persistAuthor(normalized)
    }

    fun onClearAuthorFilter() {
        onAuthorSelected(null)
    }

    fun onCategorySelected(categoryKey: String?) {
        val normalized = categoryKey?.trim()?.takeIf { it.isNotBlank() }
        selectedCategoryKey.value = normalized
        persistCategory(normalized)
    }

    fun onClearCategoryFilter() {
        onCategorySelected(null)
    }

    fun onReadOnlyTransactionTapped() {
        noticeMessage.value = ERR_NOT_OWNER
    }

    fun onDeleteConfirmed(id: String) {
        if (id.isBlank() || !isDeleting.compareAndSet(expect = false, update = true)) return
        noticeMessage.value = null
        viewModelScope.launch(dispatcher.io) {
            try {
                when (val result = deleteTransaction(id)) {
                    TransactionWriteResult.Success -> Unit
                    TransactionWriteResult.Error.NotOwner -> {
                        noticeMessage.value = ERR_NOT_OWNER
                    }
                    TransactionWriteResult.Error.MissingId,
                    TransactionWriteResult.Error.NotFound,
                    TransactionWriteResult.Error.InvalidAmount,
                    TransactionWriteResult.Error.MissingWallet,
                    TransactionWriteResult.Error.MissingCategory,
                    -> {
                        noticeMessage.value = ERR_DELETE_FAILED
                    }
                    is TransactionWriteResult.Error.Unknown -> {
                        noticeMessage.value = result.cause.message ?: ERR_DELETE_FAILED
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                noticeMessage.value = e.message ?: ERR_DELETE_FAILED
            } finally {
                isDeleting.value = false
            }
        }
    }

    fun dismissNotice() {
        noticeMessage.value = null
    }

    private fun applyPeriod(next: HistoryPeriod) {
        period.value = next
        periodRangeError.value = null
        persistPeriod(next)
    }

    private fun persistPeriod(next: HistoryPeriod) {
        savedStateHandle[KEY_PERIOD_PRESET] = next.preset.name
        savedStateHandle[KEY_CUSTOM_FROM] = next.customFrom?.toEpochDay()
        savedStateHandle[KEY_CUSTOM_TO] = next.customTo?.toEpochDay()
    }

    private fun persistAuthor(userId: String?) {
        if (userId == null) {
            savedStateHandle.remove<String>(KEY_AUTHOR_USER_ID)
        } else {
            savedStateHandle[KEY_AUTHOR_USER_ID] = userId
        }
    }

    private fun persistCategory(categoryKey: String?) {
        if (categoryKey == null) {
            savedStateHandle.remove<String>(KEY_CATEGORY_KEY)
        } else {
            savedStateHandle[KEY_CATEGORY_KEY] = categoryKey
        }
    }

    private fun transactionParams(
        period: HistoryPeriod,
        cycleStartDay: Int,
        walletId: String? = null,
        familyId: String? = null,
        userId: String? = null,
        familyLimit: Boolean = false,
        categoryIds: List<String> = emptyList(),
    ): GetTransactionsUseCase.Params {
        val range = instantRange(period, cycleStartDay)
        return GetTransactionsUseCase.Params(
            walletId = walletId,
            familyId = familyId,
            startDate = range?.start,
            endDate = range?.endInclusive,
            limit = if (familyLimit) FAMILY_HISTORY_LIMIT else HISTORY_LIMIT,
            userId = userId,
            categoryIds = categoryIds,
        )
    }

    private fun periodTotalsParams(
        period: HistoryPeriod,
        cycleStartDay: Int,
        walletId: String? = null,
        familyId: String? = null,
        userId: String? = null,
        categoryIds: List<String> = emptyList(),
    ): GetPeriodTotalsUseCase.Params {
        val range = instantRange(period, cycleStartDay)
        return GetPeriodTotalsUseCase.Params(
            walletId = walletId,
            familyId = familyId,
            startDate = range?.start,
            endDate = range?.endInclusive,
            userId = userId,
            categoryIds = categoryIds,
        )
    }

    private fun instantRange(
        period: HistoryPeriod,
        cycleStartDay: Int,
    ): ClosedRange<Instant>? =
        when (period.preset) {
            HistoryPeriodPreset.All -> null
            HistoryPeriodPreset.Last7Days -> {
                val today = LocalDate.now()
                PeriodBounds.ofLocalDates(today.minusDays(LAST_7_INCLUSIVE_OFFSET), today)
            }
            HistoryPeriodPreset.CurrentMonth ->
                PeriodBounds.containing(LocalDate.now(), cycleStartDay).toInstantRange()
            HistoryPeriodPreset.Custom -> {
                val from = period.customFrom ?: return null
                val to = period.customTo ?: return null
                PeriodBounds.ofLocalDates(from, to)
            }
        }

    private data class HistoryQuery(
        val walletId: String? = null,
        val familyId: String? = null,
        val userId: String? = null,
        val categoryIds: List<String> = emptyList(),
        val period: HistoryPeriod,
        val cycleStartDay: Int,
        val canQuery: Boolean,
        val familyLimit: Boolean = false,
    )

    private data class AuthorContext(
        val options: List<HistoryAuthorOption>,
        val userId: String?,
    )

    private data class CategoryContext(
        val options: List<HistoryCategoryOption>,
        val key: String?,
        val categoryIds: List<String>,
    )

    private companion object {
        const val ARG_FAMILY_ONLY = "familyOnly"
        const val ARG_PERSONAL_ONLY = "personalOnly"
        const val ARG_WALLET_ID = "walletId"
        const val KEY_PERIOD_PRESET = "periodPreset"
        const val KEY_CUSTOM_FROM = "customFromEpochDay"
        const val KEY_CUSTOM_TO = "customToEpochDay"
        const val KEY_AUTHOR_USER_ID = "authorUserId"
        const val KEY_CATEGORY_KEY = "categoryKey"
        const val AUTHOR_LABEL_ALL = "Semua"
        const val CATEGORY_LABEL_ALL = "Semua"
        const val CATEGORY_KEY_DEFAULT_PREFIX = "default:"
        const val CATEGORY_KEY_CUSTOM_PREFIX = "custom:"
        const val AUTHOR_LABEL_ME = "Saya"
        const val AUTHOR_LABEL_FALLBACK = "Anggota"
        val AUTHOR_LABEL_LOCALE: Locale = Locale.forLanguageTag("id-ID")
        const val HISTORY_LIMIT = 50
        const val FAMILY_HISTORY_LIMIT = 200
        const val LAST_7_INCLUSIVE_OFFSET = 6L
        const val ERR_LOAD_FAILED = "Gagal memuat riwayat transaksi"
        const val ERR_INVALID_RANGE = "Tanggal mulai tidak boleh setelah tanggal akhir."
        const val ERR_NOT_OWNER = "Hanya penulis yang bisa mengubah transaksi ini"
        const val ERR_DELETE_FAILED = "Gagal menghapus transaksi"

        fun readHistoryScope(savedStateHandle: SavedStateHandle): HistoryScope =
            when {
                readWalletId(savedStateHandle).isNotBlank() -> HistoryScope.Wallet
                readFlag(savedStateHandle, ARG_FAMILY_ONLY) -> HistoryScope.Family
                readFlag(savedStateHandle, ARG_PERSONAL_ONLY) -> HistoryScope.Personal
                else -> HistoryScope.All
            }

        fun readWalletId(handle: SavedStateHandle): String =
            handle.get<String>(ARG_WALLET_ID)?.trim().orEmpty()

        fun readFlag(savedStateHandle: SavedStateHandle, key: String): Boolean =
            when (val value = savedStateHandle.get<Any>(key)) {
                is Boolean -> value
                is String -> value.toBoolean()
                else -> false
            }

        fun readPeriod(handle: SavedStateHandle): HistoryPeriod {
            val preset = readPreset(handle) ?: HistoryPeriodPreset.CurrentMonth
            val from = readEpochDay(handle, KEY_CUSTOM_FROM)?.let { LocalDate.ofEpochDay(it) }
            val to = readEpochDay(handle, KEY_CUSTOM_TO)?.let { LocalDate.ofEpochDay(it) }
            return if (preset == HistoryPeriodPreset.Custom) {
                if (from != null && to != null && !from.isAfter(to)) {
                    HistoryPeriod(preset, from, to)
                } else {
                    HistoryPeriod()
                }
            } else {
                HistoryPeriod(preset = preset)
            }
        }

        fun readPreset(handle: SavedStateHandle): HistoryPeriodPreset? {
            val raw = handle.get<String>(KEY_PERIOD_PRESET) ?: return null
            return try {
                HistoryPeriodPreset.valueOf(raw)
            } catch (_: IllegalArgumentException) {
                null
            }
        }

        fun readEpochDay(handle: SavedStateHandle, key: String): Long? =
            when (val value = handle.get<Any>(key)) {
                is Long -> value
                is Int -> value.toLong()
                is String -> value.toLongOrNull()
                else -> null
            }

        fun readAuthor(handle: SavedStateHandle): String? =
            handle.get<String>(KEY_AUTHOR_USER_ID)?.trim()?.takeIf { it.isNotBlank() }

        fun readCategory(handle: SavedStateHandle): String? =
            handle.get<String>(KEY_CATEGORY_KEY)?.trim()?.takeIf { it.isNotBlank() }

        fun buildAuthorOptions(
            scope: HistoryScope,
            family: FamilyGroup?,
            currentUid: String?,
            wallet: Wallet? = null,
        ): List<HistoryAuthorOption> {
            val allowAuthorFilter =
                when (scope) {
                    HistoryScope.Personal -> false
                    HistoryScope.Wallet -> wallet?.type == WalletType.FAMILY
                    HistoryScope.All,
                    HistoryScope.Family,
                    -> true
                }
            if (!allowAuthorFilter || family == null) return emptyList()
            val otherIds =
                family.memberIds
                    .distinct()
                    .filter { it.isNotBlank() && it != currentUid }
            if (otherIds.isEmpty()) return emptyList()
            val others =
                otherIds
                    .map { id ->
                        HistoryAuthorOption(
                            userId = id,
                            label = family.memberNames[id]?.takeIf { it.isNotBlank() }
                                ?: AUTHOR_LABEL_FALLBACK,
                        )
                    }
                    .sortedBy { it.label.lowercase(AUTHOR_LABEL_LOCALE) }
            return buildList {
                add(HistoryAuthorOption(userId = null, label = AUTHOR_LABEL_ALL))
                currentUid?.takeIf { it.isNotBlank() }?.let { uid ->
                    add(HistoryAuthorOption(userId = uid, label = AUTHOR_LABEL_ME))
                }
                addAll(others)
            }
        }

        fun effectiveAuthorId(
            selected: String?,
            options: List<HistoryAuthorOption>,
        ): String? {
            if (options.isEmpty() || selected.isNullOrBlank()) return null
            return selected.takeIf { id -> options.any { it.userId == id } }
        }

        fun buildCategoryOptions(
            scope: HistoryScope,
            categories: List<Category>,
            summary: WalletSummary,
            wallet: Wallet?,
            familyId: String?,
            scopedWalletId: String,
        ): List<HistoryCategoryOption> {
            val scoped = scopedCategories(scope, categories, summary, wallet, familyId, scopedWalletId)
            if (scoped.isEmpty()) return emptyList()
            val grouped = linkedMapOf<String, MutableCategoryGroup>()
            scoped.forEach { category ->
                val key = categoryFilterKey(category)
                val existing = grouped[key]
                if (existing == null) {
                    grouped[key] =
                        MutableCategoryGroup(
                            key = key,
                            label = category.name,
                            defaultKey = categoryDefaultKey(category),
                            ids = mutableListOf(category.id),
                        )
                } else {
                    existing.ids.add(category.id)
                    if (existing.label.isBlank() && category.name.isNotBlank()) {
                        existing.label = category.name
                    }
                }
            }
            val defaults =
                DefaultCategories.templates.mapNotNull { template ->
                    grouped["$CATEGORY_KEY_DEFAULT_PREFIX${template.key}"]?.toOption()
                }
            val customs =
                grouped.values
                    .filter { it.defaultKey == null }
                    .map { it.toOption() }
                    .sortedBy { it.label.lowercase(AUTHOR_LABEL_LOCALE) }
            return buildList {
                add(HistoryCategoryOption(key = null, label = CATEGORY_LABEL_ALL))
                addAll(defaults)
                addAll(customs)
            }
        }

        fun effectiveCategoryKey(
            selected: String?,
            options: List<HistoryCategoryOption>,
        ): String? {
            if (options.isEmpty() || selected.isNullOrBlank()) return null
            return selected.takeIf { key -> options.any { it.key == key } }
        }

        private fun scopedCategories(
            scope: HistoryScope,
            categories: List<Category>,
            summary: WalletSummary,
            wallet: Wallet?,
            familyId: String?,
            scopedWalletId: String,
        ): List<Category> =
            when (scope) {
                HistoryScope.Personal -> {
                    val walletId = summary.personalWallet?.id
                    if (walletId.isNullOrBlank()) {
                        emptyList()
                    } else {
                        categories.filter { it.walletId == walletId }
                    }
                }
                HistoryScope.Wallet -> {
                    val walletId = wallet?.id?.takeIf { it.isNotBlank() } ?: scopedWalletId
                    if (walletId.isBlank()) {
                        emptyList()
                    } else {
                        categories.filter { it.walletId == walletId }
                    }
                }
                HistoryScope.Family -> {
                    val familyWalletIds =
                        (summary.familyWallets.map { it.id } + summary.archivedFamilyWalletIds)
                            .toSet()
                    categories.filter { category ->
                        (!familyId.isNullOrBlank() && category.familyId == familyId) ||
                            category.walletId in familyWalletIds
                    }
                }
                HistoryScope.All -> categories
            }

        private fun categoryDefaultKey(category: Category): String? =
            category.defaultKey?.takeIf { it.isNotBlank() }
                ?: DefaultCategories.keyOf(category.id)

        private fun categoryFilterKey(category: Category): String {
            val defaultKey = categoryDefaultKey(category)
            if (defaultKey != null) return "$CATEGORY_KEY_DEFAULT_PREFIX$defaultKey"
            val name = category.name.trim().lowercase(AUTHOR_LABEL_LOCALE)
            return "$CATEGORY_KEY_CUSTOM_PREFIX${category.type.value}:$name"
        }
    }

    private data class MutableCategoryGroup(
        val key: String,
        var label: String,
        val defaultKey: String?,
        val ids: MutableList<String>,
    ) {
        fun toOption(): HistoryCategoryOption =
            HistoryCategoryOption(
                key = key,
                label = label,
                categoryIds = ids.distinct(),
            )
    }
}
