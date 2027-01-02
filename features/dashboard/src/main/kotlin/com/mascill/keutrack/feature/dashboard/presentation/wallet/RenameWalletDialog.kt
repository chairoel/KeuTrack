package com.mascill.keutrack.feature.dashboard.presentation.wallet

import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.AlertDialog
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mascill.keutrack.core.designsystem.component.KeuTrackTextField
import com.mascill.keutrack.core.designsystem.theme.KeuTrackTheme
import com.mascill.keutrack.core.domain.usecase.RenameFamilyWalletUseCase

private const val RENAME_DIALOG_TITLE = "Ubah wallet"
private const val RENAME_DIALOG_LABEL = "Nama wallet"
private const val RENAME_DIALOG_LOCATION_LABEL = "Lokasi penyimpanan"
private const val RENAME_DIALOG_LOCATION_PLACEHOLDER = "BCA, GoPay, atau tunai"
private const val RENAME_DIALOG_DISMISS = "Batal"
private const val RENAME_DIALOG_CONFIRM = "Simpan"

@Composable
fun RenameWalletDialog(
    name: String,
    storageLocation: String,
    errorMessage: String?,
    isBusy: Boolean,
    onNameChanged: (String) -> Unit,
    onStorageLocationChanged: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val typography = KeuTrackTheme.typography
    val textColors = KeuTrackTheme.textColors
    val semantic = KeuTrackTheme.semanticColors

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = {
            Text(
                text = RENAME_DIALOG_TITLE,
                style = typography.headingBold20,
                color = textColors.title,
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                KeuTrackTextField(
                    value = name,
                    onValueChange = onNameChanged,
                    label = RENAME_DIALOG_LABEL,
                    isError = errorMessage != null,
                )
                Text(
                    text = "${name.length}/${RenameFamilyWalletUseCase.MAX_NAME_LENGTH}",
                    style = typography.bodyRegular12,
                    color = semantic.onSurfaceVariant,
                    modifier =
                        Modifier
                            .align(Alignment.End)
                            .padding(top = 8.dp),
                )
                KeuTrackTextField(
                    value = storageLocation,
                    onValueChange = onStorageLocationChanged,
                    label = RENAME_DIALOG_LOCATION_LABEL,
                    placeholder = RENAME_DIALOG_LOCATION_PLACEHOLDER,
                    modifier = Modifier.padding(top = 12.dp),
                )
                Text(
                    text =
                        "${storageLocation.length}/" +
                            RenameFamilyWalletUseCase.MAX_STORAGE_LOCATION_LENGTH,
                    style = typography.bodyRegular12,
                    color = semantic.onSurfaceVariant,
                    modifier =
                        Modifier
                            .align(Alignment.End)
                            .padding(top = 8.dp),
                )
                errorMessage?.let { message ->
                    Text(
                        text = message,
                        style = typography.bodyRegular12,
                        color = semantic.error,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !isBusy) {
                Text(
                    text = RENAME_DIALOG_CONFIRM,
                    style = typography.bodyBold16,
                    color = semantic.primary,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text(text = RENAME_DIALOG_DISMISS)
            }
        },
        backgroundColor = semantic.surfaceContainerLowest,
    )
}

@Preview(showBackground = true, name = "Rename wallet dialog")
@Composable
private fun RenameWalletDialogPreview() {
    KeuTrackTheme(darkTheme = false) {
        RenameWalletDialog(
            name = "Anak",
            storageLocation = "BCA",
            errorMessage = null,
            isBusy = false,
            onNameChanged = {},
            onStorageLocationChanged = {},
            onDismiss = {},
            onConfirm = {},
        )
    }
}

@Preview(
    name = "Rename wallet dialog — Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun RenameWalletDialogDarkPreview() {
    KeuTrackTheme(darkTheme = true) {
        RenameWalletDialog(
            name = "Anak",
            storageLocation = "BCA",
            errorMessage = null,
            isBusy = false,
            onNameChanged = {},
            onStorageLocationChanged = {},
            onDismiss = {},
            onConfirm = {},
        )
    }
}
