package com.moneytrack.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneytrack.core.util.CurrencyUtils
import com.moneytrack.ui.components.AccentGlassCard
import com.moneytrack.ui.components.GlassButton
import com.moneytrack.ui.components.GlassButtonVariant
import com.moneytrack.ui.components.GlassCard
import com.moneytrack.ui.components.GlassCashFlowChart
import com.moneytrack.ui.components.GlassDonutChart
import com.moneytrack.ui.components.GlassRingChart
import com.moneytrack.ui.components.SegmentedControl
import com.moneytrack.ui.components.StatTile
import com.moneytrack.ui.theme.LocalGlassTokens
import com.moneytrack.ui.viewmodel.MoneyTrackViewModel
import com.moneytrack.ui.viewmodel.ReportPeriod
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun ReportsScreen(
    viewModel: MoneyTrackViewModel,
    onDrillDownToLedger: (String) -> Unit = {}
) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val analytics by viewModel.analyticsSummary.collectAsStateWithLifecycle()
    val period by viewModel.selectedReportPeriod.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    val mask = settings.isPrivacyMasked
    var breakdownTabIndex by remember { mutableIntStateOf(0) } // 0 = Expense, 1 = Income
    var isExportingPdf by remember { mutableStateOf(false) }

    val periods = ReportPeriod.entries
    val selectedPeriodIdx = periods.indexOf(period).coerceAtLeast(0)
    val currentMonthLabel = remember { LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM yyyy")) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header: "Reports" + "Export PDF" glass button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Reports",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )
                GlassButton(
                    text = if (isExportingPdf) "Exporting..." else "Export PDF",
                    icon = Icons.Rounded.PictureAsPdf,
                    variant = GlassButtonVariant.GLASS,
                    enabled = !isExportingPdf,
                    onClick = {
                        isExportingPdf = true
                        scope.launch {
                            runCatching {
                                val file = viewModel.generatePdfStatement()
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    file
                                )
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/pdf"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share MoneyTrack Statement"))
                            }
                            isExportingPdf = false
                        }
                    }
                )
            }
        }

        // Period Segmented Control: Weekly, Monthly, Quarterly, Yearly
        item {
            SegmentedControl(
                options = periods.map { it.label },
                selectedIndex = selectedPeriodIdx,
                onSelect = { idx -> viewModel.setReportPeriod(periods[idx]) }
            )
        }

        // Summary Card (Accent Glass)
        item {
            AccentGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        label = "Income",
                        value = CurrencyUtils.formatInr(analytics.periodIncome, showDecimals = true, masked = mask),
                        containerColor = tokens.tileIncomeBg,
                        textColor = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Expenses",
                        value = CurrencyUtils.formatInr(analytics.periodExpense, showDecimals = true, masked = mask),
                        containerColor = tokens.tileExpenseBg,
                        textColor = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val savingsLabel = when {
                        mask -> "Savings rate •••"
                        analytics.savingsRatePercent == null -> "Savings rate -"
                        else -> "Savings rate ${analytics.savingsRatePercent}%"
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.20f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = savingsLabel,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }

                    Surface(
                        color = Color.White.copy(alpha = 0.20f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Card spend ${CurrencyUtils.formatInr(analytics.periodCreditCardSpend, showDecimals = true, masked = mask)}",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // "Spending breakdown" Card with Expense / Income toggle + Donut + 3 Stat Tiles
        item {
            val isExpenseTab = breakdownTabIndex == 0
            val activeSlices = if (isExpenseTab) analytics.expenseDonutSlices else analytics.incomeDonutSlices
            val activeTotal = if (isExpenseTab) analytics.periodExpense else analytics.periodIncome

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Spending breakdown",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.textPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                SegmentedControl(
                    options = listOf("Expense", "Income"),
                    selectedIndex = breakdownTabIndex,
                    onSelect = { breakdownTabIndex = it }
                )
                Spacer(modifier = Modifier.height(12.dp))

                GlassDonutChart(
                    slices = activeSlices,
                    totalAmount = activeTotal,
                    centerSubtitle = currentMonthLabel,
                    isMasked = mask,
                    onSliceDrillDown = { sliceName -> onDrillDownToLedger(sliceName) }
                )

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val largestVal = if (isExpenseTab) analytics.largestExpenseAmount else analytics.largestIncomeAmount
                    val largestTitle = if (isExpenseTab) analytics.largestExpenseTitle else analytics.largestIncomeTitle
                    val count = if (isExpenseTab) analytics.expenseEntryCount else analytics.incomeEntryCount
                    val method = if (isExpenseTab) analytics.topPaymentMethodLabel else analytics.topIncomeMethodLabel
                    val share = if (isExpenseTab) analytics.topPaymentMethodShare else analytics.topIncomeMethodShare

                    StatTile(
                        label = "Largest",
                        value = CurrencyUtils.formatInr(largestVal, showDecimals = false, masked = mask),
                        subValue = largestTitle,
                        textColor = tokens.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Entries",
                        value = count.toString(),
                        subValue = if (isExpenseTab) "Expenses" else "Credits",
                        textColor = tokens.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Paid via",
                        value = method,
                        subValue = if (count > 0) "$share%" else "-",
                        textColor = tokens.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // "Where your income went" Card with RingChart
        item {
            val savedAmount = (analytics.periodIncome - analytics.periodExpense).max(BigDecimal.ZERO)
            val savedRatio = if (analytics.periodIncome > BigDecimal.ZERO) {
                savedAmount.divide(analytics.periodIncome, 4, RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
            } else 0f

            val shares = if (analytics.periodIncome > BigDecimal.ZERO && !analytics.isOverspent) {
                CurrencyUtils.largestRemainderPercentages(listOf(savedAmount, analytics.periodExpense))
            } else {
                listOf(0, 100)
            }

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Where your income went",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.textPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    GlassRingChart(
                        savedRatio = savedRatio,
                        isOverspent = analytics.isOverspent,
                        centerTopText = if (analytics.isOverspent) "Overspent by" else "Saved",
                        centerMainText = if (analytics.isOverspent) {
                            CurrencyUtils.formatInr(analytics.overspentBy, showDecimals = false, masked = mask)
                        } else {
                            "${shares[0]}%"
                        }
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF10B981))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Saved (${shares[0]}%)",
                                    fontSize = 13.sp,
                                    color = tokens.textSecondary
                                )
                                Text(
                                    text = CurrencyUtils.formatInr(savedAmount, showDecimals = true, masked = mask),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.textPrimary
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFB7185))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Spent (${shares[1]}%)",
                                    fontSize = 13.sp,
                                    color = tokens.textSecondary
                                )
                                Text(
                                    text = CurrencyUtils.formatInr(analytics.periodExpense, showDecimals = true, masked = mask),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.textPrimary
                                )
                            }
                        }

                        Text(
                            text = "of ${CurrencyUtils.formatInr(analytics.periodIncome, showDecimals = true, masked = mask)} income",
                            fontSize = 12.sp,
                            color = tokens.textMuted
                        )
                    }
                }
            }
        }

        // "6-month cash flow" Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "6-month cash flow",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textPrimary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF10B981))
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("In", fontSize = 12.sp, color = tokens.textSecondary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFB7185))
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Out", fontSize = 12.sp, color = tokens.textSecondary)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                GlassCashFlowChart(
                    rows = analytics.monthlyTrends,
                    isMasked = mask
                )
            }
        }
    }
}
