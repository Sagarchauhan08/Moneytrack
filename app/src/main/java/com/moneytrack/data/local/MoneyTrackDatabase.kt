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
        AccountBalanceHistoryEntity::class,
        TransactionEntity::class,
        CategoryEntity::class,
        LoanEntity::class,
        LoanPaymentEntity::class,
        CreditCardEntity::class,
        CreditCardPaymentEntity::class,
        BudgetEntity::class
    ],
    version = 7,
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
