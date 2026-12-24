package com.mascill.keutrack.core.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DefaultCategoriesTest {

    @Test
    fun `personal wallet keeps the legacy ids`() {
        val categories = DefaultCategories.forWallet(wallet(WalletType.PERSONAL))

        assertThat(categories).hasSize(10)
        assertThat(categories.map { it.id }).containsExactlyElementsIn(DefaultCategories.keys)
        assertThat(categories.all { it.familyId == null }).isTrue()
    }

    @Test
    fun `family wallet ids are prefixed with the wallet id`() {
        val categories = DefaultCategories.forWallet(wallet(WalletType.FAMILY))

        assertThat(categories.all { it.id == "w-1_${it.defaultKey}" }).isTrue()
        assertThat(categories.all { it.familyId == "fam-1" }).isTrue()
    }

    @Test
    fun `budget key ignores the wallet prefix`() {
        assertThat(DefaultCategories.budgetKey("w-1_cat_makanan")).isEqualTo("cat_makanan")
        assertThat(DefaultCategories.budgetKey("cat_makanan")).isEqualTo("cat_makanan")
        assertThat(DefaultCategories.budgetKey("custom-uuid")).isEqualTo("custom-uuid")
    }

    @Test
    fun `only legacy family ids are rewritten`() {
        assertThat(DefaultCategories.scopedId("cat_gaji", "w-1", "fam-1"))
            .isEqualTo("w-1_cat_gaji")
        assertThat(DefaultCategories.scopedId("cat_gaji", "w-1", null)).isEqualTo("cat_gaji")
        assertThat(DefaultCategories.scopedId("w-1_cat_gaji", "w-1", "fam-1"))
            .isEqualTo("w-1_cat_gaji")
    }

    private fun wallet(type: WalletType) = Wallet(
        id = "w-1",
        ownerId = "u-1",
        familyId = "fam-1".takeIf { type == WalletType.FAMILY },
        name = "w",
        type = type,
        balance = 0L,
    )
}
