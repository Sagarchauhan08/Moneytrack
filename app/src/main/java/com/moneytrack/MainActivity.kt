package com.moneytrack

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.moneytrack.data.local.MoneyTrackDatabase
import com.moneytrack.data.repository.MoneyTrackRepository
import com.moneytrack.ui.screens.AccountsScreen
import com.moneytrack.ui.screens.BackupAndSettingsScreen
import com.moneytrack.ui.screens.BudgetsScreen
import com.moneytrack.ui.screens.CreditCardsScreen
import com.moneytrack.ui.screens.DashboardScreen
import com.moneytrack.ui.screens.LoansScreen
import com.moneytrack.ui.screens.ReportsScreen
import com.moneytrack.ui.screens.SavingsAndInvestmentsScreen
import com.moneytrack.ui.screens.TransactionsScreen
import com.moneytrack.ui.theme.MoneyTrackTheme
import com.moneytrack.ui.viewmodel.MoneyTrackViewModel
import com.moneytrack.ui.viewmodel.MoneyTrackViewModelFactory

private data class BottomNavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = MoneyTrackDatabase.getDatabase(applicationContext)
        val repository = MoneyTrackRepository(database)
        val viewModelFactory = MoneyTrackViewModelFactory(repository)

        setContent {
            val viewModel: MoneyTrackViewModel = viewModel(factory = viewModelFactory)
            val darkThemeOverride by viewModel.darkThemeOverride.collectAsStateWithLifecycle()

            MoneyTrackTheme(darkThemeOverride = darkThemeOverride) {
                MoneyTrackApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun MoneyTrackApp(viewModel: MoneyTrackViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val bottomItems = remember {
        listOf(
            BottomNavDestination("dashboard", "Home", Icons.Default.Dashboard),
            BottomNavDestination("transactions", "Transactions", Icons.Default.ReceiptLong),
            BottomNavDestination("budgets", "Budgets", Icons.Default.PieChart),
            BottomNavDestination("reports", "Reports", Icons.Default.BarChart)
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar {
                bottomItems.forEach { item ->
                    NavigationBarItem(
                        selected = currentRoute == item.route,
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "dashboard",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("dashboard") {
                DashboardScreen(
                    viewModel = viewModel,
                    onNavigateToRoute = { route ->
                        navController.navigate(route) {
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable("transactions") {
                TransactionsScreen(viewModel = viewModel)
            }

            composable("budgets") {
                BudgetsScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable("reports") {
                ReportsScreen(viewModel = viewModel)
            }

            composable("accounts") {
                AccountsScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable("loans") {
                LoansScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable("cards") {
                CreditCardsScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable("savings") {
                SavingsAndInvestmentsScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable("backup") {
                BackupAndSettingsScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}
