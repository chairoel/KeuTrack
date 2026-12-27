package com.mascill.keutrack.feature.dashboard.presentation.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import com.mascill.keutrack.feature.dashboard.presentation.DashboardRouting
import com.mascill.keutrack.feature.dashboard.presentation.wallet.CreateFamilyWalletRouting
import com.mascill.keutrack.feature.dashboard.presentation.wallet.ManageCategoriesRouting
import com.mascill.keutrack.feature.dashboard.presentation.wallet.WalletDetailRouting
import kotlinx.serialization.Serializable

@Serializable
object DashboardRoute

@Serializable
data class WalletDetailRoute(val walletId: String)

@Serializable
object CreateFamilyWalletRoute

@Serializable
data class ManageCategoriesRoute(val walletId: String)

fun NavController.navigateToWalletDetail(
    walletId: String,
    navOptions: NavOptions? = null,
) = navigate(route = WalletDetailRoute(walletId = walletId), navOptions = navOptions)

fun NavController.navigateToManageCategories(
    walletId: String,
    navOptions: NavOptions? = null,
) = navigate(route = ManageCategoriesRoute(walletId = walletId), navOptions = navOptions)

fun NavController.navigateToCreateFamilyWallet(
    navOptions: NavOptions? = null,
) = navigate(route = CreateFamilyWalletRoute, navOptions = navOptions)

/**
 * Dashboard tab navigation graph extension.
 * Called from the HomeShell's nested NavHost in the :app module.
 */
fun NavGraphBuilder.dashboardGraph(
    onSettingsClick: () -> Unit = {},
    onAddTransaction: () -> Unit = {},
    onViewAllTransactions: () -> Unit = {},
    onViewAllPersonalHistory: () -> Unit = {},
    onViewAllFamilyHistory: () -> Unit = {},
    onWalletClick: (String) -> Unit = {},
) {
    composable<DashboardRoute> {
        DashboardRouting(
            onSettingsClick = onSettingsClick,
            onAddTransaction = onAddTransaction,
            onViewAllTransactions = onViewAllTransactions,
            onViewAllPersonalHistory = onViewAllPersonalHistory,
            onViewAllFamilyHistory = onViewAllFamilyHistory,
            onWalletClick = onWalletClick,
        )
    }
}

fun NavGraphBuilder.walletGraph(
    onBack: () -> Unit,
    onManageCategories: (String) -> Unit = {},
    onHistoryClick: (String) -> Unit = {},
) {
    composable<WalletDetailRoute> {
        WalletDetailRouting(
            onBack = onBack,
            onManageCategories = onManageCategories,
            onHistoryClick = onHistoryClick,
        )
    }
    composable<ManageCategoriesRoute> {
        ManageCategoriesRouting(onBack = onBack)
    }
    dialog<CreateFamilyWalletRoute> {
        CreateFamilyWalletRouting(onBack = onBack)
    }
}
