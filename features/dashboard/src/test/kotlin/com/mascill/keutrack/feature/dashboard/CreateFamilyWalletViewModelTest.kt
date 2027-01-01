package com.mascill.keutrack.feature.dashboard

import com.google.common.truth.Truth.assertThat
import com.mascill.keutrack.core.domain.usecase.CreateFamilyWalletUseCase
import com.mascill.keutrack.core.testing.MainDispatcherRule
import com.mascill.keutrack.core.testing.testCommonDispatcher
import com.mascill.keutrack.feature.dashboard.presentation.wallet.CreateFamilyWalletViewModel
import io.mockk.mockk
import org.junit.Rule
import org.junit.Test

class CreateFamilyWalletViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val createFamilyWallet = mockk<CreateFamilyWalletUseCase>()

    @Test
    fun `name input is capped at max wallet name length`() {
        val vm =
            CreateFamilyWalletViewModel(
                createFamilyWallet = createFamilyWallet,
                dispatcher = testCommonDispatcher(mainDispatcherRule.testDispatcher),
            )

        vm.onNameChanged("A".repeat(CreateFamilyWalletUseCase.MAX_NAME_LENGTH + 8))

        assertThat(vm.uiState.value.nameInput)
            .isEqualTo("A".repeat(CreateFamilyWalletUseCase.MAX_NAME_LENGTH))
    }

    @Test
    fun `storage location input is capped at max length`() {
        val vm =
            CreateFamilyWalletViewModel(
                createFamilyWallet = createFamilyWallet,
                dispatcher = testCommonDispatcher(mainDispatcherRule.testDispatcher),
            )

        vm.onStorageLocationChanged(
            "B".repeat(CreateFamilyWalletUseCase.MAX_STORAGE_LOCATION_LENGTH + 8),
        )

        assertThat(vm.uiState.value.storageLocationInput)
            .isEqualTo("B".repeat(CreateFamilyWalletUseCase.MAX_STORAGE_LOCATION_LENGTH))
    }
}
