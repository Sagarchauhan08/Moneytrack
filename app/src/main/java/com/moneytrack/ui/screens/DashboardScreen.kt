package com.moneytrack.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneytrack.core.util.CurrencyUtils
import com.moneytrack.data.local.PaymentMethod
import com.moneytrack.data.local.TransactionEntity
import com.moneytrack.data.local.TransactionType
import com.moneytrack.data.preferences.CalendarSpanMode
import com.moneytrack.ui.viewmodel.CalendarDaySummary
import com.moneytrack.ui.viewmodel.MoneyTrackViewModel
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Date
import java.util.Locale

private val IncomePillGreen = Color(0xFF059669)
private val ExpensePillRed = Color(0xFFDC2626)
private val CardPillPurple = Color(0xFF7C3AED)

@Composable
fun DashboardScreen(
    viewModel: MoneyTrackViewModel,
    onOpenAccounts: () -> Unit,
    onOpenLoans: () -> Unit,
    onOpenCreditCards: () -> Unit
) {
    val summary by viewModel.dashboardSummary.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val focusedMonth by viewModel.focusedYearMonth.collectAsStateWithLifecycle()
    val daySummaries by viewModel.calendarDaySummaries.collectAsStateWithLifecycle()
    val selectedDateTxs by viewModel.selectedDateTransactions.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val creditCards by viewModel.creditCards.collectAsStateWithLifecycle()
    val customCategories by viewModel.customCategories.collectAsStateWithLifecycle()

    var showEntryDialog by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }

    val mask = settings.isPrivacyMasked
    fun showAmt(v: BigDecimal): String = if (mask) "****" else CurrencyUtils.formatInr(v)

    val accountMap = remember(accounts) { accounts.associateBy { it.id } }
    val timeFmt = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Premium Branded Top Bar + Balance Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.80f)
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "\u20B9",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 20.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "MoneyTrack",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Available Balance: ${showAmt(summary.totalAvailableBalance)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White.copy(alpha = 0.92f)
                                    )
                                }
                            }
                            IconButton(onClick = { viewModel.togglePrivacyMask() }) {
                                Icon(
                                    imageVector = if (mask) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Toggle Mask",
                                    tint = Color.White
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SummaryMiniTile(
                                label = "Income",
                                value = showAmt(summary.totalMonthlyIncome),
                                pillColor = Color(0xFFD1FAE5),
                                textColor = Color(0xFF065F46),
                                modifier = Modifier.weight(1f)
                            )
                            SummaryMiniTile(
                                label = "Expense",
                                value = showAmt(summary.totalMonthlyExpense),
                                pillColor = Color(0xFFFEE2E2),
                                textColor = Color(0xFF991B1B),
                                modifier = Modifier.weight(1f)
                            )
                            SummaryMiniTile(
                                label = "Card Due",
                                value = showAmt(summary.totalCreditCardOutstanding),
                                pillColor = Color(0xFFEDE9FE),
                                textColor = Color(0xFF5B21B6),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Sleek Pill Shortcuts (Replaces old Quick Manage)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PremiumNavPill(
                    icon = Icons.Default.AccountBalance,
                    title = "Accounts (${accounts.size})",
                    onClick = onOpenAccounts
                )
                PremiumNavPill(
                    icon = Icons.Default.Payments,
                    title = "Loans & EMIs",
                    onClick = onOpenLoans
                )
                PremiumNavPill(
                    icon = Icons.Default.CreditCard,
                    title = "Credit Cards (${creditCards.size})",
                    onClick = onOpenCreditCards
                )
            }
        }

        // Calendar Period Mode Switcher: Weekly / Monthly / Quarterly / Yearly
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                CalendarSpanMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = settings.defaultCalendarMode == mode,
                        onClick = { viewModel.setCalendarSpanMode(mode) },
                        shape = SegmentedButtonDefaults.itemShape(index, CalendarSpanMode.entries.size)
                    ) {
                        Text(
                            text = mode.label,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Interactive Calendar Card with Curved Color-Coded Amount Toggles Above Every Date
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    // Header Navigation
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { viewModel.changeFocusedMonth(-1) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous")
                        }
                        val headerTitle = when (settings.defaultCalendarMode) {
                            CalendarSpanMode.WEEKLY -> "Week of ${selectedDate.format(DateTimeFormatter.ofPattern("dd MMM yyyy"))}"
                            CalendarSpanMode.MONTHLY -> focusedMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
                            CalendarSpanMode.QUARTERLY -> "Q${(focusedMonth.monthValue - 1) / 3 + 1} ${focusedMonth.year}"
                            CalendarSpanMode.YEARLY -> "Year ${focusedMonth.year}"
                        }
                        Text(
                            text = headerTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        IconButton(onClick = { viewModel.changeFocusedMonth(1) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next")
                        }
                    }

                    // Color Legend
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LegendDot(color = IncomePillGreen, label = "Saved/Income")
                        Spacer(modifier = Modifier.width(12.dp))
                        LegendDot(color = ExpensePillRed, label = "High Expense")
                        Spacer(modifier = Modifier.width(12.dp))
                        LegendDot(color = CardPillPurple, label = "Credit Card")
                    }

                    when (settings.defaultCalendarMode) {
                        CalendarSpanMode.WEEKLY -> {
                            val weekStart = selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                (0..6).forEach { offset ->
                                    val d = weekStart.plusDays(offset.toLong())
                                    CalendarDateCell(
                                        date = d,
                                        summary = daySummaries[d],
                                        isSelected = d == selectedDate,
                                        showDayName = true,
                                        onClick = { viewModel.selectDate(d) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        CalendarSpanMode.MONTHLY -> {
                            MonthGridView(
                                yearMonth = focusedMonth,
                                selectedDate = selectedDate,
                                daySummaries = daySummaries,
                                onSelectDate = { viewModel.selectDate(it) }
                            )
                        }

                        CalendarSpanMode.QUARTERLY -> {
                            val qStartMonth = ((focusedMonth.monthValue - 1) / 3) * 3 + 1
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                (0..2).forEach { mOffset ->
                                    val ym = YearMonth.of(focusedMonth.year, qStartMonth + mOffset)
                                    PeriodSummaryRow(
                                        title = ym.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                                        summaries = daySummaries.filterKeys { YearMonth.from(it) == ym }.values.toList(),
                                        onClick = {
                                            viewModel.selectDate(ym.atDay(1))
                                            viewModel.setCalendarSpanMode(CalendarSpanMode.MONTHLY)
                                        }
                                    )
                                }
                            }
                        }

                        CalendarSpanMode.YEARLY -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                (1..12).chunked(3).forEach { rowMonths ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowMonths.forEach { m ->
                                            val ym = YearMonth.of(focusedMonth.year, m)
                                            val list = daySummaries.filterKeys { YearMonth.from(it) == ym }.values.toList()
                                            val inc = list.fold(BigDecimal.ZERO) { a, s -> a + s.income }
                                            val exp = list.fold(BigDecimal.ZERO) { a, s -> a + s.expense }
                                            val net = inc - exp
                                            val badgeColor = when {
                                                inc == BigDecimal.ZERO && exp == BigDecimal.ZERO -> MaterialTheme.colorScheme.surfaceVariant
                                                net >= BigDecimal.ZERO -> IncomePillGreen
                                                else -> ExpensePillRed
                                            }
                                            Surface(
                                                onClick = {
                                                    viewModel.selectDate(ym.atDay(1))
                                                    viewModel.setCalendarSpanMode(CalendarSpanMode.MONTHLY)
                                                },
                                                shape = RoundedCornerShape(14.dp),
                                                color = badgeColor.copy(alpha = 0.14f),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(10.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text(
                                                        text = ym.format(DateTimeFormatter.ofPattern("MMM")),
                                                        fontWeight = FontWeight.ExtraBold,
                                                        style = MaterialTheme.typography.titleSmall
                                                    )
                                                    Text(
                                                        text = if (inc == BigDecimal.ZERO && exp == BigDecimal.ZERO) "-" else compactInr(net.abs()),
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (net >= BigDecimal.ZERO) IncomePillGreen else ExpensePillRed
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

        // Selected Date Entries Header + Add Button for Any Type (Income / Expense / Transfer / Credit Card)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = selectedDate.format(DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy")),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${selectedDateTxs.size} entries on this date",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = {
                        editingTx = null
                        showEntryDialog = true
                    },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Entry", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (selectedDateTxs.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Text(
                        text = "No entries on ${selectedDate.format(DateTimeFormatter.ofPattern("dd MMM"))}. Tap '+ Add Entry' to record Income, Expense, Transfer, or Credit Card spend.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(selectedDateTxs, key = { it.id }) { tx ->
                val pillColor = when {
                    tx.isCardBillSettlement -> Color(0xFF0284C7)
                    tx.paymentMethod == PaymentMethod.CREDIT_CARD -> CardPillPurple
                    tx.type == TransactionType.INCOME -> IncomePillGreen
                    tx.type == TransactionType.EXPENSE -> ExpensePillRed
                    else -> Color(0xFF2563EB)
                }
                val prefix = when (tx.type) {
                    TransactionType.INCOME -> "+"
                    TransactionType.EXPENSE -> "-"
                    TransactionType.TRANSFER -> "~"
                }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            editingTx = tx
                            showEntryDialog = true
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
                            Text(
                                text = tx.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${tx.category} | ${tx.paymentMethod.label} | ${timeFmt.format(Date(tx.dateMillis))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = accountMap[tx.accountId]?.name ?: "Account",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = pillColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "$prefix${showAmt(tx.amount)}",
                                    fontWeight = FontWeight.ExtraBold,
                                    color = pillColor,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            IconButton(onClick = {
                                editingTx = tx
                                showEntryDialog = true
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(78.dp)) }
    }

    if (showEntryDialog) {
        val defaultMillis = remember(selectedDate, editingTx) {
            editingTx?.dateMillis ?: selectedDate
                .atTime(java.time.LocalTime.now())
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        }
        TransactionEditorDialog(
            existing = editingTx,
            initialDateMillis = defaultMillis,
            accounts = accounts,
            creditCards = creditCards,
            customCategories = customCategories,
            onAddCustomCategory = { name, isInc, subs ->
                viewModel.addCustomCategory(name, isInc, subs)
            },
            onDismiss = { showEntryDialog = false },
            onSave = { title, amount, type, category, subcat, method, accId, toAccId, cardId, dateMillis, notes, recurrence ->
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
                    recurrence = recurrence
                )
                showEntryDialog = false
            }
        )
    }
}

@Composable
private fun MonthGridView(
    yearMonth: YearMonth,
    selectedDate: LocalDate,
    daySummaries: Map<LocalDate, CalendarDaySummary>,
    onSelectDate: (LocalDate) -> Unit
) {
    val firstDay = yearMonth.atDay(1)
    val startOffset = (firstDay.dayOfWeek.value - 1) // Monday = 0
    val daysInMonth = yearMonth.lengthOfMonth()
    val totalCells = ((startOffset + daysInMonth + 6) / 7) * 7

    Row(modifier = Modifier.fillMaxWidth()) {
        listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { day ->
            Text(
                text = day,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    Spacer(modifier = Modifier.height(6.dp))

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        (0 until totalCells).chunked(7).forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                week.forEach { cellIndex ->
                    val dayNum = cellIndex - startOffset + 1
                    if (dayNum in 1..daysInMonth) {
                        val date = yearMonth.atDay(dayNum)
                        CalendarDateCell(
                            date = date,
                            summary = daySummaries[date],
                            isSelected = date == selectedDate,
                            showDayName = false,
                            onClick = { onSelectDate(date) },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDateCell(
    date: LocalDate,
    summary: CalendarDaySummary?,
    isSelected: Boolean,
    showDayName: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasData = summary != null && (summary.income > BigDecimal.ZERO || summary.expense > BigDecimal.ZERO)
    val pillColor = when {
        !hasData -> Color.Transparent
        summary!!.creditCardSpend > BigDecimal.ZERO && summary.creditCardSpend >= summary.expense -> CardPillPurple
        summary.netAmount >= BigDecimal.ZERO -> IncomePillGreen
        else -> ExpensePillRed
    }
    val pillText = when {
        !hasData -> ""
        summary!!.netAmount >= BigDecimal.ZERO -> "+${compactInr(summary.netAmount)}"
        else -> "-${compactInr(summary.netAmount.abs())}"
    }

    val borderMod = if (isSelected) {
        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .then(borderMod)
            .background(
                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Curved Colored Amount Pill ABOVE the Date
        if (hasData) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(pillColor)
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Text(
                    text = pillText,
                    color = Color.White,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
        } else {
            Spacer(modifier = Modifier.height(13.dp))
        }

        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold
        )
        if (showDayName) {
            Text(
                text = date.format(DateTimeFormatter.ofPattern("EEE")),
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PeriodSummaryRow(
    title: String,
    summaries: List<CalendarDaySummary>,
    onClick: () -> Unit
) {
    val inc = summaries.fold(BigDecimal.ZERO) { a, s -> a + s.income }
    val exp = summaries.fold(BigDecimal.ZERO) { a, s -> a + s.expense }
    val net = inc - exp
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "In: ${CurrencyUtils.formatInr(inc, false)}  |  Out: ${CurrencyUtils.formatInr(exp, false)}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = if (net >= BigDecimal.ZERO) IncomePillGreen else ExpensePillRed
            ) {
                Text(
                    text = "${if (net >= BigDecimal.ZERO) "+" else "-"}${CurrencyUtils.formatInr(net.abs(), false)}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun SummaryMiniTile(
    label: String,
    value: String,
    pillColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = pillColor,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = textColor.copy(alpha = 0.8f))
            Text(
                text = value,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PremiumNavPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun compactInr(amount: BigDecimal): String {
    val v = amount.toDouble()
    return when {
        v >= 100000 -> String.format(Locale.US, "%.1fL", v / 100000.0)
        v >= 1000 -> String.format(Locale.US, "%.1fk", v / 1000.0)
        else -> amount.setScale(0, java.math.RoundingMode.HALF_UP).toPlainString()
    }
}
// END
