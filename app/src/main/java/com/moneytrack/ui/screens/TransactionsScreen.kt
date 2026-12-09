package com.moneytrack.ui.screens

import android.app.TimePickerDialog
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneytrack.core.util.CurrencyUtils
import com.moneytrack.data.local.AccountEntity
import com.moneytrack.data.local.CategoryEntity
import com.moneytrack.data.local.CreditCardEntity
import com.moneytrack.data.local.PaymentMethod
import com.moneytrack.data.local.RecurrenceFrequency
import com.moneytrack.data.local.TransactionEntity
import com.moneytrack.data.local.TransactionType
import com.moneytrack.domain.model.CategoryDefaults
import com.moneytrack.ui.components.DateSelectorField
import com.moneytrack.ui.components.SelectorDropdown
import com.moneytrack.ui.viewmodel.MoneyTrackViewModel
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(viewModel: MoneyTrackViewModel) {
    val transactions by viewModel.filteredTransactions.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val creditCards by viewModel.creditCards.collectAsStateWithLifecycle()
    val customCategories by viewModel.customCategories.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedType by viewModel.selectedTypeFilter.collectAsStateWithLifecycle()
    val selectedAccountFilter by viewModel.selectedAccountFilter.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var showEditorDialog by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }

    val accountMap = remember(accounts) { accounts.associateBy { it.id } }
    val dateTimeFmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    Scaffold(
        modifier = Modifier.statusBarsPadding(),
        topBar = {
            TopAppBar(
                title = { Text("Complete Ledger", fontWeight = FontWeight.ExtraBold) },
                actions = {
                    if (searchQuery.isNotEmpty() || selectedType != null || selectedAccountFilter != null) {
                        TextButton(onClick = { viewModel.clearTransactionFilters() }) {
                            Text("Reset", fontWeight = FontWeight.Bold)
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
                },
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Entry")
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
                            Icon(Icons.Default.Clear, contentDescription = "Clear")
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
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
                        onClick = { viewModel.updateTypeFilter(if (selectedType == type) null else type) },
                        label = { Text(type.label) }
                    )
                }
                accounts.forEach { acc ->
                    FilterChip(
                        selected = selectedAccountFilter == acc.id,
                        onClick = { viewModel.updateAccountFilter(if (selectedAccountFilter == acc.id) null else acc.id) },
                        label = { Text(acc.name) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                contentPadding = PaddingValues(bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(transactions, key = { it.id }) { tx ->
                    val amountColor = when {
                        tx.isCardBillSettlement -> Color(0xFF0284C7)
                        tx.paymentMethod == PaymentMethod.CREDIT_CARD -> Color(0xFF7C3AED)
                        tx.type == TransactionType.INCOME -> Color(0xFF059669)
                        tx.type == TransactionType.EXPENSE -> Color(0xFFDC2626)
                        else -> Color(0xFF2563EB)
                    }
                    val prefix = when (tx.type) {
                        TransactionType.INCOME -> "+"
                        TransactionType.EXPENSE -> "-"
                        TransactionType.TRANSFER -> "~"
                    }
                    val amtText = if (settings.isPrivacyMasked) "****" else "$prefix${CurrencyUtils.formatInr(tx.amount)}"

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                editingTransaction = tx
                                showEditorDialog = true
                            },
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${tx.category} (${tx.subcategory.ifBlank { "General" }}) - ${tx.paymentMethod.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${accountMap[tx.accountId]?.name ?: "Account"} | ${dateTimeFmt.format(Date(tx.dateMillis))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = amountColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = amtText,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = amountColor,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                                Row {
                                    IconButton(onClick = {
                                        editingTransaction = tx
                                        showEditorDialog = true
                                    }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit")
                                    }
                                    IconButton(onClick = { viewModel.deleteTransaction(tx) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFDC2626))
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
            initialDateMillis = editingTransaction?.dateMillis ?: System.currentTimeMillis(),
            accounts = accounts,
            creditCards = creditCards,
            customCategories = customCategories,
            onAddCustomCategory = { name, isInc, subs -> viewModel.addCustomCategory(name, isInc, subs) },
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
fun TransactionEditorDialog(
    existing: TransactionEntity?,
    initialDateMillis: Long,
    accounts: List<AccountEntity>,
    creditCards: List<CreditCardEntity>,
    customCategories: List<CategoryEntity>,
    onAddCustomCategory: (String, Boolean, List<String>) -> Unit,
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
    val context = LocalContext.current
    val zone = ZoneId.systemDefault()
    val initialZoned = remember(initialDateMillis) { Instant.ofEpochMilli(initialDateMillis).atZone(zone) }

    var selectedType by remember { mutableStateOf(existing?.type ?: TransactionType.EXPENSE) }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var amountText by remember { mutableStateOf(existing?.amount?.toPlainString() ?: "") }
    var showNewCatDialog by remember { mutableStateOf(false) }

    val availableCategories = remember(selectedType, customCategories) {
        when (selectedType) {
            TransactionType.INCOME -> (CategoryDefaults.allIncomeCategoryNames +
                customCategories.filter { it.isIncome }.map { it.name }).distinct()
            TransactionType.EXPENSE -> (CategoryDefaults.allExpenseCategoryNames +
                customCategories.filter { !it.isIncome }.map { it.name }).distinct()
            TransactionType.TRANSFER -> listOf("Account Transfer")
        }
    }

    var selectedCategory by remember(selectedType, availableCategories) {
        mutableStateOf(
            if (existing != null && existing.type == selectedType && availableCategories.contains(existing.category))
                existing.category
            else availableCategories.first()
        )
    }

    val subcategories = remember(selectedCategory, selectedType, customCategories) {
        if (selectedType == TransactionType.TRANSFER) listOf("Self Transfer")
        else {
            val customMatch = customCategories.find { it.name.equals(selectedCategory, ignoreCase = true) }
            val customSubs = customMatch?.subcategoriesCsv?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }.orEmpty()
            (CategoryDefaults.subcategoriesFor(selectedCategory, selectedType == TransactionType.INCOME) + customSubs).distinct()
        }
    }

    var selectedSubcategory by remember(selectedCategory, subcategories) {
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
        mutableStateOf(accounts.find { it.id == existing?.toAccountId } ?: accounts.getOrNull(1) ?: accounts.firstOrNull())
    }
    var selectedCard by remember {
        mutableStateOf(creditCards.find { it.id == existing?.creditCardId } ?: creditCards.firstOrNull())
    }

    var dateOnlyMillis by remember { mutableLongStateOf(initialDateMillis) }
    var pickedHour by remember { mutableIntStateOf(initialZoned.hour) }
    var pickedMinute by remember { mutableIntStateOf(initialZoned.minute) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var selectedRecurrence by remember { mutableStateOf(existing?.recurrence ?: RecurrenceFrequency.NONE) }

    val formattedTime = remember(pickedHour, pickedMinute) {
        val lt = LocalTime.of(pickedHour, pickedMinute)
        val amPm = if (pickedHour >= 12) "PM" else "AM"
        val h12 = when {
            pickedHour == 0 -> 12
            pickedHour > 12 -> pickedHour - 12
            else -> pickedHour
        }
        String.format(Locale.US, "%02d:%02d %s", h12, lt.minute, amPm)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Entry" else "Edit Entry (Date & Time)", fontWeight = FontWeight.Bold) },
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
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title / Description") },
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (selectedType != TransactionType.TRANSFER) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            SelectorDropdown(
                                label = "Category",
                                options = availableCategories,
                                selectedOption = selectedCategory,
                                optionLabel = { it },
                                onOptionSelected = { selectedCategory = it }
                            )
                        }
                        OutlinedButton(
                            onClick = { showNewCatDialog = true },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("+ Cat", fontWeight = FontWeight.Bold)
                        }
                    }

                    SelectorDropdown(
                        label = "Subcategory",
                        options = subcategories,
                        selectedOption = selectedSubcategory,
                        optionLabel = { it },
                        onOptionSelected = { selectedSubcategory = it }
                    )
                }

                SelectorDropdown(
                    label = "Payment Method",
                    options = PaymentMethod.entries,
                    selectedOption = selectedMethod,
                    optionLabel = { it.label },
                    onOptionSelected = { selectedMethod = it }
                )

                if (selectedType == TransactionType.EXPENSE && selectedMethod == PaymentMethod.CREDIT_CARD && creditCards.isNotEmpty()) {
                    SelectorDropdown(
                        label = "Credit Card",
                        options = creditCards,
                        selectedOption = selectedCard,
                        optionLabel = { "${it.cardName} (${it.bankName})" },
                        onOptionSelected = { selectedCard = it }
                    )
                } else {
                    SelectorDropdown(
                        label = if (selectedType == TransactionType.TRANSFER) "From Account" else "Account",
                        options = accounts,
                        selectedOption = selectedAccount,
                        optionLabel = { "${it.name} (${CurrencyUtils.formatInr(it.currentBalance, false)})" },
                        onOptionSelected = { selectedAccount = it }
                    )
                }

                if (selectedType == TransactionType.TRANSFER) {
                    SelectorDropdown(
                        label = "To Account",
                        options = accounts,
                        selectedOption = selectedToAccount,
                        optionLabel = { "${it.name} (${CurrencyUtils.formatInr(it.currentBalance, false)})" },
                        onOptionSelected = { selectedToAccount = it }
                    )
                }

                // Editable Date & Time Row
                DateSelectorField(
                    label = "Date (DD/MM/YYYY)",
                    selectedMillis = dateOnlyMillis,
                    onDateSelected = { dateOnlyMillis = it }
                )

                OutlinedButton(
                    onClick = {
                        TimePickerDialog(
                            context,
                            { _, h, m ->
                                pickedHour = h
                                pickedMinute = m
                            },
                            pickedHour,
                            pickedMinute,
                            false
                        ).show()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.AccessTime, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Time: $formattedTime (Tap to change)", fontWeight = FontWeight.SemiBold)
                }

                SelectorDropdown(
                    label = "Repeat / Recurring",
                    options = RecurrenceFrequency.entries,
                    selectedOption = selectedRecurrence,
                    optionLabel = { it.label },
                    onOptionSelected = { selectedRecurrence = it }
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsedAmount = CurrencyUtils.parseAmount(amountText)
                    val accId = selectedAccount?.id ?: return@TextButton
                    if (parsedAmount > BigDecimal.ZERO) {
                        val localDate = Instant.ofEpochMilli(dateOnlyMillis).atZone(zone).toLocalDate()
                        val combinedMillis = localDate
                            .atTime(pickedHour, pickedMinute)
                            .atZone(zone)
                            .toInstant()
                            .toEpochMilli()

                        onSave(
                            title.ifBlank { selectedCategory },
                            parsedAmount,
                            selectedType,
                            selectedCategory,
                            selectedSubcategory,
                            selectedMethod,
                            accId,
                            if (selectedType == TransactionType.TRANSFER) selectedToAccount?.id else null,
                            if (selectedMethod == PaymentMethod.CREDIT_CARD) selectedCard?.id else null,
                            combinedMillis,
                            notes,
                            selectedRecurrence
                        )
                    }
                }
            ) {
                Text("Save Entry", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showNewCatDialog) {
        var catName by remember { mutableStateOf("") }
        var subText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewCatDialog = false },
            title = { Text("Add Custom Category") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = catName,
                        onValueChange = { catName = it },
                        label = { Text("Category Name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = subText,
                        onValueChange = { subText = it },
                        label = { Text("Subcategories (comma-separated)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (catName.isNotBlank()) {
                        onAddCustomCategory(
                            catName,
                            selectedType == TransactionType.INCOME,
                            subText.split(",")
                        )
                        selectedCategory = catName.trim()
                        showNewCatDialog = false
                    }
                }) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewCatDialog = false }) { Text("Cancel") }
            }
        )
    }
}
// END
