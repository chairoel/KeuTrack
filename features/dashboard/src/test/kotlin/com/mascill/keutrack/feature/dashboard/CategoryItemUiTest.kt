package com.mascill.keutrack.feature.dashboard

import com.google.common.truth.Truth.assertThat
import com.mascill.keutrack.core.domain.model.CategoryType
import com.mascill.keutrack.feature.dashboard.presentation.wallet.CategoryItemUi
import com.mascill.keutrack.feature.dashboard.presentation.wallet.toCategorySections
import org.junit.Test

class CategoryItemUiTest {

    @Test
    fun `sections keep expense income and both categories apart`() {
        val sections =
            listOf(
                item("makanan", CategoryType.EXPENSE),
                item("gaji", CategoryType.INCOME),
                item("anak", CategoryType.EXPENSE),
                item("lainnya", CategoryType.BOTH),
                item("investasi", CategoryType.INCOME),
            ).toCategorySections()

        assertThat(sections.map { it.type })
            .containsExactly(CategoryType.EXPENSE, CategoryType.INCOME, CategoryType.BOTH)
            .inOrder()
        assertThat(sections[0].categories.map { it.id }).containsExactly("makanan", "anak").inOrder()
        assertThat(sections[1].categories.map { it.id }).containsExactly("gaji", "investasi").inOrder()
        assertThat(sections[2].categories.map { it.id }).containsExactly("lainnya")
    }

    @Test
    fun `empty type groups are omitted`() {
        val sections = listOf(item("gaji", CategoryType.INCOME)).toCategorySections()

        assertThat(sections.map { it.type }).containsExactly(CategoryType.INCOME)
    }

    private fun item(
        id: String,
        type: CategoryType,
    ) = CategoryItemUi(
        id = id,
        name = id,
        iconKey = "MoreHoriz",
        colorHex = "#78909C",
        type = type,
        isDefault = false,
        canArchive = true,
    )
}
