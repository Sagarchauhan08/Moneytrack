package com.moneytrack.data.repository

import androidx.room.withTransaction
import com.moneytrack.core.util.CurrencyUtils
import com.moneytrack.core.util.DateUtils
import com.moneytrack.data.backup.BackupAndExportManager
import com.moneytrack.data.local.AccountBalanceHistoryEntity
import com.moneytrack.data.local.AccountEntity
import com.moneytrack.data.local.AccountType
import com.moneytrack.data.local.BudgetEntity
import com.moneytrack.data.local.CreditCardEntity
import com.moneytrack.data.local.CreditCardPaymentEntity
import com.moneytrack.data.local.InvestmentEntity
import com.moneytrack.data.local.LoanEntity
import com.moneytrack.data.local.LoanPaymentEntity
import com.moneytrack.data.local.MoneyTrackDatabase
import com.moneytrack.data.local.PaymentMethod
import com.moneytrack.data.local.RecurrenceFrequency
import com.moneytrack.data.local.SavingsGoalEntity
import com.moneytrack.data.local.TransactionEntity
import com.moneytrack.data.local.TransactionType
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.ZoneId

class MoneyTrackRepository(private val db: MoneyTrackDatabase) {

    private val accountDao = db.accountDao()
    private val transactionDao = db.transactionDao()
    private val loanDao = db.loanDao()
    private val creditCardDao = db.creditCardDao()
    private val budgetDao = db.budgetDao()
    private val savingsAndInvestmentDao = db.savingsAndInvestmentDao()
    private val backupManager = BackupAndExportManager(db)

    // Reactive Data Streams
    val accountsFlow: Flow<List<AccountEntity>> = accountDao.observeAllAccounts()
    val transactionsFlow: Flow<List<TransactionEntity>> = transactionDao.observeAllTransactions()
    val loansFlow: Flow<List<LoanEntity>> = loanDao.observeAllLoans()
    val creditCardsFlow: Flow<List<CreditCardEntity>> = creditCardDao.observeAll
  
