package com.mascill.keutrack.feature.dashboard.presentation.wallet

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mascill.keutrack.core.common.utils.CommonDispatcher
import com.mascill.keutrack.core.domain.model.CategoryColors
import com.mascill.keutrack.core.domain.model.CategoryIcons
import com.mascill.keutrack.core.domain.model.CategoryType
import com.mascill.keutrack.core.domain.repository.UserRepository
import com.mascill.keutrack.core.domain.repository.WalletRepository
import com.mascill.keutrack.core.domain.usecase.ArchiveCategoryUseCase
import com.mascill.keutrack.core.domain.usecase.CategoryAccess
import com.mascill.keutrack.core.domain.usecase.CreateCategoryUseCase
import com.mascill.keutrack.core.domain.usecase.GetCategoriesUseCase
import com.mascill.keutrack.core.domain.usecase.RenameCategoryUseCase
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

@HiltViewModel
class ManageCategoriesViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    userRepository: UserRepository,
    walletRepository: WalletRepository,
    getCategories: GetCategoriesUseCase,
    private val createCategory: CreateCategoryUseCase,
    private val renameCategory: RenameCategoryUseCase,
    private val archiveCategory: ArchiveCategoryUseCase,
    private val dispatcher: CommonDispatcher,
) : ViewModel() {

    private val walletId: String = WalletDetailViewModel.readWalletId(savedStateHandle)
    private val editor = MutableStateFlow<CategoryEditorUi?>(null)

    private val categories =
        if (walletId.isBlank()) {
            flowOf(emptyList())
        } else {
            getCategories(GetCategoriesUseCase.Params(walletId = walletId))
        }

    val uiState: StateFlow<ManageCategoriesUIState> =
        combine(
            walletRepository.observeWalletById(walletId),
            userRepository.getCurrentUser(),
            categories,
            editor,
        ) { wallet, user, walletCategories, editorState ->
            ManageCategoriesUIState(
                isLoading = false,
                walletName = wallet?.name.orEmpty(),
                categories = walletCategories.toCategoryItems(),
                canManage = wallet != null && CategoryAccess.canManage(user, wallet),
                editor = editorState,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ManageCategoriesUIState(),
        )

    fun onAddClick() {
        if (!uiState.value.canManage) return
        editor.value = CategoryEditorUi()
    }

    fun onCategoryClick(categoryId: String) {
        val state = uiState.value
        if (!state.canManage) return
        val category = state.categories.firstOrNull { it.id == categoryId } ?: return
        editor.value =
            CategoryEditorUi(
                categoryId = category.id,
                name = category.name,
                type = category.type,
                icon = CategoryIcons.normalize(category.iconKey),
                color = CategoryColors.normalize(category.colorHex),
                canArchive = category.canArchive,
            )
    }

    fun onNameChanged(name: String) {
        editor.update { it?.copy(name = name, errorMessage = null) }
    }

    fun onTypeChanged(type: CategoryType) {
        editor.update { it?.copy(type = type, errorMessage = null) }
    }

    fun onIconChanged(icon: String) {
        editor.update { it?.copy(icon = CategoryIcons.normalize(icon), errorMessage = null) }
    }

    fun onColorChanged(color: String) {
        editor.update { it?.copy(color = CategoryColors.normalize(color), errorMessage = null) }
    }

    fun onDismissEditor() {
        if (editor.value?.isSaving == true) return
        editor.value = null
    }

    fun onArchiveClick() {
        editor.update { if (it?.canArchive == true) it.copy(showArchiveConfirm = true) else it }
    }

    fun onDismissArchive() {
        editor.update { it?.copy(showArchiveConfirm = false) }
    }

    fun onSave() {
        submit { current ->
            val id = current.categoryId
            if (id == null) {
                createCategory(walletId, current.name, current.type, current.icon, current.color)
            } else {
                renameCategory(id, current.name, current.icon, current.color, current.type)
            }
        }
    }

    fun onConfirmArchive() {
        submit { current -> archiveCategory(checkNotNull(current.categoryId)) }
    }

    /** Use cases already turn failures into [Result] and rethrow cancellation. */
    private fun submit(action: suspend (CategoryEditorUi) -> Result<*>) {
        val current = editor.value ?: return
        if (current.isSaving) return
        editor.value = current.copy(isSaving = true, showArchiveConfirm = false, errorMessage = null)
        viewModelScope.launch(dispatcher.io) {
            action(current)
                .onSuccess { editor.value = null }
                .onFailure { error ->
                    editor.update {
                        it?.copy(isSaving = false, errorMessage = error.message ?: ERR_SAVE)
                    }
                }
        }
    }

    private companion object {
        const val ERR_SAVE = "Gagal menyimpan kategori"
    }
}
