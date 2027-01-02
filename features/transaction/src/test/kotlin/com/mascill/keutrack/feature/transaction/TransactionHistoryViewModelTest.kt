package com.mascill.keutrack.feature.transaction

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.mascill.keutrack.core.domain.model.Category
import com.mascill.keutrack.core.domain.model.CategoryType
import com.mascill.keutrack.core.domain.model.FamilyGroup
import com.mascill.keutrack.core.domain.model.PeriodPreferences
import com.mascill.keutrack.core.domain.model.PeriodTotals
import com.mascill.keutrack.core.domain.model.Transaction
import com.mascill.keutrack.core.domain.model.TransactionType
import com.mascill.keutrack.core.domain.model.TransactionWriteResult
import com.mascill.keutrack.core.domain.model.User
import com.mascill.keutrack.core.domain.model.Wallet
import com.mascill.keutrack.core.domain.model.WalletType
import com.mascill.keutrack.core.domain.repository.FamilyRepository
import com.mascill.keutrack.core.domain.repository.UserRepository
import com.mascill.keutrack.core.domain.repository.WalletRepository
import com.mascill.keutrack.core.domain.usecase.DeleteTransactionUseCase
import com.mascill.keutrack.core.domain.usecase.ObserveCategoryLookupUseCase
import com.mascill.keutrack.core.domain.usecase.GetPeriodTotalsUseCase
import com.mascill.keutrack.core.domain.usecase.GetTransactionsUseCase
import com.mascill.keutrack.core.domain.usecase.GetWalletSummaryUseCase
import com.mascill.keutrack.core.domain.usecase.ObservePeriodPreferencesUseCase
import com.mascill.keutrack.core.domain.usecase.RetryPendingSyncUseCase
import com.mascill.keutrack.core.domain.usecase.WalletSummary
import com.mascill.keutrack.core.testing.MainDispatcherRule
import com.mascill.keutrack.core.testing.testCommonDispatcher
import com.mascill.keutrack.core.common.utils.PeriodBounds
import com.mascill.keutrack.feature.transaction.presentation.history.TransactionHistoryViewModel
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryPeriodPreset
import com.mascill.keutrack.feature.transaction.presentation.model.HistoryScope
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionHistoryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val userRepository = mockk<UserRepository>()
    private val familyRepository = mockk<FamilyRepository>()
    private val walletRepository = mockk<WalletRepository>()
    private val getTransactions = mockk<GetTransactionsUseCase>()
    private val getPeriodTotals = mockk<GetPeriodTotalsUseCase>()
    private val observeCategoryLookup = mockk<ObserveCategoryLookupUseCase>()
    private val getWalletSummary = mockk<GetWalletSummaryUseCase>()
    private val retryPendingSync = mockk<RetryPendingSyncUseCase>(relaxed = true)
    private val deleteTransaction = mockk<DeleteTransactionUseCase>()
    private val observePeriodPreferences = mockk<ObservePeriodPreferencesUseCase>()

    @Test
    fun `initial state is loading`() = runTest(mainDispatcherRule.testDispatcher) {
        stub(emptyList())
        val vm = createViewModel()
        assertThat(vm.uiState.value.isLoading).isTrue()
    }

    @Test
    fun `empty list emits empty content`() = runTest(mainDispatcherRule.testDispatcher) {
        stub(emptyList())
        val vm = createViewModel()

        vm.uiState.test {
            skipItems(1)
            advanceUntilIdle()
            val state = awaitItem()
            assertThat(state.isLoading).isFalse()
            assertThat(state.items).isEmpty()
            assertThat(state.scope).isEqualTo(HistoryScope.All)
            assertThat(state.periodPreset).isEqualTo(HistoryPeriodPreset.CurrentMonth)
            assertThat(state.hasActivePeriodFilter).isTrue()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `populated list maps transactions`() = runTest(mainDispatcherRule.testDispatcher) {
        stub(
            listOf(
                Transaction(
                    id = "tx-1",
                    walletId = "w-1",
                    userId = "u",
                    type = TransactionType.EXPENSE,
                    amount = 8_000L,
                    categoryId = "c",
                    note = "Kopi",
                    date = Instant.parse("2026-08-01T00:00:00Z"),
                    addedByName = "Irul",
                ),
            ),
        )
        val vm = createViewModel()

        vm.uiState.test {
            skipItems(1)
            advanceUntilIdle()
            val state = awaitItem()
            assertThat(state.items).hasSize(1)
            assertThat(state.items.first().title).isEqualTo("Kopi")
            assertThat(state.items.first().amountLabel).isEqualTo("Rp 8.000")
            assertThat(state.items.first().canEdit).isTrue()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `family row by another member is read only`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(
                transactions =
                    listOf(
                        Transaction(
                            id = "tx-other",
                            walletId = "w-fam",
                            userId = "user-2",
                            familyId = "fam-1",
                            type = TransactionType.EXPENSE,
                            amount = 12_000L,
                            categoryId = "c",
                            note = "Belanja Budi",
                            date = Instant.parse("2026-08-01T00:00:00Z"),
                            addedByName = "Budi",
                        ),
                    ),
                familyId = "fam-1",
                familyOnly = true,
                familyWallets = listOf(familyWallet(id = "w-fam", name = "Liburan")),
            )
            val vm = createViewModel(familyOnly = true)

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                val state = awaitItem()
                assertThat(state.items.first().canEdit).isFalse()
                assertThat(state.items.first().authorLabel).isEqualTo("Budi")
                assertThat(state.items.first().walletLabel).isEqualTo("Liburan")
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `archived family wallet row is labeled Arsip`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(
                transactions =
                    listOf(
                        Transaction(
                            id = "tx-arsip",
                            walletId = "w-arsip",
                            userId = "u",
                            familyId = "fam-1",
                            type = TransactionType.EXPENSE,
                            amount = 40_000L,
                            categoryId = "c",
                            note = "QA22 Anak Makanan",
                            date = Instant.parse("2026-12-24T00:00:00Z"),
                            addedByName = "Irul",
                        ),
                    ),
                familyId = "fam-1",
                familyOnly = true,
                archivedFamilyWalletIds = setOf("w-arsip"),
            )
            val vm = createViewModel(familyOnly = true)

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                val state = awaitItem()
                assertThat(state.items.first().walletLabel).isEqualTo("Arsip")
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `read only tap shows author only notice`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(emptyList())
            val vm = createViewModel()

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                awaitItem()
                vm.onReadOnlyTransactionTapped()
                advanceUntilIdle()
                assertThat(expectMostRecentItem().errorMessage)
                    .isEqualTo("Hanya penulis yang bisa mengubah transaksi ini")
                vm.dismissNotice()
                advanceUntilIdle()
                assertThat(expectMostRecentItem().errorMessage).isNull()
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `onDeleteConfirmed owned transaction calls use case once`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(emptyList())
            val vm = createViewModel()

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                awaitItem()
                vm.onDeleteConfirmed("tx-1")
                advanceUntilIdle()
                val state = expectMostRecentItem()
                assertThat(state.isDeleting).isFalse()
                assertThat(state.errorMessage).isNull()
                cancelAndIgnoreRemainingEvents()
            }

            coVerify(exactly = 1) { deleteTransaction("tx-1") }
        }

    @Test
    fun `onDeleteConfirmed NotOwner shows author only notice`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(emptyList())
            coEvery { deleteTransaction(any()) } returns TransactionWriteResult.Error.NotOwner
            val vm = createViewModel()

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                awaitItem()
                vm.onDeleteConfirmed("tx-other")
                advanceUntilIdle()
                val state = expectMostRecentItem()
                assertThat(state.isDeleting).isFalse()
                assertThat(state.errorMessage)
                    .isEqualTo("Hanya penulis yang bisa mengubah transaksi ini")
                cancelAndIgnoreRemainingEvents()
            }

            coVerify(exactly = 1) { deleteTransaction("tx-other") }
        }

    @Test
    fun `onDeleteConfirmed unknown error shows delete failed notice`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(emptyList())
            coEvery { deleteTransaction(any()) } returns
                TransactionWriteResult.Error.Unknown(IllegalStateException("boom"))
            val vm = createViewModel()

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                awaitItem()
                vm.onDeleteConfirmed("tx-1")
                advanceUntilIdle()
                val state = expectMostRecentItem()
                assertThat(state.isDeleting).isFalse()
                assertThat(state.errorMessage).isEqualTo("boom")
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `onDeleteConfirmed blank id is ignored`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(emptyList())
            val vm = createViewModel()
            advanceUntilIdle()

            vm.onDeleteConfirmed("  ")
            advanceUntilIdle()

            assertThat(vm.uiState.value.isDeleting).isFalse()
            assertThat(vm.uiState.value.errorMessage).isNull()
            coVerify(exactly = 0) { deleteTransaction(any()) }
        }

    @Test
    fun `family only loads transactions for current family`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(
                transactions =
                    listOf(
                        Transaction(
                            id = "tx-fam",
                            walletId = "w-fam",
                            userId = "u",
                            familyId = "fam-1",
                            type = TransactionType.EXPENSE,
                            amount = 12_000L,
                            categoryId = "c",
                            note = "Belanja keluarga",
                            date = Instant.parse("2026-08-01T00:00:00Z"),
                            addedByName = "Irul",
                        ),
                    ),
                familyId = "fam-1",
                familyOnly = true,
            )
            val vm = createViewModel(familyOnly = true)

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                val state = awaitItem()
                assertThat(state.scope).isEqualTo(HistoryScope.Family)
                assertThat(state.items).hasSize(1)
                assertThat(state.items.first().title).isEqualTo("Belanja keluarga")
                cancelAndIgnoreRemainingEvents()
            }

            val monthRange = currentPeriodRange()
            verify {
                getTransactions(
                    match { params ->
                        params.familyId == "fam-1" &&
                            params.limit == 200 &&
                            params.startDate == monthRange.start &&
                            params.endDate == monthRange.endInclusive
                    },
                )
            }
        }

    @Test
    fun `family only without family emits empty list`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(emptyList(), familyId = null, familyOnly = true)
            val vm = createViewModel(familyOnly = true)

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                val state = awaitItem()
                assertThat(state.scope).isEqualTo(HistoryScope.Family)
                assertThat(state.items).isEmpty()
                cancelAndIgnoreRemainingEvents()
            }

            verify(exactly = 0) { getTransactions(any()) }
            verify(exactly = 0) { getPeriodTotals(any()) }
        }

    @Test
    fun `personal only loads transactions for personal wallet`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(
                transactions =
                    listOf(
                        Transaction(
                            id = "tx-p",
                            walletId = "w-p",
                            userId = "u",
                            type = TransactionType.EXPENSE,
                            amount = 9_000L,
                            categoryId = "c",
                            note = "Kopi personal",
                            date = Instant.parse("2026-08-01T00:00:00Z"),
                            addedByName = "Irul",
                        ),
                    ),
                personalOnly = true,
                personalWalletId = "w-p",
            )
            val vm = createViewModel(personalOnly = true)

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                val state = awaitItem()
                assertThat(state.scope).isEqualTo(HistoryScope.Personal)
                assertThat(state.items).hasSize(1)
                assertThat(state.items.first().title).isEqualTo("Kopi personal")
                cancelAndIgnoreRemainingEvents()
            }

            val monthRange = currentPeriodRange()
            verify {
                getTransactions(
                    match { params ->
                        params.walletId == "w-p" &&
                            params.limit == 50 &&
                            params.startDate == monthRange.start &&
                            params.endDate == monthRange.endInclusive
                    },
                )
            }
        }

    @Test
    fun `personal only without wallet emits empty list`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(emptyList(), personalOnly = true)
            val vm = createViewModel(personalOnly = true)

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                val state = awaitItem()
                assertThat(state.scope).isEqualTo(HistoryScope.Personal)
                assertThat(state.items).isEmpty()
                cancelAndIgnoreRemainingEvents()
            }

            verify(exactly = 0) { getTransactions(any()) }
            verify(exactly = 0) { getPeriodTotals(any()) }
        }

    @Test
    fun `wallet scope loads transactions for that wallet`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(
                transactions =
                    listOf(
                        Transaction(
                            id = "tx-w",
                            walletId = "w-anak",
                            userId = "u",
                            familyId = "fam-1",
                            type = TransactionType.EXPENSE,
                            amount = 15_000L,
                            categoryId = "c",
                            note = "Jajan",
                            date = Instant.parse("2026-08-01T00:00:00Z"),
                            addedByName = "Irul",
                        ),
                    ),
                familyId = "fam-1",
                family = familyGroup(),
                familyWallets = listOf(familyWallet(id = "w-anak", name = "Anak")),
                scopedWallet = familyWallet(id = "w-anak", name = "Anak"),
            )
            val vm = createViewModel(walletId = "w-anak")

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                val state = awaitItem()
                assertThat(state.scope).isEqualTo(HistoryScope.Wallet)
                assertThat(state.walletName).isEqualTo("Anak")
                assertThat(state.items).hasSize(1)
                assertThat(state.items.first().title).isEqualTo("Jajan")
                assertThat(state.items.first().authorName).isEqualTo("Irul")
                assertThat(state.authorOptions).isNotEmpty()
                cancelAndIgnoreRemainingEvents()
            }

            verify {
                getTransactions(
                    match { params ->
                        params.walletId == "w-anak" &&
                            params.familyId == null &&
                            params.limit == 200
                    },
                )
            }
            verify {
                getPeriodTotals(
                    match { params ->
                        params.walletId == "w-anak" && params.familyId == null
                    },
                )
            }
        }

    @Test
    fun `personal wallet scope has no author chips`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(
                emptyList(),
                familyId = "fam-1",
                family = familyGroup(),
                personalWalletId = "w-p",
                scopedWallet = personalWallet("w-p"),
            )
            val vm = createViewModel(walletId = "w-p")

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                val state = awaitItem()
                assertThat(state.scope).isEqualTo(HistoryScope.Wallet)
                assertThat(state.walletName).isEqualTo("Dompet Utama")
                assertThat(state.authorOptions).isEmpty()
                cancelAndIgnoreRemainingEvents()
            }

            verify {
                getTransactions(
                    match { params ->
                        params.walletId == "w-p" &&
                            params.userId == null &&
                            params.limit == 50
                    },
                )
            }
        }

    @Test
    fun `last 7 days uses inclusive local date range`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(emptyList())
            val vm = createViewModel()
            val range =
                PeriodBounds.ofLocalDates(
                    LocalDate.now().minusDays(6),
                    LocalDate.now(),
                )

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                awaitItem()
                vm.onPeriodPresetSelected(HistoryPeriodPreset.Last7Days)
                advanceUntilIdle()
                val state = expectMostRecentItem()
                assertThat(state.periodPreset).isEqualTo(HistoryPeriodPreset.Last7Days)
                assertThat(state.hasActivePeriodFilter).isTrue()
                cancelAndIgnoreRemainingEvents()
            }

            verify {
                getTransactions(
                    match { params ->
                        params.startDate == range.start && params.endDate == range.endInclusive
                    },
                )
            }
        }

    @Test
    fun `all preset uses null date bounds`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(emptyList())
            val vm = createViewModel()

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                awaitItem()
                vm.onPeriodPresetSelected(HistoryPeriodPreset.Last7Days)
                advanceUntilIdle()
                expectMostRecentItem()
                vm.onPeriodPresetSelected(HistoryPeriodPreset.All)
                advanceUntilIdle()
                val state = expectMostRecentItem()
                assertThat(state.periodPreset).isEqualTo(HistoryPeriodPreset.All)
                assertThat(state.hasActivePeriodFilter).isFalse()
                cancelAndIgnoreRemainingEvents()
            }

            verify {
                getTransactions(
                    match { params ->
                        params.startDate == null && params.endDate == null
                    },
                )
            }
        }

    @Test
    fun `custom from after to is rejected`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(emptyList())
            val vm = createViewModel()
            val today = LocalDate.now()

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                awaitItem()
                vm.onCustomRangeConfirmed(today, today.minusDays(1))
                advanceUntilIdle()
                val state = expectMostRecentItem()
                assertThat(state.periodPreset).isEqualTo(HistoryPeriodPreset.CurrentMonth)
                assertThat(state.hasActivePeriodFilter).isTrue()
                assertThat(state.periodRangeError).isNotEmpty()
                cancelAndIgnoreRemainingEvents()
            }

            val monthRange = currentPeriodRange()
            verify {
                getTransactions(
                    match { params ->
                        params.startDate == monthRange.start &&
                            params.endDate == monthRange.endInclusive
                    },
                )
            }
            verify {
                getPeriodTotals(
                    match { params ->
                        params.startDate == monthRange.start &&
                            params.endDate == monthRange.endInclusive
                    },
                )
            }
        }

    @Test
    fun `custom range applies inclusive bounds`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(emptyList())
            val vm = createViewModel()
            val from = LocalDate.now().minusDays(3)
            val to = LocalDate.now()
            val range = PeriodBounds.ofLocalDates(from, to)

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                awaitItem()
                vm.onCustomRangeConfirmed(from, to)
                advanceUntilIdle()
                val state = expectMostRecentItem()
                assertThat(state.periodPreset).isEqualTo(HistoryPeriodPreset.Custom)
                assertThat(state.customFrom).isEqualTo(from)
                assertThat(state.customTo).isEqualTo(to)
                assertThat(state.hasActivePeriodFilter).isTrue()
                cancelAndIgnoreRemainingEvents()
            }

            verify {
                getTransactions(
                    match { params ->
                        params.startDate == range.start && params.endDate == range.endInclusive
                    },
                )
            }
        }

    @Test
    fun `restores custom period from SavedStateHandle`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val from = LocalDate.of(2026, 8, 12)
            val to = LocalDate.of(2026, 8, 20)
            val range = PeriodBounds.ofLocalDates(from, to)
            stub(emptyList())
            val vm =
                createViewModel(
                    extraState =
                        mapOf(
                            "periodPreset" to HistoryPeriodPreset.Custom.name,
                            "customFromEpochDay" to from.toEpochDay(),
                            "customToEpochDay" to to.toEpochDay(),
                        ),
                )

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                val state = awaitItem()
                assertThat(state.periodPreset).isEqualTo(HistoryPeriodPreset.Custom)
                assertThat(state.customFrom).isEqualTo(from)
                assertThat(state.customTo).isEqualTo(to)
                cancelAndIgnoreRemainingEvents()
            }

            verify {
                getTransactions(
                    match { params ->
                        params.startDate == range.start && params.endDate == range.endInclusive
                    },
                )
            }
        }

    @Test
    fun `personal current month applies wallet and month range`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(emptyList(), personalOnly = true, personalWalletId = "w-p")
            val vm = createViewModel(personalOnly = true)
            val monthRange = currentPeriodRange()

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                val state = awaitItem()
                assertThat(state.periodPreset).isEqualTo(HistoryPeriodPreset.CurrentMonth)
                cancelAndIgnoreRemainingEvents()
            }

            verify {
                getTransactions(
                    match { params ->
                        params.walletId == "w-p" &&
                            params.startDate == monthRange.start &&
                            params.endDate == monthRange.endInclusive &&
                            params.limit == 50
                    },
                )
            }
        }

    @Test
    fun `all scope default uses unscoped current period totals`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(emptyList())
            val vm = createViewModel()
            val monthRange = currentPeriodRange()

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                val state = awaitItem()
                assertThat(state.incomeTotal).isEqualTo(0L)
                assertThat(state.expenseTotal).isEqualTo(0L)
                cancelAndIgnoreRemainingEvents()
            }

            verify {
                getPeriodTotals(
                    match { params ->
                        params.walletId == null &&
                            params.familyId == null &&
                            params.startDate == monthRange.start &&
                            params.endDate == monthRange.endInclusive
                    },
                )
            }
        }

    @Test
    fun `personal last 7 days totals use wallet and date range`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(emptyList(), personalOnly = true, personalWalletId = "w-p")
            val vm = createViewModel(personalOnly = true)
            val range =
                PeriodBounds.ofLocalDates(
                    LocalDate.now().minusDays(6),
                    LocalDate.now(),
                )

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                awaitItem()
                vm.onPeriodPresetSelected(HistoryPeriodPreset.Last7Days)
                advanceUntilIdle()
                cancelAndIgnoreRemainingEvents()
            }

            verify {
                getPeriodTotals(
                    match { params ->
                        params.walletId == "w-p" &&
                            params.familyId == null &&
                            params.startDate == range.start &&
                            params.endDate == range.endInclusive
                    },
                )
            }
        }

    @Test
    fun `family scope totals use familyId`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(emptyList(), familyId = "fam-1", familyOnly = true)
            val vm = createViewModel(familyOnly = true)

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                awaitItem()
                cancelAndIgnoreRemainingEvents()
            }

            val monthRange = currentPeriodRange()
            verify {
                getPeriodTotals(
                    match { params ->
                        params.familyId == "fam-1" &&
                            params.walletId == null &&
                            params.startDate == monthRange.start &&
                            params.endDate == monthRange.endInclusive
                    },
                )
            }
        }

    @Test
    fun `totals come from period use case not list sum`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(
                transactions =
                    listOf(
                        Transaction(
                            id = "tx-1",
                            walletId = "w-1",
                            userId = "u",
                            type = TransactionType.INCOME,
                            amount = 8_000L,
                            categoryId = "c",
                            note = "Kopi",
                            date = Instant.parse("2026-08-01T00:00:00Z"),
                            addedByName = "Irul",
                        ),
                    ),
                periodTotals = PeriodTotals(incomeTotal = 1_000_000L, expenseTotal = 250_000L),
            )
            val vm = createViewModel()

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                val state = awaitItem()
                assertThat(state.items).hasSize(1)
                assertThat(state.incomeTotal).isEqualTo(1_000_000L)
                assertThat(state.expenseTotal).isEqualTo(250_000L)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `family author filter forwards userId to list and totals`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(
                emptyList(),
                familyId = "fam-1",
                familyOnly = true,
                family = familyGroup(),
            )
            val vm = createViewModel(familyOnly = true)

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                val loaded = awaitItem()
                assertThat(loaded.authorOptions.map { it.userId })
                    .containsExactly(null, "u", "user-2")
                    .inOrder()
                assertThat(loaded.authorUserId).isNull()
                vm.onAuthorSelected("user-2")
                advanceUntilIdle()
                val filtered = expectMostRecentItem()
                assertThat(filtered.authorUserId).isEqualTo("user-2")
                assertThat(filtered.hasActiveAuthorFilter).isTrue()
                assertThat(filtered.selectedAuthorLabel).isEqualTo("Budi")
                cancelAndIgnoreRemainingEvents()
            }

            verify {
                getTransactions(
                    match { params ->
                        params.familyId == "fam-1" &&
                            params.walletId == null &&
                            params.userId == "user-2"
                    },
                )
            }
            verify {
                getPeriodTotals(
                    match { params ->
                        params.familyId == "fam-1" &&
                            params.walletId == null &&
                            params.userId == "user-2"
                    },
                )
            }
        }

    @Test
    fun `family author Semua after filter clears userId on both use cases`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(
                emptyList(),
                familyId = "fam-1",
                familyOnly = true,
                family = familyGroup(),
            )
            val txParams = mutableListOf<GetTransactionsUseCase.Params>()
            val totalParams = mutableListOf<GetPeriodTotalsUseCase.Params>()
            every { getTransactions(any()) } answers {
                txParams.add(firstArg())
                flowOf(emptyList())
            }
            every { getPeriodTotals(any()) } answers {
                totalParams.add(firstArg())
                flowOf(PeriodTotals())
            }
            val vm = createViewModel(familyOnly = true)

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                awaitItem()
                vm.onAuthorSelected("user-2")
                advanceUntilIdle()
                vm.onClearAuthorFilter()
                advanceUntilIdle()
                val state = expectMostRecentItem()
                assertThat(state.authorUserId).isNull()
                assertThat(state.hasActiveAuthorFilter).isFalse()
                cancelAndIgnoreRemainingEvents()
            }

            assertThat(txParams.any { it.userId == "user-2" }).isTrue()
            assertThat(txParams.last().userId).isNull()
            assertThat(txParams.last().familyId).isEqualTo("fam-1")
            assertThat(totalParams.any { it.userId == "user-2" }).isTrue()
            assertThat(totalParams.last().userId).isNull()
            assertThat(totalParams.last().familyId).isEqualTo("fam-1")
        }

    @Test
    fun `restores author filter from SavedStateHandle`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(
                emptyList(),
                familyId = "fam-1",
                familyOnly = true,
                family = familyGroup(),
            )
            val vm =
                createViewModel(
                    familyOnly = true,
                    extraState = mapOf("authorUserId" to "user-2"),
                )

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                val state = awaitItem()
                assertThat(state.authorUserId).isEqualTo("user-2")
                assertThat(state.hasActiveAuthorFilter).isTrue()
                cancelAndIgnoreRemainingEvents()
            }

            verify {
                getTransactions(
                    match { params ->
                        params.familyId == "fam-1" && params.userId == "user-2"
                    },
                )
            }
            verify {
                getPeriodTotals(
                    match { params ->
                        params.familyId == "fam-1" && params.userId == "user-2"
                    },
                )
            }
        }

    @Test
    fun `personal only hides author chips and queries without userId`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(emptyList(), personalOnly = true, personalWalletId = "w-p")
            val vm = createViewModel(personalOnly = true)

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                val state = awaitItem()
                assertThat(state.scope).isEqualTo(HistoryScope.Personal)
                assertThat(state.authorOptions).isEmpty()
                assertThat(state.hasActiveAuthorFilter).isFalse()
                cancelAndIgnoreRemainingEvents()
            }

            verify {
                getTransactions(
                    match { params ->
                        params.walletId == "w-p" && params.userId == null
                    },
                )
            }
        }

    @Test
    fun `family without familyId does not query and hides author chips`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(emptyList(), familyId = null, familyOnly = true)
            val vm = createViewModel(familyOnly = true)

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                val state = awaitItem()
                assertThat(state.scope).isEqualTo(HistoryScope.Family)
                assertThat(state.items).isEmpty()
                assertThat(state.authorOptions).isEmpty()
                cancelAndIgnoreRemainingEvents()
            }

            verify(exactly = 0) { getTransactions(any()) }
            verify(exactly = 0) { getPeriodTotals(any()) }
        }

    @Test
    fun `personal category filter forwards categoryIds to list and totals`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(
                emptyList(),
                personalOnly = true,
                personalWalletId = "w-p",
                categories = listOf(personalCategory()),
            )
            val vm = createViewModel(personalOnly = true)

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                val loaded = awaitItem()
                assertThat(loaded.categoryOptions.map { it.key })
                    .containsExactly(null, "default:cat_makanan")
                    .inOrder()
                vm.onCategorySelected("default:cat_makanan")
                advanceUntilIdle()
                val filtered = expectMostRecentItem()
                assertThat(filtered.categoryKey).isEqualTo("default:cat_makanan")
                assertThat(filtered.hasActiveCategoryFilter).isTrue()
                assertThat(filtered.selectedCategoryLabel).isEqualTo("Makanan")
                cancelAndIgnoreRemainingEvents()
            }

            verify {
                getTransactions(
                    match { params ->
                        params.walletId == "w-p" &&
                            params.categoryIds == listOf("cat_makanan")
                    },
                )
            }
            verify {
                getPeriodTotals(
                    match { params ->
                        params.walletId == "w-p" &&
                            params.categoryIds == listOf("cat_makanan")
                    },
                )
            }
        }

    @Test
    fun `family category filter groups default ids across wallets`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(
                emptyList(),
                familyId = "fam-1",
                familyOnly = true,
                family = familyGroup(),
                familyWallets =
                    listOf(
                        familyWallet(id = "w-fam", name = "Liburan"),
                        familyWallet(id = "w-anak", name = "Anak"),
                    ),
                categories =
                    listOf(
                        familyCategory(walletId = "w-fam"),
                        familyCategory(walletId = "w-anak"),
                    ),
            )
            val vm = createViewModel(familyOnly = true)

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                val loaded = awaitItem()
                assertThat(loaded.categoryOptions.map { it.label })
                    .containsExactly("Semua", "Makanan")
                    .inOrder()
                vm.onCategorySelected("default:cat_makanan")
                advanceUntilIdle()
                cancelAndIgnoreRemainingEvents()
            }

            verify {
                getTransactions(
                    match { params ->
                        params.familyId == "fam-1" &&
                            params.categoryIds.containsAll(
                                listOf("w-fam_cat_makanan", "w-anak_cat_makanan"),
                            ) &&
                            params.categoryIds.size == 2
                    },
                )
            }
            verify {
                getPeriodTotals(
                    match { params ->
                        params.familyId == "fam-1" &&
                            params.categoryIds.containsAll(
                                listOf("w-fam_cat_makanan", "w-anak_cat_makanan"),
                            )
                    },
                )
            }
        }

    @Test
    fun `category Semua after filter clears categoryIds on both use cases`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(
                emptyList(),
                personalOnly = true,
                personalWalletId = "w-p",
                categories = listOf(personalCategory()),
            )
            val txParams = mutableListOf<GetTransactionsUseCase.Params>()
            val totalParams = mutableListOf<GetPeriodTotalsUseCase.Params>()
            every { getTransactions(any()) } answers {
                txParams.add(firstArg())
                flowOf(emptyList())
            }
            every { getPeriodTotals(any()) } answers {
                totalParams.add(firstArg())
                flowOf(PeriodTotals())
            }
            val vm = createViewModel(personalOnly = true)

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                awaitItem()
                vm.onCategorySelected("default:cat_makanan")
                advanceUntilIdle()
                vm.onClearCategoryFilter()
                advanceUntilIdle()
                val state = expectMostRecentItem()
                assertThat(state.categoryKey).isNull()
                assertThat(state.hasActiveCategoryFilter).isFalse()
                cancelAndIgnoreRemainingEvents()
            }

            assertThat(txParams.any { it.categoryIds == listOf("cat_makanan") }).isTrue()
            assertThat(txParams.last().categoryIds).isEmpty()
            assertThat(totalParams.any { it.categoryIds == listOf("cat_makanan") }).isTrue()
            assertThat(totalParams.last().categoryIds).isEmpty()
        }

    @Test
    fun `restores category filter from SavedStateHandle`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(
                emptyList(),
                personalOnly = true,
                personalWalletId = "w-p",
                categories = listOf(personalCategory()),
            )
            val vm =
                createViewModel(
                    personalOnly = true,
                    extraState = mapOf("categoryKey" to "default:cat_makanan"),
                )

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                val state = awaitItem()
                assertThat(state.categoryKey).isEqualTo("default:cat_makanan")
                assertThat(state.hasActiveCategoryFilter).isTrue()
                cancelAndIgnoreRemainingEvents()
            }

            verify {
                getTransactions(
                    match { params ->
                        params.walletId == "w-p" &&
                            params.categoryIds == listOf("cat_makanan")
                    },
                )
            }
        }

    @Test
    fun `wallet scope category chips stay on that wallet`() =
        runTest(mainDispatcherRule.testDispatcher) {
            stub(
                emptyList(),
                familyId = "fam-1",
                family = familyGroup(),
                familyWallets = listOf(familyWallet(id = "w-anak", name = "Anak")),
                scopedWallet = familyWallet(id = "w-anak", name = "Anak"),
                categories =
                    listOf(
                        familyCategory(walletId = "w-anak"),
                        familyCategory(walletId = "w-fam"),
                        personalCategory(),
                    ),
            )
            val vm = createViewModel(walletId = "w-anak")

            vm.uiState.test {
                skipItems(1)
                advanceUntilIdle()
                val state = awaitItem()
                assertThat(state.categoryOptions.map { it.key })
                    .containsExactly(null, "default:cat_makanan")
                    .inOrder()
                vm.onCategorySelected("default:cat_makanan")
                advanceUntilIdle()
                cancelAndIgnoreRemainingEvents()
            }

            verify {
                getTransactions(
                    match { params ->
                        params.walletId == "w-anak" &&
                            params.categoryIds == listOf("w-anak_cat_makanan")
                    },
                )
            }
        }

    private fun stub(
        transactions: List<Transaction>,
        familyId: String? = null,
        familyOnly: Boolean = false,
        personalOnly: Boolean = false,
        personalWalletId: String? = null,
        periodTotals: PeriodTotals = PeriodTotals(),
        family: FamilyGroup? = null,
        familyWallets: List<Wallet> = emptyList(),
        archivedFamilyWalletIds: Set<String> = emptySet(),
        scopedWallet: Wallet? = null,
        categories: List<Category> = emptyList(),
    ) {
        every { userRepository.getCurrentUser() } returns flowOf(
            User("u", "Irul", "a@b.c", null, familyId = familyId),
        )
        val shouldLoadTransactions =
            when {
                familyOnly -> !familyId.isNullOrBlank()
                personalOnly -> !personalWalletId.isNullOrBlank()
                else -> true
            }
        if (shouldLoadTransactions) {
            every { getTransactions(any()) } returns flowOf(transactions)
            every { getPeriodTotals(any()) } returns flowOf(periodTotals)
        }
        every { observeCategoryLookup() } returns flowOf(categories)
        every { getWalletSummary() } returns flowOf(
            WalletSummary(
                personalWallet = personalWalletId?.let { personalWallet(it) },
                familyWallets = familyWallets,
                totalPersonalBalance = 0L,
                totalFamilyBalance = 0L,
                archivedFamilyWalletIds = archivedFamilyWalletIds,
            ),
        )
        every { observePeriodPreferences() } returns flowOf(PeriodPreferences())
        every { familyRepository.observeCurrentFamily() } returns flowOf(family)
        every { walletRepository.observeWalletById(any()) } returns flowOf(scopedWallet)
        coEvery { deleteTransaction(any()) } returns TransactionWriteResult.Success
    }

    private fun createViewModel(
        familyOnly: Boolean = false,
        personalOnly: Boolean = false,
        walletId: String? = null,
        extraState: Map<String, Any> = emptyMap(),
    ) = TransactionHistoryViewModel(
        savedStateHandle = SavedStateHandle(
            buildMap {
                put("familyOnly", familyOnly)
                put("personalOnly", personalOnly)
                if (!walletId.isNullOrBlank()) put("walletId", walletId)
                putAll(extraState)
            },
        ),
        userRepository = userRepository,
        familyRepository = familyRepository,
        walletRepository = walletRepository,
        getTransactions = getTransactions,
        getPeriodTotals = getPeriodTotals,
        observeCategoryLookup = observeCategoryLookup,
        getWalletSummary = getWalletSummary,
        retryPendingSync = retryPendingSync,
        deleteTransaction = deleteTransaction,
        observePeriodPreferences = observePeriodPreferences,
        dispatcher = testCommonDispatcher(mainDispatcherRule.testDispatcher),
    )

    private fun currentPeriodRange() =
        PeriodBounds.containing(LocalDate.now(), PeriodPreferences.DEFAULT_CYCLE_START_DAY)
            .toInstantRange()

    private fun familyGroup(
        id: String = "fam-1",
        memberIds: List<String> = listOf("u", "user-2"),
        memberNames: Map<String, String> = mapOf("u" to "Irul", "user-2" to "Budi"),
    ) = FamilyGroup(
        id = id,
        name = "Keluarga Irul",
        inviteCode = "KEU-ABC-DEF",
        ownerId = "u",
        memberIds = memberIds,
        memberNames = memberNames,
        createdAt = Instant.parse("2026-08-01T00:00:00Z"),
    )

    private fun personalWallet(id: String) = Wallet(
        id = id,
        ownerId = "u",
        name = "Dompet Utama",
        type = WalletType.PERSONAL,
        balance = 0L,
    )

    private fun familyWallet(
        id: String,
        name: String,
    ) = personalWallet(id).copy(
        familyId = "fam-1",
        name = name,
        type = WalletType.FAMILY,
    )

    private fun personalCategory() = Category(
        id = "cat_makanan",
        walletId = "w-p",
        userId = "u",
        name = "Makanan",
        icon = "Restaurant",
        color = "#FF7043",
        type = CategoryType.EXPENSE,
        isDefault = true,
        defaultKey = "cat_makanan",
    )

    private fun familyCategory(walletId: String) = Category(
        id = "${walletId}_cat_makanan",
        walletId = walletId,
        userId = "u",
        familyId = "fam-1",
        name = "Makanan",
        icon = "Restaurant",
        color = "#FF7043",
        type = CategoryType.EXPENSE,
        isDefault = true,
        defaultKey = "cat_makanan",
    )
}
