package com.moneytrack.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneytrack.core.util.CurrencyUtils
import com.moneytrack.core.util.DateUtils
import com.moneytrack.data.local.BudgetEntity
import com.moneytrack.data.local.TransactionType
import com.moneytrack.domain.model.CategoryDefaults
import com.moneytrack.ui.components.GlassButton
import com.moneytrack.ui.components.GlassButtonVariant
import com.moneytrack.ui.components.GlassCard
import com.moneytrack.ui.components.GlassField
import com.moneytrack.ui.components.GlassIconButton
import com.moneytrack.ui.components.GlassProgressBar
import com.moneytrack.ui.components.GlassRingChart
import com.moneytrack.ui.components.GlassSheet
import com.moneytrack.ui.theme.LocalGlassTokens
import com.moneytrack.ui.viewmodel.BudgetStatusItem
import com.moneytrack.ui.viewmodel.MoneyTrackViewModel
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun BudgetsScreen(
    viewModel: MoneyTrackViewModel,
    onNavigateBack: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val budgetItems by viewModel.budgetStatusList.collectAsStateWithLifecycle()
    val selectedMonthYear by viewModel.selectedBudgetMonthYear.collectAsStateWithLifecycle()
    val allTransactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val customCategories by viewModel.customCategories.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    val (month, year) = selectedMonthYear
    val mask = settings.isPrivacyMasked

    var showBudgetSheet by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<BudgetEntity?>(null) }
    var presetOverall by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<BudgetEntity?>(null) }

    val monthNameOnly = remember(month) {
        Month.of(month).getDisplayName(TextStyle.FULL, Locale.ENGLISH)
    }

    // Real monthly totals for the "Spent so far" card
    val (monthIncome, monthExpense) = remember(allTransactions, month, year) {
        val start = DateUtils.startOfMonthMillis(year, month)
        val end = DateUtils.endOfMonthMillis(year, month)
        val inMonth = allTransactions.filter {
            it.dateMillis in start..end && !CategoryDefaults.isIntermediaryTransaction(it)
        }
        val inc = inMonth.filter { it.type == TransactionType.INCOME }
            .fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
        val exp = inMonth.filter { it.type == TransactionType.EXPENSE && !it.isCardBillSettlement }
            .fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
        inc to exp
    }

    val overallItem = budgetItems.firstOrNull { it.budget.category.equals("OVERALL", ignoreCase = true) }
    val categoryItems = budgetItems.filterNot { it.budget.category.equals("OVERALL", ignoreCase = true) }

    val expenseCategoryOptions = remember(customCategories) {
        CategoryDefaults.mergedCategoryNames(isIncome = false, customCategories = customCategories)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Screen Title (matches tab name "Budgets", no back arrow on top-level tab)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Budgets",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )
                if (budgetItems.isNotEmpty()) {
                    GlassButton(
                        text = "Add limit",
                        icon = Icons.Rounded.Add,
                        variant = GlassButtonVariant.PRIMARY,
                        onClick = {
                            editingBudget = null
                            presetOverall = false
                            showBudgetSheet = true
                        }
                    )
                }
            }
        }

        // Month Switcher Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Previous month",
                        onClick = {
                            val prev = LocalDate.of(year, month, 1).minusMonths(1)
                            viewModel.setBudgetMonthYear(prev.monthValue, prev.year)
                        }
                    )
                    Text(
                        text = DateUtils.formatMonthYear(year, month),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textPrimary
                    )
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Next month",
                        onClick = {
                            val next = LocalDate.of(year, month, 1).plusMonths(1)
                            viewModel.setBudgetMonthYear(next.monthValue, next.year)
                        }
                    )
                }
            }
        }

        if (budgetItems.isEmpty()) {
            // Empty State Card
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(76.dp)) {
                            Canvas(modifier = Modifier.size(76.dp)) {
                                drawCircle(
                                    color = tokens.accentStart.copy(alpha = 0.55f),
                                    style = Stroke(
                                        width = 2.5.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                                    )
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.PieChart,
                                contentDescription = null,
                                tint = tokens.accentStart,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "No budgets set for $monthNameOnly",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Set an overall monthly budget, or spending limits for categories like Food and Loans & EMI, to track them here.",
                            fontSize = 14.sp,
                            color = tokens.textSecondary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(18.dp))
                        GlassButton(
                            text = "Set monthly budget",
                            variant = GlassButtonVariant.PRIMARY,
                            onClick = {
                                editingBudget = null
                                presetOverall = true
                                showBudgetSheet = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        GlassButton(
                            text = "Add category limit",
                            variant = GlassButtonVariant.GLASS,
                            onClick = {
                                editingBudget = null
                                presetOverall = false
                                showBudgetSheet = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // "Spent so far" Card with real numbers from the month
            item {
                val ratio = if (monthIncome > BigDecimal.ZERO) {
                    monthExpense.divide(monthIncome, 4, RoundingMode.HALF_UP).toFloat()
                } else 0f

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Spent so far",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${CurrencyUtils.formatInr(monthExpense, false, mask)} of ${CurrencyUtils.formatInr(monthIncome, false, mask)} income",
                        fontSize = 14.sp,
                        color = tokens.textSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    GlassProgressBar(
                        progress = ratio,
                        fillColor = if (ratio > 1f) Color(0xFFE11D48) else tokens.accentStart,
                        height = 10.dp
                    )
                }
            }
        } else {
            // Overall Budget Ring Card (when set)
            if (overallItem != null) {
                item {
                    val pctSpent = (overallItem.progressRatio * 100f).toInt()
                    val left = (overallItem.budget.limitAmount - overallItem.spentThisMonth).max(BigDecimal.ZERO)
                    val savedRatio = (1f - overallItem.progressRatio).coerceIn(0f, 1f)

                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            editingBudget = overallItem.budget
                            presetOverall = true
                            showBudgetSheet = true
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            GlassRingChart(
                                savedRatio = savedRatio,
                                isOverspent = overallItem.isOverBudget,
                                centerTopText = "Spent",
                                centerMainText = "$pctSpent%"
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Monthly budget",
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.textPrimary
                                    )
                                    GlassIconButton(
                                        icon = Icons.Rounded.Edit,
                                        contentDescription = "Edit monthly budget",
                                        onClick = {
                                            editingBudget = overallItem.budget
                                            presetOverall = true
                                            showBudgetSheet = true
                                        }
                                    )
                                }
                                Text(
                                    text = "${CurrencyUtils.formatInr(overallItem.spentThisMonth, false, mask)} of ${CurrencyUtils.formatInr(overallItem.budget.limitAmount, false, mask)}",
                                    fontSize = 14.sp,
                                    color = tokens.textSecondary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (overallItem.isOverBudget) {
                                        "Overspent by ${CurrencyUtils.formatInr(overallItem.spentThisMonth - overallItem.budget.limitAmount, false, mask)}"
                                    } else {
                                        "${CurrencyUtils.formatInr(left, false, mask)} left"
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (overallItem.isOverBudget) Color(0xFFE11D48) else Color(0xFF10B981)
                                )
                            }
                        }
                    }
                }
            } else {
                item {
                    GlassButton(
                        text = "Set monthly budget",
                        variant = GlassButtonVariant.GLASS,
                        onClick = {
                            editingBudget = null
                            presetOverall = true
                            showBudgetSheet = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Category Limit Rows (with Edit-in-Place & Delete)
            items(categoryItems, key = { it.budget.id }) { item ->
                BudgetLimitRowCard(
                    item = item,
                    isMasked = mask,
                    onEdit = {
                        editingBudget = item.budget
                        presetOverall = false
                        showBudgetSheet = true
                    },
                    onDeleteRequest = { deleteCandidate = item.budget }
                )
            }
        }
    }

    if (showBudgetSheet) {
        BudgetEditorSheet(
            existing = editingBudget,
            isOverall = presetOverall || editingBudget?.category.equals("OVERALL", ignoreCase = true),
            categories = expenseCategoryOptions,
            onDismiss = { showBudgetSheet = false },
            onSave = { cat, limit, alertPct ->
                viewModel.saveBudget(cat, limit, month, year, alertPct)
                showBudgetSheet = false
            }
        )
    }

    deleteCandidate?.let { budget ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Remove budget limit?", fontWeight = FontWeight.Bold) },
            text = { Text("Remove the budget limit for ${if (budget.category == "OVERALL") "Overall Monthly Budget" else budget.category}?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteBudget(budget)
                    deleteCandidate = null
                }) {
                    Text("Remove", color = Color(0xFFE11D48), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun BudgetLimitRowCard(
    item: BudgetStatusItem,
    isMasked: Boolean,
    onEdit: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val barColor = when {
        item.isOverBudget -> Color(0xFFE11D48)
        item.isAlertTriggered -> Color(0xFFD97706)
        else -> tokens.accentStart
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.budget.category,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.textPrimary
                )
                Text(
                    text = "${CurrencyUtils.formatInr(item.spentThisMonth, false, isMasked)} of ${CurrencyUtils.formatInr(item.budget.limitAmount, false, isMasked)}",
                    fontSize = 13.sp,
                    color = tokens.textSecondary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                GlassIconButton(
                    icon = Icons.Rounded.Edit,
                    contentDescription = "Edit ${item.budget.category} budget",
                    onClick = onEdit
                )
                GlassIconButton(
                    icon = Icons.Rounded.Delete,
                    contentDescription = "Delete ${item.budget.category} budget",
                    tint = Color(0xFFE11D48),
                    onClick = onDeleteRequest
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        GlassProgressBar(progress = item.progressRatio, fillColor = barColor, height = 8.dp)
    }
}

@Composable
private fun BudgetEditorSheet(
    existing: BudgetEntity?,
    isOverall: Boolean,
    categories: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, BigDecimal, Int) -> Unit
) {
    val tokens = LocalGlassTokens.current
    var selectedCategory by remember {
        mutableStateOf(
            if (isOverall) "OVERALL"
            else existing?.category ?: categories.firstOrNull() ?: "Food & Dining"
        )
    }
    var limitText by remember { mutableStateOf(existing?.limitAmount?.toPlainString() ?: "") }
    var alertText by remember { mutableStateOf((existing?.alertThresholdPercent ?: 80).toString()) }
    var catMenuOpen by remember { mutableStateOf(false) }

    GlassSheet(onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = when {
                    isOverall && existing != null -> "Edit monthly budget"
                    isOverall -> "Set monthly budget"
                    existing != null -> "Edit category limit"
                    else -> "Add category limit"
                },
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary
            )

            if (!isOverall) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    GlassField(
                        label = "Category",
                        value = selectedCategory,
                        onValueChange = {},
                        onClick = { catMenuOpen = true }
                    )
                    DropdownMenu(
                        expanded = catMenuOpen,
                        onDismissRequest = { catMenuOpen = false }
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    selectedCategory = cat
                                    catMenuOpen = false
                                }
                            )
                        }
                    }
                }
            }

            GlassField(
                label = "Monthly limit in INR",
                value = limitText,
                onValueChange = { limitText = it },
                prefixText = "₹ ",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )

            GlassField(
                label = "Alert threshold (%)",
                value = alertText,
                onValueChange = { alertText = it },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassButton(
                    text = "Cancel",
                    variant = GlassButtonVariant.GLASS,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                GlassButton(
                    text = "Save budget",
                    variant = GlassButtonVariant.PRIMARY,
                    onClick = {
                        val amt = CurrencyUtils.parseAmount(limitText)
                        val alert = (alertText.toIntOrNull() ?: 80).coerceIn(10, 100)
                        if (amt > BigDecimal.ZERO) {
                            onSave(selectedCategory, amt, alert)
                        }
                    },
                    modifier = Modifier.weight(1.3f)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
