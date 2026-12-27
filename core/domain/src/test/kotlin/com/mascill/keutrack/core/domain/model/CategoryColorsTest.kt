package com.mascill.keutrack.core.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CategoryColorsTest {

    @Test
    fun `palette matches the default category colors`() {
        assertThat(CategoryColors.hexes)
            .containsExactlyElementsIn(DefaultCategories.templates.map { it.color })
    }

    @Test
    fun `normalize keeps a catalog color and falls back otherwise`() {
        assertThat(CategoryColors.normalize("#ff7043")).isEqualTo("#FF7043")
        assertThat(CategoryColors.normalize("42A5F5")).isEqualTo("#42A5F5")
        assertThat(CategoryColors.normalize("#123456")).isEqualTo(CategoryColors.DEFAULT)
        assertThat(CategoryColors.normalize(null)).isEqualTo(CategoryColors.DEFAULT)
    }
}
