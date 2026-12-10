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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.SwapHoriz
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
import com.moneytrack.data.local.AccountType
import com.moneytrack.data.local.PaymentMethod
import com.moneytrack.data.local.RecurrenceFrequency
import com.moneytrack.data.local.TransactionType
import com.moneytrack.ui.components.AccentGlassCard
import com.moneytrack.ui.components.GlassButton
import com.moneytrack.ui.components.GlassButtonVariant
import com.moneytrack.ui.components.GlassCard
import com.moneytrack.ui.components.GlassField
import com.moneytrack.ui.components.GlassIconButton
import com.moneytrack.ui.components.GlassSheet
import com.moneytrack.ui.theme.LocalGlassTokens
import com.moneytrack.ui.viewmodel.MoneyTrackViewModel
import java.math.BigDecimal

@Composable
fun AccountsScreen(
    viewModel: MoneyTrackViewModel,
    onNavigateBack: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var showAccountSheet by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var showTransferSheet by remember { mutableStateOf(false) }
    var historyAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var deleteCandidate by remember { mutableStateOf<AccountEntity?>(null) }

    val mask = settings.isPrivacyMasked
    val totalLiquidity = accounts.fold(BigDecimal.ZERO) { acc, a -> acc + a.currentBalance }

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
                        text = "Accounts",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                }
                GlassButton(
                    text = "Add",
                    icon = Icons.Rounded.Add,
                    variant = GlassButtonVariant.PRIMARY,
                    onClick = {
                        editingAccount = null
                        showAccountSheet = true
                    }
                )
            }
        }

        item {
            AccentGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Combined balance (${accounts.size} accounts)",
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = CurrencyUtils.formatInr(totalLiquidity, masked = mask),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    if (accounts.size >= 2) {
                        GlassButton(
                            text = "Transfer",
                            icon = Icons.Rounded.SwapHoriz,
                            variant = GlassButtonVariant.GLASS,
                            onClick = { showTransferSheet = true }
                        )
                    }
                }
            }
        }

        items(accounts, key = { it.id }) { account ->
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    editingAccount = account
                    showAccountSheet = true
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = account.name,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.textPrimary
                        )
                        val last4Label = if (account.accountNumberLast4.isNotBlank()) {
                            " · •••• ${account.accountNumberLast4}"
                        } else ""
                        Text(
                            text = "${account.type.label}$last4Label",
                            fontSize = 13.sp,
                            color = tokens.textSecondary
                        )
                    }
                    Text(
                        text = CurrencyUtils.formatInr(account.currentBalance, masked = mask),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (account.currentBalance >= BigDecimal.ZERO) Color(0xFF10B981) else Color(0xFFE11D48)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Opening: ${CurrencyUtils.formatInr(account.openingBalance, masked = mask)}",
                        fontSize = 12.sp,
                        color = tokens.textMuted
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GlassIconButton(
                            icon = Icons.Rounded.History,
                            contentDescription = "Balance history for ${account.name}",
                            onClick = { historyAccount = account }
                        )
                        GlassIconButton(
                            icon = Icons.Rounded.Edit,
                            contentDescription = "Edit ${account.name}",
                            onClick = {
                                editingAccount = account
                                showAccountSheet = true
                            }
                        )
                        if (accounts.size > 1) {
                            GlassIconButton(
                                icon = Icons.Rounded.Delete,
                                contentDescription = "Delete ${account.name}",
                                tint = Color(0xFFE11D48),
                                onClick = { deleteCandidate = account }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAccountSheet) {
        AccountEditorSheet(
            existing = editingAccount,
            onDismiss = { showAccountSheet = false },
            onSaveNew = { name, type, openingBal, last4 ->
                viewModel.addAccount(name, type, openingBal, last4)
                showAccountSheet = false
            },
            onSaveEdit = { target, name, type, currentBal, last4 ->
                viewModel.editAccount(target, name, type, currentBal, last4)
                showAccountSheet = false
            }
        )
    }

    if (showTransferSheet && accounts.size >= 2) {
        TransferBetweenAccountsSheet(
            accounts = accounts,
            onDismiss = { showTransferSheet = false },
            onTransfer = { fromAcc, toAcc, amount, notes ->
                viewModel.saveTransaction(
                    title = "Transfer: ${fromAcc.name} → ${toAcc.name}",
                    amount = amount,
                    type = TransactionType.TRANSFER,
                    category = "Family & Transfers",
                    subcategory = "Self Transfer",
                    paymentMethod = PaymentMethod.NET_BANKING,
                    accountId = fromAcc.id,
                    toAccountId = toAcc.id,
                    dateMillis = DateUtils.todayMillis(),
                    notes = notes,
                    recurrence = RecurrenceFrequency.NONE
                )
                showTransferSheet = false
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

    deleteCandidate?.let { acc ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete account?", fontWeight = FontWeight.Bold) },
            text = { Text("Remove \"${acc.name}\" from your accounts list?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteAccount(acc)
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
private fun AccountEditorSheet(
    existing: AccountEntity?,
    onDismiss: () -> Unit,
    onSaveNew: (String, AccountType, BigDecimal, String) -> Unit,
    onSaveEdit: (AccountEntity, String, AccountType, BigDecimal, String) -> Unit
) {
    val tokens = LocalGlassTokens.current
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var selectedType by remember { mutableStateOf(existing?.type ?: AccountType.BANK) }
    var balanceText by remember { mutableStateOf(existing?.currentBalance?.toPlainString() ?: "0") }
    var last4 by remember { mutableStateOf(existing?.accountNumberLast4 ?: "") }
    var typeMenuOpen by remember { mutableStateOf(false) }

    GlassSheet(onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = if (existing == null) "Add account" else "Edit account",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary
            )
            GlassField(
                label = "Account name (e.g., HDFC Bank)",
                value = name,
                onValueChange = { name = it }
            )
            Box(modifier = Modifier.fillMaxWidth()) {
                GlassField(
                    label = "Account type",
                    value = selectedType.label,
                    onValueChange = {},
                    onClick = { typeMenuOpen = true }
                )
                DropdownMenu(
                    expanded = typeMenuOpen,
                    onDismissRequest = { typeMenuOpen = false }
                ) {
                    AccountType.entries.forEach { t ->
                        DropdownMenuItem(
                            text = { Text(t.label) },
                            onClick = {
                                selectedType = t
                                typeMenuOpen = false
                            }
                        )
                    }
                }
            }
            GlassField(
                label = if (existing == null) "Opening balance in INR" else "Current balance in INR",
                value = balanceText,
                onValueChange = { balanceText = it },
                prefixText = "₹ ",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            GlassField(
                label = "Last 4 digits (Optional)",
                value = last4,
                onValueChange = { if (it.length <= 4) last4 = it.filter { c -> c.isDigit() } },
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
                    text = if (existing == null) "Add account" else "Save changes",
                    variant = GlassButtonVariant.PRIMARY,
                    onClick = {
                        if (name.isNotBlank()) {
                            val parsed = CurrencyUtils.parseAmount(balanceText)
                            if (existing == null) {
                                onSaveNew(name, selectedType, parsed, last4)
                            } else {
                                onSaveEdit(existing, name, selectedType, parsed, last4)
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
private fun TransferBetweenAccountsSheet(
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onTransfer: (AccountEntity, AccountEntity, BigDecimal, String) -> Unit
) {
    val tokens = LocalGlassTokens.current
    var fromAcc by remember { mutableStateOf(accounts.first()) }
    var toAcc by remember { mutableStateOf(accounts[1]) }
    var amountText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var fromMenuOpen by remember { mutableStateOf(false) }
    var toMenuOpen by remember { mutableStateOf(false) }

    GlassSheet(onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Transfer between accounts",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary
            )
            Box(modifier = Modifier.fillMaxWidth()) {
                GlassField(
                    label = "From account",
                    value = "${fromAcc.name} (${CurrencyUtils.formatInr(fromAcc.currentBalance, false)})",
                    onValueChange = {},
                    onClick = { fromMenuOpen = true }
                )
                DropdownMenu(expanded = fromMenuOpen, onDismissRequest = { fromMenuOpen = false }) {
                    accounts.forEach { acc ->
                        DropdownMenuItem(
                            text = { Text("${acc.name} (${CurrencyUtils.formatInr(acc.currentBalance, false)})") },
                            onClick = {
                                fromAcc = acc
                                fromMenuOpen = false
                            }
                        )
                    }
                }
            }
            Box(modifier = Modifier.fillMaxWidth()) {
                GlassField(
                    label = "To account",
                    value = "${toAcc.name} (${CurrencyUtils.formatInr(toAcc.currentBalance, false)})",
                    onValueChange = {},
                    onClick = { toMenuOpen = true }
                )
                DropdownMenu(expanded = toMenuOpen, onDismissRequest = { toMenuOpen = false }) {
                    accounts.forEach { acc ->
                        DropdownMenuItem(
                            text = { Text("${acc.name} (${CurrencyUtils.formatInr(acc.currentBalance, false)})") },
                            onClick = {
                                toAcc = acc
                                toMenuOpen = false
                            }
                        )
                    }
                }
            }
            GlassField(
                label = "Amount in INR",
                value = amountText,
                onValueChange = { amountText = it },
                prefixText = "₹ ",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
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
                    text = "Transfer",
                    variant = GlassButtonVariant.PRIMARY,
                    onClick = {
                        val amt = CurrencyUtils.parseAmount(amountText)
                        if (amt > BigDecimal.ZERO && fromAcc.id != toAcc.id) {
                            onTransfer(fromAcc, toAcc, amt, notes)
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
private fun AccountHistoryDialog(
    account: AccountEntity,
    viewModel: MoneyTrackViewModel,
    onDismiss: () -> Unit
) {
    val history by viewModel.observeAccountHistory(account.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${account.name} History", fontWeight = FontWeight.Bold) },
        text = {
            if (history.isEmpty()) {
                Text("No balance history recorded yet.")
            } else {
                LazyColumn(
                    modifier = Modifier.height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(history) { item ->
                        GlassCard(radius = 12.dp, contentPadding = PaddingValues(10.dp)) {
                            Text(
                                text = item.reason,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = DateUtils.formatDate(item.recordedAt),
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = "Bal: ${CurrencyUtils.formatInr(item.balanceAfter)}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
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
