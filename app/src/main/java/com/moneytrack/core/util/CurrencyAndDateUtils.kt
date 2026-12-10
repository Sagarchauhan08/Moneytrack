package com.moneytrack.core.util

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

object CurrencyUtils {

    private val indianLocale: Locale = Locale("en", "IN")
    private val indianSymbols = DecimalFormatSymbols(indianLocale).apply {
        currencySymbol = "₹"
        groupingSeparator = ','
        decimalSeparator = '.'
    }

    // Standard Indian Rupee format with two decimals: ₹1,23,456.78
    private val indianCurrencyFormat = DecimalFormat("₹##,##,##0.00", indianSymbols)

    // Compact format without trailing .00 when exact whole number: ₹1,23,456
    private val indianWholeFormat = DecimalFormat("₹##,##,##0", indianSymbols)

    fun formatInr(
        amount: BigDecimal,
        showDecimals: Boolean = true,
        masked: Boolean = false
    ): String {
        if (masked) return "₹ ••••"
        val scaled = amount.setScale(2, RoundingMode.HALF_UP)
        val isNegative = scaled < BigDecimal.ZERO
        val absValue = scaled.abs()

        val formatted = if (!showDecimals && absValue.stripTrailingZeros().scale() <= 0) {
            indianWholeFormat.format(absValue)
        } else {
            indianCurrencyFormat.format(absValue)
        }

        return if (isNegative) "-$formatted" else formatted
    }

    /**
     * Signed INR amount for ledger/calendar lists:
     * Income: +₹20,000.00 | Expense: -₹1,751.00
     */
    fun formatSignedInr(
        amount: BigDecimal,
        isIncome: Boolean,
        isNeutral: Boolean = false,
        masked: Boolean = false
    ): String {
        if (masked) return if (isNeutral) "₹ ••••" else if (isIncome) "+₹ ••••" else "-₹ ••••"
        val absFormatted = formatInr(amount.abs(), showDecimals = true, masked = false)
        return when {
            isNeutral -> absFormatted
            isIncome -> "+$absFormatted"
            else -> "-$absFormatted"
        }
    }

    /**
     * Compact calendar day badge format: "+11.2k", "-850", "+1.4L"
     */
    fun formatCompactCalendarNet(net: BigDecimal, masked: Boolean = false): String {
        if (masked) return "•••"
        if (net.compareTo(BigDecimal.ZERO) == 0) return ""
        val sign = if (net > BigDecimal.ZERO) "+" else "-"
        val value = abs(net.toDouble())
        return when {
            value >= 10_000_000.0 -> String.format(Locale.US, "%s%.1fCr", sign, value / 10_000_000.0)
            value >= 100_000.0 -> String.format(Locale.US, "%s%.1fL", sign, value / 100_000.0)
            value >= 1_000.0 -> String.format(Locale.US, "%s%.1fk", sign, value / 1_000.0)
            else -> String.format(Locale.US, "%s%.0f", sign, value)
        }
    }

    fun formatInrFromString(rawAmount: String, showDecimals: Boolean = true): String {
        return formatInr(parseAmount(rawAmount), showDecimals)
    }

    fun parseAmount(input: String): BigDecimal {
        val cleaned = input.replace("₹", "").replace(",", "").trim()
        return cleaned.toBigDecimalOrNull()?.setScale(2, RoundingMode.HALF_UP)
            ?: BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
    }

    /**
     * Largest-remainder method so whole percentages always sum to 100%.
     */
    fun largestRemainderPercentages(values: List<BigDecimal>): List<Int> {
        if (values.isEmpty()) return emptyList()
        val total = values.fold(BigDecimal.ZERO) { acc, v -> acc + v.max(BigDecimal.ZERO) }
        if (total <= BigDecimal.ZERO) return List(values.size) { 0 }

        val exact = values.map { v ->
            v.max(BigDecimal.ZERO)
                .multiply(BigDecimal("100"))
                .divide(total, 6, RoundingMode.HALF_UP)
                .toDouble()
        }
        val floors = exact.map { it.toInt() }.toMutableList()
        val remainders = exact.mapIndexed { idx, d -> idx to (d - floors[idx]) }
            .sortedByDescending { it.second }

        var missing = 100 - floors.sum()
        var pointer = 0
        while (missing > 0 && remainders.isNotEmpty()) {
            val targetIdx = remainders[pointer % remainders.size].first
            floors[targetIdx] += 1
            missing -= 1
            pointer += 1
        }
        return floors
    }

    /**
     * Precision-safe EMI calculation:
     * EMI = [P x R x (1+R)^N] / [(1+R)^N - 1]
     */
    fun calculateMonthlyEmi(
        principal: BigDecimal,
        annualInterestRatePercent: BigDecimal,
        tenureMonths: Int
    ): BigDecimal {
        if (principal <= BigDecimal.ZERO || tenureMonths <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        }
        if (annualInterestRatePercent <= BigDecimal.ZERO) {
            return principal.divide(BigDecimal(tenureMonths), 2, RoundingMode.HALF_UP)
        }

        val mc = MathContext(16, RoundingMode.HALF_UP)
        val monthlyRate = annualInterestRatePercent.divide(BigDecimal("1200"), mc)
        val onePlusR = BigDecimal.ONE.add(monthlyRate, mc)
        val factor = BigDecimal(onePlusR.toDouble().pow(tenureMonths), mc)

        val numerator = principal.multiply(monthlyRate, mc).multiply(factor, mc)
        val denominator = factor.subtract(BigDecimal.ONE, mc)

        return if (denominator.compareTo(BigDecimal.ZERO) == 0) {
            BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        } else {
            numerator.divide(denominator, 2, RoundingMode.HALF_UP)
        }
    }
}

object DateUtils {
    private val displayFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ENGLISH)
    private val monthYearFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
    private val shortMonthFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)
    private val dayHeadingFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", Locale.ENGLISH)
    private val listTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)
    private val pickerTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)
    private val shortMonthOnlyFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)

    fun todayMillis(): Long = System.currentTimeMillis()

    fun formatDate(epochMillis: Long): String {
        return toLocalDate(epochMillis).format(displayFormatter)
    }

    fun formatShortDate(epochMillis: Long): String {
        return toLocalDate(epochMillis).format(shortMonthFormatter)
    }

    fun formatDayHeading(localDate: LocalDate): String {
        return localDate.format(dayHeadingFormatter)
    }

    fun formatDayHeading(epochMillis: Long): String {
        return toLocalDate(epochMillis).format(dayHeadingFormatter)
    }

    /**
     * List time formatted per brief: "12:01 pm"
     */
    fun formatListTime(epochMillis: Long): String {
        return Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalTime()
            .format(listTimeFormatter)
            .lowercase(Locale.ENGLISH)
    }

    fun formatPickerTime(time: LocalTime): String {
        return time.format(pickerTimeFormatter).uppercase(Locale.ENGLISH)
    }

    fun formatMonthShort(date: LocalDate): String {
        return date.format(shortMonthOnlyFormatter) // Always "Sep", never "Sept"
    }

    fun formatMonthYear(year: Int, month: Int): String {
        return LocalDate.of(year, month, 1).format(monthYearFormatter)
    }

    fun toLocalDate(epochMillis: Long): LocalDate {
        return Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
    }

    fun toLocalTime(epochMillis: Long): LocalTime {
        return Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalTime()
    }

    fun combineDateAndTime(date: LocalDate, time: LocalTime): Long {
        return date.atTime(time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    fun toEpochMillis(localDate: LocalDate): Long {
        return localDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    fun startOfMonthMillis(year: Int, month: Int): Long {
        return LocalDate.of(year, month, 1)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }

    fun endOfMonthMillis(year: Int, month: Int): Long {
        val lastDay = LocalDate.of(year, month, 1).lengthOfMonth()
        return LocalDate.of(year, month, lastDay)
            .atTime(23, 59, 59, 999_000_000)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }
}
