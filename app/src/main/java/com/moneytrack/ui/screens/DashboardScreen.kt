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
import androidx.compose.material3.Surface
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
import com.moneytrack.data.local.AccountEntity
import com.moneytrack.data.local.PaymentMethod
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
    val context = LocalContext.current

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
                    variant = GlassButtonVariant.PRIMARY
