package com.mascill.keutrack.core.designsystem.component

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.mascill.keutrack.core.designsystem.theme.KeuTrackTheme

private const val DROPDOWN_PH = 16
private const val DROPDOWN_PV = 14
private const val DROPDOWN_ICON = 20
private const val DROPDOWN_ICON_GAP = 8
private const val DROPDOWN_TITLE_PB = 4
private const val DROPDOWN_MENU_MAX_HEIGHT = 280
private const val DROPDOWN_MENU_GAP = 4
private const val DROPDOWN_MENU_ELEVATION = 8
private const val DROPDOWN_ITEM_PH = 16
private const val DROPDOWN_ITEM_PV = 12
private const val DROPDOWN_CHECK = 18
private const val DROPDOWN_SELECTED_BG_ALPHA = 0.16f
private const val DROPDOWN_CHEVRON_OPEN = 180f
private const val DROPDOWN_CHEVRON_CLOSED = 0f
private const val DROPDOWN_DISABLED_ALPHA = 0.5f

data class KeuTrackDropdownOption(
    val id: String,
    val label: String,
)

@Composable
fun KeuTrackDropdown(
    placeholder: String,
    options: List<KeuTrackDropdownOption>,
    selectedId: String?,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
    locked: Boolean = false,
    contentDescription: String = placeholder,
) {
    val semantic = KeuTrackTheme.semanticColors
    val effects = KeuTrackTheme.effectTokens
    val typography = KeuTrackTheme.typography
    val shapes = KeuTrackTheme.shapeTokens
    val shape = RoundedCornerShape(shapes.radiusMd)
    val density = LocalDensity.current
    var expanded by remember { mutableStateOf(false) }
    var menuWidth by remember { mutableStateOf(0.dp) }
    val selectedLabel = options.firstOrNull { it.id == selectedId }?.label
    val interactive = enabled && !locked
    val triggerBackground = semantic.surfaceContainerHighest
    val triggerBorder =
        when {
            expanded -> semantic.primary
            selectedId != null -> semantic.primary.copy(alpha = 0.45f)
            else -> effects.ghostBorderColor
        }
    val triggerContent =
        if (selectedLabel == null) semantic.onSurfaceVariant else semantic.onSurface

    Column(modifier = modifier.fillMaxWidth()) {
        if (label != null) {
            Text(
                text = label,
                style = typography.bodyRegular12,
                color = semantic.onSurfaceVariant,
                modifier = Modifier.padding(bottom = DROPDOWN_TITLE_PB.dp),
            )
        }
        Box {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coordinates ->
                            menuWidth = with(density) { coordinates.size.width.toDp() }
                        }
                        .clip(shape)
                        .background(triggerBackground)
                        .border(
                            width = effects.ghostBorderWidth,
                            color = triggerBorder,
                            shape = shape,
                        )
                        .alpha(if (enabled) 1f else DROPDOWN_DISABLED_ALPHA)
                        .clickable(enabled = interactive) { expanded = !expanded }
                        .padding(horizontal = DROPDOWN_PH.dp, vertical = DROPDOWN_PV.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DROPDOWN_ICON_GAP.dp),
            ) {
                Text(
                    text = selectedLabel ?: placeholder,
                    style = typography.bodyBold16,
                    color = triggerContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (!locked) {
                    Icon(
                        imageVector = Icons.Filled.ArrowDropDown,
                        contentDescription = contentDescription,
                        tint = triggerContent,
                        modifier =
                            Modifier
                                .size(DROPDOWN_ICON.dp)
                                .rotate(if (expanded) DROPDOWN_CHEVRON_OPEN else DROPDOWN_CHEVRON_CLOSED),
                    )
                }
            }
            if (expanded && interactive && menuWidth > 0.dp) {
                KeuTrackDropdownMenu(
                    options = options,
                    selectedId = selectedId,
                    menuWidth = menuWidth,
                    onSelected = { id ->
                        onSelected(id)
                        expanded = false
                    },
                    onDismiss = { expanded = false },
                )
            }
        }
    }
}

@Composable
private fun KeuTrackDropdownMenu(
    options: List<KeuTrackDropdownOption>,
    selectedId: String?,
    menuWidth: Dp,
    onSelected: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val semantic = KeuTrackTheme.semanticColors
    val effects = KeuTrackTheme.effectTokens
    val typography = KeuTrackTheme.typography
    val shapes = KeuTrackTheme.shapeTokens
    val shape = RoundedCornerShape(shapes.radiusMd)
    val density = LocalDensity.current
    val gapPx = with(density) { DROPDOWN_MENU_GAP.dp.roundToPx() }
    val listState = rememberLazyListState()
    val selectedIndex = options.indexOfFirst { it.id == selectedId }.coerceAtLeast(0)

    LaunchedEffect(selectedIndex, options.size) {
        if (options.isNotEmpty()) {
            listState.scrollToItem(selectedIndex)
        }
    }

    Popup(
        popupPositionProvider = KeuTrackDropdownPositionProvider(gapPx),
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        LazyColumn(
            state = listState,
            modifier =
                Modifier
                    .width(menuWidth)
                    .heightIn(max = DROPDOWN_MENU_MAX_HEIGHT.dp)
                    .shadow(DROPDOWN_MENU_ELEVATION.dp, shape)
                    .clip(shape)
                    .background(semantic.surfaceContainerLowest)
                    .border(
                        width = effects.ghostBorderWidth,
                        color = effects.ghostBorderColor,
                        shape = shape,
                    ),
        ) {
            itemsIndexed(options) { _, option ->
                val optionSelected = option.id == selectedId
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .background(
                                if (optionSelected) {
                                    semantic.primaryContainer.copy(alpha = DROPDOWN_SELECTED_BG_ALPHA)
                                } else {
                                    semantic.surfaceContainerLowest
                                },
                            )
                            .clickable { onSelected(option.id) }
                            .padding(
                                horizontal = DROPDOWN_ITEM_PH.dp,
                                vertical = DROPDOWN_ITEM_PV.dp,
                            ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DROPDOWN_ICON_GAP.dp),
                ) {
                    Text(
                        text = option.label,
                        style = if (optionSelected) typography.bodyBold14 else typography.bodyRegular14,
                        color = if (optionSelected) semantic.primary else semantic.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (optionSelected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = semantic.primary,
                            modifier = Modifier.size(DROPDOWN_CHECK.dp),
                        )
                    }
                }
            }
        }
    }
}

private class KeuTrackDropdownPositionProvider(
    private val gapPx: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val maxX = (windowSize.width - popupContentSize.width).coerceAtLeast(0)
        val x = anchorBounds.left.coerceIn(0, maxX)
        val below = anchorBounds.bottom + gapPx
        val above = anchorBounds.top - popupContentSize.height - gapPx
        val fitsBelow = below + popupContentSize.height <= windowSize.height
        val y =
            when {
                fitsBelow -> below
                above >= 0 -> above
                else -> below.coerceAtMost((windowSize.height - popupContentSize.height).coerceAtLeast(0))
            }
        return IntOffset(x, y)
    }
}

@Preview(showBackground = true, name = "Dropdown — idle")
@Preview(
    showBackground = true,
    name = "Dropdown — idle dark",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun KeuTrackDropdownIdlePreview() {
    KeuTrackTheme {
        KeuTrackDropdown(
            label = "Kategori",
            placeholder = "Pilih kategori",
            options =
                listOf(
                    KeuTrackDropdownOption("makanan", "Makanan"),
                    KeuTrackDropdownOption("transport", "Transport"),
                ),
            selectedId = null,
            onSelected = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true, name = "Dropdown — selected")
@Composable
private fun KeuTrackDropdownSelectedPreview() {
    KeuTrackTheme {
        KeuTrackDropdown(
            label = "Kategori",
            placeholder = "Pilih kategori",
            options =
                listOf(
                    KeuTrackDropdownOption("makanan", "Makanan"),
                    KeuTrackDropdownOption("transport", "Transport"),
                ),
            selectedId = "makanan",
            onSelected = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
