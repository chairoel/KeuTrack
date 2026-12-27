package com.mascill.keutrack.feature.transaction.presentation.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mascill.keutrack.core.designsystem.theme.KeuTrackTheme
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryCategoryOption

private const val CATEGORY_TITLE = "Kategori"
private const val CATEGORY_ALL_LABEL = "Semua"
private const val CATEGORY_DROPDOWN_DESC = "Pilih kategori"

@Composable
fun HistoryCategoryBar(
    options: List<HistoryCategoryOption>,
    selectedCategoryKey: String?,
    onCategorySelected: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedLabel =
        options.firstOrNull { it.key == selectedCategoryKey }?.label ?: CATEGORY_ALL_LABEL
    val triggerLabel = if (selectedCategoryKey == null) CATEGORY_ALL_LABEL else selectedLabel

    HistoryFilterDropdown(
        title = CATEGORY_TITLE,
        triggerLabel = triggerLabel,
        selected = selectedCategoryKey != null,
        options = options.map { HistoryFilterMenuItem(id = it.key, label = it.label) },
        selectedId = selectedCategoryKey,
        onSelected = onCategorySelected,
        contentDescription = CATEGORY_DROPDOWN_DESC,
        modifier = modifier,
    )
}

@Preview(showBackground = true, name = "Category dropdown — Semua")
@Composable
private fun HistoryCategoryBarPreview() {
    KeuTrackTheme(darkTheme = false) {
        HistoryCategoryBar(
            options = previewCategoryOptions(),
            selectedCategoryKey = null,
            onCategorySelected = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(
    showBackground = true,
    name = "Category dropdown — Makanan dark",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun HistoryCategoryBarMakananDarkPreview() {
    KeuTrackTheme(darkTheme = true) {
        HistoryCategoryBar(
            options = previewCategoryOptions(),
            selectedCategoryKey = "default:cat_makanan",
            onCategorySelected = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

private fun previewCategoryOptions(): List<HistoryCategoryOption> =
    listOf(
        HistoryCategoryOption(key = null, label = "Semua"),
        HistoryCategoryOption(key = "default:cat_makanan", label = "Makanan"),
        HistoryCategoryOption(key = "default:cat_transport", label = "Transport"),
        HistoryCategoryOption(key = "default:cat_gaji", label = "Gaji"),
    )
