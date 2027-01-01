package com.mascill.keutrack.feature.dashboard.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.mascill.keutrack.core.designsystem.component.KeuTrackCard
import com.mascill.keutrack.core.designsystem.theme.KeuTrackTheme
import com.mascill.keutrack.feature.dashboard.presentation.model.DashboardFamilyWalletRowUi

private const val WALLET_FAMILY_CARD_CONTENT_PAD = 0
private const val WALLET_FAMILY_CONTENT_PH = 20
private const val WALLET_FAMILY_CONTENT_PV = 20
private const val WALLET_PERSONAL_PH = 20
private const val WALLET_PERSONAL_PV = 22
private const val WALLET_TEXT_MAX_LINES = 1
private const val WALLET_HISTORY_CHIP_CORNER_PERCENT = 50
private const val WALLET_HEADER_TITLE_END_PAD = 8
private const val WALLET_HEADER_ICON_SIZE = 20
private const val WALLET_BALANCE_LABEL_PT = 16
private const val WALLET_BALANCE_AMOUNT_PT = 4
private const val WALLET_BALANCE_LOADING_SIZE = 18
private const val WALLET_BALANCE_LOADING_STROKE = 2
private const val WALLET_BALANCE_LOADING_GAP = 8
private const val WALLET_BALANCE_AMOUNT_WEIGHT = 1f
private const val WALLET_LABEL_ON_GRADIENT_ALPHA = 0.9f
private const val WALLET_HEADER_TITLE_ALPHA = 0.85f
private const val WALLET_AVATAR_SIZE = 28
private const val WALLET_AVATAR_OVERLAP = 14
private const val WALLET_AVATAR_FILL_ALPHA = 0.35f
private const val WALLET_AVATAR_BORDER_WIDTH = 1.5
private const val WALLET_MONTH_CHIP_SURFACE_ALPHA = 0.35f
private const val WALLET_MONTH_CHIP_PH = 10
private const val WALLET_MONTH_CHIP_PV = 6
private const val WALLET_FAMILY_FOOTER_ROW_PT = 14
private const val WALLET_FAMILY_FOOTER_AVATAR_END = 10
private const val WALLET_FAMILY_FOOTER_TEXT_WEIGHT = 1f
private const val WALLET_FAMILY_LIST_PT = 12
private const val WALLET_FAMILY_LIST_SPACING = 8
private const val WALLET_FAMILY_LIST_ITEM_PV = 2
private const val WALLET_FAMILY_LIST_NAME_WEIGHT = 1f
private const val WALLET_FAMILY_LIST_NAME_END = 8
private const val WALLET_BALANCE_SIZER_ALPHA = 0f
private const val WALLET_BALANCE_LABEL_SEPARATOR = ' '
private const val WALLET_HEADER_PERSONAL_TITLE = "PERSONAL WALLET"
private const val WALLET_HEADER_FAMILY_TITLE = "FAMILY WALLET"
private const val WALLET_HEADER_TITLE_WEIGHT = 1f
private const val WALLET_EYE_ICON_SIZE = 16
private const val WALLET_EYE_TAP_SIZE = 24
private const val WALLET_EYE_START_PAD = 6
private const val WALLET_HISTORY_CHIP_PH = 10
private const val WALLET_HISTORY_CHIP_PV = 5
private const val WALLET_HISTORY_CHIP_ICON = 14
private const val WALLET_HISTORY_CHIP_GAP = 2
private const val WALLET_HISTORY_CHIP_PERSONAL_BG_ALPHA = 0.2f
private const val WALLET_HISTORY_CHIP_FAMILY_BG_ALPHA = 0.12f
private const val WALLET_MASKED_AMOUNT = "Rp •••••••"
private const val WALLET_HISTORY_LABEL = "History"
private const val WALLET_EXPAND_OPEN = "Buka"
private const val WALLET_EXPAND_CLOSE = "Tutup"
private const val WALLET_EXPAND_ICON_SIZE = 20
private const val WALLET_EXPAND_TAP_SIZE = 28
private const val WALLET_CD_HIDE_BALANCE = "Hide balance"
private const val WALLET_CD_SHOW_BALANCE = "Show balance"

enum class WalletSummaryCardKind {
    Personal,
    Family,
}

/**
 * Shared wallet summary layout: header → balance label → amount → [footer].
 * [WalletSummaryCardKind.Personal] uses gradient hero styling; [WalletSummaryCardKind.Family] uses [KeuTrackCard].
 */
@Composable
fun WalletSummaryCard(
    kind: WalletSummaryCardKind,
    balanceLabel: String,
    balanceAmount: String,
    modifier: Modifier = Modifier,
    isBalanceVisible: Boolean = true,
    isLoading: Boolean = false,
    onToggleBalanceVisibility: () -> Unit = {},
    onHistoryClick: () -> Unit = {},
    footer: @Composable ColumnScope.() -> Unit,
) {
    when (kind) {
        WalletSummaryCardKind.Personal ->
            PersonalWalletSurface(modifier = modifier) {
                WalletSummaryCardBody(
                    kind = kind,
                    balanceLabel = balanceLabel,
                    balanceAmount = balanceAmount,
                    isBalanceVisible = isBalanceVisible,
                    isLoading = isLoading,
                    onToggleBalanceVisibility = onToggleBalanceVisibility,
                    onHistoryClick = onHistoryClick,
                    footer = footer,
                )
            }

        WalletSummaryCardKind.Family ->
            KeuTrackCard(
                modifier = modifier.fillMaxWidth(),
                highlighted = true,
                contentPadding = PaddingValues(WALLET_FAMILY_CARD_CONTENT_PAD.dp),
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = WALLET_FAMILY_CONTENT_PV.dp),
                ) {
                    WalletSummaryCardBody(
                        kind = kind,
                        balanceLabel = balanceLabel,
                        balanceAmount = balanceAmount,
                        isBalanceVisible = isBalanceVisible,
                        isLoading = isLoading,
                        onToggleBalanceVisibility = onToggleBalanceVisibility,
                        onHistoryClick = onHistoryClick,
                        footer = footer,
                    )
                }
            }
    }
}

@Composable
private fun PersonalWalletSurface(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val semantic = KeuTrackTheme.semanticColors
    val shapes = KeuTrackTheme.shapeTokens
    val gradient =
        Brush.linearGradient(
            colors =
                listOf(
                    semantic.primaryGradientStart,
                    semantic.primaryGradientEnd,
                ),
        )
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(shapes.radiusXl))
                .background(brush = gradient)
                .padding(horizontal = WALLET_PERSONAL_PH.dp, vertical = WALLET_PERSONAL_PV.dp),
        content = content,
    )
}

@Composable
private fun ColumnScope.WalletSummaryCardBody(
    kind: WalletSummaryCardKind,
    balanceLabel: String,
    balanceAmount: String,
    isBalanceVisible: Boolean,
    isLoading: Boolean,
    onToggleBalanceVisibility: () -> Unit,
    onHistoryClick: () -> Unit,
    footer: @Composable ColumnScope.() -> Unit,
) {
    val semantic = KeuTrackTheme.semanticColors
    val typography = KeuTrackTheme.typography
    val neutral = KeuTrackTheme.neutralColors
    val textColors = KeuTrackTheme.textColors

    val (headerIcon, headerTitle, labelColor, amountColor) =
        when (kind) {
            WalletSummaryCardKind.Personal ->
                Quadruple(
                    first = Icons.Filled.AccountBalanceWallet,
                    second = WALLET_HEADER_PERSONAL_TITLE,
                    third = neutral.white.copy(alpha = WALLET_LABEL_ON_GRADIENT_ALPHA),
                    fourth = neutral.white,
                )

            WalletSummaryCardKind.Family ->
                Quadruple(
                    first = Icons.Filled.Groups,
                    second = WALLET_HEADER_FAMILY_TITLE,
                    third = textColors.body,
                    fourth = textColors.title,
                )
        }

    val headerIconTint =
        when (kind) {
            WalletSummaryCardKind.Personal -> neutral.white
            WalletSummaryCardKind.Family -> semantic.primary
        }
    val headerTitleColor =
        when (kind) {
            WalletSummaryCardKind.Personal -> neutral.white.copy(alpha = WALLET_HEADER_TITLE_ALPHA)
            WalletSummaryCardKind.Family -> textColors.body
        }
    val familyItemHorizontalPadding =
        if (kind == WalletSummaryCardKind.Family) {
            Modifier.padding(horizontal = WALLET_FAMILY_CONTENT_PH.dp)
        } else {
            Modifier
        }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .then(familyItemHorizontalPadding),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(WALLET_HEADER_TITLE_WEIGHT, fill = false),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = headerIcon,
                contentDescription = null,
                tint = headerIconTint,
                modifier =
                    Modifier
                        .size(WALLET_HEADER_ICON_SIZE.dp)
                        .padding(end = WALLET_HEADER_TITLE_END_PAD.dp),
            )
            Text(
                text = headerTitle,
                style = typography.bodyBold12,
                color = headerTitleColor,
                maxLines = WALLET_TEXT_MAX_LINES,
                overflow = TextOverflow.Ellipsis,
            )
            WalletVisibilityToggle(
                isBalanceVisible = isBalanceVisible,
                tint = headerTitleColor,
                onClick = onToggleBalanceVisibility,
            )
        }
        WalletHistoryChip(
            kind = kind,
            onClick = onHistoryClick,
        )
    }

    Text(
        text = balanceLabel,
        style = typography.bodyRegular14,
        color = labelColor,
        modifier =
            Modifier
                .padding(top = WALLET_BALANCE_LABEL_PT.dp)
                .then(familyItemHorizontalPadding),
    )

    Row(
        modifier =
            Modifier
                .padding(top = WALLET_BALANCE_AMOUNT_PT.dp)
                .then(familyItemHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(WALLET_BALANCE_LOADING_GAP.dp),
    ) {
        Text(
            text = if (isBalanceVisible) balanceAmount else WALLET_MASKED_AMOUNT,
            style = typography.headingBold30,
            color = amountColor,
            maxLines = WALLET_TEXT_MAX_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(WALLET_BALANCE_AMOUNT_WEIGHT, fill = false),
        )
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(WALLET_BALANCE_LOADING_SIZE.dp),
                strokeWidth = WALLET_BALANCE_LOADING_STROKE.dp,
                color = amountColor,
            )
        }
    }

    footer()
}

@Composable
private fun WalletVisibilityToggle(
    isBalanceVisible: Boolean,
    tint: Color,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier =
            Modifier
                .padding(start = WALLET_EYE_START_PAD.dp)
                .size(WALLET_EYE_TAP_SIZE.dp)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = false),
                    onClick = onClick,
                ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector =
                if (isBalanceVisible) {
                    Icons.Filled.Visibility
                } else {
                    Icons.Filled.VisibilityOff
                },
            contentDescription =
                if (isBalanceVisible) {
                    WALLET_CD_HIDE_BALANCE
                } else {
                    WALLET_CD_SHOW_BALANCE
                },
            tint = tint,
            modifier = Modifier.size(WALLET_EYE_ICON_SIZE.dp),
        )
    }
}

@Composable
internal fun WalletHistoryChip(
    kind: WalletSummaryCardKind,
    onClick: () -> Unit,
    label: String = WALLET_HISTORY_LABEL,
) {
    val semantic = KeuTrackTheme.semanticColors
    val typography = KeuTrackTheme.typography
    val neutral = KeuTrackTheme.neutralColors
    val interactionSource = remember { MutableInteractionSource() }

    val (chipBackground, chipContent) =
        when (kind) {
            WalletSummaryCardKind.Personal ->
                Color.Black.copy(alpha = WALLET_HISTORY_CHIP_PERSONAL_BG_ALPHA) to neutral.white

            WalletSummaryCardKind.Family ->
                semantic.primary.copy(alpha = WALLET_HISTORY_CHIP_FAMILY_BG_ALPHA) to semantic.primary
        }

    Row(
        modifier =
            Modifier
                .clip(RoundedCornerShape(percent = WALLET_HISTORY_CHIP_CORNER_PERCENT))
                .background(chipBackground)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true),
                    onClick = onClick,
                )
                .padding(
                    horizontal = WALLET_HISTORY_CHIP_PH.dp,
                    vertical = WALLET_HISTORY_CHIP_PV.dp,
                ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(WALLET_HISTORY_CHIP_GAP.dp),
    ) {
        Text(
            text = label,
            style = typography.bodyBold12,
            color = chipContent,
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = chipContent,
            modifier = Modifier.size(WALLET_HISTORY_CHIP_ICON.dp),
        )
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
)

@Composable
private fun FamilyWalletAvatarStack(
    initials: List<String>,
    modifier: Modifier = Modifier,
) {
    if (initials.isEmpty()) return
    val semantic = KeuTrackTheme.semanticColors
    val accents =
        listOf(
            semantic.primary,
            semantic.secondary,
            semantic.tertiary,
            semantic.success,
        )
    val avatarSize = WALLET_AVATAR_SIZE.dp
    val overlap = WALLET_AVATAR_OVERLAP.dp

    Box(
        modifier =
            modifier
                .width(avatarSize + overlap * (initials.size - 1))
                .height(avatarSize),
    ) {
        initials.forEachIndexed { index, letter ->
            Box(
                modifier =
                    Modifier
                        .align(Alignment.CenterStart)
                        .zIndex(index.toFloat())
                        .offset(x = overlap * index)
                        .size(avatarSize)
                        .clip(CircleShape)
                        .background(
                            accents[index % accents.size].copy(alpha = WALLET_AVATAR_FILL_ALPHA),
                        )
                        .border(
                            width = WALLET_AVATAR_BORDER_WIDTH.dp,
                            color = semantic.surfaceContainerLowest,
                            shape = CircleShape,
                        ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = letter,
                    style = KeuTrackTheme.typography.bodyBold10,
                    color = semantic.onSurface,
                )
            }
        }
    }
}

/** Default footer for personal wallet: month change chip. */
@Composable
fun WalletSummaryPersonalMonthChangeFooter(
    monthChangeLabel: String,
    modifier: Modifier = Modifier,
) {
    val semantic = KeuTrackTheme.semanticColors
    val shapes = KeuTrackTheme.shapeTokens
    val typography = KeuTrackTheme.typography
    val success = KeuTrackTheme.successColors

    Box(
        modifier =
            modifier
                .clip(RoundedCornerShape(shapes.radiusMd))
                .background(
                    semantic.surfaceContainerHigh.copy(alpha = WALLET_MONTH_CHIP_SURFACE_ALPHA),
                )
                .padding(horizontal = WALLET_MONTH_CHIP_PH.dp, vertical = WALLET_MONTH_CHIP_PV.dp),
    ) {
        Text(
            text = monthChangeLabel,
            style = typography.bodyBold12,
            color = success.s300,
        )
    }
}

/** Default footer for family wallet: overlapping avatars + shared summary. */
@Composable
fun WalletSummaryFamilySharedFooter(
    sharedSummary: String,
    memberInitials: List<String> = emptyList(),
    expanded: Boolean = false,
    showExpandAction: Boolean = false,
    onToggleExpanded: () -> Unit = {},
) {
    val typography = KeuTrackTheme.typography
    val textColors = KeuTrackTheme.textColors

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(
                    start = WALLET_FAMILY_CONTENT_PH.dp,
                    top = WALLET_FAMILY_FOOTER_ROW_PT.dp,
                    end = WALLET_FAMILY_CONTENT_PH.dp,
                ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(WALLET_FAMILY_FOOTER_TEXT_WEIGHT),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (memberInitials.isNotEmpty()) {
                FamilyWalletAvatarStack(
                    initials = memberInitials,
                    modifier = Modifier.padding(end = WALLET_FAMILY_FOOTER_AVATAR_END.dp),
                )
            }
            Text(
                text = sharedSummary,
                style = typography.bodyRegular12,
                color = textColors.body,
            )
        }
        if (showExpandAction) {
            WalletSummaryFamilyExpandAction(
                expanded = expanded,
                onClick = onToggleExpanded,
            )
        }
    }
}

@Composable
fun WalletSummaryFamilyExpandAction(
    expanded: Boolean,
    onClick: () -> Unit,
) {
    val semantic = KeuTrackTheme.semanticColors
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier =
            Modifier
                .size(WALLET_EXPAND_TAP_SIZE.dp)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = false),
                    onClick = onClick,
                ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector =
                if (expanded) {
                    Icons.Filled.KeyboardArrowUp
                } else {
                    Icons.Filled.KeyboardArrowDown
                },
            contentDescription = if (expanded) WALLET_EXPAND_CLOSE else WALLET_EXPAND_OPEN,
            tint = semantic.primary,
            modifier = Modifier.size(WALLET_EXPAND_ICON_SIZE.dp),
        )
    }
}

@Composable
fun WalletSummaryFamilyWalletList(
    wallets: List<DashboardFamilyWalletRowUi>,
    isBalanceVisible: Boolean,
    onWalletClick: (String) -> Unit,
) {
    val typography = KeuTrackTheme.typography
    val textColors = KeuTrackTheme.textColors
    val balanceLabels =
        wallets.map { wallet ->
            if (isBalanceVisible) wallet.balanceLabel else WALLET_MASKED_AMOUNT
        }
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = WALLET_FAMILY_LIST_PT.dp),
        verticalArrangement = Arrangement.spacedBy(WALLET_FAMILY_LIST_SPACING.dp),
    ) {
        wallets.forEachIndexed { index, wallet ->
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable { onWalletClick(wallet.id) }
                        .padding(
                            horizontal = WALLET_FAMILY_CONTENT_PH.dp,
                            vertical = WALLET_FAMILY_LIST_ITEM_PV.dp,
                        ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier =
                        Modifier
                            .weight(WALLET_FAMILY_LIST_NAME_WEIGHT)
                            .padding(end = WALLET_FAMILY_LIST_NAME_END.dp),
                ) {
                    Text(
                        text = wallet.name,
                        style = typography.bodyBold14,
                        color = textColors.title,
                        maxLines = WALLET_TEXT_MAX_LINES,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (wallet.storageLocation.isNotBlank()) {
                        Text(
                            text = wallet.storageLocation,
                            style = typography.bodyRegular12,
                            color = textColors.body,
                            maxLines = WALLET_TEXT_MAX_LINES,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                WalletSummaryFamilyWalletBalance(
                    balanceLabel = balanceLabels[index],
                    sizerLabels = balanceLabels,
                    style = typography.bodyRegular14,
                    color = textColors.body,
                )
            }
        }
    }
}

@Composable
private fun WalletSummaryFamilyWalletBalance(
    balanceLabel: String,
    sizerLabels: List<String>,
    style: TextStyle,
    color: Color,
) {
    val (currencyPrefix, amount) = splitWalletBalanceLabel(balanceLabel)
    Box {
        sizerLabels.forEach { sizerLabel ->
            Text(
                text = sizerLabel,
                style = style,
                maxLines = WALLET_TEXT_MAX_LINES,
                modifier =
                    Modifier
                        .alpha(WALLET_BALANCE_SIZER_ALPHA)
                        .clearAndSetSemantics { },
            )
        }
        Row(
            modifier = Modifier.matchParentSize(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = currencyPrefix,
                style = style,
                color = color,
                maxLines = WALLET_TEXT_MAX_LINES,
            )
            if (amount.isNotEmpty()) {
                Text(
                    text = amount,
                    style = style,
                    color = color,
                    maxLines = WALLET_TEXT_MAX_LINES,
                )
            }
        }
    }
}

private fun splitWalletBalanceLabel(label: String): Pair<String, String> {
    val separatorIndex = label.indexOf(WALLET_BALANCE_LABEL_SEPARATOR)
    if (separatorIndex <= 0 || separatorIndex == label.lastIndex) {
        return label to ""
    }
    return label.substring(0, separatorIndex) to label.substring(separatorIndex + 1)
}

//private val PreviewWalletSamplePersonal =
//    Triple("Current Balance", "IDR 12.450.000", "+2.4% this month")
//
//private val PreviewWalletSampleFamily =
//    Triple("Available Shared", "IDR 45.820.500", "Shared with 4 people")
//
//@Preview(showBackground = true, name = "Wallet cards — Stacked")
//@Composable
//private fun WalletCardsStackedPreview() {
//    KeuTrackTheme(darkTheme = false) {
//        Column(
//            modifier =
//                Modifier
//                    .fillMaxWidth()
//                    .background(KeuTrackTheme.contentColors.pageColor)
//                    .padding(16.dp),
//            verticalArrangement = Arrangement.spacedBy(16.dp),
//        ) {
//            WalletSummaryCard(
//                kind = WalletSummaryCardKind.Personal,
//                balanceLabel = PreviewWalletSamplePersonal.first,
//                balanceAmount = PreviewWalletSamplePersonal.second,
//            ) {
//                WalletSummaryPersonalMonthChangeFooter(PreviewWalletSamplePersonal.third)
//            }
//            WalletSummaryCard(
//                kind = WalletSummaryCardKind.Family,
//                balanceLabel = PreviewWalletSampleFamily.first,
//                balanceAmount = PreviewWalletSampleFamily.second,
//            ) {
//                WalletSummaryFamilySharedFooter(PreviewWalletSampleFamily.third)
//            }
//        }
//    }
//}
