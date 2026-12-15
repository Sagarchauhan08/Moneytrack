package com.moneytrack.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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

        /**
         * Preserves existing tables and rows when upgrading from schema v6 to v7.
         */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `account_balance_history` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `accountId` INTEGER NOT NULL,
                        `balanceBefore` TEXT NOT NULL,
                        `balanceAfter` TEXT NOT NULL,
                        `changeAmount` TEXT NOT NULL,
                        `reason` TEXT NOT NULL,
                        `recordedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `loan_payments` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `loanId` INTEGER NOT NULL,
                        `installmentNumber` INTEGER NOT NULL,
                        `emiPaid` TEXT NOT NULL,
                        `principalComponent` TEXT NOT NULL,
                        `interestComponent` TEXT NOT NULL,
                        `remainingPrincipalAfter` TEXT NOT NULL,
                        `paidDateMillis` INTEGER NOT NULL,
                        `linkedAccountId` INTEGER,
                        `notes` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `credit_card_payments` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `creditCardId` INTEGER NOT NULL,
                        `fromAccountId` INTEGER,
                        `amountPaid` TEXT NOT NULL,
                        `paidDateMillis` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): MoneyTrackDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MoneyTrackDatabase::class.java,
                    "moneytrack_db"
                )
                    .addMigrations(MIGRATION_6_7)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
