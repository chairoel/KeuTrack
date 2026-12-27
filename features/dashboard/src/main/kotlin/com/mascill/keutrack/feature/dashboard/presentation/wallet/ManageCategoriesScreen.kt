package com.mascill.keutrack.feature.dashboard.presentation.wallet

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Scaffold
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mascill.keutrack.core.designsystem.component.KeuTrackButton
import com.mascill.keutrack.core.designsystem.component.KeuTrackCategoryChip
import com.mascill.keutrack.core.designsystem.component.KeuTrackTopBar
import com.mascill.keutrack.core.designsystem.theme.KeuTrackTheme
import com.mascill.keutrack.core.domain.model.CategoryType

private const val MANAGE_TITLE = "Kategori wallet"
private const val MANAGE_ADD = "Tambah kategori"
private const val MANAGE_PH = 20
private const val MANAGE_SPACING = 12
private const val MANAGE_GRID_COLUMNS = 5

@Composable
fun ManageCategoriesScreen(
    uiState: ManageCategoriesUIState,
    onBack: () -> Unit,
    onAddClick: () -> Unit = {},
    onCategoryClick: (String) -> Unit = {},
) {
    val pageBg = KeuTrackTheme.contentColors.pageColor

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        backgroundColor = pageBg,
        topBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = pageBg,
                elevation = 4.dp,
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    KeuTrackTopBar(
                        title = "$MANAGE_TITLE ${uiState.walletName}".trim(),
                        leading = {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Kembali",
                                )
                            }
                        },
                    )
                }
            }
        },
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = KeuTrackTheme.semanticColors.primary)
            }
        } else {
            val sections = remember(uiState.categories) { uiState.categories.toCategorySections() }
            LazyVerticalGrid(
                columns = GridCells.Fixed(MANAGE_GRID_COLUMNS),
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(pageBg)
                        .padding(innerPadding)
                        .navigationBarsPadding(),
                contentPadding = PaddingValues(horizontal = MANAGE_PH.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(MANAGE_SPACING.dp),
                verticalArrangement = Arrangement.spacedBy(MANAGE_SPACING.dp),
            ) {
                sections.forEachIndexed { index, section ->
                    item(
                        key = "section-${section.type.value}",
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        Text(
                            text = categoryTypeLabel(section.type),
                            style = KeuTrackTheme.typography.headingBold20,
                            color = KeuTrackTheme.textColors.title,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(top = if (index == 0) 0.dp else 8.dp),
                        )
                    }
                    items(section.categories, key = { it.id }) { category ->
                        KeuTrackCategoryChip(
                            label = category.name,
                            selected = false,
                            onClick = {
                                if (uiState.canManage) onCategoryClick(category.id)
                            },
                            icon = categoryIcon(category.iconKey),
                            containerColor = categoryColor(category.colorHex),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                if (uiState.canManage) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        KeuTrackButton(
                            text = MANAGE_ADD,
                            onClick = onAddClick,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

internal fun categoryTypeLabel(type: CategoryType): String =
    when (type) {
        CategoryType.EXPENSE -> "Pengeluaran"
        CategoryType.INCOME -> "Pemasukan"
        CategoryType.BOTH -> "Pengeluaran & pemasukan"
    }

@Preview(showBackground = true, name = "Manage categories")
@Composable
private fun ManageCategoriesScreenPreview() {
    KeuTrackTheme(darkTheme = false) {
        ManageCategoriesScreen(
            uiState =
                ManageCategoriesUIState(
                    isLoading = false,
                    walletName = "Liburan",
                    categories = previewCategories,
                    canManage = true,
                ),
            onBack = {},
        )
    }
}

@Preview(
    name = "Manage categories — Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ManageCategoriesScreenDarkPreview() {
    KeuTrackTheme(darkTheme = true) {
        ManageCategoriesScreen(
            uiState =
                ManageCategoriesUIState(
                    isLoading = false,
                    walletName = "Liburan",
                    categories = previewCategories,
                    canManage = true,
                ),
            onBack = {},
        )
    }
}
