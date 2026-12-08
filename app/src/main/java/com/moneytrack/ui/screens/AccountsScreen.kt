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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.moneytrack.data.local.AccountType
import com.moneytrack.data.local.PaymentMethod
import com.moneytrack.data.local.RecurrenceFrequency
import com.moneytrack.data.local.TransactionType
import com.moneytrack.ui.components.SelectorDropdown
import com.moneytrack.ui.theme.ExpenseRedLight
import com.moneytrack.ui.theme.IncomeGreenLight
import com.moneytrack.ui.viewmodel.MoneyTrackViewModel
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountsScreen(
    viewModel: MoneyTrackViewModel,
    onNavigateBack: () -> Unit
) {
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    var showAddAccountDialog by remember { mutableStateOf(false) }
    var showTransferDialog by remember { mutableStateOf(false) }
    var historyAccount by remember { mutableStateOf<AccountEntity?>(null) }

    val totalLiquidity = accounts.fold(BigDecimal.ZERO) { acc, a -> acc + a.currentBalance }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Accounts & Wallets", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (accounts.size >= 2) {
                        IconButton(onClick = { showTransferDialog = true }) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = "Transfer")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddAccountDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add Account")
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Combined Balance (${accounts.size} Accounts)",
                                style = MaterialTheme.typography.labelMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = CurrencyUtils.formatInr(totalLiquidity),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (accounts.size >= 2) {
                            Button(onClick = { showTransferDialog = true }) {
                                Icon(Icons.Default.SwapHoriz, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Transfer")
                            }
                        }
                    }
                }
            }

            items(accounts, key = { it.id }) { account ->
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
                                Text(
                                    text = account.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                val last4Label = if (account.accountNumberLast4.isNotBlank()) {
                                    " • •••• ${account.accountNumberLast4}"
                                } else ""
                                Text(
                                    text = "${account.type.label}$last4Label",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = CurrencyUtils.formatInr(account.currentBalance),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (account.currentBalance >= BigDecimal.ZERO) IncomeGreenLight else ExpenseRedLight
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Opening: ${CurrencyUtils.formatInr(account.openingBalance)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row {
                                OutlinedButton(
                                    onClick = { historyAccount = account },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Default.History, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("History")
                                }
                                if (accounts.size > 1) {
                                    IconButton(onClick = { viewModel.deleteAccount(account) }) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Delete Account",
                                            tint = ExpenseRedLight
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

    if (showAddAccountDialog) {
        AddAccountDialog(
            onDismiss = { showAddAccountDialog = false },
            onSave = { name, type, openingBal, last4 ->
                viewModel.addAccount(name, type, openingBal, last4)
                showAddAccountDialog = false
            }
        )
    }

    if (showTransferDialog && accounts.size >= 2) {
        TransferBetweenAccountsDialog(
            accounts = accounts,
            onDismiss = { showTransferDialog = false },
            onTransfer = { fromAcc, toAcc, amount, notes ->
                viewModel.saveTransaction(
                    title = "Transfer: ${fromAcc.name} → ${toAcc.name}",
                    amount = amount,
                    type = TransactionType.TRANSFER,
                    category = "Account Transfer",
                    subcategory = "Self Transfer",
                    paymentMethod = PaymentMethod.NET_BANKING,
                    accountId = fromAcc.id,
                    toAccountId = toAcc.id,
                    dateMillis = DateUtils.todayMillis(),
                    notes = notes,
                    recurrence = RecurrenceFrequency.NONE
                )
                showTransferDialog = false
            }
        )
    }

    historyAccount?.let { acc ->
        AccountHistoryDialog(
            account = acc,
            viewModel = viewModel,
            onDismiss = { historyAccount = null }
        )
    }
}

@Composable
private fun AddAccountDialog(
    onDismiss: () -> Unit,
    onSave: (String, AccountType, BigDecimal, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(AccountType.BANK) }
    var openingBalanceText by remember { mutableStateOf("0") }
    var last4 by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Account / Wallet") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Account Name (e.g., SBI Savings)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                SelectorDropdown(
                    label = "Account Type",
                    options = AccountType.entries,
                    selectedOption = selectedType,
                    optionLabel = { it.label },
                    onOptionSelected = { selectedType = it }
                )
                OutlinedTextField(
                    value = openingBalanceText,
                    onValueChange = { openingBalanceText = it },
                    label = { Text("Opening Balance (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank()) {
                    onSave(name, selectedType, CurrencyUtils.parseAmount(openingBalanceText), last4)
                }
            }) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun TransferBetweenAccountsDialog(
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onTransfer: (AccountEntity, AccountEntity, BigDecimal, String) -> Unit
) {
    var fromAcc by remember { mutableStateOf(accounts.first()) }
    var toAcc by remember { mutableStateOf(accounts[1]) }
    var amountText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Transfer Between Accounts") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SelectorDropdown(
                    label = "From Account",
                    options = accounts,
                    selectedOption = fromAcc,
                    optionLabel = { "${it.name} (${CurrencyUtils.formatInr(it.currentBalance, false)})" },
                    onOptionSelected = { fromAcc = it }
                )
                SelectorDropdown(
                    label = "To Account",
                    options = accounts,
                    selectedOption = toAcc,
                    optionLabel = { "${it.name} (${CurrencyUtils.formatInr(it.currentBalance, false)})" },
                    onOptionSelected = { toAcc = it }
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val amt = CurrencyUtils.parseAmount(amountText)
                if (amt > BigDecimal.ZERO && fromAcc.id != toAcc.id) {
                    onTransfer(fromAcc, toAcc, amt, notes)
                }
            }) {
                Text("Transfer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AccountHistoryDialog(
    account: AccountEntity,
    viewModel: MoneyTrackViewModel,
    onDismiss: () -> Unit
) {
    val history by viewModel.observeAccountHistory(account.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${account.name} History") },
        text = {
            if (history.isEmpty()) {
                Text("No balance history recorded yet.")
            } else {
                LazyColumn(
                    modifier = Modifier.height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(history) { item ->
                        Card(shape = RoundedCornerShape(10.dp)) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = item.reason,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = DateUtils.formatDate(item.recordedAt),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    Text(
                                        text = "Bal: ${CurrencyUtils.formatInr(item.balanceAfter)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
