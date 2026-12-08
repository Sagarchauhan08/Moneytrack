package com.moneytrack.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneytrack.core.util.CurrencyUtils
import com.moneytrack.core.util.DateUtils
import com.moneytrack.data.local.TransactionType
import com.moneytrack.ui.components.CategoryDonutChart
import com.moneytrack.ui.components.MetricCard
import com.moneytrack.ui.components.SectionHeader
import com.moneytrack.ui.theme.ExpenseRedLight
import com.moneytrack.ui.theme.IncomeGreenLight
import com.moneytrack.ui.theme.TransferBlueLight
import com.moneytrack.ui.viewmodel.MoneyTrackViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: MoneyTrackViewModel,
    onNavigateToRoute: (String) -> Unit
) {
    val summary by viewModel.dashboardSummary.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "MoneyTrack",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Offline Personal Finance",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleTheme() }) {
                        Icon(
                            imageVector = Icons.Default.DarkMode,
                            contentDescription = "Switch Theme"
                        )
                    }
                    IconButton(onClick = { onNavigateToRoute("backup") }) {
                        Icon(
                            imageVector = Icons.Default.SettingsBackupRestore,
                            contentDescription = "Backup & Export"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Card: Total Available Balance & Net Worth Summary
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Total Available Balance",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = CurrencyUtils.formatInr(summary.totalAvailableBalance),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        val netMonthlyCashflow = summary.totalMonthlyIncome - summary.totalMonthlyExpense
                        Text(
                            text = "Net Cashflow This Month: ${CurrencyUtils.formatInr(netMonthlyCashflow)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Monthly Income & Expense Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricCard(
                        title = "Monthly Income",
                        amount = summary.totalMonthlyIncome,
                        accentColor = IncomeGreenLight,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Monthly Expense",
                        amount = summary.totalMonthlyExpense,
                        accentColor = ExpenseRedLight,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Savings & Loans Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricCard(
                        title = "Savings & Investments",
                        amount = summary.currentSavings,
                        accentColor = MaterialTheme.colorScheme.primary,
                        subtitle = "Inv: ${CurrencyUtils.formatInr(summary.totalInvestmentsCurrentValue, showDecimals = false)}",
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Outstanding Loans",
                        amount = summary.outstandingLoans,
                        accentColor = ExpenseRedLight,
                        subtitle = "CC Due: ${CurrencyUtils.formatInr(summary.totalCreditCardOutstanding, showDecimals = false)}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Quick Access Module Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Quick Manage",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssistChip(
                            onClick = { onNavigateToRoute("accounts") },
                            label = { Text("Accounts") },
                            leadingIcon = { Icon(Icons.Default.AccountBalanceWallet, null) },
                            modifier = Modifier.weight(1f)
                        )
                        AssistChip(
                            onClick = { onNavigateToRoute("loans") },
                            label = { Text("Loans/EMI") },
                            leadingIcon = { Icon(Icons.Default.AccountBalance, null) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssistChip(
                            onClick = { onNavigateToRoute("cards") },
                            label = { Text("Credit Cards") },
                            leadingIcon = { Icon(Icons.Default.CreditCard, null) },
                            modifier = Modifier.weight(1f)
                        )
                        AssistChip(
                            onClick = { onNavigateToRoute("savings") },
                            label = { Text("Goals & SIP") },
                            leadingIcon = { Icon(Icons.Default.Savings, null) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssistChip(
                            onClick = { onNavigateToRoute("budgets") },
                            label = { Text("Budgets") },
                            leadingIcon = { Icon(Icons.Default.PieChart, null) },
                            modifier = Modifier.weight(1f)
                        )
                        AssistChip(
                            onClick = { onNavigateToRoute("backup") },
                            label = { Text("CSV / Backup") },
                            leadingIcon = { Icon(Icons.Default.SettingsBackupRestore, null) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Monthly Expense Overview Chart
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        SectionHeader(
                            title = "Monthly Expense Overview",
                            actionLabel = "Full Report",
                            onActionClick = { onNavigateToRoute("reports") }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        val sortedCategories = summary.categoryExpenseMap.toList()
                            .sortedByDescending { it.second }
                        CategoryDonutChart(items = sortedCategories)
                    }
                }
            }

            // Upcoming EMIs
            if (summary.upcomingEmis.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Upcoming EMI Payments",
                        actionLabel = "All Loans",
                        onActionClick = { onNavigateToRoute("loans") }
                    )
                }
                items(summary.upcomingEmis) { loan ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = loan.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Due: ${DateUtils.formatDate(loan.nextEmiDateMillis)} • ${loan.lenderName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = CurrencyUtils.formatInr(loan.emiAmount),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = ExpenseRedLight
                            )
                        }
                    }
                }
            }

            // Recent Transactions
            item {
                SectionHeader(
                    title = "Recent Transactions",
                    actionLabel = "View All",
                    onActionClick = { onNavigateToRoute("transactions") }
                )
            }

            if (summary.recentTransactions.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = "No transactions yet. Tap + in Transactions to record your first income or expense.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(summary.recentTransactions) { tx ->
                    val amountColor = when (tx.type) {
                        TransactionType.INCOME -> IncomeGreenLight
                        TransactionType.EXPENSE -> ExpenseRedLight
                        TransactionType.TRANSFER -> TransferBlueLight
                    }
                    val prefix = when (tx.type) {
                        TransactionType.INCOME -> "+"
                        TransactionType.EXPENSE -> "-"
                        TransactionType.TRANSFER -> "⇄ "
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tx.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${tx.category} • ${DateUtils.formatDate(tx.dateMillis)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "$prefix${CurrencyUtils.formatInr(tx.amount)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = amountColor
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(64.dp)) }
        }
    }
}
