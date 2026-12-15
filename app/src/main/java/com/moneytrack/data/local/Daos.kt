package com.sagarchauhan.moneytrack.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface FinanceDao {

    @Query("SELECT * FROM accounts ORDER BY id ASC")
    fun observeAllAccounts(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    suspend fun getAccountById(id: Long): AccountEntity?

    @Query("SELECT COALESCE(SUM(balance), 0.0) FROM accounts WHERE type IN ('BANK', 'CASH')")
    fun observeLiquidCash(): Flow<Double>

    @Query("SELECT COALESCE(SUM(balance), 0.0) FROM accounts WHERE type = 'CREDIT_CARD'")
    fun observeCreditCardLiability(): Flow<Double>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: AccountEntity): Long

    @Update
    suspend fun updateAccount(account: AccountEntity)

    @Delete
    suspend fun deleteAccount(account: AccountEntity)

    @Query("UPDATE accounts SET balance = balance + :delta WHERE id = :accountId")
    suspend fun adjustAccountBalance(accountId: Long, delta: Double)

    @Query("SELECT * FROM categories ORDER BY name ASC")
    fun observeAllCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM sub_categories ORDER BY name ASC")
    fun observeAllSubCategories(): Flow<List<SubCategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubCategory(subCategory: SubCategoryEntity): Long

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun observeAllTransactions(): Flow<List<TransactionEntity>>

    @Query("""
        SELECT COALESCE(SUM(amount), 0.0) FROM transactions 
        WHERE type = 'INCOME' AND isIntermediaryTransfer = 0
        AND timestamp BETWEEN :startMillis AND :endMillis
    """)
    fun observeMonthlyIncome(startMillis: Long, endMillis: Long): Flow<Double>

    @Query("""
        SELECT COALESCE(SUM(amount), 0.0) FROM transactions 
        WHERE type = 'EXPENSE' AND isIntermediaryTransfer = 0
        AND timestamp BETWEEN :startMillis AND :endMillis
    """)
    fun observeMonthlyExpenses(startMillis: Long, endMillis: Long): Flow<Double>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Delete
    suspend fun deleteTransaction(transaction: TransactionEntity)

    @Transaction
    suspend fun recordTransactionAtomic(tx: TransactionEntity) {
        insertTransaction(tx)
        applyBalanceImpact(tx, reverse = false)
    }

    @Transaction
    suspend fun deleteTransactionAtomic(tx: TransactionEntity) {
        applyBalanceImpact(tx, reverse = true)
        deleteTransaction(tx)
    }

    @Transaction
    suspend fun updateTransactionAtomic(oldTx: TransactionEntity, newTx: TransactionEntity) {
        applyBalanceImpact(oldTx, reverse = true)
        updateTransaction(newTx)
        applyBalanceImpact(newTx, reverse = false)
    }

    suspend fun applyBalanceImpact(tx: TransactionEntity, reverse: Boolean) {
        if (tx.isIntermediaryTransfer) return
        val sign = if (reverse) -1.0 else 1.0
        val sourceAccount = getAccountById(tx.accountId) ?: return

        when (tx.type) {
            TransactionType.INCOME -> {
                adjustAccountBalance(tx.accountId, +tx.amount * sign)
            }
            TransactionType.EXPENSE -> {
                if (sourceAccount.type == AccountType.CREDIT_CARD) {
                    adjustAccountBalance(tx.accountId, +tx.amount * sign)
                } else {
                    adjustAccountBalance(tx.accountId, -tx.amount * sign)
                }
            }
            TransactionType.TRANSFER -> {
                adjustAccountBalance(tx.accountId, -tx.amount * sign)
                tx.toAccountId?.let { targetId ->
                    val targetAccount = getAccountById(targetId)
                    if (targetAccount?.type == AccountType.CREDIT_CARD) {
                        adjustAccountBalance(targetId, -tx.amount * sign)
                    } else {
                        adjustAccountBalance(targetId, +tx.amount * sign)
                    }
                }
            }
        }
    }

    @Query("SELECT * FROM loans ORDER BY isClosed ASC, nextDueDateMillis ASC")
    fun observeAllLoans(): Flow<List<LoanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoan(loan: LoanEntity): Long

    @Update
    suspend fun updateLoan(loan: LoanEntity)

    @Delete
    suspend fun deleteLoan(loan: LoanEntity)
}
