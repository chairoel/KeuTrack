package com.mascill.keutrack.feature.transaction

import com.google.common.truth.Truth.assertThat
import com.mascill.keutrack.core.domain.model.Category
import com.mascill.keutrack.core.domain.model.CategoryType
import com.mascill.keutrack.core.domain.model.Transaction
import com.mascill.keutrack.core.domain.model.TransactionType
import com.mascill.keutrack.core.domain.model.Wallet
import com.mascill.keutrack.core.domain.model.WalletType
import com.mascill.keutrack.core.domain.usecase.WalletSummary
import com.mascill.keutrack.feature.transaction.presentation.model.TransactionUiMapper
import org.junit.Test
import java.time.Instant

class TransactionUiMapperTest {

    @Test
    fun `active family wallet chip uses wallet name`() {
        val wallet = familyWallet(id = "w-liburan", name = "Liburan")
        val rows =
            TransactionUiMapper.toTransactionRows(
                transactions = listOf(tx(walletId = wallet.id)),
                categoriesById = emptyMap(),
                walletsById = TransactionUiMapper.mapWallets(summary(familyWallets = listOf(wallet))),
            )

        assertThat(rows.single().walletLabel).isEqualTo("Liburan")
    }

    @Test
    fun `active personal wallet chip uses wallet name`() {
        val wallet = personalWallet(id = "w-p", name = "Dompet Utama")
        val rows =
            TransactionUiMapper.toTransactionRows(
                transactions = listOf(tx(walletId = wallet.id)),
                categoriesById = emptyMap(),
                walletsById = TransactionUiMapper.mapWallets(summary(personalWallet = wallet)),
            )

        assertThat(rows.single().walletLabel).isEqualTo("Dompet Utama")
    }

    @Test
    fun `archived family wallet chip is Arsip`() {
        val rows =
            TransactionUiMapper.toTransactionRows(
                transactions = listOf(tx(walletId = "w-arsip")),
                categoriesById = emptyMap(),
                walletsById = emptyMap(),
                archivedFamilyWalletIds = setOf("w-arsip"),
            )

        assertThat(rows.single().walletLabel).isEqualTo("Arsip")
    }

    @Test
    fun `missing wallet chip uses Dompet fallback`() {
        val rows =
            TransactionUiMapper.toTransactionRows(
                transactions = listOf(tx(walletId = "w-missing")),
                categoriesById = emptyMap(),
                walletsById = emptyMap(),
            )

        assertThat(rows.single().walletLabel).isEqualTo("Dompet")
    }

    @Test
    fun `author name is kept for own transactions`() {
        val rows =
            TransactionUiMapper.toTransactionRows(
                transactions = listOf(tx(walletId = "w-p")),
                categoriesById = emptyMap(),
                walletsById = emptyMap(),
                currentUserId = "u",
            )

        assertThat(rows.single().authorName).isEqualTo("Irul")
        assertThat(rows.single().authorLabel).isNull()
    }

    @Test
    fun `transaction row uses the stored category color`() {
        val category =
            Category(
                id = "c",
                walletId = "w-p",
                name = "Makanan",
                icon = "Restaurant",
                color = "#FF7043",
                type = CategoryType.EXPENSE,
            )
        val rows =
            TransactionUiMapper.toTransactionRows(
                transactions = listOf(tx(walletId = "w-p")),
                categoriesById = mapOf(category.id to category),
                walletsById = emptyMap(),
            )

        assertThat(rows.single().categoryColorHex).isEqualTo("#FF7043")
        assertThat(rows.single().categoryIconKey).isEqualTo("Restaurant")
    }

    @Test
    fun `wallet picker options include storage location`() {
        val wallet = familyWallet(id = "w-liburan", name = "Liburan").copy(storageLocation = "BCA")
        val options = TransactionUiMapper.toWalletOptions(summary(familyWallets = listOf(wallet)))

        assertThat(options.single().name).isEqualTo("Liburan")
        assertThat(options.single().storageLocation).isEqualTo("BCA")
    }

    @Test
    fun `mapWallets includes every personal wallet`() {
        val first = personalWallet(id = "w-p1", name = "Dompet Utama")
        val second = personalWallet(id = "w-p2", name = "Dompet Cadangan")
        val map =
            TransactionUiMapper.mapWallets(
                summary(
                    personalWallet = first,
                    personalWallets = listOf(first, second),
                ),
            )

        assertThat(map.keys).containsExactly("w-p1", "w-p2")
    }

    private fun tx(walletId: String) =
        Transaction(
            id = "tx-1",
            walletId = walletId,
            userId = "u",
            type = TransactionType.EXPENSE,
            amount = 40_000L,
            categoryId = "c",
            note = "QA22 Anak Makanan",
            date = Instant.parse("2026-12-24T00:00:00Z"),
            addedByName = "Irul",
        )

    private fun personalWallet(
        id: String,
        name: String,
    ) = Wallet(
        id = id,
        ownerId = "u",
        name = name,
        type = WalletType.PERSONAL,
        balance = 0L,
        createdAt = Instant.parse("2026-08-01T00:00:00Z"),
    )

    private fun familyWallet(
        id: String,
        name: String,
    ) = personalWallet(id, name).copy(
        familyId = "fam-1",
        type = WalletType.FAMILY,
    )

    private fun summary(
        personalWallet: Wallet? = null,
        personalWallets: List<Wallet> = listOfNotNull(personalWallet),
        familyWallets: List<Wallet> = emptyList(),
    ) = WalletSummary(
        personalWallet = personalWallet,
        familyWallets = familyWallets,
        totalPersonalBalance = 0L,
        totalFamilyBalance = 0L,
        personalWallets = personalWallets,
    )
}
