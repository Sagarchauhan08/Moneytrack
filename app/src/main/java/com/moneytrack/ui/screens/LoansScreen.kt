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
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.graphics.Color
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

    val totalRemaining = loans.filter { !it.isClosed }.fold(BigDecimal.ZERO) { acc, l -> acc + l.remainingPrincipal }
    val totalMonthlyEmi = loans.filter { !it.isClosed }.fold(BigDecimal.ZERO) { acc, l -> acc + l.emiAmount }

    Scaffold(
        modifier = Modifier.statusBarsPadding(),
        topBar = {
            TopAppBar(
                title = { Text("Loans & EMIs", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddLoanDialog = true },
                shape = RoundedCornerShape(18.dp)
            ) {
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
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Total Remaining Loan Principal", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = CurrencyUtils.formatInr(totalRemaining),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFDC2626)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Monthly EMI Commitment: ${CurrencyUtils.formatInr(totalMonthlyEmi)} / mo",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (loans.isEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                        Text(
                            text = "No loans added yet. Tap + to add a loan (including loans where you have already paid past EMIs).",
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
            onSave = { name, lender, principal, rate, tenure, alreadyPaid, startMillis, accountId ->
                viewModel.addLoan(name, lender, principal, rate, tenure, startMillis, accountId, alreadyPaid)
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

    val daysUntilNextEmi = ChronoUnit.DAYS.between(LocalDate.now(), DateUtils.toLocalDate(loan.nextEmiDateMillis))

    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(loan.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${loan.lenderName} | ${loan.annualInterestRate}\% p.a. \vert{}${loan.tenureMonths} mos",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFDC2626))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(8.dp))
            Spacer(modifier = Modifier.height(8.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Remaining Principal", style = MaterialTheme.typography.labelSmall)
                    Text(
                        text = CurrencyUtils.formatInr(loan.remainingPrincipal),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFDC2626)
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Monthly EMI", style = MaterialTheme.typography.labelSmall)
                    Text(
                        text = CurrencyUtils.formatInr(loan.emiAmount),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "Interest Paid: ${CurrencyUtils.formatInr(loan.totalInterestPaid)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "EMIs Paid: ${loan.emisPaidCount}/${loan.tenureMonths}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            if (loan.isClosed) {
                Text("Loan Closed", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color(0xFF059669))
            } else {
                val reminderLabel = when {
                    daysUntilNextEmi < 0 -> "Overdue by ${-daysUntilNextEmi} days (${DateUtils.formatDate(loan.nextEmiDateMillis)})"
                    daysUntilNextEmi == 0L -> "Due Today (${DateUtils.formatDate(loan.nextEmiDateMillis)})"
                    else -> "Next EMI in $daysUntilNextEmi days (${DateUtils.formatDate(loan.nextEmiDateMillis)})"
                }
                Text(
                    text = reminderLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (daysUntilNextEmi <= 5) Color(0xFFDC2626) else MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onPayEmiClick, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Default.Payments, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pay EMI", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = onViewScheduleClick, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Default.EventRepeat, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Schedule", fontWeight = FontWeight.Bold)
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
    onSave: (String, String, BigDecimal, BigDecimal, Int, Int, Long, Long?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var lender by remember { mutableStateOf("") }
    var principalText by remember { mutableStateOf("") }
    var rateText by remember { mutableStateOf("9.5") }
    var tenureText by remember { mutableStateOf("12") }
    var alreadyPaidText by remember { mutableStateOf("0") }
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
        title = { Text("Add Loan", fontWeight = FontWeight.Bold) },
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
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = lender,
                    onValueChange = { lender = it },
                    label = { Text("Bank / Lender Name") },
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = principalText,
                    onValueChange = { principalText = it },
                    label = { Text("Total Loan Principal (\u20B9)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it },
                        label = { Text("Interest %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tenureText,
                        onValueChange = { tenureText = it },
                        label = { Text("Total Months") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Already Paid EMIs Field
                OutlinedTextField(
                    value = alreadyPaidText,
                    onValueChange = { alreadyPaidText = it },
                    label = { Text("Already Paid EMIs (Months)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Monthly EMI: ${CurrencyUtils.formatInr(previewEmi)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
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
                val alreadyPaid = alreadyPaidText.toIntOrNull() ?: 0
                if (name.isNotBlank() && p > BigDecimal.ZERO && t > 0) {
                    onSave(
                        name,
                        lender.ifBlank { "Bank" },
                        p,
                        r,
                        t,
                        alreadyPaid.coerceIn(0, t),
                        startDateMillis,
                        selectedAccount?.id
                    )
                }
            }) {
                Text("Save Loan", fontWeight = FontWeight.Bold)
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
        title = { Text("Record EMI #${loan.emisPaidCount + 1}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Remaining Principal: ${CurrencyUtils.formatInr(loan.remainingPrincipal)}", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("EMI / Prepayment (\u20B9)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (accounts.isNotEmpty()) {
                    SelectorDropdown(
                        label = "Pay From Account",
                        options = accounts,
                        selectedOption = selectedAccount,
                        optionLabel = { "${it.name} (${CurrencyUtils.formatInr(it.currentBalance, false)})" },
                        onOptionSelected = { selectedAccount = it }
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val parsed = CurrencyUtils.parseAmount(amountText)
                if (parsed > BigDecimal.ZERO) onConfirmPay(parsed, selectedAccount?.id, notes)
            }) {
                Text("Confirm", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun LoanScheduleAndHistoryDialog(
    loan: LoanEntity,
    viewModel: MoneyTrackViewModel,
    onDismiss: () -> Unit
) {
    val payments by viewModel.observeLoanPayments(loan.id).collectAsStateWithLifecycle(initialValue = emptyList())

    val upcomingSchedule = remember(loan) {
        val list = mutableListOf<Triple<Int, BigDecimal, BigDecimal>>()
        var bal = loan.remainingPrincipal
        val monthlyRate = loan.annualInterestRate.divide(BigDecimal("1200"), 10, RoundingMode.HALF_UP)
        var inst = loan.emisPaidCount + 1
        while (bal > BigDecimal.ZERO && inst <= loan.tenureMonths + 12) {
            val interest = bal.multiply(monthlyRate).setScale(2, RoundingMode.HALF_UP)
            val totalDue = (bal + interest).setScale(2, RoundingMode.HALF_UP)
            val pay = loan.emiAmount.min(totalDue)
            val principalPart = (pay - interest).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
            bal = (bal - principalPart).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
            list.add(Triple(inst, principalPart, interest))
            inst++
        }
        list
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${loan.name} Schedule", fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(modifier = Modifier.height(350.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (payments.isNotEmpty()) {
                    item {
                        Text("Recorded Past Payments", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFF059669))
                    }
                    items(payments) { p ->
                        Card(shape = RoundedCornerShape(12.dp)) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Up to EMI #${p.installmentNumber} \vert{}${CurrencyUtils.formatInr(p.emiPaid)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                Text("Principal: ${CurrencyUtils.formatInr(p.principalComponent)} \vert{} Interest:${CurrencyUtils.formatInr(p.interestComponent)}", style = MaterialTheme.typography.labelSmall)
                                if (p.notes.isNotBlank()) Text(p.notes, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                item { Text("Upcoming Schedule", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
                items(upcomingSchedule.take(24)) { (num, prin, intr) ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("EMI #$num", style = MaterialTheme.typography.labelSmall)
                        Text("P: ${CurrencyUtils.formatInr(prin, false)} \vert{} I:${CurrencyUtils.formatInr(intr, false)}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
// END
