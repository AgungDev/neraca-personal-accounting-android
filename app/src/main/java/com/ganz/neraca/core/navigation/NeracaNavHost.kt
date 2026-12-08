package com.ganz.neraca.core.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ganz.neraca.feature.account.AccountScreen
import com.ganz.neraca.feature.dashboard.DashboardScreen
import com.ganz.neraca.feature.journal.JournalScreen
import com.ganz.neraca.feature.ledger.LedgerScreen
import com.ganz.neraca.feature.report.ReportScreen
import com.ganz.neraca.feature.settings.AboutScreen
import com.ganz.neraca.feature.settings.PeriodScreen
import com.ganz.neraca.feature.settings.SettingsScreen
import com.ganz.neraca.feature.splash.DailySplashScreen
import com.ganz.neraca.feature.transaction.TransactionScreen

sealed class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    data object Dashboard : TopLevelDestination("dashboard", "Beranda", Icons.Outlined.Dashboard)
    data object Transactions : TopLevelDestination("transactions", "Transaksi", Icons.AutoMirrored.Outlined.ReceiptLong)
    data object Accounts : TopLevelDestination("accounts", "Akun", Icons.Outlined.AccountBalanceWallet)
    data object Journals : TopLevelDestination("journals", "Jurnal", Icons.AutoMirrored.Outlined.LibraryBooks)
    data object Reports : TopLevelDestination("reports", "Laporan", Icons.Outlined.Assessment)
}

object NeracaRoutes {
    const val LEDGER = "ledger/{accountId}"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val PERIODS = "periods"
    fun ledger(accountId: String) = "ledger/$accountId"
}

private val bottomDestinations = listOf(
    TopLevelDestination.Dashboard,
    TopLevelDestination.Transactions,
    TopLevelDestination.Accounts,
    TopLevelDestination.Journals,
    TopLevelDestination.Reports
)

@Composable
fun NeracaRootContent(
    showDailySplash: Boolean,
    onSplashFinished: () -> Unit
) {
    AnimatedContent(
        targetState = showDailySplash,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "splash_to_main"
    ) { isSplash ->
        if (isSplash) {
            DailySplashScreen(onFinished = onSplashFinished)
        } else {
            NeracaMainScaffold()
        }
    }
}

@Composable
private fun NeracaMainScaffold() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val showBottomBar = bottomDestinations.any { dest ->
        currentDestination?.hierarchy?.any { it.route == dest.route } == true
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    bottomDestinations.forEach { dest ->
                        val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(dest.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        inclusive = false
                                        saveState = false
                                    }
                                    launchSingleTop = true
                                    restoreState = false
                                }
                            },
                            icon = { Icon(dest.icon, contentDescription = dest.label) },
                            label = {
                                Text(
                                    text = dest.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NeracaNavHost(
            navController = navController,
            contentPadding = innerPadding
        )
    }
}

@Composable
private fun NeracaNavHost(
    navController: androidx.navigation.NavHostController,
    contentPadding: PaddingValues
) {
    NavHost(
        navController = navController,
        startDestination = TopLevelDestination.Dashboard.route
    ) {
        composable(TopLevelDestination.Dashboard.route) {
            DashboardScreen(
                contentPadding = contentPadding,
                onNavigateTransactions = {
                    navController.navigate(TopLevelDestination.Transactions.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onNavigateAccounts = {
                    navController.navigate(TopLevelDestination.Accounts.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onNavigateJournals = {
                    navController.navigate(TopLevelDestination.Journals.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onNavigateLedger = { accountId ->
                    navController.navigate(NeracaRoutes.ledger(accountId))
                },
                onNavigateSettings = {
                    navController.navigate(NeracaRoutes.SETTINGS)
                }
            )
        }

        composable(TopLevelDestination.Transactions.route) {
            TransactionScreen(
                contentPadding = contentPadding,
                onNavigateJournals = {
                    navController.navigate(TopLevelDestination.Journals.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }

        composable(TopLevelDestination.Accounts.route) {
            AccountScreen(
                contentPadding = contentPadding,
                onNavigateLedger = { accountId ->
                    navController.navigate(NeracaRoutes.ledger(accountId))
                }
            )
        }

        composable(TopLevelDestination.Journals.route) {
            JournalScreen(contentPadding = contentPadding)
        }

        composable(TopLevelDestination.Reports.route) {
            ReportScreen(contentPadding = contentPadding)
        }

        composable(
            route = NeracaRoutes.LEDGER,
            arguments = listOf(navArgument("accountId") { type = NavType.StringType })
        ) {
            LedgerScreen(onBack = { navController.popBackStack() })
        }

        composable(NeracaRoutes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onNavigateAccounts = {
                    navController.navigate(TopLevelDestination.Accounts.route) {
                        popUpTo(TopLevelDestination.Dashboard.route) { inclusive = false }
                        launchSingleTop = true
                    }
                },
                onNavigateAbout = {
                    navController.navigate(NeracaRoutes.ABOUT)
                },
                onNavigatePeriods = {
                    navController.navigate(NeracaRoutes.PERIODS)
                }
            )
        }

        composable(NeracaRoutes.ABOUT) {
            AboutScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(NeracaRoutes.PERIODS) {
            PeriodScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
