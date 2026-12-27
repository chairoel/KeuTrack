package com.mascill.keutrack.feature.transaction.presentation.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mascill.keutrack.core.designsystem.theme.KeuTrackTheme
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryAuthorOption

private const val AUTHOR_TITLE = "Penulis"
private const val AUTHOR_ALL_LABEL = "Semua"
private const val AUTHOR_DROPDOWN_DESC = "Pilih penulis"

@Composable
fun HistoryAuthorBar(
    options: List<HistoryAuthorOption>,
    selectedUserId: String?,
    onAuthorSelected: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedLabel =
        options.firstOrNull { it.userId == selectedUserId }?.label ?: AUTHOR_ALL_LABEL
    val triggerLabel = if (selectedUserId == null) AUTHOR_ALL_LABEL else selectedLabel

    HistoryFilterDropdown(
        title = AUTHOR_TITLE,
        triggerLabel = triggerLabel,
        selected = selectedUserId != null,
        options = options.map { HistoryFilterMenuItem(id = it.userId, label = it.label) },
        selectedId = selectedUserId,
        onSelected = onAuthorSelected,
        contentDescription = AUTHOR_DROPDOWN_DESC,
        modifier = modifier,
    )
}

@Preview(showBackground = true, name = "Author dropdown — Semua")
@Composable
private fun HistoryAuthorBarPreview() {
    KeuTrackTheme(darkTheme = false) {
        HistoryAuthorBar(
            options = previewAuthorOptions(),
            selectedUserId = null,
            onAuthorSelected = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(
    showBackground = true,
    name = "Author dropdown — Saya dark",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun HistoryAuthorBarSayaDarkPreview() {
    KeuTrackTheme(darkTheme = true) {
        HistoryAuthorBar(
            options = previewAuthorOptions(),
            selectedUserId = "user-1",
            onAuthorSelected = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

private fun previewAuthorOptions(): List<HistoryAuthorOption> =
    listOf(
        HistoryAuthorOption(userId = null, label = "Semua"),
        HistoryAuthorOption(userId = "user-1", label = "Saya"),
        HistoryAuthorOption(userId = "user-2", label = "Budi"),
        HistoryAuthorOption(userId = "user-3", label = "Siti"),
    )
