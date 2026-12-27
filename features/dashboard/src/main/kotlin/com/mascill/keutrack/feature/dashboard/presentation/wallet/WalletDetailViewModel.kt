package com.mascill.keutrack.feature.dashboard.presentation.wallet

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mascill.keutrack.core.common.utils.CommonDispatcher
import com.mascill.keutrack.core.designsystem.format.CurrencyFormat
import com.mascill.keutrack.core.domain.model.Category
import com.mascill.keutrack.core.domain.model.FamilyGroup
import com.mascill.keutrack.core.domain.model.User
import com.mascill.keutrack.core.domain.model.Wallet
import com.mascill.keutrack.core.domain.model.WalletType
import com.mascill.keutrack.core.domain.repository.FamilyRepository
import com.mascill.keutrack.core.domain.repository.UserRepository
import com.mascill.keutrack.core.domain.repository.WalletRepository
import com.mascill.keutrack.core.domain.usecase.ArchiveFamilyWalletUseCase
import com.mascill.keutrack.core.domain.usecase.CategoryAccess
import com.mascill.keutrack.core.domain.usecase.GetCategoriesUseCase
import com.mascill.keutrack.core.domain.usecase.RenameFamilyWalletUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

@HiltViewModel
class WalletDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    userRepository: UserRepository,
    familyRepository: FamilyRepository,
    walletRepository: WalletRepository,
    getCategories: GetCategoriesUseCase,
    private val renameFamilyWallet: RenameFamilyWalletUseCase,
    private val archiveFamilyWallet: ArchiveFamilyWalletUseCase,
    private val dispatcher: CommonDispatcher,
) : ViewModel() {

    private val walletId: String = readWalletId(savedStateHandle)
    private val editor = MutableStateFlow(EditorState())

    private val categories =
        if (walletId.isBlank()) {
            flowOf(emptyList())
        } else {
            getCategories(GetCategoriesUseCase.Params(walletId = walletId))
        }

    val uiState: StateFlow<WalletDetailUIState> =
        combine(
            walletRepository.observeWalletById(walletId),
            userRepository.getCurrentUser(),
            familyRepository.observeCurrentFamily(),
            categories,
            editor,
        ) { wallet, user, family, walletCategories, editorState ->
            toUiState(wallet, user, family, walletCategories, editorState)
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
                renameError = null,
            )
        }
    }

    fun onRenameInputChanged(value: String) {
        editor.update { it.copy(renameInput = value, renameError = null) }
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
                renameFamilyWallet(walletId, editor.value.renameInput)
                    .onSuccess {
                        editor.update { EditorState() }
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

    fun dismissError() {
        editor.update { it.copy(errorMessage = null) }
    }

    private fun toUiState(
        wallet: Wallet?,
        user: User?,
        family: FamilyGroup?,
        walletCategories: List<Category>,
        editorState: EditorState,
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
        return WalletDetailUIState(
            isLoading = false,
            errorMessage = editorState.errorMessage,
            walletId = wallet.id,
            name = wallet.name,
            balanceLabel = CurrencyFormat.formatIdr(wallet.balance),
            typeLabel = if (isFamily) LABEL_FAMILY else LABEL_PERSONAL,
            subtitle = subtitleFor(wallet, family),
            isFamilyWallet = isFamily,
            isArchived = wallet.isArchived,
            canManage = canManage,
            categories = walletCategories.toCategoryItems(),
            canManageCategories = CategoryAccess.canManage(user, wallet),
            showRenameDialog = editorState.showRenameDialog,
            showArchiveDialog = editorState.showArchiveDialog,
            renameInput = editorState.renameInput,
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

    private data class EditorState(
        val showRenameDialog: Boolean = false,
        val showArchiveDialog: Boolean = false,
        val renameInput: String = "",
        val renameError: String? = null,
        val isSaving: Boolean = false,
        val errorMessage: String? = null,
        val navigateBack: Boolean = false,
    )

    companion object {
        const val ARG_WALLET_ID = "walletId"
        private const val LABEL_FAMILY = "Family"
        private const val LABEL_PERSONAL = "Personal"
        private const val ERR_NOT_FOUND = "Wallet tidak ditemukan"
        private const val ERR_RENAME = "Gagal mengubah nama wallet"
        private const val ERR_ARCHIVE = "Gagal mengarsipkan wallet"

        fun readWalletId(handle: SavedStateHandle): String =
            when (val value = handle.get<Any>(ARG_WALLET_ID)) {
                is String -> value
                else -> ""
            }
    }
}
