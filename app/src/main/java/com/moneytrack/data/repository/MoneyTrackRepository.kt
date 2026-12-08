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
    val creditCardsFlow: Flow<List<CreditCardEntity>> = creditCardDao.observeAllCreditCards()
    val savingsGoalsFlow: Flow<List<SavingsGoalEntity>> = savingsAndInvestmentDao.observeAllSavingsGoals()
    val investmentsFlow: Flow<List<InvestmentEntity>> = savingsAndInvestmentDao.observeAllInvestments()

    fun observeAccountHistory(accountId: Long): Flow<List<AccountBalanceHistoryEntity>> =
        accountDao.observeAccountHistory(accountId)

    fun observeLoanPayments(loanId: Long): Flow<List<LoanPaymentEntity>> =
        loanDao.observePaymentsForLoan(loanId)

    fun observeCardPayments(cardId: Long): Flow<List<CreditCardPaymentEntity>> =
        creditCardDao.observePaymentsForCard(cardId)

    fun observeBudgetsForMonth(month: Int, year: Int): Flow<List<BudgetEntity>> =
        budgetDao.observeBudgetsForMonth(month, year)

    // -------------------- ACCOUNTS --------------------

    suspend fun addAccount(
        name: String,
        type: AccountType,
        openingBalance: BigDecimal,
        last4: String = ""
    ) {
        db.withTransaction {
            val cleanBalance = openingBalance.setScale(2, RoundingMode.HALF_UP)
            val id = accountDao.insertAccount(
                AccountEntity(
                    name = name.trim(),
                    type = type,
                    openingBalance = cleanBalance,
                    currentBalance = cleanBalance,
                    accountNumberLast4 = last4.trim()
                )
            )
            accountDao.insertBalanceHistory(
                AccountBalanceHistoryEntity(
                    accountId = id,
                    balanceAfter = cleanBalance,
                    changeAmount = cleanBalance,
                    reason = "Account opened"
                )
            )
        }
    }

    suspend fun updateAccountDetails(account: AccountEntity) {
        accountDao.updateAccount(account)
    }

    suspend fun deleteAccount(account: AccountEntity) {
        accountDao.deleteAccount(account)
    }

    private suspend fun adjustAccountBalance(
        accountId: Long,
        delta: BigDecimal,
        reason: String
    ) {
        val account = accountDao.getAccountById(accountId) ?: return
        val newBalance = (account.currentBalance + delta).setScale(2, RoundingMode.HALF_UP)
        accountDao.updateAccount(account.copy(currentBalance = newBalance))
        accountDao.insertBalanceHistory(
            AccountBalanceHistoryEntity(
                accountId = accountId,
                balanceAfter = newBalance,
                changeAmount = delta.setScale(2, RoundingMode.HALF_UP),
                reason = reason
            )
        )
    }

    // -------------------- TRANSACTIONS --------------------

    suspend fun saveTransaction(
        existingId: Long? = null,
        title: String,
        amount: BigDecimal,
        type: TransactionType,
        category: String,
        subcategory: String,
        paymentMethod: PaymentMethod,
        accountId: Long,
        toAccountId: Long? = null,
        creditCardId: Long? = null,
        dateMillis: Long,
        notes: String,
        recurrence: RecurrenceFrequency
    ) {
        db.withTransaction {
            val cleanAmount = amount.abs().setScale(2, RoundingMode.HALF_UP)

            // If editing an existing transaction, reverse its previous balance impact first
            if (existingId != null && existingId > 0L) {
                val oldTx = transactionDao.getTransactionById(existingId)
                if (oldTx != null) {
                    applyTransactionImpact(oldTx, reverse = true, reasonPrefix = "Edited")
                }
            }

            val nextRecurring = if (recurrence != RecurrenceFrequency.NONE) {
                computeNextRecurrenceMillis(dateMillis, recurrence)
            } else {
                null
            }

            val entity = TransactionEntity(
                id = existingId ?: 0L,
                title = title.trim().ifEmpty { category },
                amount = cleanAmount,
                type = type,
                category = category,
                subcategory = subcategory,
                paymentMethod = paymentMethod,
                accountId = accountId,
                toAccountId = if (type == TransactionType.TRANSFER) toAccountId else null,
                creditCardId = if (paymentMethod == PaymentMethod.CREDIT_CARD) creditCardId else null,
                dateMillis = dateMillis,
                notes = notes.trim(),
                recurrence = recurrence,
                nextRecurringDateMillis = nextRecurring
            )

            if (existingId != null && existingId > 0L) {
                transactionDao.updateTransaction(entity)
            } else {
                transactionDao.insertTransaction(entity)
            }

            applyTransactionImpact(entity, reverse = false, reasonPrefix = entity.title)
        }
    }

    suspend fun deleteTransaction(transaction: TransactionEntity) {
        db.withTransaction {
            applyTransactionImpact(transaction, reverse = true, reasonPrefix = "Deleted: ${transaction.title}")
            transactionDao.deleteTransaction(transaction)
        }
    }

    private suspend fun applyTransactionImpact(
        tx: TransactionEntity,
        reverse: Boolean,
        reasonPrefix: String
    ) {
        val multiplier = if (reverse) BigDecimal("-1") else BigDecimal.ONE
        val signedAmount = tx.amount.multiply(multiplier)

        when (tx.type) {
            TransactionType.INCOME -> {
                adjustAccountBalance(
                    accountId = tx.accountId,
                    delta = signedAmount,
                    reason = "${if (reverse) "Reversal" else "Income"}: $reasonPrefix"
                )
            }

            TransactionType.EXPENSE -> {
                if (tx.paymentMethod == PaymentMethod.CREDIT_CARD && tx.creditCardId != null) {
                    val card = creditCardDao.getCreditCardById(tx.creditCardId)
                    if (card != null) {
                        val updatedOutstanding = (card.outstandingAmount + signedAmount)
                            .max(BigDecimal.ZERO)
                            .setScale(2, RoundingMode.HALF_UP)
                        creditCardDao.updateCreditCard(card.copy(outstandingAmount = updatedOutstanding))
                    }
                } else {
                    adjustAccountBalance(
                        accountId = tx.accountId,
                        delta = signedAmount.negate(),
                        reason = "${if (reverse) "Reversal" else "Expense"}: $reasonPrefix"
                    )
                }
            }

            TransactionType.TRANSFER -> {
                adjustAccountBalance(
                    accountId = tx.accountId,
                    delta = signedAmount.negate(),
                    reason = "${if (reverse) "Reversal" else "Transfer Out"}: $reasonPrefix"
                )
                tx.toAccountId?.let { targetId ->
                    adjustAccountBalance(
                        accountId = targetId,
                        delta = signedAmount,
                        reason = "${if (reverse) "Reversal" else "Transfer In"}: $reasonPrefix"
                    )
                }
            }
        }
    }

    suspend fun processDueRecurringTransactions() {
        val now = System.currentTimeMillis()
        val recurringList = transactionDao.getRecurringTransactions()
        for (template in recurringList) {
            var nextDue = template.nextRecurringDateMillis ?: continue
            var updatedTemplate = template
            var iterations = 0
            while (nextDue <= now && iterations < 24) {
                // Insert auto-generated occurrence as a one-time transaction
                saveTransaction(
                    title = "${template.title} (Auto)",
                    amount = template.amount,
                    type = template.type,
                    category = template.category,
                    subcategory = template.subcategory,
                    paymentMethod = template.paymentMethod,
                    accountId = template.accountId,
                    toAccountId = template.toAccountId,
                    creditCardId = template.creditCardId,
                    dateMillis = nextDue,
                    notes = template.notes,
                    recurrence = RecurrenceFrequency.NONE
                )
                nextDue = computeNextRecurrenceMillis(nextDue, template.recurrence)
                updatedTemplate = updatedTemplate.copy(nextRecurringDateMillis = nextDue)
                iterations++
            }
            if (iterations > 0) {
                transactionDao.updateTransaction(updatedTemplate)
            }
        }
    }

    private fun computeNextRecurrenceMillis(baseMillis: Long, freq: RecurrenceFrequency): Long {
        val date = DateUtils.toLocalDate(baseMillis)
        val nextDate = when (freq) {
            RecurrenceFrequency.NONE -> date
            RecurrenceFrequency.DAILY -> date.plusDays(1)
            RecurrenceFrequency.WEEKLY -> date.plusWeeks(1)
            RecurrenceFrequency.MONTHLY -> date.plusMonths(1)
            RecurrenceFrequency.YEARLY -> date.plusYears(1)
        }
        return nextDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    // -------------------- LOANS & EMIs --------------------

    suspend fun addLoan(
        name: String,
        lenderName: String,
        principalAmount: BigDecimal,
        annualInterestRate: BigDecimal,
        tenureMonths: Int,
        startDateMillis: Long,
        linkedAccountId: Long?
    ) {
        val cleanPrincipal = principalAmount.setScale(2, RoundingMode.HALF_UP)
        val cleanRate = annualInterestRate.setScale(2, RoundingMode.HALF_UP)
        val emi = CurrencyUtils.calculateMonthlyEmi(cleanPrincipal, cleanRate, tenureMonths)
        val firstEmiDate = DateUtils.toLocalDate(startDateMillis).plusMonths(1)
            .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

        loanDao.insertLoan(
            LoanEntity(
                name = name.trim(),
                lenderName = lenderName.trim(),
                principalAmount = cleanPrincipal,
                annualInterestRate = cleanRate,
                tenureMonths = tenureMonths,
                emiAmount = emi,
                remainingPrincipal = cleanPrincipal,
                totalInterestPaid = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                emisPaidCount = 0,
                startDateMillis = startDateMillis,
                nextEmiDateMillis = firstEmiDate,
                linkedAccountId = linkedAccountId,
                isClosed = false
            )
        )
    }

    suspend fun recordLoanEmiPayment(
        loan: LoanEntity,
        customAmount: BigDecimal? = null,
        paidDateMillis: Long = System.currentTimeMillis(),
        deductFromAccountId: Long? = loan.linkedAccountId,
        notes: String = ""
    ) {
        if (loan.isClosed || loan.remainingPrincipal <= BigDecimal.ZERO) return

        db.withTransaction {
            val monthlyRate = loan.annualInterestRate
                .divide(BigDecimal("1200"), 10, RoundingMode.HALF_UP)
            val interestForMonth = loan.remainingPrincipal
                .multiply(monthlyRate)
                .setScale(2, RoundingMode.HALF_UP)

            val rawPayment = (customAmount ?: loan.emiAmount).setScale(2, RoundingMode.HALF_UP)
            val maxNeeded = (loan.remainingPrincipal + interestForMonth).setScale(2, RoundingMode.HALF_UP)
            val actualPaid = rawPayment.min(maxNeeded)

            val principalComponent = (actualPaid - interestForMonth)
                .max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP)
            val newRemaining = (loan.remainingPrincipal - principalComponent)
                .max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP)
            val newInterestPaid = (loan.totalInterestPaid + interestForMonth)
                .setScale(2, RoundingMode.HALF_UP)
            val nextInstallmentNum = loan.emisPaidCount + 1
            val isNowClosed = newRemaining.compareTo(BigDecimal.ZERO) == 0

            val nextEmiDate = DateUtils.toLocalDate(loan.nextEmiDateMillis).plusMonths(1)
                .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

            loanDao.updateLoan(
                loan.copy(
                    remainingPrincipal = newRemaining,
                    totalInterestPaid = newInterestPaid,
                    emisPaidCount = nextInstallmentNum,
                    nextEmiDateMillis = nextEmiDate,
                    isClosed = isNowClosed
                )
            )

            loanDao.insertLoanPayment(
                LoanPaymentEntity(
                    loanId = loan.id,
                    installmentNumber = nextInstallmentNum,
                    emiPaid = actualPaid,
                    principalComponent = principalComponent,
                    interestComponent = interestForMonth,
                    remainingPrincipalAfter = newRemaining,
                    paidDateMillis = paidDateMillis,
                    notes = notes.trim()
                )
            )

            if (deductFromAccountId != null) {
                transactionDao.insertTransaction(
                    TransactionEntity(
                        title = "${loan.name} - EMI #$nextInstallmentNum",
                        amount = actualPaid,
                        type = TransactionType.EXPENSE,
                        category = "Loans & EMI",
                        subcategory = loan.name,
                        paymentMethod = PaymentMethod.AUTO_DEBIT,
                        accountId = deductFromAccountId,
                        dateMillis = paidDateMillis,
                        notes = "Principal: ${CurrencyUtils.formatInr(principalComponent)}, Interest: ${CurrencyUtils.formatInr(interestForMonth)}"
                    )
                )
                adjustAccountBalance(
                    accountId = deductFromAccountId,
                    delta = actualPaid.negate(),
                    reason = "EMI Paid: ${loan.name} (#$nextInstallmentNum)"
                )
            }
        }
    }

    suspend fun deleteLoan(loan: LoanEntity) {
        loanDao.deleteLoan(loan)
    }

    // -------------------- CREDIT CARDS --------------------

    suspend fun addCreditCard(
        cardName: String,
        bankName: String,
        last4Digits: String,
        creditLimit: BigDecimal,
        outstandingAmount: BigDecimal,
        billingCycleStartDay: Int,
        statementDay: Int,
        paymentDueDay: Int
    ) {
        creditCardDao.insertCreditCard(
            CreditCardEntity(
                cardName = cardName.trim(),
                bankName = bankName.trim(),
                last4Digits = last4Digits.trim(),
                creditLimit = creditLimit.setScale(2, RoundingMode.HALF_UP),
                outstandingAmount = outstandingAmount.setScale(2, RoundingMode.HALF_UP),
                billingCycleStartDay = billingCycleStartDay.coerceIn(1, 31),
                statementDay = statementDay.coerceIn(1, 31),
                paymentDueDay = paymentDueDay.coerceIn(1, 31)
            )
        )
    }

    suspend fun payCreditCardBill(
        card: CreditCardEntity,
        amountPaid: BigDecimal,
        fromAccountId: Long?,
        paidDateMillis: Long = System.currentTimeMillis(),
        notes: String = ""
    ) {
        db.withTransaction {
            val cleanPaid = amountPaid.abs().setScale(2, RoundingMode.HALF_UP)
            val newOutstanding = (card.outstandingAmount - cleanPaid)
                .max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP)

            creditCardDao.updateCreditCard(card.copy(outstandingAmount = newOutstanding))
            creditCardDao.insertCardPayment(
                CreditCardPaymentEntity(
                    creditCardId = card.id,
                    amountPaid = cleanPaid,
                    fromAccountId = fromAccountId,
                    paidDateMillis = paidDateMillis,
                    notes = notes.trim()
                )
            )

            if (fromAccountId != null) {
                transactionDao.insertTransaction(
                    TransactionEntity(
                        title = "${card.cardName} Bill Payment",
                        amount = cleanPaid,
                        type = TransactionType.EXPENSE,
                        category = "Loans & EMI",
                        subcategory = "Credit Card Bill",
                        paymentMethod = PaymentMethod.NET_BANKING,
                        accountId = fromAccountId,
                        dateMillis = paidDateMillis,
                        notes = notes.trim()
                    )
                )
                adjustAccountBalance(
                    accountId = fromAccountId,
                    delta = cleanPaid.negate(),
                    reason = "Credit Card Bill: ${card.cardName}"
                )
            }
        }
    }

    suspend fun deleteCreditCard(card: CreditCardEntity) {
        creditCardDao.deleteCreditCard(card)
    }

    // -------------------- BUDGETS --------------------

    suspend fun saveBudget(
        existingId: Long? = null,
        category: String,
        limitAmount: BigDecimal,
        month: Int,
        year: Int,
        alertThresholdPercent: Int = 80
    ) {
        val budget = BudgetEntity(
            id = existingId ?: 0L,
            category = category,
            limitAmount = limitAmount.setScale(2, RoundingMode.HALF_UP),
            month = month,
            year = year,
            alertThresholdPercent = alertThresholdPercent.coerceIn(10, 100)
        )
        budgetDao.insertBudget(budget)
    }

    suspend fun deleteBudget(budget: BudgetEntity) {
        budgetDao.deleteBudget(budget)
    }

    // ----------
