package com.mascill.keutrack.feature.dashboard.presentation.wallet

import android.content.res.Configuration
import androidx.compose.material.AlertDialog
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.mascill.keutrack.core.designsystem.theme.KeuTrackTheme

private const val ARCHIVE_DIALOG_TITLE_PREFIX = "Arsipkan wallet "
private const val ARCHIVE_DIALOG_TITLE_SUFFIX = "?"
private const val ARCHIVE_DIALOG_BODY =
    "Wallet hilang dari daftar aktif. Transaksi, saldo, dan kategori tetap tersimpan."
private const val ARCHIVE_DIALOG_DISMISS = "Batal"
private const val ARCHIVE_DIALOG_CONFIRM = "Arsipkan wallet"

@Composable
fun ArchiveWalletDialog(
    walletName: String,
    isBusy: Boolean,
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
                text = ARCHIVE_DIALOG_TITLE_PREFIX + walletName + ARCHIVE_DIALOG_TITLE_SUFFIX,
                style = typography.headingBold20,
                color = textColors.title,
            )
        },
        text = {
            Text(
                text = ARCHIVE_DIALOG_BODY,
                style = typography.bodyRegular14,
                color = textColors.body,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !isBusy) {
                Text(
                    text = ARCHIVE_DIALOG_CONFIRM,
                    style = typography.bodyBold16,
                    color = semantic.error,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text(text = ARCHIVE_DIALOG_DISMISS)
            }
        },
        backgroundColor = semantic.surfaceContainerLowest,
    )
}

@Preview(showBackground = true, name = "Archive wallet dialog")
@Composable
private fun ArchiveWalletDialogPreview() {
    KeuTrackTheme(darkTheme = false) {
        ArchiveWalletDialog(
            walletName = "Anak",
            isBusy = false,
            onDismiss = {},
            onConfirm = {},
        )
    }
}

@Preview(
    name = "Archive wallet dialog — Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ArchiveWalletDialogDarkPreview() {
    KeuTrackTheme(darkTheme = true) {
        ArchiveWalletDialog(
            walletName = "Anak",
            isBusy = false,
            onDismiss = {},
            onConfirm = {},
        )
    }
}
