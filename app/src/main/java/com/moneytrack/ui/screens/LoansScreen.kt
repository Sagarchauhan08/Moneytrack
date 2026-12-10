package com.moneytrack.ui.screens

import android.app.DatePickerDialog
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneytrack.core.util.CurrencyUtils
import com.moneytrack.core.util.DateUtils
import com.moneytrack.data.local.AccountEntity
import com.moneytrack.data.local.LoanEntity
import com.moneytrack.ui.components.AccentGlassCard
import com.moneytrack.ui.components.GlassButton
import com.moneytrack.ui.components.GlassButtonVariant
import com.moneytrack.ui.components.GlassCard
import com.moneytrack.ui.components.GlassField
import com.moneytrack.ui.components.GlassIconButton
import com.moneytrack.ui.components.GlassProgressBar
import com.moneytrack.ui.components.GlassSheet
import com.moneytrack.ui.theme.LocalGlassTokens
import com.moneytrack.ui.viewmodel.MoneyTrackViewModel
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun LoansScreen(
    viewModel: MoneyTrackViewModel,
    onNavigateBack: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val loans by viewModel.loans.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var showLoanEditorSheet by remember { mutableStateOf(false) }
    var editingLoan by remember { mutableStateOf<LoanEntity?>(null) }
    var payEmiLoan by remember { mutableStateOf<LoanEntity?>(null) }
    var scheduleLoan by remember { mutableStateOf<LoanEntity?>(null) }
    var deleteCandidate by remember { mutableStateOf<LoanEntity?>(null) }

    val mask = settings.isPrivacyMasked
    val totalRemaining = loans.filter { !it.isClosed }.fold(BigDecimal.ZERO) { acc, l -> acc + l.remainingPrincipal }
    val totalMonthlyEmi = loans.filter { !it.isClosed }.fold(BigDecimal.ZERO) { acc, l -> acc + l.emiAmount }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GlassIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            onClick = onNavigateBack
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Loans & EMIs",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )
                    }
                    GlassButton(
                        text = "Add loan",
                        icon = Icons.Rounded.Add,
                        variant = GlassButtonVariant.PRIMARY,
                        onClick = {
                            editingLoan = null
                            showLoanEditorSheet = true
                        }
                    )
                }
            }

            item {
                AccentGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Total remaining principal",
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = CurrencyUtils.formatInr(totalRemaining, masked = mask),
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Monthly EMI commitment: ${CurrencyUtils.formatInr(totalMonthlyEmi, masked = mask)} / mo",
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.90f)
                    )
                }
            }

            if (loans.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No loans added yet. Tap \"Add loan\" to track EMIs (including loans where past EMIs are already paid).",
                            fontSize = 14.sp,
                            color = tokens.textSecondary
                        )
                    }
                }
            } else {
                items(loans, key = { it.id }) { loan ->
                    GlassLoanCard(
                        loan = loan,
                        isMasked = mask,
                        onEditClick = {
                            editingLoan = loan
                            showLoanEditorSheet = true
                        },
                        onPayEmiClick = { payEmiLoan = loan },
                        onViewScheduleClick = { scheduleLoan = loan },
                        onDeleteClick = { deleteCandidate = loan }
                    )
                }
            }
        }
    }

    // Add or Edit Loan / EMI Sheet (Edit in place without deleting!)
    if (showLoanEditorSheet) {
        LoanEditorSheet(
            existing = editingLoan,
            accounts = accounts,
            onDismiss = { showLoanEditorSheet = false },
            onSaveNew = { name, lender, principal, rate, tenure, alreadyPaid, startMillis, accountId ->
                viewModel.addLoan(name, lender, principal, rate, tenure, startMillis, accountId, alreadyPaid)
                showLoanEditorSheet = false
            },
            onSaveEdit = { target, name, lender, principal, rate, tenure, paidCount, startMillis, nextMillis, accountId ->
                viewModel.editLoan(target, name, lender, principal, rate, tenure, paidCount, startMillis, nextMillis, accountId)
                showLoanEditorSheet = false
            }
        )
    }

    payEmiLoan?.let { loan ->
        PayEmiSheet(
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

    deleteCandidate?.let { loan ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete loan?", fontWeight = FontWeight.Bold) },
            text = { Text("Delete \"${loan.name}\" and its payment schedule?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteLoan(loan)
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
}

@Composable
private fun GlassLoanCard(
    loan: LoanEntity,
    isMasked: Boolean,
    onEditClick: () -> Unit,
    onPayEmiClick: () -> Unit,
    onViewScheduleClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val paidPrincipal = (loan.principalAmount - loan.remainingPrincipal).max(BigDecimal.ZERO)
    val progress = if (loan.principalAmount > BigDecimal.ZERO) {
        paidPrincipal.divide(loan.principalAmount, 4, RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
    } else 0f

    val daysUntilNextEmi = ChronoUnit.DAYS.between(LocalDate.now(), DateUtils.toLocalDate(loan.nextEmiDateMillis))

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onEditClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = loan.name,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )
                Text(
                    text = "${loan.lenderName} · ${loan.annualInterestRate}% p.a. · ${loan.tenureMonths} mos",
                    fontSize = 12.sp,
                    color = tokens.textSecondary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                GlassIconButton(
                    icon = Icons.Rounded.Edit,
                    contentDescription = "Edit ${loan.name}",
                    onClick = onEditClick
                )
                GlassIconButton(
                    icon = Icons.Rounded.Delete,
                    contentDescription = "Delete ${loan.name}",
                    tint = Color(0xFFE11D48),
                    onClick = onDeleteClick
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        GlassProgressBar(progress = progress, height = 8.dp)
        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Remaining principal", fontSize = 11.sp, color = tokens.textMuted)
                Text(
                    text = CurrencyUtils.formatInr(loan.remainingPrincipal, masked = isMasked),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFE11D48)
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Monthly EMI", fontSize = 11.sp, color = tokens.textMuted)
                Text(
                    text = CurrencyUtils.formatInr(loan.emiAmount, masked = isMasked),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = "Interest paid: ${CurrencyUtils.formatInr(loan.totalInterestPaid, masked = isMasked)}",
                fontSize = 12.sp,
                color = tokens.textSecondary
            )
            Text(
                text = "EMIs paid: ${loan.emisPaidCount}/${loan.tenureMonths}",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = tokens.accentStart
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        if (loan.isClosed) {
            Text(
                text = "Loan closed",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF10B981)
            )
        } else {
            val reminderLabel = when {
                daysUntilNextEmi < 0 -> "Overdue by ${-daysUntilNextEmi} days (${DateUtils.formatDate(loan.nextEmiDateMillis)})"
                daysUntilNextEmi == 0L -> "Due today (${DateUtils.formatDate(loan.nextEmiDateMillis)})"
                else -> "Next EMI in $daysUntilNextEmi days (${DateUtils.formatDate(loan.nextEmiDateMillis)})"
            }
            Text(
                text = reminderLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (daysUntilNextEmi <= 5) Color(0xFFE11D48) else tokens.accentStart
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton(
                    text = "Pay EMI",
                    icon = Icons.Rounded.Payments,
                    variant = GlassButtonVariant.PRIMARY,
                    onClick = onPayEmiClick,
                    modifier = Modifier.weight(1f)
                )
                GlassButton(
                    text = "Schedule",
                    icon = Icons.Rounded.EventRepeat,
                    variant = GlassButtonVariant.GLASS,
                    onClick = onViewScheduleClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun LoanEditorSheet(
    existing: LoanEntity?,
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onSaveNew: (String, String, BigDecimal, BigDecimal, Int, Int, Long, Long?) -> Unit,
    onSaveEdit: (LoanEntity, String, String, BigDecimal, BigDecimal, Int, Int, Long, Long, Long?) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalGlassTokens.current

    var name by remember { mutableStateOf(existing?.name ?: "") }
    var lender by remember { mutableStateOf(existing?.lenderName ?: "") }
    var principalText by remember { mutableStateOf(existing?.principalAmount?.toPlainString() ?: "") }
    var rateText by remember { mutableStateOf(existing?.annualInterestRate?.toPlainString() ?: "9.5") }
    var tenureText by remember { mutableStateOf(existing?.tenureMonths?.toString() ?: "12") }
    var paidEmisText by remember { mutableStateOf(existing?.emisPaidCount?.toString() ?: "0") }
    var startDateMillis by remember { mutableLongStateOf(existing?.startDateMillis ?: DateUtils.todayMillis()) }
    var nextEmiDateMillis by remember { mutableLongStateOf(existing?.nextEmiDateMillis ?: DateUtils.todayMillis()) }
    var selectedAccount by remember {
        mutableStateOf(accounts.find { it.id == existing?.linkedAccountId } ?: accounts.firstOrNull())
    }
    var accountDropdownOpen by remember { mutableStateOf(false) }

    val previewEmi = remember(principalText, rateText, tenureText) {
        val p = CurrencyUtils.parseAmount(principalText)
        val r = rateText.toBigDecimalOrNull() ?: BigDecimal.ZERO
        val t = tenureText.toIntOrNull() ?: 0
        CurrencyUtils.calculateMonthlyEmi(p, r, t)
    }

    GlassSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existing == null) "Add loan / EMI" else "Edit loan / EMI",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary
            )

            GlassField(
                label = "Loan name (e.g., LED EMI, Car Loan)",
                value = name,
                onValueChange = { name = it }
            )
            GlassField(
                label = "Bank / Lender name",
                value = lender,
                onValueChange = { lender = it }
            )
            GlassField(
                label = "Total loan principal in INR",
                value = principalText,
                onValueChange = { principalText = it },
                prefixText = "₹ ",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassField(
                    label = "Interest % p.a.",
                    value = rateText,
                    onValueChange = { rateText = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                GlassField(
                    label = "Total months",
                    value = tenureText,
                    onValueChange = { tenureText = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            GlassField(
                label = "Paid EMIs count (months)",
                value = paidEmisText,
                onValueChange = { paidEmisText = it },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )

            GlassCard(fillColor = tokens.rowFill, radius = 16.dp) {
                Text(
                    text = "Calculated monthly EMI: ${CurrencyUtils.formatInr(previewEmi)}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.accentStart
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassField(
                    label = "Start date",
                    value = DateUtils.formatDate(startDateMillis),
                    onValueChange = {},
                    trailingIcon = Icons.Rounded.CalendarToday,
                    onClick = {
                        val d = DateUtils.toLocalDate(startDateMillis)
                        DatePickerDialog(context, { _, y, m, day ->
                            startDateMillis = DateUtils.toEpochMillis(LocalDate.of(y, m + 1, day))
                        }, d.year, d.monthValue - 1, d.dayOfMonth).show()
                    },
                    modifier = Modifier.weight(1f)
                )
                if (existing != null) {
                    GlassField(
                        label = "Next EMI date",
                        value = DateUtils.formatDate(nextEmiDateMillis),
                        onValueChange = {},
                        trailingIcon = Icons.Rounded.CalendarToday,
                        onClick = {
                            val d = DateUtils.toLocalDate(nextEmiDateMillis)
                            DatePickerDialog(context, { _, y, m, day ->
                                nextEmiDateMillis = DateUtils.toEpochMillis(LocalDate.of(y, m + 1, day))
                            }, d.year, d.monthValue - 1, d.dayOfMonth).show()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (accounts.isNotEmpty()) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    GlassField(
                        label = "Auto-debit account",
                        value = selectedAccount?.name ?: "None",
                        onValueChange = {},
                        onClick = { accountDropdownOpen = true }
                    )
                    DropdownMenu(
                        expanded = accountDropdownOpen,
                        onDismissRequest = { accountDropdownOpen = false }
                    ) {
                        accounts.forEach { acc ->
                            DropdownMenuItem(
                                text = { Text("${acc.name} (${CurrencyUtils.formatInr(acc.currentBalance, false)})") },
                                onClick = {
                                    selectedAccount = acc
                                    accountDropdownOpen = false
                                }
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassButton(
                    text = "Cancel",
                    variant = GlassButtonVariant.GLASS,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                GlassButton(
                    text = if (existing == null) "Save loan" else "Update loan",
                    variant = GlassButtonVariant.PRIMARY,
                    onClick = {
                        val p = CurrencyUtils.parseAmount(principalText)
                        val r = rateText.toBigDecimalOrNull() ?: BigDecimal.ZERO
                        val t = tenureText.toIntOrNull() ?: 0
                        val paid = (paidEmisText.toIntOrNull() ?: 0).coerceIn(0, t.coerceAtLeast(1))
                        if (name.isNotBlank() && p > BigDecimal.ZERO && t > 0) {
                            if (existing == null) {
                                onSaveNew(name, lender.ifBlank { "Bank" }, p, r, t, paid, startDateMillis, selectedAccount?.id)
                            } else {
                                onSaveEdit(existing, name, lender.ifBlank { "Bank" }, p, r, t, paid, startDateMillis, nextEmiDateMillis, selectedAccount?.id)
                            }
                        }
                    },
                    modifier = Modifier.weight(1.3f)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun PayEmiSheet(
    loan: LoanEntity,
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onConfirmPay: (BigDecimal?, Long?, String) -> Unit
) {
    val tokens = LocalGlassTokens.current
    var amountText by remember { mutableStateOf(loan.emiAmount.toPlainString()) }
    var selectedAccount by remember {
        mutableStateOf(accounts.find { it.id == loan.linkedAccountId } ?: accounts.firstOrNull())
    }
    var accountMenuOpen by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }

    GlassSheet(onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Record EMI #${loan.emisPaidCount + 1}",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary
            )
            Text(
                text = "Remaining principal: ${CurrencyUtils.formatInr(loan.remainingPrincipal)}",
                fontSize = 13.sp,
                color = tokens.textSecondary
            )
            GlassField(
                label = "EMI / Prepayment in INR",
                value = amountText,
                onValueChange = { amountText = it },
                prefixText = "₹ ",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            if (accounts.isNotEmpty()) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    GlassField(
                        label = "Pay from account",
                        value = selectedAccount?.let { "${it.name} (${CurrencyUtils.formatInr(it.currentBalance, false)})" } ?: "Select",
                        onValueChange = {},
                        onClick = { accountMenuOpen = true }
                    )
                    DropdownMenu(
                        expanded = accountMenuOpen,
                        onDismissRequest = { accountMenuOpen = false }
                    ) {
                        accounts.forEach { acc ->
                            DropdownMenuItem(
                                text = { Text("${acc.name} (${CurrencyUtils.formatInr(acc.currentBalance, false)})") },
                                onClick = {
                                    selectedAccount = acc
                                    accountMenuOpen = false
                                }
                            )
                        }
                    }
                }
            }
            GlassField(
                label = "Notes (Optional)",
                value = notes,
                onValueChange = { notes = it }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassButton(
                    text = "Cancel",
                    variant = GlassButtonVariant.GLASS,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                GlassButton(
                    text = "Confirm payment",
                    variant = GlassButtonVariant.PRIMARY,
                    onClick = {
                        val parsed = CurrencyUtils.parseAmount(amountText)
                        if (parsed > BigDecimal.ZERO) onConfirmPay(parsed, selectedAccount?.id, notes)
                    },
                    modifier = Modifier.weight(1.3f)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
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
                        Text("Recorded past payments", fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                    }
                    items(payments) { p ->
                        GlassCard(radius = 12.dp, contentPadding = PaddingValues(10.dp)) {
                            Text("EMI #${p.installmentNumber} · ${CurrencyUtils.formatInr(p.emiPaid)}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Principal: ${CurrencyUtils.formatInr(p.principalComponent)} · Interest: ${CurrencyUtils.formatInr(p.interestComponent)}", fontSize = 11.sp)
                            if (p.notes.isNotBlank()) Text(p.notes, fontSize = 11.sp)
                        }
                    }
                }
                item { Text("Upcoming schedule", fontWeight = FontWeight.Bold) }
                items(upcomingSchedule.take(24)) { (num, prin, intr) ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("EMI #$num", fontSize = 12.sp)
                        Text("P: ${CurrencyUtils.formatInr(prin, false)} · I: ${CurrencyUtils.formatInr(intr, false)}", fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
