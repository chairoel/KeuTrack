package com.mascill.keutrack.feature.dashboard

import com.google.common.truth.Truth.assertThat
import com.mascill.keutrack.core.domain.model.Budget
import com.mascill.keutrack.core.domain.model.Category
import com.mascill.keutrack.core.domain.model.CategoryType
import com.mascill.keutrack.core.domain.model.Transaction
import com.mascill.keutrack.core.domain.model.TransactionType
import com.mascill.keutrack.feature.dashboard.presentation.wallet.WalletBudgetBarTone
import com.mascill.keutrack.feature.dashboard.presentation.wallet.WalletBudgetUiMapper
import org.junit.Test
import java.time.Instant

class WalletBudgetUiMapperTest {

    @Test
    fun `rows use wallet spent against wallet budget limit`() {
        val rows =
            WalletBudgetUiMapper.toRows(
                walletId = "w-anak",
                categories = listOf(category("w-anak_cat_makanan", "Makanan")),
                budgets =
                    listOf(
                        Budget(
                            id = "b-1",
                            userId = "u-1",
                            familyId = "fam-1",
                            categoryId = "w-anak_cat_makanan",
                            limit = 300_000L,
                            spent = 10L,
                            month = "2026-08",
                            walletId = "w-anak",
                        ),
                    ),
                transactions =
                    listOf(
                        expense(amount = 120_000L, categoryId = "w-anak_cat_makanan"),
                    ),
            )

        assertThat(rows).hasSize(1)
        assertThat(rows.first().spentLabel).isEqualTo("Rp 120.000")
        assertThat(rows.first().capLabel).isEqualTo("Rp 300.000")
        assertThat(rows.first().tone).isEqualTo(WalletBudgetBarTone.Success)
        assertThat(rows.first().hasLimit).isTrue()
        assertThat(rows.first().muted).isFalse()
        assertThat(rows.first().barColorHex).isEqualTo("#FF7043")
    }

    @Test
    fun `custom category can appear on wallet budget rows`() {
        val rows =
            WalletBudgetUiMapper.toRows(
                walletId = "w-anak",
                categories = listOf(category("custom-1", "Uang Saku")),
                budgets = emptyList(),
                transactions = listOf(expense(amount = 20_000L, categoryId = "custom-1")),
            )

        assertThat(rows.single().title).isEqualTo("Uang Saku")
        assertThat(rows.single().hasLimit).isFalse()
        assertThat(rows.single().muted).isTrue()
    }

    private fun category(id: String, name: String) =
        Category(
            id = id,
            walletId = "w-anak",
            name = name,
            icon = "Restaurant",
            color = "#FF7043",
            type = CategoryType.EXPENSE,
        )

    private fun expense(amount: Long, categoryId: String) =
        Transaction(
            id = "tx-$amount",
            walletId = "w-anak",
            userId = "u-1",
            familyId = "fam-1",
            type = TransactionType.EXPENSE,
            amount = amount,
            categoryId = categoryId,
            date = Instant.parse("2026-08-15T12:00:00Z"),
            addedByName = "Irul",
        )
}
