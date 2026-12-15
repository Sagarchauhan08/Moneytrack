package com.moneytrack.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneytrack.core.util.CurrencyUtils
import com.moneytrack.core.util.DateUtils
import com.moneytrack.data.local.TransactionEntity
import com.moneytrack.data.local.TransactionType
import com.moneytrack.domain.model.CategoryDefaults
import com.moneytrack.ui.components.AccentGlassCard
import com.moneytrack.ui.components.AmountPill
import com.moneytrack.ui.components.GlassButton
import com.moneytrack.ui.components.GlassButtonVariant
import com.moneytrack.ui.components.GlassCard
import com.moneytrack.ui.components.GlassField
import com.moneytrack.ui.components.GlassIconButton
import com.moneytrack.ui.components.GlassSheet
import com.moneytrack.ui.components.ProfileHeaderBadge
import com.moneytrack.ui.components.StatTile
import com.moneytrack.ui.theme.LocalGlassTokens
import com.moneytrack.ui.viewmodel.CalendarDaySummary
import com.moneytrack.ui.viewmodel.MoneyTrackViewModel
import java.io.File
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val NetSavedGreen = Color(0xFF10B981)
private val HighSpendCoral = Color(0xFFFB7185)
private val CardDueViolet = Color(0xFF8B5CF6)

@Composable
fun DashboardScreen(
    viewModel: MoneyTrackViewModel,
    onOpenAccounts: () -> Unit,
    onOpenLoans: () -> Unit,
    onOpenCreditCards: () -> Unit
) {
    val tokens = LocalGlassTokens.current

    val summary by viewModel.dashboardSummary.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val focusedMonth by viewModel.focusedYearMonth.collectAsStateWithLifecycle()
    val daySummaries by viewModel.calendarDaySummaries.collectAsStateWithLifecycle()
    val selectedDateTxs by viewModel.selectedDateTransactions.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val loans by viewModel.loans.collectAsStateWithLifecycle()
    val creditCards by viewModel.creditCards.collectAsStateWithLifecycle()
    val customCategories by viewModel.customCategories.collectAsStateWithLifecycle()

    var showEntrySheet by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var deleteCandidate by remember { mutableStateOf<TransactionEntity?>(null) }
    var showProfileSheet by remember { mutableStateOf(false) }

    val mask = settings.isPrivacyMasked
    val accountMap = remember(accounts) { accounts.associateBy { it.id } }
    val cardMap = remember(creditCards) { creditCards.associateBy { it.id } }
    val activeLoansCount = remember(loans) { loans.count { !it.isClosed } }

    val selectedDaySummary = daySummaries[selectedDate]
    val selectedDayNet = selectedDaySummary?.netAmount ?: BigDecimal.ZERO

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 10.dp,
            bottom = 104.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top-left Front-Screen Profile + Screen Title
        item {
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
                Text(
                    text = "Calendar",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )
            }
        }

        // Accent Glass Balance Card
        item {
            AccentGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                        ) {
                            Text(
                                text = "₹",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = tokens.accentEnd
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Money Track",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Available balance",
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.84f)
                            )
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f))
                            .semantics { contentDescription = "Hide balances" }
                            .clickable { viewModel.togglePrivacyMask() }
                    ) {
                        Icon(
                            imageVector = if (mask) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = "Hide balances",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = CurrencyUtils.formatInr(summary.totalAvailableBalance, showDecimals = true, masked = mask),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${focusedMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy"))} summary",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.84f)
                )

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatTile(
                        label = "Income",
                        value = CurrencyUtils.formatInr(summary.totalMonthlyIncome, showDecimals = false, masked = mask),
                        containerColor = tokens.tileIncomeBg,
                        textColor = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Expenses",
                        value = CurrencyUtils.formatInr(summary.totalMonthlyExpense, showDecimals = false, masked = mask),
                        containerColor = tokens.tileExpenseBg,
                        textColor = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Card due",
                        value = CurrencyUtils.formatInr(summary.totalCreditCardOutstanding, showDecimals = false, masked = mask),
                        containerColor = tokens.tileCardDueBg,
                        textColor = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Two-line Count Chips: Accounts | Loans & EMIs | Credit cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CountChipCard(
                    count = accounts.size,
                    label = "Accounts",
                    onClick = onOpenAccounts,
                    modifier = Modifier.weight(1f)
                )
                CountChipCard(
                    count = activeLoansCount,
                    label = "Loans & EMIs",
                    onClick = onOpenLoans,
                    modifier = Modifier.weight(1f)
                )
                CountChipCard(
                    count = creditCards.size,
                    label = "Credit cards",
                    onClick = onOpenCreditCards,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Monthly Calendar Card (Monday-first, 48dp cells, net badges)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Previous month",
                        onClick = { viewModel.changeFocusedMonth(-1) }
                    )
                    Text(
                        text = focusedMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textPrimary
                    )
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Next month",
                        onClick = { viewModel.changeFocusedMonth(1) }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Calendar Legend: Net saved | High spend | Card due
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CalendarLegendItem(color = NetSavedGreen, label = "Net saved")
                    Spacer(modifier = Modifier.width(14.dp))
                    CalendarLegendItem(color = HighSpendCoral, label = "High spend")
                    Spacer(modifier = Modifier.width(14.dp))
                    CalendarLegendItem(color = CardDueViolet, label = "Card due")
                }

                Spacer(modifier = Modifier.height(10.dp))

                MondayFirstMonthGrid(
                    yearMonth = focusedMonth,
                    selectedDate = selectedDate,
                    daySummaries = daySummaries,
                    highSpendThreshold = summary.dailyHighSpendThreshold,
                    isMasked = mask,
                    onSelectDate = { viewModel.selectDate(it) }
                )
            }
        }

        // Selected-day Header Row + Primary "Add entry" Button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = DateUtils.formatDayHeading(selectedDate),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textPrimary
                    )
                    val netText = when {
                        mask -> "Net ₹ ••••"
                        selectedDayNet > BigDecimal.ZERO -> "Net +${CurrencyUtils.formatInr(selectedDayNet, false).removePrefix("₹")}"
                        selectedDayNet < BigDecimal.ZERO -> "Net -${CurrencyUtils.formatInr(selectedDayNet.abs(), false).removePrefix("₹")}"
                        else -> "Net ₹0"
                    }
                    Text(
                        text = "${selectedDateTxs.size} entries · $netText",
                        fontSize = 13.sp,
                        color = tokens.textSecondary
                    )
                }
                GlassButton(
                    text = "Add entry",
                    icon = Icons.Rounded.Add,
                    variant = GlassButtonVariant.PRIMARY,
                    onClick = {
                        editingTx = null
                        showEntrySheet = true
                    }
                )
            }
        }

        // Entry Cards for Selected Date (Newest First)
        if (selectedDateTxs.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No entries on ${DateUtils.formatDayHeading(selectedDate)}. Tap \"Add entry\" to log income, expenses, or transfers.",
                        fontSize = 14.sp,
                        color = tokens.textSecondary
                    )
                }
            }
        } else {
            items(selectedDateTxs, key = { it.id }) { tx ->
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
                        editingTx = tx
                        showEntrySheet = true
                    },
                    onDeleteRequest = { deleteCandidate = tx }
                )
            }
        }
    }

    // Add / Edit Entry Bottom Sheet
    if (showEntrySheet) {
        val defaultMillis = remember(selectedDate, editingTx) {
            editingTx?.dateMillis ?: DateUtils.combineDateAndTime(selectedDate, LocalTime.now())
        }
        TransactionEditorSheet(
            existing = editingTx,
            initialDateMillis = defaultMillis,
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
            onDismiss = { showEntrySheet = false },
            onSave = { title, amount, type, category, subcat, method, accId, toAccId, cardId, dateMillis, notes, recurrence, isIntermediary ->
                viewModel.saveTransaction(
                    existingId = editingTx?.id,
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
                showEntrySheet = false
            }
        )
    }

    // Delete Confirmation Dialog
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

    // Profile Name & Internal Photo Sheet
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
private fun CountChipCard(
    count: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    GlassCard(
        radius = 18.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = 58.dp)
    ) {
        Text(
            text = count.toString(),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = tokens.textPrimary
        )
        Text(
            text = label,
            fontSize = 12.sp,
            color = tokens.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CalendarLegendItem(color: Color, label: String) {
    val tokens = LocalGlassTokens.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = tokens.textSecondary
        )
    }
}

@Composable
private fun MondayFirstMonthGrid(
    yearMonth: YearMonth,
    selectedDate: LocalDate,
    daySummaries: Map<LocalDate, CalendarDaySummary>,
    highSpendThreshold: BigDecimal,
    isMasked: Boolean,
    onSelectDate: (LocalDate) -> Unit
) {
    val tokens = LocalGlassTokens.current
    val firstDay = yearMonth.atDay(1)
    val startOffset = firstDay.dayOfWeek.value - 1 // Monday = 0
    val daysInMonth = yearMonth.lengthOfMonth()
    val totalCells = ((startOffset + daysInMonth + 6) / 7) * 7

    Row(modifier = Modifier.fillMaxWidth()) {
        listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { day ->
            Text(
                text = day,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = tokens.textMuted
            )
        }
    }
    Spacer(modifier = Modifier.height(6.dp))

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        (0 until totalCells).chunked(7).forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                week.forEach { cellIndex ->
                    val dayNum = cellIndex - startOffset + 1
                    if (dayNum in 1..daysInMonth) {
                        val date = yearMonth.atDay(dayNum)
                        val summary = daySummaries[date]
                        val isSelected = date == selectedDate
                        val net = summary?.netAmount ?: BigDecimal.ZERO
                        val hasNonZeroNet = summary != null && net.compareTo(BigDecimal.ZERO) != 0

                        val badgeBg = when {
                            !hasNonZeroNet -> Color.Transparent
                            summary!!.creditCardSpend > BigDecimal.ZERO && summary.creditCardSpend >= summary.expense -> CardDueViolet
                            net > BigDecimal.ZERO -> NetSavedGreen
                            summary.expense >= highSpendThreshold -> HighSpendCoral
                            else -> HighSpendCoral.copy(alpha = 0.85f)
                        }
                        val badgeTextColor = when {
                            net > BigDecimal.ZERO -> Color(0xFF04281C)
                            else -> Color.White
                        }

                        val cellShape = RoundedCornerShape(12.dp)
                        val cellFill = when {
                            isSelected -> CardDueViolet.copy(alpha = if (tokens.isDark) 0.24f else 0.14f)
                            else -> tokens.rowFill
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(cellShape)
                                .background(cellFill)
                                .then(
                                    if (isSelected) Modifier.border(2.dp, HighSpendCoral, cellShape)
                                    else Modifier.border(0.5.dp, tokens.borderColor.copy(alpha = 0.45f), cellShape)
                                )
                                .clickable { onSelectDate(date) }
                                .padding(horizontal = 2.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = dayNum.toString(),
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = tokens.textPrimary
                            )
                            if (hasNonZeroNet) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(badgeBg)
                                        .padding(horizontal = 3.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = CurrencyUtils.formatCompactCalendarNet(net, masked = isMasked),
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeTextColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Clip
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f).height(48.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun CalendarEntryRowCard(
    tx: TransactionEntity,
    accountName: String,
    isMasked: Boolean,
    onEdit: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    var menuExpanded by remember { mutableStateOf(false) }

    val isIncome = tx.type == TransactionType.INCOME
    val isNeutral = tx.type == TransactionType.TRANSFER || tx.isCardBillSettlement
    val formattedAmount = CurrencyUtils.formatSignedInr(
        amount = tx.amount,
        isIncome = isIncome,
        isNeutral = isNeutral,
        masked = isMasked
    )

    GlassCard(
        radius = 20.dp,
        fillColor = tokens.rowFill,
        contentPadding = PaddingValues(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
        onClick = onEdit,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = CategoryDefaults.formatCategorySubcategoryLine(tx.category, tx.subcategory),
                    fontSize = 12.sp,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${tx.paymentMethod.label} · $accountName · ${DateUtils.formatListTime(tx.dateMillis)}",
                    fontSize = 12.sp,
                    color = tokens.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))
            AmountPill(
                formattedAmount = formattedAmount,
                isIncome = isIncome
            )

            Box {
                GlassIconButton(
                    icon = Icons.Rounded.MoreVert,
                    contentDescription = "More options for ${tx.title}",
                    onClick = { menuExpanded = true },
                    containerColor = Color.Transparent
                )
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit") },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = Color(0xFFE11D48)) },
                        onClick = {
                            menuExpanded = false
                            onDeleteRequest()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ProfileEditorSheet(
    currentName: String,
    currentPhotoPath: String,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalGlassTokens.current
    var name by remember { mutableStateOf(currentName) }
    var photoPath by remember { mutableStateOf(currentPhotoPath) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val destFile = File(context.filesDir, "profile_avatar_${System.currentTimeMillis()}.jpg")
                // Clean up older avatar files so internal storage stays tidy
                context.filesDir.listFiles { f -> f.name.startsWith("profile_avatar") }?.forEach { it.delete() }
                context.contentResolver.openInputStream(uri)?.use { input ->
                    destFile.outputStream().use { output -> input.copyTo(output) }
                }
                photoPath = destFile.absolutePath
            }
        }
    }

    GlassSheet(onDismiss = onDismiss) {
        Text(
            text = "Edit Profile",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = tokens.textPrimary
        )
        Spacer(modifier = Modifier.height(14.dp))
        GlassField(
            label = "Display name",
            value = name,
            onValueChange = { name = it }
        )
        Spacer(modifier = Modifier.height(12.dp))
        GlassButton(
            text = if (photoPath.isBlank()) "Choose profile photo" else "Change profile photo",
            icon = Icons.Rounded.PhotoCamera,
            variant = GlassButtonVariant.GLASS,
            onClick = { imagePicker.launch("image/*") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassButton(
                text = "Cancel",
                variant = GlassButtonVariant.GLASS,
                onClick = onDismiss,
                modifier = Modifier.weight(1f)
            )
            GlassButton(
                text = "Save profile",
                variant = GlassButtonVariant.PRIMARY,
                onClick = { onSave(name.ifBlank { "Sagar Chauhan" }, photoPath) },
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
