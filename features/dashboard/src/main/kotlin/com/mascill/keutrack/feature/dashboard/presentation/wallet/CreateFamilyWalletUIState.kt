package com.mascill.keutrack.feature.dashboard.presentation.wallet

data class CreateFamilyWalletUIState(
    val nameInput: String = "",
    val errorMessage: String? = null,
    val isSaving: Boolean = false,
    val created: Boolean = false,
)
