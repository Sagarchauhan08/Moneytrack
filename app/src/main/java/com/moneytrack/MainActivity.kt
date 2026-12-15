package com.sagarchauhan.moneytrack

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sagarchauhan.moneytrack.ui.components.FloatingGlassNavBar
import com.sagarchauhan.moneytrack.ui.components.GlassScreenTransition
import com.sagarchauhan.moneytrack.ui.components.NavTabItem
import com.sagarchauhan.moneytrack.ui.screens.BackupAndSettingsScreen
import com.sagarchauhan.moneytrack.ui.screens.HomeScreen
import com.sagarchauhan.moneytrack.ui.screens.LoansScreen
import com.sagarchauhan.moneytrack.ui.screens.ReportsScreen
import com.sagarchauhan.moneytrack.ui.screens.TransactionsScreen
import com.sagarchauhan.moneytrack.ui.viewmodel.MoneyTrackViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MoneyTrackViewModel = viewModel()

            val navTabs = remember {
                listOf(
                    NavTabItem("Home", Icons.Rounded.Home),
                    NavTabItem("History", Icons.Rounded.ReceiptLong),
                    NavTabItem("Loans", Icons.Rounded.AccountBalance),
                    NavTabItem("Reports", Icons.Rounded.PieChart),
                    NavTabItem("Settings", Icons.Rounded.Settings)
                )
            }

            var selectedTab by rememberSaveable { mutableIntStateOf(0) }

            Scaffold(
                containerColor = Color(0xFFFAF5EE),
                bottomBar = {
                    FloatingGlassNavBar(
                        tabs = navTabs,
                        selectedIndex = selectedTab,
                        onTabSelected = { selectedTab = it }
                    )
                }
            ) { innerPadding ->
                GlassScreenTransition(
                    selectedTab = selectedTab,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            top = innerPadding.calculateTopPadding(),
                            bottom = innerPadding.calculateBottomPadding()
                        )
                ) { tabIndex ->
                    when (tabIndex) {
                        0 -> HomeScreen(viewModel = viewModel)
                        1 -> TransactionsScreen(viewModel = viewModel)
                        2 -> LoansScreen(viewModel = viewModel)
                        3 -> ReportsScreen(viewModel = viewModel)
                        4 -> BackupAndSettingsScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }
}
