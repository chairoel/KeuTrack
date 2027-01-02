package com.mascill.keutrack.feature.dashboard.presentation.wallet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mascill.keutrack.core.common.utils.CommonDispatcher
import com.mascill.keutrack.core.domain.usecase.CreateFamilyWalletUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

@HiltViewModel
class CreateFamilyWalletViewModel @Inject constructor(
    private val createFamilyWallet: CreateFamilyWalletUseCase,
    private val dispatcher: CommonDispatcher,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateFamilyWalletUIState())
    val uiState: StateFlow<CreateFamilyWalletUIState> = _uiState.asStateFlow()

    fun onNameChanged(value: String) {
        _uiState.update {
            it.copy(
                nameInput = value.take(CreateFamilyWalletUseCase.MAX_NAME_LENGTH),
                errorMessage = null,
            )
        }
    }

    fun onStorageLocationChanged(value: String) {
        _uiState.update {
            it.copy(
                storageLocationInput =
                    value.take(CreateFamilyWalletUseCase.MAX_STORAGE_LOCATION_LENGTH),
                errorMessage = null,
            )
        }
    }

    fun onSave() {
        if (_uiState.value.isSaving) return
        viewModelScope.launch(dispatcher.io) {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            try {
                createFamilyWallet(
                    name = _uiState.value.nameInput,
                    storageLocation = _uiState.value.storageLocationInput,
                )
                    .onSuccess {
                        _uiState.update { it.copy(created = true) }
                    }
                    .onFailure { e ->
                        _uiState.update {
                            it.copy(errorMessage = e.message ?: ERR_SAVE)
                        }
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message ?: ERR_SAVE) }
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    fun onCreatedConsumed() {
        _uiState.update { CreateFamilyWalletUIState() }
    }

    private companion object {
        const val ERR_SAVE = "Gagal menyimpan wallet"
    }
}
