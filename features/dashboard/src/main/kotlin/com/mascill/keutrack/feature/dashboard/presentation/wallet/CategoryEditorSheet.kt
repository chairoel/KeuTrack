package com.mascill.keutrack.feature.dashboard.presentation.wallet

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.AlertDialog
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mascill.keutrack.core.designsystem.component.KeuTrackButton
import com.mascill.keutrack.core.designsystem.component.KeuTrackModalBottomSheet
import com.mascill.keutrack.core.designsystem.component.KeuTrackTextField
import com.mascill.keutrack.core.designsystem.model.KeuTrackButtonStyle
import com.mascill.keutrack.core.designsystem.theme.KeuTrackTheme
import com.mascill.keutrack.core.domain.model.CategoryType

private const val SHEET_TITLE_NEW = "Tambah kategori"
private const val SHEET_TITLE_EDIT = "Ubah kategori"
private const val SHEET_PLACEHOLDER = "Nama kategori"
private const val SHEET_HELPER = "Hanya berlaku di wallet ini"
private const val SHEET_SAVE = "Simpan kategori"
private const val SHEET_ARCHIVE = "Arsipkan kategori"
private const val SHEET_PH = 20
private const val SHEET_PB = 16
private const val SHEET_SPACING = 16
private const val ARCHIVE_TITLE = "Arsipkan kategori?"
private const val ARCHIVE_CONFIRM = "Arsipkan"
private const val ARCHIVE_DISMISS = "Batal"

@Composable
fun CategoryEditorSheet(
    editor: CategoryEditorUi,
    onNameChanged: (String) -> Unit,
    onTypeChanged: (CategoryType) -> Unit,
    onSave: () -> Unit,
    onArchiveClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    KeuTrackModalBottomSheet(
        onDismissRequest = {
            if (!editor.isSaving) onDismiss()
        },
    ) {
        CategoryEditorSheetContent(
            editor = editor,
            onNameChanged = onNameChanged,
            onTypeChanged = onTypeChanged,
            onSave = onSave,
            onArchiveClick = onArchiveClick,
        )
    }
}

@Composable
private fun CategoryEditorSheetContent(
    editor: CategoryEditorUi,
    onNameChanged: (String) -> Unit,
    onTypeChanged: (CategoryType) -> Unit,
    onSave: () -> Unit,
    onArchiveClick: () -> Unit,
) {
    val typography = KeuTrackTheme.typography
    val semantic = KeuTrackTheme.semanticColors

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = SHEET_PH.dp)
                .padding(bottom = SHEET_PB.dp)
                .navigationBarsPadding()
                .imePadding(),
        verticalArrangement = Arrangement.spacedBy(SHEET_SPACING.dp),
    ) {
        Text(
            text = if (editor.isNew) SHEET_TITLE_NEW else SHEET_TITLE_EDIT,
            style = typography.headingBold20,
            color = KeuTrackTheme.textColors.title,
        )
        KeuTrackTextField(
            value = editor.name,
            onValueChange = onNameChanged,
            placeholder = SHEET_PLACEHOLDER,
            isError = editor.errorMessage != null,
        )
        // The type of an existing category is fixed: old transactions depend on it.
        if (editor.isNew) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(CategoryType.EXPENSE, CategoryType.INCOME).forEach { type ->
                    KeuTrackButton(
                        text = categoryTypeLabel(type),
                        onClick = { onTypeChanged(type) },
                        style =
                            if (editor.type == type) {
                                KeuTrackButtonStyle.Primary
                            } else {
                                KeuTrackButtonStyle.Secondary
                            },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        Text(
            text = SHEET_HELPER,
            style = typography.bodyRegular14,
            color = semantic.onSurfaceVariant,
        )
        editor.errorMessage?.let { message ->
            Text(
                text = message,
                style = typography.bodyRegular12,
                color = semantic.error,
            )
        }
        KeuTrackButton(
            text = SHEET_SAVE,
            onClick = onSave,
            enabled = !editor.isSaving && editor.name.trim().length >= 2,
            isLoading = editor.isSaving,
            modifier = Modifier.fillMaxWidth(),
        )
        if (editor.canArchive) {
            TextButton(
                onClick = onArchiveClick,
                enabled = !editor.isSaving,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text(
                    text = SHEET_ARCHIVE,
                    style = typography.bodyBold16,
                    color = semantic.error,
                )
            }
        }
    }
}

@Composable
fun ArchiveCategoryDialog(
    categoryName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val typography = KeuTrackTheme.typography
    val textColors = KeuTrackTheme.textColors
    val semantic = KeuTrackTheme.semanticColors

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = ARCHIVE_TITLE,
                style = typography.headingBold20,
                color = textColors.title,
            )
        },
        text = {
            Text(
                text = "\"$categoryName\" tidak bisa dipilih lagi. Transaksi lama tetap tersimpan.",
                style = typography.bodyRegular14,
                color = textColors.body,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = ARCHIVE_CONFIRM, style = typography.bodyBold16, color = semantic.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = ARCHIVE_DISMISS)
            }
        },
        backgroundColor = semantic.surfaceContainerLowest,
    )
}

@Preview(showBackground = true, name = "Add category sheet")
@Composable
private fun CategoryEditorSheetPreview() {
    KeuTrackTheme(darkTheme = false) {
        CategoryEditorSheetContent(
            editor = CategoryEditorUi(name = "Oleh-oleh"),
            onNameChanged = {},
            onTypeChanged = {},
            onSave = {},
            onArchiveClick = {},
        )
    }
}

@Preview(
    name = "Edit category sheet — Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun CategoryEditorSheetDarkPreview() {
    KeuTrackTheme(darkTheme = true) {
        CategoryEditorSheetContent(
            editor = CategoryEditorUi(categoryId = "custom", name = "Oleh-oleh", canArchive = true),
            onNameChanged = {},
            onTypeChanged = {},
            onSave = {},
            onArchiveClick = {},
        )
    }
}

@Preview(showBackground = true, name = "Archive category dialog")
@Composable
private fun ArchiveCategoryDialogPreview() {
    KeuTrackTheme(darkTheme = false) {
        ArchiveCategoryDialog(categoryName = "Oleh-oleh", onDismiss = {}, onConfirm = {})
    }
}
