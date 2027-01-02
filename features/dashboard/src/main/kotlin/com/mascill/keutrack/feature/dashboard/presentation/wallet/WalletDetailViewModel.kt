package com.mascill.keutrack.feature.dashboard.presentation.wallet

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mascill.keutrack.core.common.utils.CommonDispatcher
import com.mascill.keutrack.core.common.utils.PeriodBounds
import com.mascill.keutrack.core.common.utils.PeriodLabels
import com.mascill.keutrack.core.designsystem.format.CurrencyFormat
import com.mascill.keutrack.core.designsystem.format.MAX_AMOUNT_RUPIAH
import com.mascill.keutrack.core.domain.model.Budget
import com.mascill.keutrack.core.domain.model.Category
import com.mascill.keutrack.core.domain.model.FamilyGroup
import com.mascill.keutrack.core.domain.model.FamilyRole
import com.mascill.keutrack.core.domain.model.PeriodPreferences
import com.mascill.keutrack.core.domain.model.Transaction
import com.mascill.keutrack.core.domain.model.TransactionType
import com.mascill.keutrack.core.domain.model.User
import com.mascill.keutrack.core.domain.model.Wallet
import com.mascill.keutrack.core.domain.model.WalletType
import com.mascill.keutrack.core.domain.repository.FamilyRepository
import com.mascill.keutrack.core.domain.repository.UserRepository
import com.mascill.keutrack.core.domain.repository.WalletRepository
import com.mascill.keutrack.core.domain.usecase.ArchiveFamilyWalletUseCase
import com.mascill.keutrack.core.domain.usecase.CategoryAccess
import com.mascill.keutrack.core.domain.usecase.DeleteWalletBudgetUseCase
import com.mascill.keutrack.core.domain.usecase.GetBudgetProgressUseCase
import com.mascill.keutrack.core.domain.usecase.GetCategoriesUseCase
import com.mascill.keutrack.core.domain.usecase.GetTransactionsUseCase
import com.mascill.keutrack.core.domain.usecase.ObservePeriodPreferencesUseCase
import com.mascill.keutrack.core.domain.usecase.RenameFamilyWalletUseCase
import com.mascill.keutrack.core.domain.usecase.UpsertWalletBudgetUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.min

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class WalletDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    userRepository: UserRepository,
    familyRepository: FamilyRepository,
    walletRepository: WalletRepository,
    getCategories: GetCategoriesUseCase,
    getBudgetProgress: GetBudgetProgressUseCase,
    getTransactions: GetTransactionsUseCase,
    observePeriodPreferences: ObservePeriodPreferencesUseCase,
    private val renameFamilyWallet: RenameFamilyWalletUseCase,
    private val archiveFamilyWallet: ArchiveFamilyWalletUseCase,
    private val upsertWalletBudget: UpsertWalletBudgetUseCase,
    private val deleteWalletBudget: DeleteWalletBudgetUseCase,
    private val dispatcher: CommonDispatcher,
) : ViewModel() {

    private val walletId: String = readWalletId(savedStateHandle)
    private val editor = MutableStateFlow(EditorState())

    @Volatile
    private var latestBudgets: List<Budget> = emptyList()

    @Volatile
    private var latestPeriod = PeriodBounds.containing(
        LocalDate.now(),
        PeriodPreferences.DEFAULT_CYCLE_START_DAY,
    )

    private val categories =
        if (walletId.isBlank()) {
            flowOf(emptyList())
        } else {
            getCategories(GetCategoriesUseCase.Params(walletId = walletId))
        }

    private val periodFlow = observePeriodPreferences()

    private val budgetsFlow =
        periodFlow.flatMapLatest { prefs ->
            val period = PeriodBounds.containing(LocalDate.now(), prefs.cycleStartDay)
            getBudgetProgress(period.periodKey)
        }

    private val transactionsFlow =
        periodFlow.flatMapLatest { prefs ->
            if (walletId.isBlank()) {
                flowOf(emptyList())
            } else {
                val period = PeriodBounds.containing(LocalDate.now(), prefs.cycleStartDay)
                val range = period.toInstantRange()
                getTransactions(
                    GetTransactionsUseCase.Params(
                        walletId = walletId,
                        type = TransactionType.EXPENSE,
                        startDate = range.start,
                        endDate = range.endInclusive,
                        limit = TX_LIMIT,
                    ),
                )
            }
        }

    val uiState: StateFlow<WalletDetailUIState> =
        combine(
            combine(
                walletRepository.observeWalletById(walletId),
                userRepository.getCurrentUser(),
                familyRepository.observeCurrentFamily(),
                categories,
                editor,
            ) { wallet, user, family, walletCategories, editorState ->
                DetailCore(wallet, user, family, walletCategories, editorState)
            },
            combine(budgetsFlow, transactionsFlow, periodFlow) { budgets, transactions, prefs ->
                Triple(budgets, transactions, prefs)
            },
        ) { core, extra ->
            latestBudgets = extra.first.filter { it.walletId == walletId }
            latestPeriod = PeriodBounds.containing(LocalDate.now(), extra.third.cycleStartDay)
            toUiState(
                wallet = core.wallet,
                user = core.user,
                family = core.family,
                walletCategories = core.categories,
                editorState = core.editor,
                budgets = extra.first,
                transactions = extra.second,
                cycleStartDay = extra.third.cycleStartDay,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WalletDetailUIState(walletId = walletId),
        )

    fun onRenameClick() {
        val state = uiState.value
        if (!state.canManage || state.isArchived) return
        editor.update {
            it.copy(
                showRenameDialog = true,
                renameInput = state.name,
                storageLocationInput =
                    state.storageLocation.take(
                        RenameFamilyWalletUseCase.MAX_STORAGE_LOCATION_LENGTH,
                    ),
                renameError = null,
            )
        }
    }

    fun onRenameInputChanged(value: String) {
        editor.update {
            it.copy(
                renameInput = value.take(RenameFamilyWalletUseCase.MAX_NAME_LENGTH),
                renameError = null,
            )
        }
    }

    fun onStorageLocationInputChanged(value: String) {
        editor.update {
            it.copy(
                storageLocationInput =
                    value.take(RenameFamilyWalletUseCase.MAX_STORAGE_LOCATION_LENGTH),
                renameError = null,
            )
        }
    }

    fun onDismissRename() {
        if (editor.value.isSaving) return
        editor.update { it.copy(showRenameDialog = false, renameError = null) }
    }

    fun onConfirmRename() {
        if (editor.value.isSaving) return
        viewModelScope.launch(dispatcher.io) {
            editor.update { it.copy(isSaving = true, renameError = null) }
            try {
                renameFamilyWallet(
                    walletId = walletId,
                    name = editor.value.renameInput,
                    storageLocation = editor.value.storageLocationInput,
                )
                    .onSuccess {
                        editor.update {
                            it.copy(
                                showRenameDialog = false,
                                renameInput = "",
                                storageLocationInput = "",
                                renameError = null,
                            )
                        }
                    }
                    .onFailure { e ->
                        editor.update {
                            it.copy(renameError = e.message ?: ERR_RENAME)
                        }
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                editor.update { it.copy(renameError = e.message ?: ERR_RENAME) }
            } finally {
                editor.update { it.copy(isSaving = false) }
            }
        }
    }

    fun onArchiveClick() {
        val state = uiState.value
        if (!state.canManage || state.isArchived) return
        editor.update { it.copy(showArchiveDialog = true) }
    }

    fun onDismissArchive() {
        if (editor.value.isSaving) return
        editor.update { it.copy(showArchiveDialog = false) }
    }

    fun onConfirmArchive() {
        if (editor.value.isSaving) return
        viewModelScope.launch(dispatcher.io) {
            editor.update { it.copy(isSaving = true, errorMessage = null) }
            try {
                archiveFamilyWallet(walletId)
                    .onSuccess {
                        editor.update { it.copy(showArchiveDialog = false, navigateBack = true) }
                    }
                    .onFailure { e ->
                        editor.update {
                            it.copy(
                                showArchiveDialog = false,
                                errorMessage = e.message ?: ERR_ARCHIVE,
                            )
                        }
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                editor.update {
                    it.copy(
                        showArchiveDialog = false,
                        errorMessage = e.message ?: ERR_ARCHIVE,
                    )
                }
            } finally {
                editor.update { it.copy(isSaving = false) }
            }
        }
    }

    fun onNavigateBackConsumed() {
        editor.update { it.copy(navigateBack = false) }
    }

    fun onAdjustWalletBudgetClick() {
        if (!uiState.value.canEditWalletBudgets) return
        editor.update {
            it.copy(
                budgetSheet = WalletBudgetSheetState(),
                errorMessage = null,
            )
        }
    }

    fun onWalletBudgetRowClick(categoryId: String) {
        if (!uiState.value.canEditWalletBudgets || categoryId.isBlank()) return
        val existing = existingBudget(categoryId)
        editor.update {
            it.copy(
                budgetSheet =
                    WalletBudgetSheetState(
                        categoryId = categoryId,
                        categoryLocked = true,
                        limitInput = existing?.limit?.toString().orEmpty(),
                        existingBudgetId = existing?.id,
                    ),
            )
        }
    }

    fun onBudgetCategorySelected(categoryId: String) {
        if (categoryId.isBlank()) return
        val existing = existingBudget(categoryId)
        editor.update { state ->
            val sheet = state.budgetSheet ?: return@update state
            if (sheet.categoryLocked) return@update state
            state.copy(
                budgetSheet =
                    sheet.copy(
                        categoryId = categoryId,
                        limitInput = existing?.limit?.toString().orEmpty(),
                        existingBudgetId = existing?.id,
                        errorMessage = null,
                    ),
            )
        }
    }

    fun onBudgetLimitChanged(raw: String) {
        val digits = raw.filter { it.isDigit() }
        val limitInput =
            if (digits.isEmpty()) {
                ""
            } else {
                val amount = digits.take(MAX_AMOUNT_DIGITS).toLongOrNull() ?: return
                min(amount, MAX_AMOUNT_RUPIAH).toString()
            }
        editor.update { state ->
            val sheet = state.budgetSheet ?: return@update state
            state.copy(budgetSheet = sheet.copy(limitInput = limitInput, errorMessage = null))
        }
    }

    fun onSaveWalletBudget() {
        val sheet = editor.value.budgetSheet ?: return
        if (editor.value.isBudgetSaving) return
        val categoryId = sheet.categoryId
        val limit = sheet.limitInput.toLongOrNull() ?: 0L
        if (categoryId.isNullOrBlank()) {
            setSheetError("Kategori wajib dipilih")
            return
        }
        if (limit <= 0L) {
            setSheetError("Limit harus lebih dari 0")
            return
        }
        viewModelScope.launch(dispatcher.io) {
            editor.update { it.copy(isBudgetSaving = true) }
            try {
                val period = latestPeriod
                val range = period.toInstantRange()
                upsertWalletBudget(
                    UpsertWalletBudgetUseCase.Params(
                        walletId = walletId,
                        categoryId = categoryId,
                        limit = limit,
                        month = period.periodKey,
                        periodStart = range.start,
                        periodEnd = range.endInclusive,
                    ),
                ).onSuccess {
                    editor.update { it.copy(budgetSheet = null) }
                }.onFailure { e ->
                    setSheetError(e.message ?: ERR_BUDGET)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                setSheetError(e.message ?: ERR_BUDGET)
            } finally {
                editor.update { it.copy(isBudgetSaving = false) }
            }
        }
    }

    fun onDeleteWalletBudget() {
        val budgetId = editor.value.budgetSheet?.existingBudgetId ?: return
        if (editor.value.isBudgetSaving) return
        viewModelScope.launch(dispatcher.io) {
            editor.update { it.copy(isBudgetSaving = true) }
            try {
                deleteWalletBudget(budgetId)
                    .onSuccess {
                        editor.update { it.copy(budgetSheet = null) }
                    }
                    .onFailure { e ->
                        setSheetError(e.message ?: ERR_BUDGET_DELETE)
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                setSheetError(e.message ?: ERR_BUDGET_DELETE)
            } finally {
                editor.update { it.copy(isBudgetSaving = false) }
            }
        }
    }

    fun onDismissBudgetSheet() {
        if (editor.value.isBudgetSaving) return
        editor.update { it.copy(budgetSheet = null) }
    }

    fun dismissError() {
        editor.update { it.copy(errorMessage = null) }
    }

    private fun existingBudget(categoryId: String): Budget? =
        latestBudgets.firstOrNull {
            it.categoryId == categoryId && it.month == latestPeriod.periodKey
        }

    private fun setSheetError(message: String) {
        editor.update { state ->
            val sheet = state.budgetSheet ?: return@update state
            state.copy(budgetSheet = sheet.copy(errorMessage = message))
        }
    }

    private fun toUiState(
        wallet: Wallet?,
        user: User?,
        family: FamilyGroup?,
        walletCategories: List<Category>,
        editorState: EditorState,
        budgets: List<Budget>,
        transactions: List<Transaction>,
        cycleStartDay: Int,
    ): WalletDetailUIState {
        if (walletId.isBlank() || wallet == null) {
            return WalletDetailUIState(
                isLoading = false,
                errorMessage = editorState.errorMessage ?: ERR_NOT_FOUND,
                walletId = walletId,
                navigateBack = editorState.navigateBack,
            )
        }
        val isFamily = wallet.type == WalletType.FAMILY
        val canManage =
            isFamily &&
                !wallet.isArchived &&
                canManageWallet(user, family, wallet)
        val period = PeriodBounds.containing(LocalDate.now(), cycleStartDay)
        val canEditWalletBudgets =
            !wallet.isArchived &&
                if (isFamily) {
                    FamilyRole.fromValue(user?.familyRole.orEmpty()) == FamilyRole.OWNER
                } else {
                    wallet.ownerId == user?.uid
                }
        return WalletDetailUIState(
            isLoading = false,
            errorMessage = editorState.errorMessage,
            walletId = wallet.id,
            name = wallet.name,
            storageLocation = wallet.storageLocation.orEmpty(),
            balanceLabel = CurrencyFormat.formatIdr(wallet.balance),
            typeLabel = if (isFamily) LABEL_FAMILY else LABEL_PERSONAL,
            subtitle = subtitleFor(wallet, family),
            isFamilyWallet = isFamily,
            isArchived = wallet.isArchived,
            canManage = canManage,
            canManageCategories = CategoryAccess.canManage(user, wallet),
            budgetRows =
                WalletBudgetUiMapper.toRows(
                    walletId = wallet.id,
                    categories = walletCategories,
                    budgets = budgets.filter { it.month == period.periodKey },
                    transactions = transactions,
                ),
            budgetCategories = WalletBudgetUiMapper.expenseOptions(walletCategories),
            canEditWalletBudgets = canEditWalletBudgets,
            budgetMonthLabel = PeriodLabels.format(period, cycleStartDay),
            budgetSheet = editorState.budgetSheet,
            isBudgetSaving = editorState.isBudgetSaving,
            showRenameDialog = editorState.showRenameDialog,
            showArchiveDialog = editorState.showArchiveDialog,
            renameInput = editorState.renameInput,
            storageLocationInput = editorState.storageLocationInput,
            renameError = editorState.renameError,
            isSaving = editorState.isSaving,
            navigateBack = editorState.navigateBack,
        )
    }

    private fun canManageWallet(
        user: User?,
        family: FamilyGroup?,
        wallet: Wallet,
    ): Boolean {
        val uid = user?.uid ?: return false
        if (wallet.ownerId == uid) return true
        return family?.ownerId == uid
    }

    private fun subtitleFor(wallet: Wallet, family: FamilyGroup?): String {
        if (wallet.type != WalletType.FAMILY) return LABEL_PERSONAL
        val creator =
            family?.memberNames?.get(wallet.ownerId)?.takeIf { it.isNotBlank() }
        return if (creator != null) {
            "Shared · dibuat $creator"
        } else {
            "Shared"
        }
    }

    private data class DetailCore(
        val wallet: Wallet?,
        val user: User?,
        val family: FamilyGroup?,
        val categories: List<Category>,
        val editor: EditorState,
    )

    private data class EditorState(
        val showRenameDialog: Boolean = false,
        val showArchiveDialog: Boolean = false,
        val renameInput: String = "",
        val storageLocationInput: String = "",
        val renameError: String? = null,
        val isSaving: Boolean = false,
        val errorMessage: String? = null,
        val navigateBack: Boolean = false,
        val budgetSheet: WalletBudgetSheetState? = null,
        val isBudgetSaving: Boolean = false,
    )

    companion object {
        const val ARG_WALLET_ID = "walletId"
        private const val LABEL_FAMILY = "Family"
        private const val LABEL_PERSONAL = "Personal"
        private const val ERR_NOT_FOUND = "Wallet tidak ditemukan"
        private const val ERR_RENAME = "Gagal mengubah wallet"
        private const val ERR_ARCHIVE = "Gagal mengarsipkan wallet"
        private const val ERR_BUDGET = "Gagal menyimpan target wallet"
        private const val ERR_BUDGET_DELETE = "Gagal menghapus target wallet"
        private const val TX_LIMIT = 1_000
        private const val MAX_AMOUNT_DIGITS = 15

        fun readWalletId(handle: SavedStateHandle): String =
            when (val value = handle.get<Any>(ARG_WALLET_ID)) {
                is String -> value
                else -> ""
            }
    }
}
