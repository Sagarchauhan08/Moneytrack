package com.moneytrack.core.util

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.pow

object CurrencyUtils {

    private val indianLocale: Locale = Locale("en", "IN")
    private val indianSymbols = DecimalFormatSymbols(indianLocale).apply {
        currencySymbol = "₹"
        groupingSeparator = ','
        decimalSeparator = '.'
    }

    // Standard Indian Rupee format: ₹1,23,456.78
    private val indianCurrencyFormat = DecimalFormat("₹##,##,##0.00", indianSymbols)

    // Compact format without trailing .00 when exact whole number: ₹1,23,456
    private val indianWholeFormat = DecimalFormat("₹##,##,##0", indianSymbols)

    fun formatInr(amount: BigDecimal, showDecimals: Boolean = true): String {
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

    fun formatInrFromString(rawAmount: String, showDecimals: Boolean = true): String {
        return formatInr(parseAmount(rawAmount), showDecimals)
    }

    fun parseAmount(input: String): BigDecimal {
        val cleaned = input.replace("₹", "").replace(",", "").trim()
        return cleaned.toBigDecimalOrNull()?.setScale(2, RoundingMode.HALF_UP)
            ?: BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
    }

    /**
     * Precision-safe EMI calculation:
     * EMI = [P x R x (1+R)^N] / [(1+R)^N - 1]
     * where R = annualRate / 12 / 100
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
        val monthlyRate = annualInterestRatePercent
            .divide(BigDecimal("1200"), mc)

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
    private val displayFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private val monthYearFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy")
    private val shortMonthFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy")

    fun todayMillis(): Long = System.currentTimeMillis()

    fun formatDate(epochMillis: Long): String {
        val localDate = Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        return localDate.format(displayFormatter)
    }

    fun formatShortDate(epochMillis: Long): String {
        val localDate = Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        return localDate.format(shortMonthFormatter)
    }

    fun formatMonthYear(year: Int, month: Int): String {
        return LocalDate.of(year, month, 1).format(monthYearFormatter)
    }

    fun toLocalDate(epochMillis: Long): LocalDate {
        return Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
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
