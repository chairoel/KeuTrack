package com.mascill.keutrack.feature.dashboard.presentation.wallet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun CreateFamilyWalletRouting(
    onBack: () -> Unit,
    viewModel: CreateFamilyWalletViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.created) {
        if (uiState.created) {
            viewModel.onCreatedConsumed()
            onBack()
        }
    }

    CreateFamilyWalletSheet(
        uiState = uiState,
        onNameChanged = viewModel::onNameChanged,
        onStorageLocationChanged = viewModel::onStorageLocationChanged,
        onSave = viewModel::onSave,
        onDismiss = onBack,
    )
}
