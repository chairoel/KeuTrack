package com.mascill.keutrack.core.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CategoryIconsTest {

    @Test
    fun `catalog includes every default category icon`() {
        val defaultIcons = DefaultCategories.templates.map { it.icon }.toSet()

        assertThat(CategoryIcons.keys).containsAtLeastElementsIn(defaultIcons)
    }

    @Test
    fun `normalize keeps a catalog icon and falls back otherwise`() {
        assertThat(CategoryIcons.normalize("Pets")).isEqualTo("Pets")
        assertThat(CategoryIcons.normalize("unknown")).isEqualTo(CategoryIcons.DEFAULT)
        assertThat(CategoryIcons.normalize(null)).isEqualTo(CategoryIcons.DEFAULT)
    }
}
