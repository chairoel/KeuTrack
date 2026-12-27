package com.mascill.keutrack.core.domain.model

/**
 * Palette for category colors. Values are the colors already assigned to the
 * default categories so every surface can keep using the same hex strings.
 */
object CategoryColors {

    const val DEFAULT = "#78909C"

    data class Option(
        val hex: String,
        val label: String,
    )

    val options: List<Option> =
        DefaultCategories.templates.map { template ->
            Option(hex = template.color, label = template.name)
        }

    val hexes: Set<String> = options.map { it.hex }.toSet()

    fun normalize(color: String?): String {
        val hex = canonicalize(color) ?: return DEFAULT
        return hex.takeIf { it in hexes } ?: DEFAULT
    }

    private fun canonicalize(color: String?): String? {
        val raw = color?.trim()?.uppercase().orEmpty()
        if (raw.isEmpty()) return null
        return if (raw.startsWith("#")) raw else "#$raw"
    }
}
