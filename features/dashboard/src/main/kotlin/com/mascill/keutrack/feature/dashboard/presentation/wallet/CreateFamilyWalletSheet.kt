package com.mascill.keutrack.feature.dashboard.presentation.wallet

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mascill.keutrack.core.designsystem.component.KeuTrackButton
import com.mascill.keutrack.core.designsystem.component.KeuTrackModalBottomSheet
import com.mascill.keutrack.core.designsystem.component.KeuTrackTextField
import com.mascill.keutrack.core.designsystem.theme.KeuTrackTheme
import com.mascill.keutrack.core.domain.usecase.CreateFamilyWalletUseCase

private const val CREATE_SHEET_TITLE = "Tambah wallet keluarga"
private const val CREATE_SHEET_PLACEHOLDER = "Liburan"
private const val CREATE_SHEET_LOCATION_PLACEHOLDER = "BCA, GoPay, atau tunai"
private const val CREATE_SHEET_HELPER =
    "Langsung terlihat semua anggota."
private const val CREATE_SHEET_LOCATION_HELPER = "Lokasi penyimpanan, opsional."
private const val CREATE_SHEET_SAVE = "Simpan wallet"
private const val CREATE_SHEET_PH = 20
private const val CREATE_SHEET_PB = 16
private const val CREATE_SHEET_SPACING = 16

@Composable
fun CreateFamilyWalletSheet(
    uiState: CreateFamilyWalletUIState,
    onNameChanged: (String) -> Unit,
    onStorageLocationChanged: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    KeuTrackModalBottomSheet(
        onDismissRequest = {
            if (!uiState.isSaving) onDismiss()
        },
    ) {
        CreateFamilyWalletSheetContent(
            uiState = uiState,
            onNameChanged = onNameChanged,
            onStorageLocationChanged = onStorageLocationChanged,
            onSave = onSave,
        )
    }
}

@Composable
fun CreateFamilyWalletSheetContent(
    uiState: CreateFamilyWalletUIState,
    onNameChanged: (String) -> Unit,
    onStorageLocationChanged: (String) -> Unit,
    onSave: () -> Unit,
) {
    val typography = KeuTrackTheme.typography
    val textColors = KeuTrackTheme.textColors
    val semantic = KeuTrackTheme.semanticColors
    val canSave = !uiState.isSaving && uiState.nameInput.trim().length >= 2

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = CREATE_SHEET_PH.dp)
                .padding(bottom = CREATE_SHEET_PB.dp)
                .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(CREATE_SHEET_SPACING.dp),
    ) {
        Text(
            text = CREATE_SHEET_TITLE,
            style = typography.headingBold20,
            color = textColors.title,
        )
        KeuTrackTextField(
            value = uiState.nameInput,
            onValueChange = onNameChanged,
            placeholder = CREATE_SHEET_PLACEHOLDER,
            isError = uiState.errorMessage != null,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = CREATE_SHEET_HELPER,
                style = typography.bodyRegular14,
                color = semantic.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${uiState.nameInput.length}/${CreateFamilyWalletUseCase.MAX_NAME_LENGTH}",
                style = typography.bodyRegular12,
                color = semantic.onSurfaceVariant,
            )
        }
        KeuTrackTextField(
            value = uiState.storageLocationInput,
            onValueChange = onStorageLocationChanged,
            placeholder = CREATE_SHEET_LOCATION_PLACEHOLDER,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = CREATE_SHEET_LOCATION_HELPER,
                style = typography.bodyRegular14,
                color = semantic.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text =
                    "${uiState.storageLocationInput.length}/" +
                        CreateFamilyWalletUseCase.MAX_STORAGE_LOCATION_LENGTH,
                style = typography.bodyRegular12,
                color = semantic.onSurfaceVariant,
            )
        }
        uiState.errorMessage?.let { message ->
            Text(
                text = message,
                style = typography.bodyRegular12,
                color = semantic.error,
            )
        }
        KeuTrackButton(
            text = CREATE_SHEET_SAVE,
            onClick = onSave,
            enabled = canSave,
            isLoading = uiState.isSaving,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Preview(showBackground = true, name = "Create family wallet sheet")
@Composable
private fun CreateFamilyWalletSheetPreview() {
    KeuTrackTheme(darkTheme = false) {
        CreateFamilyWalletSheetContent(
            uiState =
                CreateFamilyWalletUIState(
                    nameInput = "Liburan",
                    storageLocationInput = "BCA",
                ),
            onNameChanged = {},
            onStorageLocationChanged = {},
            onSave = {},
        )
    }
}

@Preview(
    name = "Create family wallet sheet — Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun CreateFamilyWalletSheetDarkPreview() {
    KeuTrackTheme(darkTheme = true) {
        CreateFamilyWalletSheetContent(
            uiState = CreateFamilyWalletUIState(),
            onNameChanged = {},
            onStorageLocationChanged = {},
            onSave = {},
        )
    }
}
