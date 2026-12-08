package com.moneytrack.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.math.BigDecimal

@Database(
    entities = [
        AccountEntity::class,
        AccountBalanceHistoryEntity::class,
        TransactionEntity::class,
        LoanEntity::class,
        LoanPaymentEntity::class,
        CreditCardEntity::class,
        CreditCardPaymentEntity::class,
        BudgetEntity::class,
        SavingsGoalEntity::class,
        InvestmentEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(MoneyTrackTypeConverters::class)
abstract class MoneyTrackDatabase : RoomDatabase() {

    abstract fun accountDao(): AccountDao
    abstract fun transactionDao(): TransactionDao
    abstract fun loanDao(): LoanDao
    abstract fun creditCardDao(): CreditCardDao
    abstract fun budgetDao(): BudgetDao
    abstract fun savingsAndInvestmentDao(): SavingsAndInvestmentDao

    companion object {
        @Volatile
        private var INSTANCE: MoneyTrackDatabase? = null

        // Placeholder migration template for future schema upgrades (e.g., v1 -> v2)
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Future schema updates go here without data loss
            }
        }

        fun getDatabase(context: Context): MoneyTrackDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MoneyTrackDatabase::class.java,
                    "moneytrack_offline.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(SeedDatabaseCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class SeedDatabaseCallback : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                CoroutineScope(Dispatchers.IO).launch {
                    val accountDao = database.accountDao()
                    if (accountDao.getAllAccountsOnce().isEmpty()) {
                        val cashId = accountDao.insertAccount(
                            AccountEntity(
                                name = "Cash Wallet",
                                type = AccountType.CASH,
                                openingBalance = BigDecimal.ZERO,
                                currentBalance = BigDecimal.ZERO
                            )
                        )
                        accountDao.insertBalanceHistory(
                            AccountBalanceHistoryEntity(
                                accountId = cashId,
                                balanceAfter = BigDecimal.ZERO,
                                changeAmount = BigDecimal.ZERO,
                                reason = "Initial account setup"
                            )
                        )

                        val bankId = accountDao.insertAccount(
                            AccountEntity(
                                name = "Primary Bank Account",
                                type = AccountType.BANK,
                                openingBalance = BigDecimal.ZERO,
                                currentBalance = BigDecimal.ZERO
                            )
                        )
                        accountDao.insertBalanceHistory(
                            AccountBalanceHistoryEntity(
                                accountId = bankId,
                                balanceAfter = BigDecimal.ZERO,
                                changeAmount = BigDecimal.ZERO,
                                reason = "Initial account setup"
                            )
                        )
                    }
                }
            }
        }
    }
}
