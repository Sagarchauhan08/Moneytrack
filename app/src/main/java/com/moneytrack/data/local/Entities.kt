package com.sagarchauhan.moneytrack.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class AccountType {
    CASH,
    BANK,
    CREDIT_CARD
}

enum class TransactionType {
    INCOME,
    EXPENSE,
    TRANSFER
}

enum class LoanType {
    BORROWED,
    LENT
}

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: AccountType,
    // BANK/CASH: positive = available money
    // CREDIT_CARD: positive = unpaid bill/liability owed
    val balance: Double = 0.0,
    val creditLimit: Double = 0.0,
    val billingDay: Int = 1,
    val dueDay: Int = 15,
    val colorHex: String = "#D98A4E"
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: TransactionType,
    val iconName: String = "category",
    val colorHex: String = "#C87D4B"
)

@Entity(tableName = "sub_categories")
data class SubCategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long,
    val name: String
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Double,
    val type: TransactionType,
    val accountId: Long,
    val toAccountId: Long? = null, // Populated for Credit Card bill payments & self-transfers
    val categoryId: Long? = null,
    val subCategoryId: Long? = null,
    val note: String = "",
    val isIntermediaryTransfer: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "loans")
data class LoanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personOrBankName: String,
    val loanType: LoanType,
    val principalAmount: Double,
    val paidAmount: Double = 0.0,
    val emiAmount: Double = 0.0,
    val totalEmis: Int = 0,
    val paidEmis: Int = 0,
    val interestRate: Double = 0.0,
    val startDateMillis: Long = System.currentTimeMillis(),
    val nextDueDateMillis: Long = System.currentTimeMillis(),
    val note: String = "",
    val isClosed: Boolean = false
)
