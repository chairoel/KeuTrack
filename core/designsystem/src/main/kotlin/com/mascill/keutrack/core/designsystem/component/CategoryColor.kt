package com.mascill.keutrack.core.designsystem.component

import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color

private const val FALLBACK_CATEGORY_COLOR = 0xFF78909C

/** Parses a stored category hex color. Invalid values fall back to Lainnya gray. */
fun parseCategoryColor(hex: String?): Color =
    try {
        val raw = hex?.trim().orEmpty()
        if (raw.isEmpty()) {
            Color(FALLBACK_CATEGORY_COLOR)
        } else {
            val normalized = if (raw.startsWith("#")) raw else "#$raw"
            Color(AndroidColor.parseColor(normalized))
        }
    } catch (_: IllegalArgumentException) {
        Color(FALLBACK_CATEGORY_COLOR)
    }
