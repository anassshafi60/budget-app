package com.budgetapp.tracker.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.budgetapp.tracker.ui.history.HistoryScreen
import com.budgetapp.tracker.ui.reports.ReportsScreen
import com.budgetapp.tracker.ui.settings.SettingsScreen
import com.budgetapp.tracker.ui.transaction.EditTransactionScreen

sealed class Screen(val route: String, val label: String) {
    data object History : Screen("history", "History")
    data object Reports : Screen("reports", "Reports")
    data object Settings : Screen("settings", "Settings")
    data object AddTransaction : Screen("add_transaction", "Add")
    data object EditTransaction : Screen("edit_transaction/{id}", "Edit") {
        fun createRoute(id: Long) = "edit_transaction/$id"
    }
}

@Composable
fun BudgetNavHost(
    modifier: Modifier = Modifier,
    startTransactionId: Long? = null,
    openEdit: Boolean = false
) {
    val navController = rememberNavController()
    val bottomItems = listOf(Screen.History, Screen.Reports, Screen.Settings)

    androidx.compose.runtime.LaunchedEffect(startTransactionId, openEdit) {
        if (startTransactionId != null && openEdit) {
            navController.navigate(Screen.EditTransaction.createRoute(startTransactionId))
        }
    }

    Scaffold(
        modifier = modifier,
        bottomBar = {
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry?.destination
            val showBottomBar = currentDestination?.route in bottomItems.map { it.route }

            if (showBottomBar) {
                NavigationBar {
                    bottomItems.forEach { screen ->
                        NavigationBarItem(
                            icon = {
                                Icon(
                                    when (screen) {
                                        Screen.History -> Icons.Default.List
                                        Screen.Reports -> Icons.Default.BarChart
                                        else -> Icons.Default.Settings
                                    },
                                    contentDescription = screen.label
                                )
                            },
                            label = { Text(screen.label) },
                            selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            if (navBackStackEntry?.destination?.route == Screen.History.route) {
                androidx.compose.material3.FloatingActionButton(
                    onClick = { navController.navigate(Screen.AddTransaction.route) }
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add transaction")
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Screen.History.route,
            modifier = modifier.padding(padding)
        ) {
            composable(Screen.History.route) {
                HistoryScreen(
                    onTransactionClick = { id ->
                        navController.navigate(Screen.EditTransaction.createRoute(id))
                    }
                )
            }
            composable(Screen.Reports.route) {
                ReportsScreen()
            }
            composable(Screen.Settings.route) {
                SettingsScreen()
            }
            composable(Screen.AddTransaction.route) {
                EditTransactionScreen(
                    transactionId = null,
                    onDone = { navController.popBackStack() }
                )
            }
            composable(
                route = Screen.EditTransaction.route,
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getLong("id")
                EditTransactionScreen(
                    transactionId = id,
                    onDone = { navController.popBackStack() }
                )
            }
        }
    }
}
