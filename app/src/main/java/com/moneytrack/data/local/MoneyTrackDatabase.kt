package com.moneytrack.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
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
        CategoryEntity::class,
        LoanEntity::class,
        LoanPaymentEntity::class,
        CreditCardEntity::class,
        CreditCardPaymentEntity::class,
        BudgetEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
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
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                INSTANCE?.let { seedDefaults(it) }
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private suspend fun seedDefaults(database: MoneyTrackDatabase) {
            val accDao = database.accountDao()
            if (accDao.getAllAccountsOnce().isEmpty()) {
                val bankId = accDao.insertAccount(
                    AccountEntity(
                        name = "Primary Bank",
                        type = AccountType.BANK,
                        openingBalance = BigDecimal.ZERO,
                        currentBalance = BigDecimal.ZERO
                    )
                )
                accDao.insertBalanceHistory(
                    AccountBalanceHistoryEntity(
                        accountId = bankId,
                        balanceAfter = BigDecimal.ZERO,
                        changeAmount = BigDecimal.ZERO,
                        reason = "Initial Account"
                    )
                )
                val cashId = accDao.insertAccount(
                    AccountEntity(
                        name = "Cash Wallet",
                        type = AccountType.CASH,
                        openingBalance = BigDecimal.ZERO,
                        currentBalance = BigDecimal.ZERO
                    )
                )
                accDao.insertBalanceHistory(
                    AccountBalanceHistoryEntity(
                        accountId = cashId,
                        balanceAfter = BigDecimal.ZERO,
                        changeAmount = BigDecimal.ZERO,
                        reason = "Initial Wallet"
                    )
                )
            }
        }
    }
}
// END
