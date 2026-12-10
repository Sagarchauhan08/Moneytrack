package com.moneytrack.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moneytrack.core.util.CurrencyUtils
import com.moneytrack.ui.theme.LocalGlassTokens
import java.math.BigDecimal
import kotlin.math.atan2
import kotlin.math.hypot

data class DonutSliceItem(
    val name: String,
    val amount: BigDecimal,
    val percentage: Int,
    val entryCount: Int,
    val topPaymentMethod: String,
    val startColor: Color,
    val endColor: Color
)

val DonutGradientPalette: List<Pair<Color, Color>> = listOf(
    Color(0xFFFB7185) to Color(0xFFE11D48), // Coral
    Color(0xFFA78BFA) to Color(0xFF6366F1), // Violet
    Color(0xFF60A5FA) to Color(0xFF2563EB), // Blue
    Color(0xFF2DD4BF) to Color(0xFF0D9488), // Teal
    Color(0xFFFBBF24) to Color(0xFFD97706), // Amber
    Color(0xFF94A3B8) to Color(0xFF64748B)  // Other (Grey)
)

/**
 * Top-5 + Other Donut Chart drawn clockwise from 12 o'clock with 6px gaps
 * and gradient strokes. First tap highlights a slice; second tap drills down.
 */
@Composable
fun GlassDonutChart(
    slices: List<DonutSliceItem>,
    totalAmount: BigDecimal,
    centerSubtitle: String,
    isMasked: Boolean,
    onSliceDrillDown: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    var selectedIndex by remember(slices) { mutableIntStateOf(-1) }

    val accessibilitySummary = remember(slices) {
        if (slices.isEmpty()) "No spending yet"
        else "Spending split: " + slices.joinToString(", ") { "${it.name} ${it.percentage} percent" }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .semantics { contentDescription = accessibilitySummary }
        ) {
            if (slices.isEmpty() || totalAmount <= BigDecimal.ZERO) {
                Canvas(modifier = Modifier.size(190.dp)) {
                    drawArc(
                        color = tokens.borderColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(
                            width = 22.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f)
                        )
                    )
                }
                Text(
                    text = "No spending yet",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = tokens.textMuted
                )
            } else {
                val totalFloat = slices.fold(0f) { acc, s -> acc + s.amount.toFloat() }
                val gapDegrees = if (slices.size == 1) 0f else 4.5f

                Canvas(
                    modifier = Modifier
                        .size(196.dp)
                        .pointerInput(slices) {
                            detectTapGestures { offset ->
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val dx = offset.x - cx
                                val dy = offset.y - cy
                                val dist = hypot(dx, dy)
                                val outerR = size.width / 2f
                                val innerR = outerR - 36.dp.toPx()
                                if (dist in innerR..outerR && totalFloat > 0f) {
                                    var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
                                    if (angle < 0f) angle += 360f
                                    var cursor = 0f
                                    slices.forEachIndexed { index, slice ->
                                        val sweep = (slice.amount.toFloat() / totalFloat) * 360f
                                        if (angle in cursor..(cursor + sweep)) {
                                            if (selectedIndex == index && slice.name != "Other") {
                                                onSliceDrillDown(slice.name)
                                            } else {
                                                selectedIndex = if (selectedIndex == index) -1 else index
                                            }
                                            return@detectTapGestures
                                        }
                                        cursor += sweep
                                    }
                                } else {
                                    selectedIndex = -1
                                }
                            }
                        }
                ) {
                    val baseStroke = 24.dp.toPx()
                    var startAngle = -90f // 12 o'clock clockwise

                    slices.forEachIndexed { index, slice ->
                        val rawSweep = if (totalFloat > 0f) (slice.amount.toFloat() / totalFloat) * 360f else 0f
                        val drawSweep = (rawSweep - gapDegrees).coerceAtLeast(1.5f)
                        val isSelected = selectedIndex == index
                        val strokeWidth = if (isSelected) baseStroke + 6.dp.toPx() else baseStroke
                        val inset = strokeWidth / 2f

                        drawArc(
                            brush = Brush.linearGradient(listOf(slice.startColor, slice.endColor)),
                            startAngle = startAngle + (gapDegrees / 2f),
                            sweepAngle = drawSweep,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - strokeWidth, size.height - strokeWidth),
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        startAngle += rawSweep
                    }
                }

                // Donut center readout
                val activeSlice = slices.getOrNull(selectedIndex)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(128.dp)
                ) {
                    Text(
                        text = activeSlice?.name ?: "Total spent",
                        fontSize = 12.sp,
                        color = tokens.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = CurrencyUtils.formatInr(
                            amount = activeSlice?.amount ?: totalAmount,
                            showDecimals = false,
                            masked = isMasked
                        ),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (activeSlice != null && activeSlice.name != "Other") "Tap again to view" else centerSubtitle,
                        fontSize = 11.sp,
                        color = if (activeSlice != null) tokens.accentStart else tokens.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (slices.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                slices.forEachIndexed { index, slice ->
                    val isSelected = selectedIndex == index
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) tokens.accentStart.copy(alpha = 0.12f) else tokens.rowFill)
                            .clickable {
                                if (isSelected && slice.name != "Other") {
                                    onSliceDrillDown(slice.name)
                                } else {
                                    selectedIndex = if (isSelected) -1 else index
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(slice.startColor, slice.endColor)))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = slice.name,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${slice.entryCount} entries · ${slice.topPaymentMethod}",
                                fontSize = 12.sp,
                                color = tokens.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = CurrencyUtils.formatInr(slice.amount, showDecimals = true, masked = isMasked),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "${slice.percentage}% of spending",
                                fontSize = 11.sp,
                                color = tokens.textMuted
                            )
                        }
                        if (slice.name != "Other") {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Filter ledger by ${slice.name}",
                                tint = tokens.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Two-slice ring chart for "Where your income went" (Saved vs Spent, or full Coral if overspent).
 */
@Composable
fun GlassRingChart(
    savedRatio: Float,
    isOverspent: Boolean,
    centerTopText: String,
    centerMainText: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val clampedSaved = savedRatio.coerceIn(0f, 1f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(136.dp)
    ) {
        Canvas(modifier = Modifier.size(136.dp)) {
            val stroke = 16.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)

            if (isOverspent) {
                drawArc(
                    brush = Brush.linearGradient(listOf(Color(0xFFFB7185), Color(0xFFE11D48))),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            } else {
                // Spent track
                drawArc(
                    color = Color(0xFFFB7185).copy(alpha = 0.85f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                // Saved arc
                if (clampedSaved > 0f) {
                    drawArc(
                        brush = Brush.linearGradient(listOf(Color(0xFF34D399), Color(0xFF059669))),
                        startAngle = -90f,
                        sweepAngle = 360f * clampedSaved,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerTopText,
                fontSize = 11.sp,
                color = tokens.textMuted,
                textAlign = TextAlign.Center
            )
            Text(
                text = centerMainText,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = if (isOverspent) Color(0xFFE11D48) else tokens.textPrimary,
                textAlign = TextAlign.Center
            )
        }
    }
}

data class CashFlowMonthRow(
    val monthLabel: String, // e.g., "Sep"
    val income: BigDecimal,
    val expense: BigDecimal
)

/**
 * 6-month cash flow horizontal bar comparison ("In" vs "Out").
 */
@Composable
fun GlassCashFlowChart(
    rows: List<CashFlowMonthRow>,
    isMasked: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val maxVal = remember(rows) {
        rows.fold(BigDecimal.ZERO) { acc, r ->
            acc.max(r.income).max(r.expense)
        }.toFloat().coerceAtLeast(1f)
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        rows.forEach { row ->
            val hasActivity = row.income > BigDecimal.ZERO || row.expense > BigDecimal.ZERO
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = row.monthLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.textPrimary,
                    modifier = Modifier.width(38.dp)
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (!hasActivity) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(tokens.borderColor.copy(alpha = 0.45f))
                        )
                        Text(
                            text = "No activity",
                            fontSize = 11.sp,
                            color = tokens.textMuted
                        )
                    } else {
                        val inFraction = (row.income.toFloat() / maxVal).coerceIn(0.03f, 1f)
                        val outFraction = (row.expense.toFloat() / maxVal).coerceIn(0.03f, 1f)
                        GlassProgressBar(
                            progress = if (row.income > BigDecimal.ZERO) inFraction else 0f,
                            fillColor = Color(0xFF10B981),
                            height = 6.dp
                        )
                        GlassProgressBar(
                            progress = if (row.expense > BigDecimal.ZERO) outFraction else 0f,
                            fillColor = Color(0xFFFB7185),
                            height = 6.dp
                        )
                    }
                }
                if (hasActivity) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = CurrencyUtils.formatCompactCalendarNet(row.income, masked = isMasked),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF10B981)
                        )
                        Text(
                            text = CurrencyUtils.formatCompactCalendarNet(row.expense.negate(), masked = isMasked),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFFB7185)
                        )
                    }
                }
            }
        }
    }
}
