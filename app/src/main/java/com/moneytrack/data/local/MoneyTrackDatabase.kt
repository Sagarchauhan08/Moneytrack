package com.moneytrack.data.local

import android.content.Context
import androidx.room.*
import java.math.BigDecimal

class MoneyTrackConverters {
    @TypeConverter
    fun fromBigDecimal(value: BigDecimal?): String = value?.toPlainString() ?: "0"

    @TypeConverter
    fun toBigDecimal(value: String?): BigDecimal =
        value?.toBigDecimalOrNull() ?: BigDecimal.ZERO

    @TypeConverter
    fun fromAccountType(value: AccountType): String = value.name

    @TypeConverter
    fun toAccountType(value: String): AccountType =
        runCatching { AccountType.valueOf(value) }.getOrDefault(AccountType.BANK)

    @TypeConverter
    fun fromTransactionType(value: TransactionType): String = value.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType =
        runCatching { TransactionType.valueOf(value) }.getOrDefault(TransactionType.EXPENSE)

    @TypeConverter
    fun fromPaymentMethod(value: PaymentMethod): String = value.name

    @TypeConverter
    fun toPaymentMethod(value: String): PaymentMethod =
        runCatching { PaymentMethod.valueOf(value) }.getOrDefault(PaymentMethod.UPI)

    @TypeConverter
    fun fromRecurrenceFrequency(value: RecurrenceFrequency): String = value.name

    @TypeConverter
    fun toRecurrenceFrequency(value: String): RecurrenceFrequency =
        runCatching { RecurrenceFrequency.valueOf(value) }.getOrDefault(RecurrenceFrequency.NONE)
}

@Database(
    entities = [
        AccountEntity::class,
        TransactionEntity::class,
        CategoryEntity::class,
        LoanEntity::class,
        CreditCardEntity::class,
        BudgetEntity::class
    ],
    version = 6,
    exportSchema = false
)
@TypeConverters(MoneyTrackConverters::class)
abstract class MoneyTrackDatabase : RoomDatabase() {

    abstract fun accountDao(): AccountDao
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun loanDao(): LoanDao
    abstract fun creditCardDao(): CreditCardDao
    abstract fun budgetDao(): BudgetDao

    @Transaction
    open suspend fun recordTransactionAtomic(tx: TransactionEntity) {
        transactionDao().insertTransaction(tx)
        applyBalanceImpact(tx, reverse = false)
    }

    @Transaction
    open suspend fun deleteTransactionAtomic(tx: TransactionEntity) {
        applyBalanceImpact(tx, reverse = true)
        transactionDao().deleteTransaction(tx)
    }

    @Transaction
    open suspend fun updateTransactionAtomic(oldTx: TransactionEntity, newTx: TransactionEntity) {
        applyBalanceImpact(oldTx, reverse = true)
        transactionDao().updateTransaction(newTx)
        applyBalanceImpact(newTx, reverse = false)
    }

    suspend fun applyBalanceImpact(tx: TransactionEntity, reverse: Boolean) {
        val delta = if (reverse) tx.amount.negate() else tx.amount

        when {
            // 1. Paying Credit Card Bill from Bank Account (prevents double-counting expenses!)
            tx.isCardBillSettlement || (tx.type == TransactionType.TRANSFER && tx.creditCardId != null) -> {
                accountDao().getAccountById(tx.accountId)?.let { bank ->
                    accountDao().updateAccount(bank.copy(currentBalance = bank.currentBalance - delta))
                }
                tx.creditCardId?.let { cardId ->
                    creditCardDao().getCreditCardById(cardId)?.let { card ->
                        val updated = (card.outstandingAmount - delta).max(BigDecimal.ZERO)
                        creditCardDao().updateCreditCard(card.copy(outstandingAmount = updated))
                    }
                }
            }

            // 2. Credit Card Purchase -> increases Card Liability & counts as Expense without touching Bank Balance
            tx.type == TransactionType.EXPENSE &&
                (tx.paymentMethod == PaymentMethod.CREDIT_CARD || tx.creditCardId != null) -> {
                tx.creditCardId?.let { cardId ->
                    creditCardDao().getCreditCardById(cardId)?.let { card ->
                        creditCardDao().updateCreditCard(
                            card.copy(outstandingAmount = card.outstandingAmount + delta)
                        )
                    }
                }
            }

            // 3. Regular Income
            tx.type == TransactionType.INCOME -> {
                accountDao().getAccountById(tx.accountId)?.let { acc ->
                    accountDao().updateAccount(acc.copy(currentBalance = acc.currentBalance + delta))
                }
            }

            // 4. Regular Cash / UPI / Debit Expense
            tx.type == TransactionType.EXPENSE -> {
                accountDao().getAccountById(tx.accountId)?.let { acc ->
                    accountDao().updateAccount(acc.copy(currentBalance = acc.currentBalance - delta))
                }
            }

            // 5. Account-to-Account Self Transfer
            tx.type == TransactionType.TRANSFER -> {
                accountDao().getAccountById(tx.accountId)?.let { fromAcc ->
                    accountDao().updateAccount(fromAcc.copy(currentBalance = fromAcc.currentBalance - delta))
                }
                tx.toAccountId?.let { toId ->
                    accountDao().getAccountById(toId)?.let { toAcc ->
                        accountDao().updateAccount(toAcc.copy(currentBalance = toAcc.currentBalance + delta))
                    }
                }
            }
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: MoneyTrackDatabase? = null

        fun getInstance(context: Context): MoneyTrackDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MoneyTrackDatabase::class.java,
                    "moneytrack_db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
