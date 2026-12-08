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
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Payments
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
import com.moneytrack.data.local.LoanEntity
import com.moneytrack.ui.components.DateSelectorField
import com.moneytrack.ui.components.SelectorDropdown
import com.moneytrack.ui.theme.ExpenseRedLight
import com.moneytrack.ui.theme.IncomeGreenLight
import com.moneytrack.ui.viewmodel.MoneyTrackViewModel
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoansScreen(
    viewModel: MoneyTrackViewModel,
    onNavigateBack: () -> Unit
) {
    val loans by viewModel.loans.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()

    var showAddLoanDialog by remember { mutableStateOf(false) }
    var payEmiLoan by remember { mutableStateOf<LoanEntity?>(null) }
    var scheduleLoan by remember { mutableStateOf<LoanEntity?>(null) }

    val totalRemaining = loans.filter { !it.isClosed }
        .fold(BigDecimal.ZERO) { acc, l -> acc + l.remainingPrincipal }
    val totalMonthlyEmi = loans.filter { !it.isClosed }
        .fold(BigDecimal.ZERO) { acc, l -> acc + l.emiAmount }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Loans & EMIs", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddLoanDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add Loan")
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
                        Text(
                            text = "Total Remaining Loan Principal",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = CurrencyUtils.formatInr(totalRemaining),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = ExpenseRedLight
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Active Monthly EMI Commitment: ${CurrencyUtils.formatInr(totalMonthlyEmi)} / mo",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (loans.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = "No active loans recorded. Tap + to add a home, car, personal, or education loan.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(loans, key = { it.id }) { loan ->
                    LoanCard(
                        loan = loan,
                        onPayEmiClick = { payEmiLoan = loan },
                        onViewScheduleClick = { scheduleLoan = loan },
                        onDeleteClick = { viewModel.deleteLoan(loan) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (showAddLoanDialog) {
        AddLoanDialog(
            accounts = accounts,
            onDismiss = { showAddLoanDialog = false },
            onSave = { name, lender, principal, rate, tenure, startMillis, accountId ->
                viewModel.addLoan(name, lender, principal, rate, tenure, startMillis, accountId)
                showAddLoanDialog = false
            }
        )
    }

    payEmiLoan?.let { loan ->
        PayEmiDialog(
            loan = loan,
            accounts = accounts,
            onDismiss = { payEmiLoan = null },
            onConfirmPay = { customAmt, accId, notes ->
                viewModel.payLoanEmi(loan, customAmt, accId, notes)
                payEmiLoan = null
            }
        )
    }

    scheduleLoan?.let { loan ->
        LoanScheduleAndHistoryDialog(
            loan = loan,
            viewModel = viewModel,
            onDismiss = { scheduleLoan = null }
        )
    }
}

@Composable
private fun LoanCard(
    loan: LoanEntity,
    onPayEmiClick: () -> Unit,
    onViewScheduleClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val paidPrincipal = (loan.principalAmount - loan.remainingPrincipal).max(BigDecimal.ZERO)
    val progress = if (loan.principalAmount > BigDecimal.ZERO) {
        paidPrincipal.divide(loan.principalAmount, 4, RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
    } else 0f

    val daysUntilNextEmi = ChronoUnit.DAYS.between(
        LocalDate.now(),
        DateUtils.toLocalDate(loan.nextEmiDateMillis)
    )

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
                        text = loan.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${loan.lenderName} \u2022 ${loan.annualInterestRate}% p.a. \u2022 ${loan.tenureMonths} mos",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete Loan", tint = ExpenseRedLight)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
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
                    Text("Remaining Principal", style = MaterialTheme.typography.labelSmall)
                    Text(
                        text = CurrencyUtils.formatInr(loan.remainingPrincipal),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = ExpenseRedLight
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Monthly EMI", style = MaterialTheme.typography.labelSmall)
                    Text(
                        text = CurrencyUtils.formatInr(loan.emiAmount),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Interest Paid: ${CurrencyUtils.formatInr(loan.totalInterestPaid)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "EMIs Paid: ${loan.emisPaidCount}/${loan.tenureMonths}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            if (loan.isClosed) {
                Text(
                    text = "Loan Closed",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = IncomeGreenLight
                )
            } else {
                val reminderLabel = when {
                    daysUntilNextEmi < 0 -> "Overdue by ${-daysUntilNextEmi} days (${DateUtils.formatDate(loan.nextEmiDateMillis)})"
                    daysUntilNextEmi == 0L -> "Due Today (${DateUtils.formatDate(loan.nextEmiDateMillis)})"
                    else -> "Next EMI in $daysUntilNextEmi days (${DateUtils.formatDate(loan.nextEmiDateMillis)})"
                }
                Text(
                    text = reminderLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (daysUntilNextEmi <= 5) ExpenseRedLight else MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onPayEmiClick,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Payments, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pay EMI")
                    }
                    OutlinedButton(
                        onClick = onViewScheduleClick,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.EventRepeat, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Schedule")
                    }
                }
            }
        }
    }
}

@Composable
private fun AddLoanDialog(
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onSave: (String, String, BigDecimal, BigDecimal, Int, Long, Long?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var lender by remember { mutableStateOf("") }
    var principalText by remember { mutableStateOf("") }
    var rateText by remember { mutableStateOf("9.5") }
    var tenureText by remember { mutableStateOf("12") }
    var startDateMillis by remember { mutableLongStateOf(DateUtils.todayMillis()) }
    var selectedAccount by remember { mutableStateOf(accounts.firstOrNull()) }

    val previewEmi = remember(principalText, rateText, tenureText) {
        val p = CurrencyUtils.parseAmount(principalText)
        val r = rateText.toBigDecimalOrNull() ?: BigDecimal.ZERO
        val t = tenureText.toIntOrNull() ?: 0
        CurrencyUtils.calculateMonthlyEmi(p, r, t)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Loan") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Loan Name (e.g., Car Loan)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = lender,
                    onValueChange = { lender = it },
                    label = { Text("Bank / Lender Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = principalText,
                    onValueChange = { principalText = it },
                    label = { Text("Principal Amount (\u20B9)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it },
                        label = { Text("Interest % p.a.") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tenureText,
                        onValueChange = { tenureText = it },
                        label = { Text("Tenure (Months)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Calculated Monthly EMI: ${CurrencyUtils.formatInr(previewEmi)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                DateSelectorField(
                    label = "Loan Start Date",
                    selectedMillis = startDateMillis,
                    onDateSelected = { startDateMillis = it }
                )

                if (accounts.isNotEmpty()) {
                    SelectorDropdown(
                        label = "Auto-Debit Account",
                        options = accounts,
                        selectedOption = selectedAccount,
                        optionLabel = { it.name },
                        onOptionSelected = { selectedAccount = it }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val p = CurrencyUtils.parseAmount(principalText)
                val r = rateText.toBigDecimalOrNull() ?: BigDecimal.ZERO
                val t = tenureText.toIntOrNull() ?: 0
                if (name.isNotBlank() && p > BigDecimal.ZERO && t > 0) {
                    onSave(
                        name,
                        lender.ifBlank { "Bank" },
                        p,
                        r,
                        t,
                        startDateMillis,
                        selectedAccount?.id
                    )
                }
            }) {
                Text("Save Loan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun PayEmiDialog(
    loan: LoanEntity,
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onConfirmPay: (BigDecimal?, Long?, String) -> Unit
) {
    var amountText by remember { mutableStateOf(loan.emiAmount.toPlainString()) }
    var selectedAccount by remember {
        mutableStateOf(accounts.find { it.id == loan.linkedAccountId } ?: accounts.firstOrNull())
    }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record EMI #${loan.emisPaidCount + 1}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Remaining Principal: ${CurrencyUtils.formatInr(loan.remainingPrincipal)}",
                    style = MaterialTheme.typogra        .height(8.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Remaining Principal", style = MaterialTheme.typography.labelSmall)
                    Text(
                        text = CurrencyUtils.formatInr(loan.remainingPrincipal),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = ExpenseRedLight
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Monthly EMI", style = MaterialTheme.typography.labelSmall)
                    Text(
                        text = CurrencyUtils.formatInr(loan.emiAmount),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Interest Paid: ${CurrencyUtils.formatInr(loan.totalInterestPaid)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "EMIs Paid: ${loan.emisPaidCount}/${loan.tenureMonths}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            if (loan.isClosed) {
                Text(
                    text = "Loan Closed",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = IncomeGreenLight
                )
            } else {
                val reminderLabel = when {
                    daysUntilNextEmi < 0 -> "Overdue by ${-daysUntilNextEmi} days (${DateUtils.formatDate(loan.nextEmiDateMillis)})"
                    daysUntilNextEmi == 0L -> "Due Today (${DateUtils.formatDate(loan.nextEmiDateMillis)})"
                    else -> "Next EMI in $daysUntilNextEmi days (${DateUtils.formatDate(loan.nextEmiDateMillis)})"
                }
                Text(
                    text = reminderLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (daysUntilNextEmi <= 5) ExpenseRedLight else MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onPayEmiClick,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Payments, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pay EMI")
                    }
                    OutlinedButton(
                        onClick = onViewScheduleClick,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.EventRepeat, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Schedule")
                    }
                }
            }
        }
    }
}

@Composable
private fun AddLoanDialog(
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onSave: (String, String, BigDecimal, BigDecimal, Int, Long, Long?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var lender by remember { mutableStateOf("") }
    var principalText by remember { mutableStateOf("") }
    var rateText by remember { mutableStateOf("9.5") }
    var tenureText by remember { mutableStateOf("12") }
    var startDateMillis by remember { mutableLongStateOf(DateUtils.todayMillis()) }
    var selectedAccount by remember { mutableStateOf(accounts.firstOrNull()) }

    val previewEmi = remember(principalText, rateText, tenureText) {
        val p = CurrencyUtils.parseAmount(principalText)
        val r = rateText.toBigDecimalOrNull() ?: BigDecimal.ZERO
        val t = tenureText.toIntOrNull() ?: 0
        CurrencyUtils.calculateMonthlyEmi(p, r, t)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Loan") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Loan Name (e.g., Car Loan)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = lender,
                    onValueChange = { lender = it },
                    label = { Text("Bank / Lender Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = principalText,
                    onValueChange = { principalText = it },
                    label = { Text("Principal Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it },
                        label = { Text("Interest % p.a.") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tenureText,
                        onValueChange = { tenureText = it },
                        label = { Text("Tenure (Months)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Calculated Monthly EMI: ${CurrencyUtils.formatInr(previewEmi)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                DateSelectorField(
                    label = "Loan Start Date",
                    selectedMillis = startDateMillis,
                    onDateSelected = { startDateMillis = it }
                )

                if (accounts.isNotEmpty()) {
                    SelectorDropdown(
                        label = "Auto-Debit Account",
                        options = accounts,
                        selectedOption = selectedAccount,
                        optionLabel = { it.name },
                        onOptionSelected = { selectedAccount = it }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val p = CurrencyUtils.parseAmount(principalText)
                val r = rateText.toBigDecimalOrNull() ?: BigDecimal.ZERO
                val t = tenureText.toIntOrNull() ?: 0
                if (name.isNotBlank() && p > BigDecimal.ZERO && t > 0) {
                    onSave(
                        name,
                        lender.ifBlank { "Bank" },
                        p,
                        r,
                        t,
                        startDateMillis,
                        selectedAccount?.id
                    )
                }
            }) {
                Text("Save Loan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun PayEmiDialog(
    loan: LoanEntity,
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onConfirmPay: (BigDecimal?, Long?, String) -> Unit
) {
    var amountText by remember { mutableStateOf(loan.emiAmount.toPlainString()) }
    var selectedAccount by remember {
        mutableStateOf(accounts.find { it.id == loan.linkedAccountId } ?: accounts.firstOrNull())
    }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record EMI #${loan.emisPaidCount + 1}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Remaining Principal: ${CurrencyUtils.formatInr(loan.remainingPrincipal)}",
                    style = MaterialTheme.typography.bodySmall
 
