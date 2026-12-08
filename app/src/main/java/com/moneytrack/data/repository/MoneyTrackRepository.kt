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
import com.moneytrack.data.local.InvestmentType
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

class MoneyTrackRepository(private val database: MoneyTrackDatabase) {

    private val accountDao = database.accountDao()
    private val transactionDao = database.transactionDao()
    private val loanDao = database.loanDao()
    private val creditCardDao = database.creditCardDao()
    private val budgetDao = database.budgetDao()
    private val savingsAndInvestmentDao = database.savingsAndInvestmentDao()
    private val backupManager = BackupAndExportManager(database)

    val allAccounts: Flow<List<AccountEntity>> = accountDao.observeAllAccounts()
    val allTransactions: Flow<List<TransactionEntity>> = transactionDao.observeAllTransactions()
    val allLoans: Flow<List<LoanEntity>> = loanDao.observeAllLoans()
    val allCreditCards: Flow<List<CreditCardEntity>> = creditCardDao.observeAllCreditCards()
    val allSavingsGoals: Flow<List<SavingsGoalEntity>> = savingsAndInvestmentDao.observeAllSavingsGoals()
    val allInvestments: Flow<List<InvestmentEntity>> = savingsAndInvestmentDao.observeAllInvestments()

    fun observeAccountHistory(accountId: Long): Flow<List<AccountBalanceHistoryEntity>> =
        accountDao.observeAccountHistory(accountId)

    fun observeLoanPayments(loanId: Long): Flow<List<LoanPaymentEntity>> =
        loanDao.observeLoanPayments(loanId)

    fun observeCardPayments(cardId: Long): Flow<List<CreditCardPaymentEntity>> =
        creditCardDao.observeCardPayments(cardId)

    fun observeBudgetsForMonth(month: Int, year: Int): Flow<List<BudgetEntity>> =
        budgetDao.observeBudgetsForMonth(month, year)

    suspend fun addAccount(name: String, type: AccountType, openingBalance: BigDecimal, last4: String = "") {
        database.withTransaction {
            val id = accountDao.insertAccount(
                AccountEntity(
                    name = name.trim(), type = type, openingBalance = openingBalance,
                    currentBalance = openingBalance, accountNumberLast4 = last4.trim()
                )
            )
            accountDao.insertAccountHistory(
                AccountBalanceHistoryEntity(
                    accountId = id, balanceAfter = openingBalance,
                    changeAmount = openingBalance, reason = "Opening Balance"
                )
            )
        }
    }

    suspend fun updateAccount(account: AccountEntity) = accountDao.updateAccount(account)

    suspend fun deleteAccount(account: AccountEntity) = accountDao.deleteAccount(account)

    private suspend fun adjustAccountBalance(accountId: Long, delta: BigDecimal, reason: String) {
        val account = accountDao.getAccountById(accountId) ?: return
        val newBalance = (account.currentBalance + delta).setScale(2, RoundingMode.HALF_UP)
        accountDao.updateAccount(account.copy(currentBalance = newBalance))
        accountDao.insertAccountHistory(
            AccountBalanceHistoryEntity(
                accountId = accountId, balanceAfter = newBalance, changeAmount = delta, reason = reason
            )
        )
    }

    suspend fun saveTransaction(
        existingId: Long? = null, title: String, amount: BigDecimal, type: TransactionType,
        category: String, subcategory: String, paymentMethod: PaymentMethod, accountId: Long,
        toAccountId: Long? = null, creditCardId: Long? = null, dateMillis: Long,
        notes: String, recurrence: RecurrenceFrequency
    ) {
        database.withTransaction {
            if (existingId != null) {
                transactionDao.getTransactionById(existingId)?.let { revertTransactionFinancialEffect(it) }
            }
            val entity = TransactionEntity(
                id = existingId ?: 0L, title = title.trim(),
                amount = amount.setScale(2, RoundingMode.HALF_UP), type = type,
                category = category, subcategory = subcategory, paymentMethod = paymentMethod,
                accountId = accountId,
                toAccountId = if (type == TransactionType.TRANSFER) toAccountId else null,
                creditCardId = if (paymentMethod == PaymentMethod.CREDIT_CARD) creditCardId else null,
                dateMillis = dateMillis, notes = notes.trim(), recurrence = recurrence,
                nextRecurringDateMillis = calculateNextRecurringDate(dateMillis, recurrence)
            )
            transactionDao.insertTransaction(entity)
            applyTransactionFinancialEffect(entity)
        }
    }

    suspend fun deleteTransaction(transaction: TransactionEntity) {
        database.withTransaction {
            revertTransactionFinancialEffect(transaction)
            transactionDao.deleteTransaction(transaction)
        }
    }

    private suspend fun applyTransactionFinancialEffect(tx: TransactionEntity) {
        when (tx.type) {
            TransactionType.INCOME -> adjustAccountBalance(tx.accountId, tx.amount, "Income: ${tx.title}")
            TransactionType.EXPENSE -> {
                if (tx.paymentMethod == PaymentMethod.CREDIT_CARD && tx.creditCardId != null) {
                    creditCardDao.getCreditCardById(tx.creditCardId)?.let { card ->
                        val updatedOut = (card.outstandingAmount + tx.amount).setScale(2, RoundingMode.HALF_UP)
                        creditCardDao.updateCreditCard(card.copy(outstandingAmount = updatedOut))
                    }
                } else {
                    adjustAccountBalance(tx.accountId, tx.amount.negate(), "Expense: ${tx.title}")
                }
            }
            TransactionType.TRANSFER -> {
                adjustAccountBalance(tx.accountId, tx.amount.negate(), "Transfer Out: ${tx.title}")
                tx.toAccountId?.let { adjustAccountBalance(it, tx.amount, "Transfer In: ${tx.title}") }
            }
        }
    }

    private suspend fun revertTransactionFinancialEffect(tx: TransactionEntity) {
        when (tx.type) {
            TransactionType.INCOME -> adjustAccountBalance(tx.accountId, tx.amount.negate(), "Reverted: ${tx.title}")
            TransactionType.EXPENSE -> {
                if (tx.paymentMethod == PaymentMethod.CREDIT_CARD && tx.creditCardId != null) {
                    creditCardDao.getCreditCardById(tx.creditCardId)?.let { card ->
                        val updatedOut = (card.outstandingAmount - tx.amount).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
                        creditCardDao.updateCreditCard(card.copy(outstandingAmount = updatedOut))
                    }
                } else {
                    adjustAccountBalance(tx.accountId, tx.amount, "Reverted: ${tx.title}")
                }
            }
            TransactionType.TRANSFER -> {
                adjustAccountBalance(tx.accountId, tx.amount, "Reverted Out: ${tx.title}")
                tx.toAccountId?.let { adjustAccountBalance(it, tx.amount.negate(), "Reverted In: ${tx.title}") }
            }
        }
    }

    suspend fun processDueRecurringTransactions() {
        val today = DateUtils.todayMillis()
        for (tx in transactionDao.getAllTransactionsOnce()) {
            if (tx.recurrence != RecurrenceFrequency.NONE && tx.nextRecurringDateMillis != null) {
                var nextDate = tx.nextRecurringDateMillis
                var generated = false
                while (nextDate != null && nextDate <= today) {
                    generated = true
                    val copy = tx.copy(
                        id = 0L, dateMillis = nextDate, recurrence = RecurrenceFrequency.NONE,
                        nextRecurringDateMillis = null,
                        notes = if (tx.notes.isBlank()) "Auto (${tx.recurrence.label})" else tx.notes
                    )
                    database.withTransaction {
                        transactionDao.insertTransaction(copy)
                        applyTransactionFinancialEffect(copy)
                    }
                    nextDate = calculateNextRecurringDate(nextDate, tx.recurrence)
                }
                if (generated) transactionDao.updateTransaction(tx.copy(nextRecurringDateMillis = nextDate))
            }
        }
    }

    private fun calculateNextRecurringDate(currentMillis: Long, freq: RecurrenceFrequency): Long? {
        if (freq == RecurrenceFrequency.NONE) return null
        val d = DateUtils.toLocalDate(currentMillis)
        val next = when (freq) {
            RecurrenceFrequency.DAILY -> d.plusDays(1)
            RecurrenceFrequency.WEEKLY -> d.plusWeeks(1)
            RecurrenceFrequency.MONTHLY -> d.plusMonths(1)
            RecurrenceFrequency.YEARLY -> d.plusYears(1)
            RecurrenceFrequency.NONE -> return null
        }
        return DateUtils.toEpochMillis(next)
    }

    suspend fun addLoan(
        name: String, lenderName: String, principalAmount: BigDecimal,
        annualInterestRate: BigDecimal, tenureMonths: Int, startDateMillis: Long, linkedAccountId: Long?
    ) {
        val emi = CurrencyUtils.calculateMonthlyEmi(principalAmount, annualInterestRate, tenureMonths)
        val firstEmiDate = DateUtils.toEpochMillis(DateUtils.toLocalDate(startDateMillis).plusMonths(1))
        loanDao.insertLoan(
            LoanEntity(
                name = name.trim(), lenderName = lenderName.trim(),
                principalAmount = principalAmount.setScale(2, RoundingMode.HALF_UP),
                remainingPrincipal = principalAmount.setScale(2, RoundingMode.HALF_UP),
                annualInterestRate = annualInterestRate.setScale(2, RoundingMode.HALF_UP),
                tenureMonths = tenureMonths, emiAmount = emi, totalInterestPaid = BigDecimal.ZERO,
                emisPaidCount = 0, startDateMillis = startDateMillis, nextEmiDateMillis = firstEmiDate,
                linkedAccountId = linkedAccountId, isClosed = false
            )
        )
    }

    suspend fun payLoanEmi(loan: LoanEntity, customPaymentAmount: BigDecimal? = null, accountId: Long? = loan.linkedAccountId, notes: String = "") {
        if (loan.isClosed || loan.remainingPrincipal <= BigDecimal.ZERO) return
        database.withTransaction {
            val monthlyRate = loan.annualInterestRate.divide(BigDecimal("1200"), 10, RoundingMode.HALF_UP)
            val interest = loan.remainingPrincipal.multiply(monthlyRate).setScale(2, RoundingMode.HALF_UP)
            val maxPay = (loan.remainingPrincipal + interest).setScale(2, RoundingMode.HALF_UP)
            val actualPay = (customPaymentAmount ?: loan.emiAmount).min(maxPay).setScale(2, RoundingMode.HALF_UP)
            val principalPart = (actualPay - interest).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
            val newRemaining = (loan.remainingPrincipal - principalPart).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
            val newInst = loan.emisPaidCount + 1
            val closed = newRemaining <= BigDecimal("0.01")
            val nextDate = DateUtils.toEpochMillis(DateUtils.toLocalDate(loan.nextEmiDateMillis).plusMonths(1))

            loanDao.updateLoan(
                loan.copy(
                    remainingPrincipal = if (closed) BigDecimal.ZERO else newRemaining,
                    totalInterestPaid = (loan.totalInterestPaid + interest).setScale(2, RoundingMode.HALF_UP),
                    emisPaidCount = newInst, nextEmiDateMillis = nextDate, isClosed = closed
                )
            )
            loanDao.insertLoanPayment(
                LoanPaymentEntity(
                    loanId = loan.id, installmentNumber = newInst, emiPaid = actualPay,
                    principalComponent = principalPart, interestComponent = interest,
                    remainingPrincipalAfter = if (closed) BigDecimal.ZERO else newRemaining,
                    paidDateMillis = DateUtils.todayMillis(), notes = notes.trim()
                )
            )
            if (accountId != null) {
                transactionDao.insertTransaction(
                    TransactionEntity(
                        title = "EMI #$newInst: ${loan.name}", amount = actualPay, type = TransactionType.EXPENSE,
                        category = "EMI & Loans", subcategory = "Loan EMI", paymentMethod = PaymentMethod.NET_BANKING,
                        accountId = accountId, dateMillis = DateUtils.todayMillis(),
                        notes = "P: ${CurrencyUtils.formatInr(principalPart)} | I: ${CurrencyUtils.formatInr(interest)}"
                    )
                )
                adjustAccountBalance(accountId, actualPay.negate(), "Loan EMI: ${loan.name}")
            }
        }
    }

    suspend fun deleteLoan(loan: LoanEntity) = loanDao.deleteLoan(loan)

    suspend fun addCreditCard(
        cardName: String, bankName: String, last4Digits: String, creditLimit: BigDecimal,
        outstandingAmount: BigDecimal, billingCycleStartDay: Int, statementDay: Int, paymentDueDay: Int
    ) {
        creditCardDao.insertCreditCard(
            CreditCardEntity(
                cardName = cardName.trim(), bankName = bankName.trim(), last4Digits = last4Digits.trim(),
                creditLimit = creditLimit.setScale(2, RoundingMode.HALF_UP),
                outstandingAmount = outstandingAmount.setScale(2, RoundingMode.HALF_UP),
                billingCycleStartDay = billingCycleStartDay.coerceIn(1, 31),
                statementDay = statementDay.coerceIn(1, 31), paymentDueDay = paymentDueDay.coerceIn(1, 31)
            )
        )
    }

    suspend fun payCreditCardBill(card: CreditCardEntity, amount: BigDecimal, fromAccountId: Long?, notes: String = "") {
        database.withTransaction {
            val newOut = (card.outstandingAmount - amount).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
            creditCardDao.updateCreditCard(card.copy(outstandingAmount = newOut))
            creditCardDao.insertCardPayment(
                CreditCardPaymentEntity(
                    creditCardId = card.id, amountPaid = amount.setScale(2, RoundingMode.HALF_UP),
                    paidDateMillis = DateUtils.todayMillis(), fromAccountId = fromAccountId, notes = notes.trim()
                )
            )
            if (fromAccountId != null) {
                transactionDao.insertTransaction(
                    TransactionEntity(
                        title = "CC Bill: ${card.cardName}", amount = amount.setScale(2, RoundingMode.HALF_UP),
                        type = TransactionType.EXPENSE, category = "Bills & Utilities", subcategory = "Credit Card Bill",
                        paymentMethod = PaymentMethod.NET_BANKING, accountId = fromAccountId,
                        dateMillis = DateUtils.todayMillis(), notes = notes.trim()
                    )
                )
                adjustAccountBalance(fromAccountId, amount.negate(), "CC Bill: ${card.cardName}")
            }
        }
    }

    suspend fun deleteCreditCard(card: CreditCardEntity) = creditCardDao.deleteCreditCard(card)

    suspend fun saveBudget(category: String, limitAmount: BigDecimal, month: Int, year: Int, alertThresholdPercent: Int = 80) {
        budgetDao.insertBudget(
            BudgetEntity(
                category = category, limitAmount = limitAmount.setScale(2, RoundingMode.HALF_UP),
                month = month, year = year, alertThresholdPercent = alertThresholdPercent.coerceIn(10, 100)
            )
        )
    }

    suspend fun deleteBudget(budget: BudgetEntity) = budgetDao.deleteBudget(budget)

    suspend fun saveSavingsGoal(existingId: Long? = null, name: String, targetAmount: BigDecimal, savedAmount: BigDecimal, targetDateMillis: Long?, notes: String) {
        savingsAndInvestmentDao.insertSavingsGoal(
            SavingsGoalEntity(
                id = existingId ?: 0L, name = name.trim(),
                targetAmount = targetAmount.setScale(2, RoundingMode.HALF_UP),
                savedAmount = savedAmount.setScale(2, RoundingMode.HALF_UP),
                targetDateMillis = targetDateMillis, notes = notes.trim()
            )
        )
    }

    suspend fun contributeToSavingsGoal(goal: SavingsGoalEntity, amount: BigDecimal, fromAccountId: Long?) {
        database.withTransaction {
            val updated = (goal.savedAmount + amount).setScale(2, RoundingMode.HALF_UP)
            savingsAndInvestmentDao.updateSavingsGoal(goal.copy(savedAmount = updated))
            if (fromAccountId != null) {
                transactionDao.insertTransaction(
                    TransactionEntity(
                        title = "Goal: ${goal.name}", amount = amount.setScale(2, RoundingMode.HALF_UP),
                        type = TransactionType.EXPENSE, category = "Investments & Savings", subcategory = "Goal Savings",
                        paymentMethod = PaymentMethod.UPI, accountId = fromAccountId,
                        dateMillis = DateUtils.todayMillis(), notes = "Added to ${goal.name}"
                    )
                )
                adjustAccountBalance(fromAccountId, amount.negate(), "Goal: ${goal.name}")
            }
        }
    }

    suspend fun deleteSavingsGoal(goal: SavingsGoalEntity) = savingsAndInvestmentDao.deleteSavingsGoal(goal)

    suspend fun saveInvestment(
        existingId: Long? = null, name: String, type: InvestmentType, investedAmount: BigDecimal,
        currentValue: BigDecimal, sipAmount: BigDecimal = BigDecimal.ZERO, sipDayOfMonth: Int? = null,
        units: String = "", notes: String = ""
    ) {
        savingsAndInvestmentDao.insertInvestment(
            InvestmentEntity(
                id = existingId ?: 0L, name = name.trim(), type = type,
                investedAmount = investedAmount.setScale(2, RoundingMode.HALF_UP),
                currentValue = currentValue.setScale(2, RoundingMode.HALF_UP),
                sipAmount = sipAmount.setScale(2, RoundingMode.HALF_UP),
                sipDayOfMonth = sipDayOfMonth, units = units.trim(), notes = notes.trim()
            )
        )
    }

    suspend fun deleteInvestment(investment: InvestmentEntity) = savingsAndInvestmentDao.deleteInvestment(investment)

    suspend fun generateTransactionsCsv(): String = backupManager.exportTransactionsToCsv()

    suspend fun generateFullBackupJson(): String = backupManager.exportFullBackupJson()

    suspend fun restoreFullBackupJson(json: String): Result<String> = backupManager.importFullBackupJson(json)
}
// END
