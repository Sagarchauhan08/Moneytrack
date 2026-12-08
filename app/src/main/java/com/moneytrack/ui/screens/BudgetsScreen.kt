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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.moneytrack.domain.model.CategoryDefaults
import com.moneytrack.ui.components.SelectorDropdown
import com.moneytrack.ui.theme.ExpenseRedLight
import com.moneytrack.ui.theme.IncomeGreenLight
import com.moneytrack.ui.theme.WarningAmberLight
import com.moneytrack.ui.viewmodel.MoneyTrackViewModel
import java.math.BigDecimal
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetsScreen(
    viewModel: MoneyTrackViewModel,
    onNavigateBack: () -> Unit
) {
    val budgetItems by viewModel.budgetStatusList.collectAsStateWithLifecycle()
    val (month, year) = viewModel.selectedBudgetMonthYear.collectAsStateWithLifecycle().value

    var showAddBudgetDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Budget Management", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddBudgetDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add Budget")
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
            // Month Selector Header
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            val prev = LocalDate.of(year, month, 1).minusMonths(1)
                            viewModel.setBudgetMonthYear(prev.monthValue, prev.year)
                        }) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = "Previous Month")
                        }
                        Text(
                            text = DateUtils.formatMonthYear(year, month),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = {
                            val next = LocalDate.of(year, month, 1).plusMonths(1)
                            viewModel.setBudgetMonthYear(next.monthValue, next.year)
                        }) {
                            Icon(Icons.Default.ChevronRight, contentDescription = "Next Month")
                        }
                    }
                }
            }

            if (budgetItems.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = "No budgets configured for ${DateUtils.formatMonthYear(year, month)}. Tap + to set an Overall Monthly Budget or category spending limits.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(budgetItems, key = { it.budget.id }) { item ->
                    val statusColor = when {
                        item.isOverBudget -> ExpenseRedLight
                        item.isAlertTriggered -> WarningAmberLight
                        else -> IncomeGreenLight
                    }
                    val displayTitle = if (item.budget.category == "OVERALL") {
                        "Overall Monthly Budget"
                    } else {
                        item.budget.category
                    }

                    val diffFromPrev = item.spentThisMonth - item.spentPreviousMonth
                    val comparisonText = when {
                        item.spentPreviousMonth == BigDecimal.ZERO && item.spentThisMonth == BigDecimal.ZERO ->
                            "Same as last month (₹0.00)"
                        diffFromPrev > BigDecimal.ZERO ->
                            "+${CurrencyUtils.formatInr(diffFromPrev)} more than last month (${CurrencyUtils.formatInr(item.spentPreviousMonth, false)})"
                        diffFromPrev < BigDecimal.ZERO ->
                            "${CurrencyUtils.formatInr(diffFromPrev.abs())} less than last month (${CurrencyUtils.formatInr(item.spentPreviousMonth, false)})"
                        else ->
                            "Equal to last month (${CurrencyUtils.formatInr(item.spentPreviousMonth, false)})"
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = displayTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (item.isAlertTriggered) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Default.Warning,
                                            contentDescription = "Budget Alert",
                                            tint = statusColor
                                        )
                                    }
                                }
                                IconButton(onClick = { viewModel.deleteBudget(item.budget) }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete Budget",
                                        tint = ExpenseRedLight
                                    )
                                }
                            }

                            if (item.isOverBudget) {
                                Text(
                                    text = "ALERT: Budget exceeded!",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = ExpenseRedLight
                                )
                            } else if (item.isAlertTriggered) {
                                Text(
                                    text = "ALERT: Reached ${item.budget.alertThresholdPercent}% warning threshold",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = WarningAmberLight
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { item.progressRatio.coerceIn(0f, 1f) },
                                color = statusColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Spent: ${CurrencyUtils.formatInr(item.spentThisMonth)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = statusColor
                                )
                                Text(
                                    text = "Limit: ${CurrencyUtils.formatInr(item.budget.limitAmount)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = comparisonText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (showAddBudgetDialog) {
        AddBudgetDialog(
            month = month,
            year = year,
            onDismiss = { showAddBudgetDialog = false },
            onSave = { category, limit, alertPct ->
                viewModel.saveBudget(
                    category = category,
                    limitAmount = limit,
                    month = month,
                    year = year,
                    alertThresholdPercent = alertPct
                )
                showAddBudgetDialog = false
            }
        )
    }
}

@Composable
private fun AddBudgetDialog(
    month: Int,
    year: Int,
    onDismiss: () -> Unit,
    onSave: (String, BigDecimal, Int) -> Unit
) {
    val budgetOptions = remember {
        listOf("OVERALL") + CategoryDefaults.allExpenseCategoryNames
    }
    var selectedCategory by remember { mutableStateOf("OVERALL") }
    var limitText by remember { mutableStateOf("") }
    var alertPctText by remember { mutableStateOf("80") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set Budget (${DateUtils.formatMonthYear(year, month)})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SelectorDropdown(
                    label = "Budget Scope / Category",
                    options = budgetOptions,
                    selectedOption = selectedCategory,
                    optionLabel = { if (it == "OVERALL") "Overall Monthly Budget" else it },
                    onOptionSelected = { selectedCategory = it }
                )
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it },
                    label = { Text("Monthly Limit (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = alertPctText,
                    onValueChange = { alertPctText = it },
                    label = { Text("Alert Threshold (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val limit = CurrencyUtils.parseAmount(limitText)
                val pct = alertPctText.toIntOrNull() ?: 80
                if (limit > BigDecimal.ZERO) {
                    onSave(selectedCategory, limit, pct)
                }
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
