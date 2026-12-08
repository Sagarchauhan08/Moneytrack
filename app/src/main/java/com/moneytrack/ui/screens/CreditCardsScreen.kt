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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Payment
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
import androidx.compose.material3.OutlinedButton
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
import com.moneytrack.data.local.AccountEntity
import com.moneytrack.data.local.CreditCardEntity
import com.moneytrack.ui.components.SelectorDropdown
import com.moneytrack.ui.theme.ExpenseRedLight
import com.moneytrack.ui.theme.IncomeGreenLight
import com.moneytrack.ui.viewmodel.MoneyTrackViewModel
import java.math.BigDecimal
import java.math.RoundingMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreditCardsScreen(
    viewModel: MoneyTrackViewModel,
    onNavigateBack: () -> Unit
) {
    val cards by viewModel.creditCards.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()

    var showAddCardDialog by remember { mutableStateOf(false) }
    var payCard by remember { mutableStateOf<CreditCardEntity?>(null) }
    var historyCard by remember { mutableStateOf<CreditCardEntity?>(null) }

    val totalOutstanding = cards.fold(BigDecimal.ZERO) { acc, c -> acc + c.outstandingAmount }
    val totalAvailable = cards.fold(BigDecimal.ZERO) { acc, c -> acc + c.availableCredit }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Credit Cards", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddCardDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add Credit Card")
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Total Outstanding", style = MaterialTheme.typography.labelMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = CurrencyUtils.formatInr(totalOutstanding),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = ExpenseRedLight
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Available Credit", style = MaterialTheme.typography.labelMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = CurrencyUtils.formatInr(totalAvailable),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = IncomeGreenLight
                            )
                        }
                    }
                }
            }

            if (cards.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = "No credit cards added yet. Tap + to track your credit limits, statement dates, and bill payments.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(cards, key = { it.id }) { card ->
                    val utilization = if (card.creditLimit > BigDecimal.ZERO) {
                        card.outstandingAmount
                            .divide(card.creditLimit, 4, RoundingMode.HALF_UP)
                            .toFloat()
                            .coerceIn(0f, 1f)
                    } else 0f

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
                                Column(modifier = Modifier.weight(1f)) {
                                    val digits = if (card.last4Digits.isNotBlank()) " \u2022\u2022\u2022\u2022 ${card.last4Digits}" else ""
                                    Text(
                                        text = "${card.cardName}$digits",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = card.bankName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteCreditCard(card) }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete Card",
                                        tint = ExpenseRedLight
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { utilization },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Outstanding", style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        text = CurrencyUtils.formatInr(card.outstandingAmount),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = ExpenseRedLight
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Available", style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        text = CurrencyUtils.formatInr(card.availableCredit),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = IncomeGreenLight
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Limit", style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        text = CurrencyUtils.formatInr(card.creditLimit),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Cycle: Day ${card.billingCycleStartDay} \u2022 Statement: Day ${card.statementDay} \u2022 Due: Day ${card.paymentDueDay}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )

                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { payCard = card },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Payment, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Pay Bill")
                                }
                                OutlinedButton(
                                    onClick = { historyCard = card },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.History, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("History")
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (showAddCardDialog) {
        AddCreditCardDialog(
            onDismiss = { showAddCardDialog = false },
            onSave = { name, bank, last4, limit, outstanding, cycleDay, stmtDay, dueDay ->
                viewModel.addCreditCard(name, bank, last4, limit, outstanding, cycleDay, stmtDay, dueDay)
                showAddCardDialog = false
            }
        )
    }

    payCard?.let { card ->
        PayCreditCardDialog(
            card = card,
            accounts = accounts,
            onDismiss = { payCard = null },
            onConfirmPay = { amt, accId, notes ->
                viewModel.payCreditCardBill(card, amt, accId, notes)
                payCard = null
            }
        )
    }

    historyCard?.let { card ->
        CreditCardHistoryDialog(
            card = card,
            viewModel = viewModel,
            onDismiss = { historyCard = null }
        )
    }
}

@Composable
private fun AddCreditCardDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, BigDecimal, BigDecimal, Int, Int, Int) -> Unit
) {
    var cardName by remember { mutableStateOf("") }
    var bankName by remember { mutableStateOf("") }
    var last4 by remember { mutableStateOf("") }
    var limitText by remember { mutableStateOf("") }
    var outstandingText by remember { mutableStateOf("0") }
    var cycleStartText by remember { mutableStateOf("1") }
    var statementDayText by remember { mutableStateOf("15") }
    var dueDayText by remember { mutableStateOf("5") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Credit Card") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = cardName,
                    onValueChange = { cardName = it },
                    label = { Text("Card Name (e.g., Millennia)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bankName,
                    onValueChange = { bankName = it },
                    label = { Text("Bank Name (e.g., HDFC Bank)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = last4,
                    onValueChange = { if (it.length <= 4) last4 = it },
                    label = { Text("Last 4 Digits (Optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it },
                    label = { Text("Total Credit Limit (\u20B9)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = outstandingText,
                    onValueChange = { outstandingText = it },
                    label = { Text("Current Outstanding (\u20B9)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cycleStartText,
                        onValueChange = { cycleStartText = it },
                        label = { Text("Cycle Day") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = statementDayText,
                        onValueChange = { statementDayText = it },
                        label = { Text("Stmt Day") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dueDayText,
                        onValueChange = { dueDayText = it },
                        label = { Text("Due Day") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val limit = CurrencyUtils.parseAmount(limitText)
                val out = CurrencyUtils.parseAmount(outstandingText)
                if (cardName.isNotBlank() && limit > BigDecimal.ZERO) {
                    onSave(
                        cardName,
                        bankName.ifBlank { "Bank" },
                        last4,
                        limit,
                        out,
                        cycleStartText.toIntOrNull() ?: 1,
                        statementDayText.toIntOrNull() ?: 15,
                        dueDayText.toIntOrNull() ?: 5
                    )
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

@Composable
private fun PayCreditCardDialog(
    card: CreditCardEntity,
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onConfirmPay: (BigDecimal, Long?, String) -> Unit
) {
    var amountText by remember { mutableStateOf(card.outstandingAmount.toPlainString()) }
    var selectedAccount by remember { mutableStateOf(accounts.firstOrNull()) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pay ${card.cardName} Bill") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                 text = CurrencyUtils.formatInr(card.outstandingAmount),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = ExpenseRedLight
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Available", style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        text = CurrencyUtils.formatInr(card.availableCredit),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = IncomeGreenLight
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Limit", style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        text = CurrencyUtils.formatInr(card.creditLimit),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Cycle: Day ${card.billingCycleStartDay} • Statement: Day ${card.statementDay} • Due: Day ${card.paymentDueDay}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )

                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { payCard = card },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Payment, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Pay Bill")
                                }
                                OutlinedButton(
                                    onClick = { historyCard = card },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.History, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("History")
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (showAddCardDialog) {
        AddCreditCardDialog(
            onDismiss = { showAddCardDialog = false },
            onSave = { name, bank, last4, limit, outstanding, cycleDay, stmtDay, dueDay ->
                viewModel.addCreditCard(name, bank, last4, limit, outstanding, cycleDay, stmtDay, dueDay)
                showAddCardDialog = false
            }
        )
    }

    payCard?.let { card ->
        PayCreditCardDialog(
            card = card,
            accounts = accounts,
            onDismiss = { payCard = null },
            onConfirmPay = { amt, accId, notes ->
                viewModel.payCreditCardBill(card, amt, accId, notes)
                payCard = null
            }
        )
    }

    historyCard?.let { card ->
        CreditCardHistoryDialog(
            card = card,
            viewModel = viewModel,
            onDismiss = { historyCard = null }
        )
    }
}

@Composable
private fun AddCreditCardDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, BigDecimal, BigDecimal, Int, Int, Int) -> Unit
) {
    var cardName by remember { mutableStateOf("") }
    var bankName by remember { mutableStateOf("") }
    var last4 by remember { mutableStateOf("") }
    var limitText by remember { mutableStateOf("") }
    var outstandingText by remember { mutableStateOf("0") }
    var cycleStartText by remember { mutableStateOf("1") }
    var statementDayText by remember { mutableStateOf("15") }
    var dueDayText by remember { mutableStateOf("5") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Credit Card") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = cardName,
                    onValueChange = { cardName = it },
                    label = { Text("Card Name (e.g., Millennia)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bankName,
                    onValueChange = { bankName = it },
                    label = { Text("Bank Name (e.g., HDFC Bank)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = last4,
                    onValueChange = { if (it.length <= 4) last4 = it },
                    label = { Text("Last 4 Digits (Optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it },
                    label = { Text("Total Credit Limit (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = outstandingText,
                    onValueChange = { outstandingText = it },
                    label = { Text("Current Outstanding (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cycleStartText,
                        onValueChange = { cycleStartText = it },
                        label = { Text("Cycle Day") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = statementDayText,
                        onValueChange = { statementDayText = it },
                        label = { Text("Stmt Day") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dueDayText,
                        onValueChange = { dueDayText = it },
                        label = { Text("Due Day") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val limit = CurrencyUtils.parseAmount(limitText)
                val out = CurrencyUtils.parseAmount(outstandingText)
                if (cardName.isNotBlank() && limit > BigDecimal.ZERO) {
                    onSave(
                        cardName,
                        bankName.ifBlank { "Bank" },
                        last4,
                        limit,
                        out,
                        cycleStartText.toIntOrNull() ?: 1,
                        statementDayText.toIntOrNull() ?: 15,
                        dueDayText.toIntOrNull() ?: 5
                    )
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

@Composable
private fun PayCreditCardDialog(
    card: CreditCardEntity,
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onConfirmPay: (BigDecimal, Long?, String) -> Unit
) {
    var amountText by remember { mutableStateOf(card.outstandingAmount.toPlainString()) }
    var selectedAccount by remember { mutableStateOf(accounts.firstOrNull()) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pay ${card.cardName} Bill") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    tex
