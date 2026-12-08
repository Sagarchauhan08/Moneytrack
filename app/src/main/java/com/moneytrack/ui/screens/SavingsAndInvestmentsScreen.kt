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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneytrack.core.util.CurrencyUtils
import com.moneytrack.core.util.DateUtils
import com.moneytrack.data.local.AccountEntity
import com.moneytrack.data.local.InvestmentEntity
import com.moneytrack.data.local.InvestmentType
import com.moneytrack.data.local.SavingsGoalEntity
import com.moneytrack.ui.components.DateSelectorField
import com.moneytrack.ui.components.SelectorDropdown
import com.moneytrack.ui.theme.ExpenseRedLight
import com.moneytrack.ui.theme.IncomeGreenLight
import com.moneytrack.ui.viewmodel.MoneyTrackViewModel
import java.math.BigDecimal
import java.math.RoundingMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsAndInvestmentsScreen(
    viewModel: MoneyTrackViewModel,
    onNavigateBack: () -> Unit
) {
    val goals by viewModel.savingsGoals.collectAsStateWithLifecycle()
    val investments by viewModel.investments.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddGoalDialog by remember { mutableStateOf(false) }
    var contributeGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var editingInvestment by remember { mutableStateOf<InvestmentEntity?>(null) }
    var showInvestmentDialog by remember { mutableStateOf(false) }

    val totalGoalsSaved = goals.fold(BigDecimal.ZERO) { acc, g -> acc + g.savedAmount }
    val totalInvested = investments.fold(BigDecimal.ZERO) { acc, i -> acc + i.investedAmount }
    val totalCurrentVal = investments.fold(BigDecimal.ZERO) { acc, i -> acc + i.currentValue }
    val totalPnL = totalCurrentVal - totalInvested

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Savings & Investments", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (selectedTab == 0) {
                        showAddGoalDialog = true
                    } else {
                        editingInvestment = null
                        showInvestmentDialog = true
                    }
                }
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Savings Goals", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    text = CurrencyUtils.formatInr(totalGoalsSaved),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Portfolio Value", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    text = CurrencyUtils.formatInr(totalCurrentVal),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        val pnlColor = if (totalPnL >= BigDecimal.ZERO) IncomeGreenLight else ExpenseRedLight
                        val pnlSign = if (totalPnL >= BigDecimal.ZERO) "+" else ""
                        Text(
                            text = "Invested: ${CurrencyUtils.formatInr(totalInvested)} \u2022 P&L: $pnlSign${CurrencyUtils.formatInr(totalPnL)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = pnlColor
                        )
                    }
                }
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) {
                        Text("Savings Goals (${goals.size})")
                    }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) {
                        Text("Investments & SIP (${investments.size})")
                    }
                }
            }

            if (selectedTab == 0) {
                if (goals.isEmpty()) {
                    item {
                        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                            Text(
                                text = "No savings goals yet. Tap + to create an Emergency Fund, Car, or Travel goal.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(goals, key = { it.id }) { goal ->
                        val ratio = if (goal.targetAmount > BigDecimal.ZERO) {
                            goal.savedAmount.divide(goal.targetAmount, 4, RoundingMode.HALF_UP)
                                .toFloat()
                                .coerceIn(0f, 1f)
                        } else 0f
                        val pct = (ratio * 100).toInt()

                        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = goal.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        goal.targetDateMillis?.let { targetDate ->
                                            Text(
                                                text = "Target Date: ${DateUtils.formatDate(targetDate)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(onClick = { viewModel.deleteSavingsGoal(goal) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete Goal", tint = ExpenseRedLight)
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${CurrencyUtils.formatInr(goal.savedAmount)} / ${CurrencyUtils.formatInr(goal.targetAmount)} ($pct%)",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Button(onClick = { contributeGoal = goal }) {
                                        Text("+ Add Money")
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (investments.isEmpty()) {
                    item {
                        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                            Text(
                                text = "No investments tracked yet. Tap + to add SIPs, Mutual Funds, Stocks, Gold, or FDs.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(investments, key = { it.id }) { inv ->
                        val gain = inv.currentValue - inv.investedAmount
                        val gainPct = if (inv.investedAmount > BigDecimal.ZERO) {
                            (gain.divide(inv.investedAmount, 4, RoundingMode.HALF_UP) * BigDecimal("100"))
                                .setScale(2, RoundingMode.HALF_UP)
                        } else BigDecimal.ZERO
                        val gainColor = if (gain >= BigDecimal.ZERO) IncomeGreenLight else ExpenseRedLight
                        val sign = if (gain >= BigDecimal.ZERO) "+" else ""

                        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = inv.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        val sipLabel = if (inv.sipAmount > BigDecimal.ZERO) {
                                            " \u2022 SIP: ${CurrencyUtils.formatInr(inv.sipAmount, false)}/mo"
                                        } else ""
                                        Text(
                                            text = "${inv.type.label}$sipLabel",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = {
                                            editingInvestment = inv
                                            showInvestmentDialog = true
                                        }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary)
                                        }
                                        IconButton(onClick = { viewModel.deleteInvestment(inv) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = ExpenseRedLight)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("Invested", style = MaterialTheme.typography.labelSmall)
                                        Text(
                                            text = CurrencyUtils.formatInr(inv.investedAmount),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Current Value", style = MaterialTheme.typography.labelSmall)
                                        Text(
                                            text = CurrencyUtils.formatInr(inv.currentValue),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Profit / Loss", style = MaterialTheme.typography.labelSmall)
                                        Text(
                                            text = "$sign${CurrencyUtils.formatInr(gain)} ($sign$gainPct%)",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = gainColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (showAddGoalDialog) {
        AddSavingsGoalDialog(
            onDismiss = { showAddGoalDialog = false },
            onSave = { name, target, initialSaved, targetDate, notes ->
                viewModel.saveSavingsGoal(null, name, target, initialSaved, targetDate, notes)
                showAddGoalDialog = false
            }
        )
    }

    contributeGoal?.let { goal ->
        ContributeGoalDialog(
            goal = goal,
            accounts = accounts,
            onDismiss = { contributeGoal = null },
            onConfirm = { amount, accId ->
                viewModel.contributeToGoal(goal, amount, accId)
                contributeGoal = null
            }
        )
    }

    if (showInvestmentDialog) {
        InvestmentEditorDialog(
            existing = editingInvestment,
            onDismiss = { showInvestmentDialog = false },
            onSave = { name, type, invested, current, sipAmt, sipDay, units, notes ->
                viewModel.saveInvestment(
                    existingId = editingInvestment?.id,
                    name = name,
                    type = type,
                    investedAmount = invested,
                    currentValue = current,
                    sipAmount = sipAmt,
                    sipDayOfMonth = sipDay,
                    units = units,
                    notes = notes
                                  verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = goal.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        goal.targetDateMillis?.let { targetDate ->
                                            Text(
                                                text = "Target Date: ${DateUtils.formatDate(targetDate)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(onClick = { viewModel.deleteSavingsGoal(goal) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete Goal", tint = ExpenseRedLight)
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${CurrencyUtils.formatInr(goal.savedAmount)} / ${CurrencyUtils.formatInr(goal.targetAmount)} ($pct%)",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Button(onClick = { contributeGoal = goal }) {
                                        Text("+ Add Money")
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (investments.isEmpty()) {
                    item {
                        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                            Text(
                                text = "No investments tracked yet. Tap + to add SIPs, Mutual Funds, Stocks, Gold, or FDs.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(investments, key = { it.id }) { inv ->
                        val gain = inv.currentValue - inv.investedAmount
                        val gainPct = if (inv.investedAmount > BigDecimal.ZERO) {
                            (gain.divide(inv.investedAmount, 4, RoundingMode.HALF_UP) * BigDecimal("100"))
                                .setScale(2, RoundingMode.HALF_UP)
                        } else BigDecimal.ZERO
                        val gainColor = if (gain >= BigDecimal.ZERO) IncomeGreenLight else ExpenseRedLight
                        val sign = if (gain >= BigDecimal.ZERO) "+" else ""

                        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = inv.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        val sipLabel = if (inv.sipAmount > BigDecimal.ZERO) {
                                            " • SIP: ${CurrencyUtils.formatInr(inv.sipAmount, false)}/mo"
                                        } else ""
                                        Text(
                                            text = "${inv.type.label}$sipLabel",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = {
                                            editingInvestment = inv
                                            showInvestmentDialog = true
                                        }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary)
                                        }
                                        IconButton(onClick = { viewModel.deleteInvestment(inv) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = ExpenseRedLight)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("Invested", style = MaterialTheme.typography.labelSmall)
                                        Text(
                                            text = CurrencyUtils.formatInr(inv.investedAmount),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Current Value", style = MaterialTheme.typography.labelSmall)
                                        Text(
                                            text = CurrencyUtils.formatInr(inv.currentValue),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Profit / Loss", style = MaterialTheme.typography.labelSmall)
                                        Text(
                                            text = "$sign${CurrencyUtils.formatInr(gain)} ($sign$gainPct%)",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = gainColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (showAddGoalDialog) {
        AddSavingsGoalDialog(
            onDismiss = { showAddGoalDialog = false },
            onSave = { name, target, initialSaved, targetDate, notes ->
                viewModel.saveSavingsGoal(null, name, target, initialSaved, targetDate, notes)
                showAddGoalDialog = false
            }
        )
    }

    contributeGoal?.let { goal ->
        ContributeGoalDialog(
            goal = goal,
            accounts = accounts,
            onDismiss = { contributeGoal = null },
            onConfirm = { amount, accId ->
                viewModel.contributeToGoal(goal, amount, accId)
                contributeGoal = null
            }
        )
    }

    if (showInvestmentDialog) {
        InvestmentEditorDialog(
            existing = editingInvestment,
            onDismiss = { showInvestmentDialog = false },
            onSave = { name, type, invested, current, sipAmt, sipDay, units, notes ->
                viewModel.saveInvestment(
                    existingId = editingInvestment?.id,
                    name = name,
                    type = type,
                    investedAmount = invested,
                    currentValue = current,
                    sip
