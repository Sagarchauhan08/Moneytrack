package com.moneytrack.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.math.BigDecimal

enum class AccountType(val label: String) {
    CASH("Cash"),
    BANK("Bank Account"),
    UPI("UPI Wallet"),
    OTHER("Other")
}

enum class TransactionType {
    INCOME,
    EXPENSE,
    TRANSFER
}

enum class PaymentMethod(val label: String) {
    CASH("Cash"),
    UPI("UPI"),
    DEBIT_CARD("Debit Card"),
    CREDIT_CARD("Credit Card"),
    NET_BANKING("Net Banking"),
    BANK_TRANSFER("Bank Transfer"),
    OTHER("Other")
}

enum class RecurrenceFrequency(val label: String) {
    NONE("None"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly")
}

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: AccountType = AccountType.BANK,
    val openingBalance: BigDecimal = BigDecimal.ZERO,
    val currentBalance: BigDecimal = BigDecimal.ZERO,
    val accountNumberLast4: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "account_balance_history")
data class AccountBalanceHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val accountId: Long,
    val balanceBefore: BigDecimal = BigDecimal.ZERO,
    val balanceAfter: BigDecimal = BigDecimal.ZERO,
    val changeAmount: BigDecimal = BigDecimal.ZERO,
    val reason: String = "",
    val recordedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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
    val dateMillis: Long = System.currentTimeMillis(),
    val notes: String = "",
    val recurrence: RecurrenceFrequency = RecurrenceFrequency.NONE,
    val nextRecurringDateMillis: Long? = null
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val isIncome: Boolean = false,
    val subcategoriesCsv: String = "",
    val isCustom: Boolean = false
)

@Entity(tableName = "loans")
data class LoanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val lenderName: String = "",
    val principalAmount: BigDecimal,
    val remainingPrincipal: BigDecimal,
    val annualInterestRate: BigDecimal = BigDecimal.ZERO,
    val tenureMonths: Int = 12,
    val emiAmount: BigDecimal = BigDecimal.ZERO,
    val totalInterestPaid: BigDecimal = BigDecimal.ZERO,
    val emisPaidCount: Int = 0,
    val startDateMillis: Long = System.currentTimeMillis(),
    val nextEmiDateMillis: Long = System.currentTimeMillis(),
    val linkedAccountId: Long? = null,
    val isClosed: Boolean = false
)

@Entity(tableName = "loan_payments")
data class LoanPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val loanId: Long,
    val installmentNumber: Int = 1,
    val emiPaid: BigDecimal = BigDecimal.ZERO,
    val principalComponent: BigDecimal = BigDecimal.ZERO,
    val interestComponent: BigDecimal = BigDecimal.ZERO,
    val remainingPrincipalAfter: BigDecimal = BigDecimal.ZERO,
    val paidDateMillis: Long = System.currentTimeMillis(),
    val linkedAccountId: Long? = null,
    val notes: String = ""
)

@Entity(tableName = "credit_cards")
data class CreditCardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cardName: String,
    val bankName: String = "",
    val last4Digits: String = "",
    val creditLimit: BigDecimal = BigDecimal.ZERO,
    val outstandingAmount: BigDecimal = BigDecimal.ZERO,
    val billingCycleStartDay: Int = 1,
    val statementDay: Int = 20,
    val paymentDueDay: Int = 5
) {
    val availableCredit: BigDecimal
        get() = (creditLimit - outstandingAmount).max(BigDecimal.ZERO)
}

@Entity(tableName = "credit_card_payments")
data class CreditCardPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val creditCardId: Long,
    val fromAccountId: Long? = null,
    val amountPaid: BigDecimal = BigDecimal.ZERO,
    val paidDateMillis: Long = System.currentTimeMillis(),
    val notes: String = ""
)

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val limitAmount: BigDecimal,
    val month: Int,
    val year: Int,
    val alertThresholdPercent: Int = 80
)
