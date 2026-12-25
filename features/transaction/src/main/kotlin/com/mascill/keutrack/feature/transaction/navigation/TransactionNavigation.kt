package com.mascill.keutrack.feature.transaction.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import com.mascill.keutrack.feature.transaction.presentation.NewEntryRouting
import com.mascill.keutrack.feature.transaction.presentation.history.AllHistoryRouting
import com.mascill.keutrack.feature.transaction.presentation.history.FamilyHistoryRouting
import com.mascill.keutrack.feature.transaction.presentation.history.PersonalHistoryRouting
import com.mascill.keutrack.feature.transaction.presentation.history.WalletHistoryRouting
import kotlinx.serialization.Serializable

@Serializable
data class TransactionRoute(val transactionId: String? = null)

@Serializable
data class TransactionHistoryRoute(
    val familyOnly: Boolean = false,
    val personalOnly: Boolean = false,
)

@Serializable
data class PersonalHistoryRoute(
    val personalOnly: Boolean = true,
)

@Serializable
data class FamilyHistoryRoute(
    val familyOnly: Boolean = true,
)

@Serializable
data class WalletHistoryRoute(
    val walletId: String,
)

object TransactionDeepLinks {
    const val SCHEME = "keutrack"
    const val TRANSACTION = "keutrack://transaction/{transactionId}"
    const val TRANSACTION_NEW = "keutrack://transaction"
    const val HISTORY = "keutrack://transactions"
}

fun NavController.navigateToTransaction(
    transactionId: String? = null,
    navOptions: NavOptions? = null,
) = navigate(route = TransactionRoute(transactionId = transactionId), navOptions = navOptions)

fun NavController.navigateToTransactionHistory(
    navOptions: NavOptions? = null,
) = navigate(route = TransactionHistoryRoute(), navOptions = navOptions)

fun NavController.navigateToPersonalHistory(
    navOptions: NavOptions? = null,
) = navigate(route = PersonalHistoryRoute(), navOptions = navOptions)

fun NavController.navigateToFamilyHistory(
    navOptions: NavOptions? = null,
) = navigate(route = FamilyHistoryRoute(), navOptions = navOptions)

fun NavController.navigateToWalletHistory(
    walletId: String,
    navOptions: NavOptions? = null,
) = navigate(route = WalletHistoryRoute(walletId = walletId), navOptions = navOptions)

fun NavGraphBuilder.transactionGraph(
    onBack: () -> Unit,
    onAddTransaction: () -> Unit = {},
    onEditTransaction: (String) -> Unit = {},
) {
    composable<TransactionRoute>(
        deepLinks = listOf(
            navDeepLink { uriPattern = TransactionDeepLinks.TRANSACTION },
            navDeepLink { uriPattern = TransactionDeepLinks.TRANSACTION_NEW },
        ),
    ) {
        NewEntryRouting(onBack = onBack)
    }
    composable<TransactionHistoryRoute>(
        deepLinks = listOf(
            navDeepLink { uriPattern = TransactionDeepLinks.HISTORY },
        ),
    ) {
        AllHistoryRouting(
            onBack = onBack,
            onAddTransaction = onAddTransaction,
            onTransactionClick = onEditTransaction,
        )
    }
    composable<PersonalHistoryRoute> {
        PersonalHistoryRouting(
            onBack = onBack,
            onAddTransaction = onAddTransaction,
            onTransactionClick = onEditTransaction,
        )
    }
    composable<FamilyHistoryRoute> {
        FamilyHistoryRouting(
            onBack = onBack,
            onAddTransaction = onAddTransaction,
            onTransactionClick = onEditTransaction,
        )
    }
    composable<WalletHistoryRoute> {
        WalletHistoryRouting(
            onBack = onBack,
            onAddTransaction = onAddTransaction,
            onTransactionClick = onEditTransaction,
        )
    }
}
