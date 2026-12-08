package com.moneytrack.data.local

import androidx.room.TypeConverter
import java.math.BigDecimal
import java.math.RoundingMode

enum class TransactionType(val label: String) {
    INCOME("Income"),
    EXPENSE("Expense"),
    TRANSFER("Transfer")
}

enum class AccountType(val label: String) {
    BANK("Bank Account"),
    CASH("Cash"),
    WALLET("Digital Wallet")
}

enum class PaymentMethod(val label: String) {
    UPI("UPI"),
    CASH("Cash"),
    DEBIT_CARD("Debit Card"),
    CREDIT_CARD("Credit Card"),
    NET_BANKING("Net Banking"),
    AUTO_DEBIT("Auto-Debit / NACH")
}

enum class RecurrenceFrequency(val label: String) {
    NONE("One-time"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly")
}

enum class InvestmentType(val label: String) {
    SIP("SIP"),
    MUTUAL_FUND("Mutual Fund"),
    STOCK("Stocks"),
    FIXED_DEPOSIT("Fixed Deposit"),
    GOLD("Gold / SGB"),
    PPF("PPF / EPF")
}

class MoneyTrackTypeConverters {

    @TypeConverter
    fun fromBigDecimal(value: BigDecimal?): String {
        return (value ?: BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP).toPlainString()
    }

    @TypeConverter
    fun toBigDecimal(value: String?): BigDecimal {
        return value?.toBigDecimalOrNull()?.setScale(2, RoundingMode.HALF_UP)
            ?: BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
    }

    @TypeConverter
    fun fromTransactionType(type: TransactionType): String = type.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType =
        runCatching { TransactionType.valueOf(value) }.getOrDefault(TransactionType.EXPENSE)

    @TypeConverter
    fun fromAccountType(type: AccountType): String = type.name

    @TypeConverter
    fun toAccountType(value: String): AccountType =
        runCatching { AccountType.valueOf(value) }.getOrDefault(AccountType.BANK)

    @TypeConverter
    fun fromPaymentMethod(method: PaymentMethod): String = method.name

    @TypeConverter
    fun toPaymentMethod(value: String): PaymentMethod =
        runCatching { PaymentMethod.valueOf(value) }.getOrDefault(PaymentMethod.UPI)

    @TypeConverter
    fun fromRecurrenceFrequency(freq: RecurrenceFrequency): String = freq.name

    @TypeConverter
    fun toRecurrenceFrequency(value: String): RecurrenceFrequency =
        runCatching { RecurrenceFrequency.valueOf(value) }.getOrDefault(RecurrenceFrequency.NONE)

    @TypeConverter
    fun fromInvestmentType(type: InvestmentType): String = type.name

    @TypeConverter
    fun toInvestmentType(value: String): InvestmentType =
        runCatching { InvestmentType.valueOf(value) }.getOrDefault(InvestmentType.MUTUAL_FUND)
}
