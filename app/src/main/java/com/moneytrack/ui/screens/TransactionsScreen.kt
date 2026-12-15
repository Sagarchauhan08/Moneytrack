package com.moneytrack.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneytrack.core.util.CurrencyUtils
import com.moneytrack.core.util.DateUtils
import com.moneytrack.data.local.AccountEntity
import com.moneytrack.data.local.CategoryEntity
import com.moneytrack.data.local.CreditCardEntity
import com.moneytrack.data.local.PaymentMethod
import com.moneytrack.data.local.RecurrenceFrequency
import com.moneytrack.data.local.TransactionEntity
import com.moneytrack.data.local.TransactionType
import com.moneytrack.domain.model.CategoryDefaults
import com.moneytrack.ui.components.GlassButton
import com.moneytrack.ui.components.GlassButtonVariant
import com.moneytrack.ui.components.GlassField
import com.moneytrack.ui.components.GlassIconButton
import com.moneytrack.ui.components.GlassSheet
import com.moneytrack.ui.components.ProfileHeaderBadge
import com.moneytrack.ui.components.SegmentedControl
import com.moneytrack.ui.theme.LocalGlassTokens
import com.moneytrack.ui.viewmodel.MoneyTrackViewModel
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@Composable
fun TransactionsScreen(viewModel: MoneyTrackViewModel) {
    val tokens = LocalGlassTokens.current
    val transactions by viewModel.filteredTransactions.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val creditCards by viewModel.creditCards.collectAsStateWithLifecycle()
    val customCategories by viewModel.customCategories.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedType by viewModel.selectedTypeFilter.collectAsStateWithLifecycle()
    val selectedAccountFilter by viewModel.selectedAccountFilter.collectAsStateWithLifecycle()
    val selectedCategoryFilter by viewModel.selectedCategoryFilter.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var showEditorSheet by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var deleteCandidate by remember { mutableStateOf<TransactionEntity?>(null) }
    var showAccountFilterMenu by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }

    val mask = settings.isPrivacyMasked
    val accountMap = remember(accounts) { accounts.associateBy { it.id } }
    val cardMap = remember(creditCards) { creditCards.associateBy { it.id } }

    // Group entries by date heading ("Wed, 09 Dec 2026")
    val groupedByDate = remember(transactions) {
        transactions
            .sortedByDescending { it.dateMillis }
            .groupBy { DateUtils.toLocalDate(it.dateMillis) }
    }

    val segmentOptions = listOf("All", "Income", "Expense", "Transfer")
    val selectedSegmentIndex = when (selectedType) {
        null -> 0
        TransactionType.INCOME -> 1
        TransactionType.EXPENSE -> 2
        TransactionType.TRANSFER -> 3
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProfileHeaderBadge(
                    userName = settings.userName,
                    photoPath = settings.profilePhotoPath,
                    onClick = { showProfileSheet = true }
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (searchQuery.isNotEmpty() || selectedType != null || selectedAccountFilter != null || selectedCategoryFilter != null) {
                        TextButton(onClick = { viewModel.clearTransactionFilters() }) {
                            Text("Clear", color = tokens.accentStart, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Text(
                        text = "Ledger",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Search field + Account Filter icon button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.updateSearchQuery(it) },
                    placeholder = { Text("Search title, category or notes", color = tokens.textMuted, fontSize = 14.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = tokens.textSecondary) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            GlassIconButton(
                                icon = Icons.Rounded.Clear,
                                contentDescription = "Clear search",
                                onClick = { viewModel.updateSearchQuery("") },
                                containerColor = Color.Transparent
                            )
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )

                Box {
                    GlassIconButton(
                        icon = Icons.Rounded.FilterList,
                        contentDescription = "Filter by account",
                        onClick = { showAccountFilterMenu = true },
                        tint = if (selectedAccountFilter != null) tokens.accentStart else tokens.textPrimary
                    )
                    DropdownMenu(
                        expanded = showAccountFilterMenu,
                        onDismissRequest = { showAccountFilterMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("All accounts") },
                            onClick = {
                                viewModel.updateAccountFilter(null)
                                showAccountFilterMenu = false
                            }
                        )
                        accounts.forEach { acc ->
                            DropdownMenuItem(
                                text = { Text(acc.name) },
                                onClick = {
                                    viewModel.updateAccountFilter(acc.id)
                                    showAccountFilterMenu = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Segmented Control: All, Income, Expense, Transfer
            SegmentedControl(
                options = segmentOptions,
                selectedIndex = selectedSegmentIndex,
                onSelect = { idx ->
                    val nextType = when (idx) {
                        1 -> TransactionType.INCOME
                        2 -> TransactionType.EXPENSE
                        3 -> TransactionType.TRANSFER
                        else -> null
                    }
                    viewModel.updateTypeFilter(nextType)
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                contentPadding = PaddingValues(bottom = 136.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                groupedByDate.forEach { (date, dayList) ->
                    val dayIncome = dayList.filter { it.type == TransactionType.INCOME && !CategoryDefaults.isIntermediaryTransaction(it) }
                        .fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
                    val dayExpense = dayList.filter { it.type == TransactionType.EXPENSE && !it.isCardBillSettlement && !CategoryDefaults.isIntermediaryTransaction(it) }
                        .fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
                    val dayNet = dayIncome - dayExpense

                    item(key = "header_$date") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = DateUtils.formatDayHeading(date),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textSecondary
                            )
                            val netLabel = when {
                                mask -> "Net ₹ ••••"
                                dayNet >= BigDecimal.ZERO -> "Net +${CurrencyUtils.formatInr(dayNet, false).removePrefix("₹")}"
                                else -> "Net -${CurrencyUtils.formatInr(dayNet.abs(), false).removePrefix("₹")}"
                            }
                            Text(
                                text = netLabel,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (dayNet >= BigDecimal.ZERO) Color(0xFF10B981) else Color(0xFFE11D48)
                            )
                        }
                    }

                    items(dayList, key = { it.id }) { tx ->
                        val resolvedSourceName = when {
                            tx.isCardBillSettlement -> {
                                val bankName = accountMap[tx.accountId]?.name ?: "Bank"
                                val cardName = cardMap[tx.creditCardId]?.cardName ?: "Card"
                                "$bankName → $cardName"
                            }
                            tx.creditCardId != null -> {
                                cardMap[tx.creditCardId]?.cardName ?: "Credit Card"
                            }
                            else -> {
                                accountMap[tx.accountId]?.name ?: "Account"
                            }
                        }

                        CalendarEntryRowCard(
                            tx = tx,
                            accountName = resolvedSourceName,
                            isMasked = mask,
                            onEdit = {
                                editingTransaction = tx
                                showEditorSheet = true
                            },
                            onDeleteRequest = { deleteCandidate = tx }
                        )
                    }
                }
            }
        }

        // Extended Button "Add entry" bottom-right above tab bar
        GlassButton(
            text = "Add entry",
            icon = Icons.Rounded.Add,
            variant = GlassButtonVariant.PRIMARY,
            onClick = {
                editingTransaction = null
                showEditorSheet = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 92.dp)
        )
    }

    if (showEditorSheet) {
        TransactionEditorSheet(
            existing = editingTransaction,
            initialDateMillis = editingTransaction?.dateMillis ?: System.currentTimeMillis(),
            defaultAccountId = viewModel.preferredDefaultAccountId(),
            accounts = accounts,
            creditCards = creditCards,
            customCategories = customCategories,
            onAddCustomCategory = { name, isInc, subs ->
                viewModel.addCustomCategory(name, isInc, subs)
            },
            onAddSubcategoryToCategory = { parentCat, isInc, newSub ->
                viewModel.addSubcategoryToExistingCategory(parentCat, isInc, newSub)
            },
            onDismiss = { showEditorSheet = false },
            onSave = { title, amount, type, category, subcat, method, accId, toAccId, cardId, dateMillis, notes, recurrence, isIntermediary ->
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
                    recurrence = recurrence,
                    isIntermediary = isIntermediary
                )
                showEditorSheet = false
            }
        )
    }

    deleteCandidate?.let { tx ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete entry?", fontWeight = FontWeight.Bold) },
            text = { Text("Remove \"${tx.title}\" (${CurrencyUtils.formatInr(tx.amount)}) and revert its account balance?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteTransaction(tx)
                    deleteCandidate = null
                }) {
                    Text("Delete", color = Color(0xFFE11D48), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") }
            }
        )
    }

    if (showProfileSheet) {
        ProfileEditorSheet(
            currentName = settings.userName,
            currentPhotoPath = settings.profilePhotoPath,
            onSave = { newName, newPhotoPath ->
                viewModel.setUserName(newName)
                viewModel.setProfilePhotoPath(newPhotoPath)
                showProfileSheet = false
            },
            onDismiss = { showProfileSheet = false }
        )
    }
}

@Composable
fun TransactionEditorSheet(
    existing: TransactionEntity?,
    initialDateMillis: Long,
    defaultAccountId: Long,
    accounts: List<AccountEntity>,
    creditCards: List<CreditCardEntity>,
    customCategories: List<CategoryEntity>,
    onAddCustomCategory: (String, Boolean, List<String>) -> Unit,
    onAddSubcategoryToCategory: (String, Boolean, String) -> Unit,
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
        recurrence: RecurrenceFrequency,
        isIntermediary: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalGlassTokens.current
    val zone = ZoneId.systemDefault()
    val initialZoned = remember(initialDateMillis) { Instant.ofEpochMilli(initialDateMillis).atZone(zone) }

    var selectedType by remember { mutableStateOf(existing?.type ?: TransactionType.EXPENSE) }
    var amountText by remember { mutableStateOf(existing?.amount?.toPlainString() ?: "") }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var showNewCatDialog by remember { mutableStateOf(false) }
    var showNewSubDialog by remember { mutableStateOf(false) }

    val isIncomeType = selectedType == TransactionType.INCOME
    val availableCategories = remember(selectedType, customCategories) {
        if (selectedType == TransactionType.TRANSFER) listOf("Family & Transfers")
        else CategoryDefaults.mergedCategoryNames(isIncomeType, customCategories)
    }

    var selectedCategory by remember(selectedType, availableCategories) {
        val normalizedExisting = existing?.category?.let { CategoryDefaults.normalizeCategoryName(it) }
        mutableStateOf(
            if (normalizedExisting != null && availableCategories.contains(normalizedExisting)) normalizedExisting
            else availableCategories.first()
        )
    }

    val subcategories = remember(selectedCategory, selectedType, customCategories) {
        if (selectedType == TransactionType.TRANSFER) listOf("Self Transfer", "Pass-through Transfer")
        else CategoryDefaults.subcategoriesFor(selectedCategory, isIncomeType, customCategories)
    }

    var selectedSubcategory by remember(selectedCategory, subcategories) {
        mutableStateOf(
            if (existing != null && existing.subcategory.isNotBlank() && subcategories.contains(existing.subcategory))
                existing.subcategory
            else subcategories.firstOrNull() ?: "General"
        )
    }

    var selectedMethod by remember { mutableStateOf(existing?.paymentMethod ?: PaymentMethod.UPI) }

    // Default to last-used account that has a positive balance (never Cash Wallet with ₹0)
    var selectedAccount by remember(accounts, existing, defaultAccountId) {
        mutableStateOf(
            accounts.find { it.id == existing?.accountId }
                ?: accounts.find { it.id == defaultAccountId }
                ?: accounts.firstOrNull { it.currentBalance > BigDecimal.ZERO }
                ?: accounts.firstOrNull()
        )
    }
    var selectedToAccount by remember(accounts, existing) {
        mutableStateOf(
            accounts.find { it.id == existing?.toAccountId }
                ?: accounts.firstOrNull { it.id != selectedAccount?.id }
                ?: accounts.firstOrNull()
        )
    }
    var selectedCard by remember(creditCards, existing) {
        mutableStateOf(creditCards.find { it.id == existing?.creditCardId } ?: creditCards.firstOrNull())
    }

    var pickedDate by remember { mutableStateOf(initialZoned.toLocalDate()) }
    var pickedHour by remember { mutableIntStateOf(initialZoned.hour) }
    var pickedMinute by remember { mutableIntStateOf(initialZoned.minute) }
    var notes by remember {
        mutableStateOf(existing?.notes?.replace(CategoryDefaults.INTERMEDIARY_TAG, "")?.trim() ?: "")
    }
    var isIntermediary by remember {
        mutableStateOf(existing != null && CategoryDefaults.isIntermediaryTransaction(existing))
    }
    var selectedRecurrence by remember { mutableStateOf(existing?.recurrence ?: RecurrenceFrequency.NONE) }

    var catMenuExpanded by remember { mutableStateOf(false) }
    var subMenuExpanded by remember { mutableStateOf(false) }
    var methodMenuExpanded by remember { mutableStateOf(false) }
    var accountMenuExpanded by remember { mutableStateOf(false) }
    var toAccountMenuExpanded by remember { mutableStateOf(false) }
    var cardMenuExpanded by remember { mutableStateOf(false) }
    var recurMenuExpanded by remember { mutableStateOf(false) }

    val parsedAmount = CurrencyUtils.parseAmount(amountText)
    val isOverspendingAccount = selectedType == TransactionType.EXPENSE &&
        selectedMethod != PaymentMethod.CREDIT_CARD &&
        selectedAccount != null &&
        parsedAmount > selectedAccount!!.currentBalance

    val typeOptions = listOf("Income", "Expense", "Transfer")
    val typeIndex = when (selectedType) {
        TransactionType.INCOME -> 0
        TransactionType.EXPENSE -> 1
        TransactionType.TRANSFER -> 2
    }

    GlassSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existing == null) "Add entry" else "Edit entry",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary
            )

            // 1. Type segmented (Income, Expense, Transfer)
            SegmentedControl(
                options = typeOptions,
                selectedIndex = typeIndex,
                onSelect = { idx ->
                    selectedType = when (idx) {
                        0 -> TransactionType.INCOME
                        1 -> TransactionType.EXPENSE
                        else -> TransactionType.TRANSFER
                    }
                }
            )

            // 2. Amount in INR (hero field)
            GlassField(
                label = "Amount in INR",
                value = amountText,
                onValueChange = { amountText = it },
                placeholder = "0.00",
                isHeroAmount = true,
                prefixText = "₹ ",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )

            // 3. Title / Description
            GlassField(
                label = "Title / Description",
                value = title,
                onValueChange = { title = it },
                placeholder = "e.g., Groceries, LED EMI, Salary"
            )

            // 4. Category dropdown + "New" button
            if (selectedType != TransactionType.TRANSFER) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        GlassField(
                            label = "Category",
                            value = selectedCategory,
                            onValueChange = {},
                            onClick = { catMenuExpanded = true }
                        )
                        DropdownMenu(
                            expanded = catMenuExpanded,
                            onDismissRequest = { catMenuExpanded = false }
                        ) {
                            availableCategories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat) },
                                    onClick = {
                                        selectedCategory = cat
                                        catMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    GlassButton(
                        text = "New",
                        icon = Icons.Rounded.Add,
                        variant = GlassButtonVariant.GLASS,
                        onClick = { showNewCatDialog = true }
                    )
                }

                // 5. Subcategory dropdown + direct "+ New" button for existing category
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        GlassField(
                            label = "Subcategory",
                            value = selectedSubcategory,
                            onValueChange = {},
                            onClick = { subMenuExpanded = true }
                        )
                        DropdownMenu(
                            expanded = subMenuExpanded,
                            onDismissRequest = { subMenuExpanded = false }
                        ) {
                            subcategories.forEach { sub ->
                                DropdownMenuItem(
                                    text = { Text(sub) },
                                    onClick = {
                                        selectedSubcategory = sub
                                        subMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    GlassButton(
                        text = "New",
                        icon = Icons.Rounded.Add,
                        variant = GlassButtonVariant.GLASS,
                        onClick = { showNewSubDialog = true }
                    )
                }
            }

            // 6. Payment Method & Date (DD/MM/YYYY) side by side
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    GlassField(
                        label = "Payment method",
                        value = selectedMethod.label,
                        onValueChange = {},
                        onClick = { methodMenuExpanded = true }
                    )
                    DropdownMenu(
                        expanded = methodMenuExpanded,
                        onDismissRequest = { methodMenuExpanded = false }
                    ) {
                        PaymentMethod.entries.forEach { method ->
                            DropdownMenuItem(
                                text = { Text(method.label) },
                                onClick = {
                                    selectedMethod = method
                                    methodMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    GlassField(
                        label = "Date",
                        value = DateUtils.formatDate(DateUtils.toEpochMillis(pickedDate)),
                        onValueChange = {},
                        trailingIcon = Icons.Rounded.CalendarToday,
                        onClick = {
                            DatePickerDialog(
                                context,
                                { _, y, m, d -> pickedDate = LocalDate.of(y, m + 1, d) },
                                pickedDate.year,
                                pickedDate.monthValue - 1,
                                pickedDate.dayOfMonth
                            ).show()
                        }
                    )
                }
            }

            // 7. Account (or Credit Card) showing live balance + inline overspend warning
            if (selectedType == TransactionType.EXPENSE && selectedMethod == PaymentMethod.CREDIT_CARD && creditCards.isNotEmpty()) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    GlassField(
                        label = "Credit Card",
                        value = selectedCard?.let { "${it.cardName} (${CurrencyUtils.formatInr(it.availableCredit, false)} avail)" } ?: "Select Card",
                        onValueChange = {},
                        onClick = { cardMenuExpanded = true }
                    )
                    DropdownMenu(
                        expanded = cardMenuExpanded,
                        onDismissRequest = { cardMenuExpanded = false }
                    ) {
                        creditCards.forEach { card ->
                            DropdownMenuItem(
                                text = { Text("${card.cardName} (${card.bankName})") },
                                onClick = {
                                    selectedCard = card
                                    cardMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        val accDisplay = selectedAccount?.let {
                            "${it.name} (${CurrencyUtils.formatInr(it.currentBalance, true)})"
                        } ?: "Select Account"

                        GlassField(
                            label = if (selectedType == TransactionType.TRANSFER) "From account" else "Account",
                            value = accDisplay,
                            onValueChange = {},
                            onClick = { accountMenuExpanded = true }
                        )
                        DropdownMenu(
                            expanded = accountMenuExpanded,
                            onDismissRequest = { accountMenuExpanded = false }
                        ) {
                            accounts.forEach { acc ->
                                DropdownMenuItem(
                                    text = {
                                        Text("${acc.name} (${CurrencyUtils.formatInr(acc.currentBalance, true)})")
                                    },
                                    onClick = {
                                        selectedAccount = acc
                                        accountMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    if (isOverspendingAccount) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "This is more than the balance in this account.",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFE11D48)
                        )
                    }
                }
            }

            if (selectedType == TransactionType.TRANSFER) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    val toDisplay = selectedToAccount?.let {
                        "${it.name} (${CurrencyUtils.formatInr(it.currentBalance, true)})"
                    } ?: "Select Destination Account"
                    GlassField(
                        label = "To account",
                        value = toDisplay,
                        onValueChange = {},
                        onClick = { toAccountMenuExpanded = true }
                    )
                    DropdownMenu(
                        expanded = toAccountMenuExpanded,
                        onDismissRequest = { toAccountMenuExpanded = false }
                    ) {
                        accounts.forEach { acc ->
                            DropdownMenuItem(
                                text = { Text("${acc.name} (${CurrencyUtils.formatInr(acc.currentBalance, true)})") },
                                onClick = {
                                    selectedToAccount = acc
                                    toAccountMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // 8. Time & Repeat / Recurring side by side
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    GlassField(
                        label = "Time",
                        value = DateUtils.formatPickerTime(LocalTime.of(pickedHour, pickedMinute)),
                        onValueChange = {},
                        trailingIcon = Icons.Rounded.AccessTime,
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
                        }
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    GlassField(
                        label = "Repeat / Recurring",
                        value = selectedRecurrence.label,
                        onValueChange = {},
                        onClick = { recurMenuExpanded = true }
                    )
                    DropdownMenu(
                        expanded = recurMenuExpanded,
                        onDismissRequest = { recurMenuExpanded = false }
                    ) {
                        RecurrenceFrequency.entries.forEach { freq ->
                            DropdownMenuItem(
                                text = { Text(freq.label) },
                                onClick = {
                                    selectedRecurrence = freq
                                    recurMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // 9. Notes (Optional) + Intermediary pass-through toggle
            GlassField(
                label = "Notes (Optional)",
                value = notes,
                onValueChange = { notes = it }
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.rowFill)
                    .border(1.dp, tokens.borderColor, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pass-through / Intermediary transfer",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "Exclude from personal income & expense totals",
                        fontSize = 11.sp,
                        color = tokens.textMuted
                    )
                }
                Switch(
                    checked = isIntermediary,
                    onCheckedChange = { isIntermediary = it }
                )
            }

            // 10. Cancel (GlassButton) & Save entry (Primary Button)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassButton(
                    text = "Cancel",
                    variant = GlassButtonVariant.GLASS,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                GlassButton(
                    text = "Save entry",
                    variant = GlassButtonVariant.PRIMARY,
                    enabled = parsedAmount > BigDecimal.ZERO && selectedAccount != null,
                    onClick = {
                        val accId = selectedAccount?.id ?: return@GlassButton
                        val combinedMillis = DateUtils.combineDateAndTime(
                            pickedDate,
                            LocalTime.of(pickedHour, pickedMinute)
                        )
                        onSave(
                            title.ifBlank { selectedSubcategory.ifBlank { selectedCategory } },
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
                            selectedRecurrence,
                            isIntermediary
                        )
                    },
                    modifier = Modifier.weight(1.3f)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }

    // Add New Category Dialog
    if (showNewCatDialog) {
        var catName by remember { mutableStateOf("") }
        var subText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewCatDialog = false },
            title = { Text("New category", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = catName,
                        onValueChange = { catName = it },
                        label = { Text("Category name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = subText,
                        onValueChange = { subText = it },
                        label = { Text("Subcategories, separated by commas") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (catName.isNotBlank()) {
                        val normalized = CategoryDefaults.normalizeCategoryName(catName)
                        val parsedSubs = subText.split(",").map { it.trim() }.filter { it.isNotBlank() }
                        onAddCustomCategory(normalized, isIncomeType, parsedSubs)
                        selectedCategory = normalized
                        if (parsedSubs.isNotEmpty()) selectedSubcategory = parsedSubs.first()
                        showNewCatDialog = false
                    }
                }) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewCatDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Add Subcategory Directly Under Selected Existing Category
    if (showNewSubDialog) {
        var newSubName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewSubDialog = false },
            title = { Text("Add subcategory to $selectedCategory", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newSubName,
                    onValueChange = { newSubName = it },
                    label = { Text("Subcategory name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = newSubName.trim()
                    if (clean.isNotBlank()) {
                        onAddSubcategoryToCategory(selectedCategory, isIncomeType, clean)
                        selectedSubcategory = clean
                        showNewSubDialog = false
                    }
                }) {
                    Text("Add", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewSubDialog = false }) { Text("Cancel") }
            }
        )
    }
}
