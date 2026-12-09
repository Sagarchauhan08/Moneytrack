package com.moneytrack.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.math.BigDecimal

enum class AccountType(val label: String) {
    BANK("Bank Account"),
    CASH("Cash Wallet"),
    UPI("UPI / Digital Wallet"),
    OTHER("Other")
}

enum class TransactionType(val label: String) {
    INCOME("Income"),
    EXPENSE("Expense"),
    TRANSFER("Transfer")
}

enum class PaymentMethod(val label: String) {
    UPI("UPI"),
    CASH("Cash"),
    DEBIT_CARD("Debit Card"),
    CREDIT_CARD("Credit Card"),
    NET_BANKING("Net Banking"),
    AUTO_DEBIT("Auto Debit")
}

enum class RecurrenceFrequency(val label: String) {
    NONE("One-Time"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly")
}

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val type: AccountType,
    val openingBalance: BigDecimal,
    val currentBalance: BigDecimal,
    val accountNumberLast4: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "account_balance_history")
data class AccountBalanceHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val accountId: Long,
    val balanceAfter: BigDecimal,
    val changeAmount: BigDecimal,
    val reason: String,
    val recordedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val amount: BigDecimal,
    val type: TransactionType,
    val category: String,
    val subcategory: String = "",
    val paymentMethod: PaymentMethod = PaymentMethod.UPI,
    val accountId: Long,
    val toAccountId: Long? = null,
    val creditCardId: Long? = null,
    val isCardBillSettlement: Boolean = false,
    val dateMillis: Long,
    val notes: String = "",
    val recurrence: RecurrenceFrequency = RecurrenceFrequency.NONE,
    val nextRecurringDateMillis: Long? = null
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val isIncome: Boolean,
    val subcategoriesCsv: String = "",
    val isCustom: Boolean = true
)

@Entity(tableName = "loans")
data class LoanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val lenderName: String,
    val principalAmount: BigDecimal,
    val remainingPrincipal: BigDecimal,
    val annualInterestRate: BigDecimal,
    val tenureMonths: Int,
    val emiAmount: BigDecimal,
    val totalInterestPaid: BigDecimal = BigDecimal.ZERO,
    val emisPaidCount: Int = 0,
    val startDateMillis: Long,
    val nextEmiDateMillis: Long,
    val linkedAccountId: Long? = null,
    val isClosed: Boolean = false
)

@Entity(tableName = "loan_payments")
data class LoanPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val loanId: Long,
    val installmentNumber: Int,
    val emiPaid: BigDecimal,
    val principalComponent: BigDecimal,
    val interestComponent: BigDecimal,
    val remainingPrincipalAfter: BigDecimal,
    val paidDateMillis: Long,
    val notes: String = ""
)

@Entity(tableName = "credit_cards")
data class CreditCardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val cardName: String,
    val bankName: String,
    val last4Digits: String = "",
    val creditLimit: BigDecimal,
    val outstandingAmount: BigDecimal,
    val billingCycleStartDay: Int = 1,
    val statementDay: Int = 15,
    val paymentDueDay: Int = 5
) {
    val availableCredit: BigDecimal
        get() = (creditLimit - outstandingAmount).max(BigDecimal.ZERO)
}

@Entity(tableName = "credit_card_payments")
data class CreditCardPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val creditCardId: Long,
    val amountPaid: BigDecimal,
    val paidDateMillis: Long,
    val fromAccountId: Long? = null,
    val notes: String = ""
)

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val category: String,
    val limitAmount: BigDecimal,
    val month: Int,
    val year: Int,
    val alertThresholdPercent: Int = 80
)
// END
