package com.moneytrack.ui.screens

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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneytrack.core.util.CurrencyUtils
import com.moneytrack.core.util.DateUtils
import com.moneytrack.data.local.AccountEntity
import com.moneytrack.data.local.CreditCardEntity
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

@Composable
fun CreditCardsScreen(
    viewModel: MoneyTrackViewModel,
    onNavigateBack: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val cards by viewModel.creditCards.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var showCardSheet by remember { mutableStateOf(false) }
    var editingCard by remember { mutableStateOf<CreditCardEntity?>(null) }
    var payCard by remember { mutableStateOf<CreditCardEntity?>(null) }
    var historyCard by remember { mutableStateOf<CreditCardEntity?>(null) }
    var deleteCandidate by remember { mutableStateOf<CreditCardEntity?>(null) }

    val mask = settings.isPrivacyMasked
    val totalOutstanding = cards.fold(BigDecimal.ZERO) { acc, c -> acc + c.outstandingAmount }
    val totalAvailable = cards.fold(BigDecimal.ZERO) { acc, c -> acc + c.availableCredit }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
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
                        text = "Credit cards",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                }
                GlassButton(
                    text = "Add card",
                    icon = Icons.Rounded.Add,
                    variant = GlassButtonVariant.PRIMARY,
                    onClick = {
                        editingCard = null
                        showCardSheet = true
                    }
                )
            }
        }

        item {
            AccentGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Total outstanding",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = CurrencyUtils.formatInr(totalOutstanding, masked = mask),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Available credit",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = CurrencyUtils.formatInr(totalAvailable, masked = mask),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        if (cards.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No credit cards added yet. Tap \"Add card\" to track credit limits, statement dates, and bill payments.",
                        fontSize = 14.sp,
                        color = tokens.textSecondary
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

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        editingCard = card
                        showCardSheet = true
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val digits = if (card.last4Digits.isNotBlank()) " · •••• ${card.last4Digits}" else ""
                            Text(
                                text = "${card.cardName}$digits",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = card.bankName,
                                fontSize = 13.sp,
                                color = tokens.textSecondary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            GlassIconButton(
                                icon = Icons.Rounded.Edit,
                                contentDescription = "Edit ${card.cardName}",
                                onClick = {
                                    editingCard = card
                                    showCardSheet = true
                                }
                            )
                            GlassIconButton(
                                icon = Icons.Rounded.Delete,
                                contentDescription = "Delete ${card.cardName}",
                                tint = Color(0xFFE11D48),
                                onClick = { deleteCandidate = card }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    GlassProgressBar(
                        progress = utilization,
                        fillColor = if (utilization > 0.75f) Color(0xFFE11D48) else tokens.accentStart,
                        height = 8.dp
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Outstanding", fontSize = 11.sp, color = tokens.textMuted)
                            Text(
                                text = CurrencyUtils.formatInr(card.outstandingAmount, masked = mask),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE11D48)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Available", fontSize = 11.sp, color = tokens.textMuted)
                            Text(
                                text = CurrencyUtils.formatInr(card.availableCredit, masked = mask),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF10B981)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Limit", fontSize = 11.sp, color = tokens.textMuted)
                            Text(
                                text = CurrencyUtils.formatInr(card.creditLimit, masked = mask),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Cycle: Day ${card.billingCycleStartDay} · Statement: Day ${card.statementDay} · Due: Day ${card.paymentDueDay}",
                        fontSize = 12.sp,
                        color = tokens.accentStart
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassButton(
                            text = "Pay bill",
                            icon = Icons.Rounded.Payment,
                            variant = GlassButtonVariant.PRIMARY,
                            onClick = { payCard = card },
                            modifier = Modifier.weight(1f)
                        )
                        GlassButton(
                            text = "History",
                            icon = Icons.Rounded.History,
                            variant = GlassButtonVariant.GLASS,
                            onClick = { historyCard = card },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    if (showCardSheet) {
        CreditCardEditorSheet(
            existing = editingCard,
            onDismiss = { showCardSheet = false },
            onSaveNew = { name, bank, last4, limit, outstanding, cycleDay, stmtDay, dueDay ->
                viewModel.addCreditCard(name, bank, last4, limit, outstanding, cycleDay, stmtDay, dueDay)
                showCardSheet = false
            },
            onSaveEdit = { target, name, bank, last4, limit, outstanding, cycleDay, stmtDay, dueDay ->
                viewModel.editCreditCard(target, name, bank, last4, limit, outstanding, cycleDay, stmtDay, dueDay)
                showCardSheet = false
            }
        )
    }

    payCard?.let { card ->
        PayCreditCardSheet(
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

    deleteCandidate?.let { card ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete credit card?", fontWeight = FontWeight.Bold) },
            text = { Text("Remove \"${card.cardName}\" from your credit cards?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteCreditCard(card)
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
private fun CreditCardEditorSheet(
    existing: CreditCardEntity?,
    onDismiss: () -> Unit,
    onSaveNew: (String, String, String, BigDecimal, BigDecimal, Int, Int, Int) -> Unit,
    onSaveEdit: (CreditCardEntity, String, String, String, BigDecimal, BigDecimal, Int, Int, Int) -> Unit
) {
    val tokens = LocalGlassTokens.current
    var cardName by remember { mutableStateOf(existing?.cardName ?: "") }
    var bankName by remember { mutableStateOf(existing?.bankName ?: "") }
    var last4 by remember { mutableStateOf(existing?.last4Digits ?: "") }
    var limitText by remember { mutableStateOf(existing?.creditLimit?.toPlainString() ?: "") }
    var outstandingText by remember { mutableStateOf(existing?.outstandingAmount?.toPlainString() ?: "0") }
    var cycleStartText by remember { mutableStateOf((existing?.billingCycleStartDay ?: 1).toString()) }
    var statementDayText by remember { mutableStateOf((existing?.statementDay ?: 15).toString()) }
    var dueDayText by remember { mutableStateOf((existing?.paymentDueDay ?: 5).toString()) }

    GlassSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existing == null) "Add credit card" else "Edit credit card",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary
            )
            GlassField(
                label = "Card name (e.g., Millennia)",
                value = cardName,
                onValueChange = { cardName = it }
            )
            GlassField(
                label = "Bank name (e.g., HDFC Bank)",
                value = bankName,
                onValueChange = { bankName = it }
            )
            GlassField(
                label = "Last 4 digits (Optional)",
                value = last4,
                onValueChange = { if (it.length <= 4) last4 = it.filter { c -> c.isDigit() } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            GlassField(
                label = "Total credit limit in INR",
                value = limitText,
                onValueChange = { limitText = it },
                prefixText = "₹ ",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            GlassField(
                label = "Current outstanding in INR",
                value = outstandingText,
                onValueChange = { outstandingText = it },
                prefixText = "₹ ",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassField(
                    label = "Cycle day",
                    value = cycleStartText,
                    onValueChange = { cycleStartText = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                GlassField(
                    label = "Stmt day",
                    value = statementDayText,
                    onValueChange = { statementDayText = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                GlassField(
                    label = "Due day",
                    value = dueDayText,
                    onValueChange = { dueDayText = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassButton(
                    text = "Cancel",
                    variant = GlassButtonVariant.GLASS,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                GlassButton(
                    text = if (existing == null) "Save card" else "Update card",
                    variant = GlassButtonVariant.PRIMARY,
                    onClick = {
                        val limit = CurrencyUtils.parseAmount(limitText)
                        val out = CurrencyUtils.parseAmount(outstandingText)
                        if (cardName.isNotBlank() && limit > BigDecimal.ZERO) {
                            val cDay = cycleStartText.toIntOrNull() ?: 1
                            val sDay = statementDayText.toIntOrNull() ?: 15
                            val dDay = dueDayText.toIntOrNull() ?: 5
                            if (existing == null) {
                                onSaveNew(cardName, bankName.ifBlank { "Bank" }, last4, limit, out, cDay, sDay, dDay)
                            } else {
                                onSaveEdit(existing, cardName, bankName.ifBlank { "Bank" }, last4, limit, out, cDay, sDay, dDay)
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
private fun PayCreditCardSheet(
    card: CreditCardEntity,
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onConfirmPay: (BigDecimal, Long?, String) -> Unit
) {
    val tokens = LocalGlassTokens.current
    var amountText by remember { mutableStateOf(card.outstandingAmount.toPlainString()) }
    var selectedAccount by remember { mutableStateOf(accounts.firstOrNull { it.currentBalance > BigDecimal.ZERO } ?: accounts.firstOrNull()) }
    var accountMenuOpen by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }

    GlassSheet(onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Pay ${card.cardName} bill",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary
            )
            Text(
                text = "Current outstanding: ${CurrencyUtils.formatInr(card.outstandingAmount)}",
                fontSize = 13.sp,
                color = tokens.textSecondary
            )
            GlassField(
                label = "Payment amount in INR",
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
                    DropdownMenu(expanded = accountMenuOpen, onDismissRequest = { accountMenuOpen = false }) {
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
                    text = "Pay bill",
                    variant = GlassButtonVariant.PRIMARY,
                    onClick = {
                        val amt = CurrencyUtils.parseAmount(amountText)
                        if (amt > BigDecimal.ZERO) {
                            onConfirmPay(amt, selectedAccount?.id, notes)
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
private fun CreditCardHistoryDialog(
    card: CreditCardEntity,
    viewModel: MoneyTrackViewModel,
    onDismiss: () -> Unit
) {
    val payments by viewModel.observeCardPayments(card.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${card.cardName} Payment History", fontWeight = FontWeight.Bold) },
        text = {
            if (payments.isEmpty()) {
                Text("No bill payments recorded yet.")
            } else {
                LazyColumn(
                    modifier = Modifier.height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(payments) { p ->
                        GlassCard(radius = 12.dp, contentPadding = PaddingValues(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = CurrencyUtils.formatInr(p.amountPaid),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF10B981)
                                    )
                                    if (p.notes.isNotBlank()) {
                                        Text(p.notes, fontSize = 11.sp)
                                    }
                                }
                                Text(
                                    text = DateUtils.formatDate(p.paidDateMillis),
                                    fontSize = 11.sp
                                )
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
