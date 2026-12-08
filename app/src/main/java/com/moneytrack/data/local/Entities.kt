package com.moneytrack.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.math.BigDecimal

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: AccountType,
    val openingBalance: BigDecimal,
    val currentBalance: BigDecimal,
    val accountNumberLast4: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "account_balance_history")
data class AccountBalanceHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val accountId: Long,
    val balanceAfter: BigDecimal,
    val changeAmount: BigDecimal,
    val reason: String,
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
    val paymentMethod: PaymentMethod,
    val accountId: Long,
    val toAccountId: Long? = null, // Used when type == TransactionType.TRANSFER
    val creditCardId: Long? = null, // Optional link when paid via Credit Card
    val dateMillis: Long,
    val notes: String = "",
    val recurrence: RecurrenceFrequency = RecurrenceFrequency.NONE,
    val nextRecurringDateMillis: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "loans")
data class LoanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val lenderName: String,
    val principalAmount: BigDecimal,
    val annualInterestRate: BigDecimal,
    val tenureMonths: Int,
    val emiAmount: BigDecimal,
    val remainingPrincipal: BigDecimal,
    val totalInterestPaid: BigDecimal = BigDecimal.ZERO,
    val emisPaidCount: Int = 0,
    val startDateMillis: Long,
    val nextEmiDateMillis: Long,
    val linkedAccountId: Long? = null,
    val isClosed: Boolean = false
)

@Entity(tableName = "loan_payments")
data class LoanPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cardName: String,
    val bankName: String,
    val last4Digits: String = "",
    val creditLimit: BigDecimal,
    val outstandingAmount: BigDecimal = BigDecimal.ZERO,
    val billingCycleStartDay: Int, // 1..31
    val statementDay: Int,         // 1..31
    val paymentDueDay: Int,        // 1..31
    val createdAt: Long = System.currentTimeMillis()
) {
    val availableCredit: BigDecimal
        get() = (creditLimit - outstandingAmount).max(BigDecimal.ZERO)
}

@Entity(tableName = "credit_card_payments")
data class CreditCardPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val creditCardId: Long,
    val amountPaid: BigDecimal,
    val fromAccountId: Long?,
    val paidDateMillis: Long,
    val notes: String = ""
)

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String, // "OVERALL" for total monthly budget, or category name like "Food & Dining"
    val limitAmount: BigDecimal,
    val month: Int,       // 1..12
    val year: Int,
    val alertThresholdPercent: Int = 80
)

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val targetAmount: BigDecimal,
    val savedAmount: BigDecimal = BigDecimal.ZERO,
    val targetDateMillis: Long? = null,
    val notes: String = ""
)

@Entity(tableName = "investments")
data class InvestmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: InvestmentType,
    val investedAmount: BigDecimal,
    val currentValue: BigDecimal,
    val sipAmount: BigDecimal = BigDecimal.ZERO,
    val sipDayOfMonth: Int? = null,
    val units: String = "",
    val lastUpdatedMillis: Long = System.currentTimeMillis(),
    val notes: String = ""
)
