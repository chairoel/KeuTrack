package com.mascill.keutrack.feature.family.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import com.mascill.keutrack.core.designsystem.component.KeuTrackButton
import com.mascill.keutrack.core.designsystem.component.KeuTrackProgressBar
import com.mascill.keutrack.core.designsystem.model.KeuTrackButtonStyle
import com.mascill.keutrack.core.designsystem.theme.KeuTrackTheme
import com.mascill.keutrack.feature.family.presentation.model.DEFAULT_BUDGET_BAR_COLOR
import com.mascill.keutrack.feature.family.presentation.model.FamilyBudgetBarTone
import com.mascill.keutrack.feature.family.presentation.model.FamilyBudgetRowUi
import com.mascill.keutrack.feature.family.presentation.model.toProgressTone

private const val FAM_BUDGET_SECTION_PH = 24
private const val FAM_BUDGET_SECTION_PV = 24
private const val FAM_BUDGET_ROW_SPACING = 24
private const val FAM_BUDGET_ROW_INNER = 8
private const val FAM_BUDGET_FOOTNOTE_PT = 4
private const val FAM_BUDGET_MUTED_ALPHA = 0.8f
private const val FAM_BUDGET_SPENT_CAP_SEPARATOR = " / "
private const val FAM_SHARED_BUDGETS_TITLE = "Shared Budgets"
private const val FAM_BUDGETS_ADJUST = "Atur"
private const val FAM_BUDGETS_EMPTY =
    "Belum ada pengeluaran per kategori. Catat transaksi, atau atur target dulu."
private const val FAM_BUDGETS_EMPTY_CTA = "Atur target"

@Composable
fun FamilySharedBudgetsCard(
    budgetRows: List<FamilyBudgetRowUi>,
    modifier: Modifier = Modifier,
    canEdit: Boolean = false,
    onAdjustClick: () -> Unit = {},
    onRowClick: (String) -> Unit = {},
) {
    val semantic = KeuTrackTheme.semanticColors
    val shapes = KeuTrackTheme.shapeTokens
    val effects = KeuTrackTheme.effectTokens
    val typography = KeuTrackTheme.typography
    val textColors = KeuTrackTheme.textColors

    val shape = RoundedCornerShape(shapes.radiusXl)

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .border(
                    width = effects.ghostBorderWidth,
                    color = effects.ghostBorderColor,
                    shape = shape,
                )
                .background(semantic.surfaceContainerLow)
                .padding(horizontal = FAM_BUDGET_SECTION_PH.dp, vertical = FAM_BUDGET_SECTION_PV.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = FAM_SHARED_BUDGETS_TITLE,
                style = typography.headingBold20,
                color = textColors.title,
            )
            if (canEdit) {
                Text(
                    text = FAM_BUDGETS_ADJUST,
                    style = typography.bodyBold16,
                    color = semantic.primary,
                    modifier = Modifier.clickable(onClick = onAdjustClick),
                )
            }
        }
        Spacer(modifier = Modifier.height(FAM_BUDGET_ROW_SPACING.dp))
        if (budgetRows.isEmpty()) {
            Text(
                text = FAM_BUDGETS_EMPTY,
                style = typography.bodyRegular14,
                color = semantic.onSurfaceVariant,
            )
            if (canEdit) {
                Spacer(modifier = Modifier.height(FAM_BUDGET_ROW_SPACING.dp))
                KeuTrackButton(
                    text = FAM_BUDGETS_EMPTY_CTA,
                    onClick = onAdjustClick,
                    style = KeuTrackButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(FAM_BUDGET_ROW_SPACING.dp)) {
                budgetRows.forEach { row ->
                    FamilyBudgetRow(
                        row = row,
                        onClick = if (canEdit && row.canSetTarget) {
                            { onRowClick(row.categoryId) }
                        } else {
                            null
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun FamilyBudgetRow(
    row: FamilyBudgetRowUi,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val semantic = KeuTrackTheme.semanticColors
    val typography = KeuTrackTheme.typography
    val textColors = KeuTrackTheme.textColors
    val success = KeuTrackTheme.successColors
    val warning = KeuTrackTheme.warningColors

    val footnoteColor =
        when (row.tone) {
            FamilyBudgetBarTone.Success -> success.s500
            FamilyBudgetBarTone.Watch,
            FamilyBudgetBarTone.Critical,
            -> warning.w700
            FamilyBudgetBarTone.Error -> semantic.error
            FamilyBudgetBarTone.Neutral -> semantic.onSurfaceVariant
        }

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .then(if (row.muted) Modifier.alpha(FAM_BUDGET_MUTED_ALPHA) else Modifier),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = row.title,
                style = typography.bodyBold16,
                color = textColors.title,
            )
            Text(
                text = row.spentLabel + FAM_BUDGET_SPENT_CAP_SEPARATOR + row.capLabel,
                style = typography.bodyRegular12,
                color = semantic.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(FAM_BUDGET_ROW_INNER.dp))
        KeuTrackProgressBar(
            progress = row.progress,
            isOverLimit = row.hasLimit && row.tone == FamilyBudgetBarTone.Error && row.progress >= 1f,
            tone = row.tone.toProgressTone(),
            fillColor = if (row.hasLimit) null else parseCategoryColor(row.barColorHex),
        )
        row.footnote?.let { note ->
            Text(
                text = note,
                style = typography.bodyBold10,
                color = footnoteColor,
                modifier = Modifier.padding(top = FAM_BUDGET_FOOTNOTE_PT.dp),
            )
        }
    }
}

private fun parseCategoryColor(hex: String): Color =
    try {
        val normalized = if (hex.startsWith("#")) hex else "#$hex"
        Color(normalized.toColorInt())
    } catch (_: IllegalArgumentException) {
        Color(DEFAULT_BUDGET_BAR_COLOR.toColorInt())
    }
