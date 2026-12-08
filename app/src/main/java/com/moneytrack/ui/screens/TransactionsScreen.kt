package com.moneytrack.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableLongStateOf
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
import com.moneytrack.data.local.PaymentMethod
import com.moneytrack.data.local.RecurrenceFrequency
import com.moneytrack.data.local.TransactionEntity
import com.moneytrack.data.local.TransactionType
import com.moneytrack.domain.model.CategoryDefaults
import com.moneytrack.ui.components.DateSelectorField
import com.moneytrack.ui.components.SelectorDropdown
import com.moneytrack.ui.theme.ExpenseRedLight
import com.moneytrack.ui.theme.IncomeGreenLight
import com.moneytrack.ui.theme.TransferBlueLight
import com.moneytrack.ui.viewmodel.MoneyTrackViewModel
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(viewModel: MoneyTrackViewModel) {
    val transactions by viewModel.filteredTransactions.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val creditCards by viewModel.creditCards.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedType by viewModel.selectedTypeFilter.collectAsStateWithLifecycle()
    val selectedAccountFilter by viewModel.selectedAccountFilter.collectAsStateWithLifecycle()

    var showEditorDialog by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }

    val accountMap = remember(accounts) { accounts.associateBy { it.id } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Transactions", fontWeight = FontWeight.Bold) },
                actions = {
                    if (searchQuery.isNotEmpty() || selectedType != null || selectedAccountFilter != null) {
                        TextButton(onClick = { viewModel.clearTransactionFilters() }) {
                            Text("Reset")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingTransaction = null
                    showEditorDialog = true
                }
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Transaction")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.updateSearchQuery(it) },
                placeholder = { Text("Search title, category, or notes...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear Search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedType == null,
                    onClick = { viewModel.updateTypeFilter(null) },
                    label = { Text("All") }
                )
                TransactionType.entries.forEach { type ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = {
                            viewModel.updateTypeFilter(if (selectedType == type) null else type)
                        },
                        label = { Text(type.label) }
                    )
                }
                accounts.forEach { acc ->
                    FilterChip(
                        selected = selectedAccountFilter == acc.id,
                        onClick = {
                            viewModel.updateAccountFilter(if (selectedAccountFilter == acc.id) null else acc.id)
                        },
                        label = { Text(acc.name) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (transactions.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "No matching transactions found.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(transactions, key = { it.id }) { tx ->
                        val amountColor = when (tx.type) {
                            TransactionType.INCOME -> IncomeGreenLight
                            TransactionType.EXPENSE -> ExpenseRedLight
                            TransactionType.TRANSFER -> TransferBlueLight
                        }
                        val prefix = when (tx.type) {
                            TransactionType.INCOME -> "+"
                            TransactionType.EXPENSE -> "-"
                            TransactionType.TRANSFER -> "\u21C4 "
                        }
                        val fromAccName = accountMap[tx.accountId]?.name ?: "Account"
                        val toAccName = tx.toAccountId?.let { accountMap[it]?.name }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = tx.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            if (tx.recurrence != RecurrenceFrequency.NONE) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Icon(
                                                    imageVector = Icons.Default.Repeat,
                                                    contentDescription = "Recurring",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        val subText = if (tx.subcategory.isNotBlank()) {
                                            "${tx.category} (${tx.subcategory})"
                                        } else {
                                            tx.category
                                        }
                                        Text(
                                            text = "$subText \u2022 ${tx.paymentMethod.label}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        val routeText = if (tx.type == TransactionType.TRANSFER && toAccName != null) {
                                            "$fromAccName \u2192 $toAccName \u2022 ${DateUtils.formatDate(tx.dateMillis)}"
                                        } else {
                                            "$fromAccName \u2022 ${DateUtils.formatDate(tx.dateMillis)}"
                                        }
                                        Text(
                                            text = routeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (tx.notes.isNotBlank()) {
                                            Text(
                                                text = "Note: ${tx.notes}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "$prefix${CurrencyUtils.formatInr(tx.amount)}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = amountColor
                                        )
                                        Row {
                                            IconButton(
                                                onClick = {
                                                    editingTransaction = tx
                                                    showEditorDialog = true
                                                }
                                            ) {
                                                Icon(
                                                    Icons.Default.Edit,
                                                    contentDescription = "Edit",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            IconButton(onClick = { viewModel.deleteTransaction(tx) }) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = "Delete",
                                                    tint = ExpenseRedLight
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditorDialog) {
        TransactionEditorDialog(
            existing = editingTransaction,
            accounts = accounts,
            creditCards = creditCards,
            onDismiss = { showEditorDialog = false },
            onSave = { title, amount, type, category, subcat, method, accId, toAccId, cardId, dateMillis, notes, recurrence ->
                viewModel.saveTransaction(
                    existingId = editingTransaction?.id,
                    title = title,
                    amount = amount,
                    type = type,
                    category = category,
                    subcategory = subcat,
                    paymentMethod = method,
                    accountId = accId,
                    toAccountId = toAccId,
                    creditCardId = cardId,
                    dateMillis = dateMillis,
                    notes = notes,
                    recurrence = recurrence
                )
                showEditorDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionEditorDialog(
    existing: TransactionEntity?,
    accounts: List<AccountEntity>,
    creditCards: List<CreditCardEntity>,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        amount: BigDecimal,
        type: TransactionType,
        category: String,
        subcategory: String,
        paymentMethod: PaymentMethod,
        accountId: Long,
        toAccountId: Long?,
        creditCardId: Long?,
        dateMillis: Long,
        notes: String,
        recurrence: RecurrenceFrequency
    ) -> Unit
) {
    var selectedType by remember { mutableStateOf(existing?.type ?: TransactionType.EXPENSE) }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var amountText by remember { mutableStateOf(existing?.amount?.toPlainString() ?: "") }

    val availableCategories = when (selectedType) {
        TransactionType.INCOME -> CategoryDefaults.allIncomeCategoryNames
        TransactionType.EXPENSE -> CategoryDefaults.allExpenseCategoryNames
        TransactionType.TRANSFER -> listOf("Account Transfer")
    }

    var selectedCategory by remember(selectedType) {
        mutableStateOf(
            if (existing != null && existing.type == selectedType) existing.category
            else availableCategories.first()
        )
    }

    val subcategories = remember(selectedCategory, selectedType) {
        if (selectedType == TransactionType.TRANSFER) listOf("Self Transfer")
        else CategoryDefaults.subcategoriesFor(selectedCategory, selectedType == TransactionType.INCOME)
    }

    var selectedSubcategory by remember(selectedCategory, selectedType) {
        mutableStateOf(
            if (existing != null && existing.category == selectedCategory && existing.subcategory.isNotBlank())
                existing.subcategory
            else subcategories.firstOrNull() ?: "General"
        )
    }

    var selectedMethod by remember { mutableStateOf(existing?.paymentMethod ?: PaymentMethod.UPI) }
    var selectedAccount by remember {
        mutableStateOf(accounts.find { it.id == existing?.accountId } ?: accounts.firstOrNull())
    }
    var selectedToAccount by remember {
        mutableStateOf(
            accounts.find { it.id == existing?.toAccountId }
                ?: accounts.getOrNull(1)
                ?: accounts.firstOrNull()
        )
    }
    var selectedCard by remember {
        mutableStateOf(creditCards.find { it.id == existing?.creditCardId } ?: creditCards.firstOrNull())
    }
    var dateMillis by remember { mutableLongStateOf(existing?.dateMillis ?: DateUtils.todayMillis()) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var selectedRecurrence by remember { mutableStateOf(existing?.recurrence ?: RecurrenceFrequency.NONE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (existing == null) "New Transaction" else "Edit Transaction")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    TransactionType.entries.forEachIndexed { index, type ->
                        SegmentedButton(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            shape = SegmentedButtonDefaults.itemShape(index, TransactionType.entries.size)
                        ) {
                            Text(type.label, maxLines = 1)
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount (\u20B9)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { titl                                          )
                                            if (tx.recurrence != RecurrenceFrequency.NONE) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Icon(
                                                    imageVector = Icons.Default.Repeat,
                                                    contentDescription = "Recurring",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        val subText = if (tx.subcategory.isNotBlank()) {
                                            "${tx.category} (${tx.subcategory})"
                                        } else {
                                            tx.category
                                        }
                                        Text(
                                            text = "$subText • ${tx.paymentMethod.label}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        val routeText = if (tx.type == TransactionType.TRANSFER && toAccName != null) {
                                            "$fromAccName → $toAccName • ${DateUtils.formatDate(tx.dateMillis)}"
                                        } else {
                                            "$fromAccName • ${DateUtils.formatDate(tx.dateMillis)}"
                                        }
                                        Text(
                                            text = routeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (tx.notes.isNotBlank()) {
                                            Text(
                                                text = "Note: ${tx.notes}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "$prefix${CurrencyUtils.formatInr(tx.amount)}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = amountColor
                                        )
                                        Row {
                                            IconButton(
                                                onClick = {
                                                    editingTransaction = tx
                                                    showEditorDialog = true
                                                }
                                            ) {
                                                Icon(
                                                    Icons.Default.Edit,
                                                    contentDescription = "Edit",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            IconButton(onClick = { viewModel.deleteTransaction(tx) }) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = "Delete",
                                                    tint = ExpenseRedLight
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditorDialog) {
        TransactionEditorDialog(
            existing = editingTransaction,
            accounts = accounts,
            creditCards = creditCards,
            onDismiss = { showEditorDialog = false },
            onSave = { title, amount, type, category, subcat, method, accId, toAccId, cardId, dateMillis, notes, recurrence ->
                viewModel.saveTransaction(
                    existingId = editingTransaction?.id,
                    title = title,
                    amount = amount,
                    type = type,
                    category = category,
                    subcategory = subcat,
                    paymentMethod = method,
                    accountId = accId,
                    toAccountId = toAccId,
                    creditCardId = cardId,
                    dateMillis = dateMillis,
                    notes = notes,
                    recurrence = recurrence
                )
                showEditorDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionEditorDialog(
    existing: TransactionEntity?,
    accounts: List<AccountEntity>,
    creditCards: List<CreditCardEntity>,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        amount: BigDecimal,
        type: TransactionType,
        category: String,
        subcategory: String,
        paymentMethod: PaymentMethod,
        accountId: Long,
        toAccountId: Long?,
        creditCardId: Long?,
        dateMillis: Long,
        notes: String,
        recurrence: RecurrenceFrequency
    ) -> Unit
) {
    var selectedType by remember { mutableStateOf(existing?.type ?: TransactionType.EXPENSE) }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var amountText by remember { mutableStateOf(existing?.amount?.toPlainString() ?: "") }

    val availableCategories = when (selectedType) {
        TransactionType.INCOME -> CategoryDefaults.allIncomeCategoryNames
        TransactionType.EXPENSE -> CategoryDefaults.allExpenseCategoryNames
        TransactionType.TRANSFER -> listOf("Account Transfer")
    }

    var selectedCategory by remember(selectedType) {
        mutableStateOf(
            if (existing != null && existing.type == selectedType) existing.category
            else availableCategories.first()
        )
    }

    val subcategories = remember(selectedCategory, selectedType) {
        if (selectedType == TransactionType.TRANSFER) listOf("Self Transfer")
        else CategoryDefaults.subcategoriesFor(selectedCategory, selectedType == TransactionType.INCOME)
    }

    var selectedSubcategory by remember(selectedCategory, selectedType) {
        mutableStateOf(
            if (existing != null && existing.category == selectedCategory && existing.subcategory.isNotBlank())
                existing.subcategory
            else subcategories.firstOrNull() ?: "General"
        )
    }

    var selectedMethod by remember { mutableStateOf(existing?.paymentMethod ?: PaymentMethod.UPI) }
    var selectedAccount by remember {
        mutableStateOf(accounts.find { it.id == existing?.accountId } ?: accounts.firstOrNull())
    }
    var selectedToAccount by remember {
        mutableStateOf(
            accounts.find { it.id == existing?.toAccountId }
                ?: accounts.getOrNull(1)
                ?: accounts.firstOrNull()
        )
    }
    var selectedCard by remember {
        mutableStateOf(creditCards.find { it.id == existing?.creditCardId } ?: creditCards.firstOrNull())
    }
    var dateMillis by remember { mutableLongStateOf(existing?.dateMillis ?: DateUtils.todayMillis()) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var selectedRecurrence by remember { mutableStateOf(existing?.recurrence ?: RecurrenceFrequency.NONE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (existing == null) "New Transaction" else "Edit Transaction")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    TransactionType.entries.forEachIndexed { index, type ->
                        SegmentedButton(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            shape = SegmentedButtonDefaults.itemShape(index, TransactionType.entries.size)
                        ) {
                            Text(type.label, maxLines = 1)
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = title,
              
