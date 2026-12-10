package com.moneytrack.data.repository

import androidx.room.withTransaction
import com.moneytrack.core.util.CurrencyUtils
import com.moneytrack.core.util.DateUtils
import com.moneytrack.data.backup.BackupAndExportManager
import com.moneytrack.data.local.AccountBalanceHistoryEntity
import com.moneytrack.data.local.AccountEntity
import com.moneytrack.data.local.AccountType
import com.moneytrack.data.local.BudgetEntity
import com.moneytrack.data.local.CategoryEntity
import com.moneytrack.data.local.CreditCardEntity
import com.moneytrack.data.local.CreditCardPaymentEntity
import com.moneytrack.data.local.LoanEntity
import com.moneytrack.data.local.LoanPaymentEntity
import com.moneytrack.data.local.MoneyTrackDatabase
import com.moneytrack.data.local.PaymentMethod
import com.moneytrack.data.local.RecurrenceFrequency
import com.moneytrack.data.local.TransactionEntity
import com.moneytrack.data.local.TransactionType
import com.moneytrack.domain.model.CategoryDefaults
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal
import java.math.RoundingMode

class MoneyTrackRepository(private val database: MoneyTrackDatabase) {

    private val accountDao = database.accountDao()
    private val transactionDao = database.transactionDao()
    private val categoryDao = database.categoryDao()
    private val loanDao = database.loanDao()
    private val creditCardDao = database.creditCardDao()
    private val budgetDao = database.budgetDao()
    private val backupManager = BackupAndExportManager(database)

    val allAccounts: Flow<List<AccountEntity>> = accountDao.observeAllAccounts()
    val allTransactions: Flow<List<TransactionEntity>> = transactionDao.observeAllTransactions()
    val allCategories: Flow<List<CategoryEntity>> = categoryDao.observeAllCategories()
    val allLoans: Flow<List<LoanEntity>> = loanDao.observeAllLoans()
    val allCreditCards: Flow<List<CreditCardEntity>> = creditCardDao.observeAllCreditCards()

    fun observeAccountHistory(accountId: Long): Flow<List<AccountBalanceHistoryEntity>> =
        accountDao.observeAccountHistory(accountId)

    fun observeLoanPayments(loanId: Long): Flow<List<LoanPaymentEntity>> =
        loanDao.observeLoanPayments(loanId)

    fun observeCardPayments(cardId: Long): Flow<List<CreditCardPaymentEntity>> =
        creditCardDao.observeCardPayments(cardId)

    fun observeBudgetsForMonth(month: Int, year: Int): Flow<List<BudgetEntity>> =
        budgetDao.observeBudgetsForMonth(month, year)

    /**
     * One-time idempotent cleanup normalizing legacy lowercase "loans" or "EMI & Loans"
     * entries into "Loans & EMI" with an appropriate subcategory.
     */
    suspend fun migrateLegacyLoansCategory() {
        val all = transactionDao.getAllTransactionsOnce()
        database.withTransaction {
            for (tx in all) {
                val isLegacyLoan = tx.category.equals("loans", ignoreCase = true) ||
                    tx.category.equals("loan", ignoreCase = true) ||
                    tx.category.equals("EMI & Loans", ignoreCase = true)
                if (isLegacyLoan) {
                    val resolvedSub = when {
                        tx.subcategory.isNotBlank() && !tx.subcategory.equals("Loan EMI", ignoreCase = true) -> tx.subcategory
                        tx.title.contains("LED", ignoreCase = true) ||
                            tx.title.contains("Appliance", ignoreCase = true) ||
                            tx.title.contains("TV", ignoreCase = true) ||
                            tx.title.contains("Fridge", ignoreCase = true) -> "Appliance EMI"
                        tx.title.contains("Car", ignoreCase = true) ||
                            tx.title.contains("Bike", ignoreCase = true) -> "Car / Bike EMI"
                        tx.title.contains("Home", ignoreCase = true) -> "Home Loan EMI"
                        else -> "Personal Loan EMI"
                    }
                    transactionDao.updateTransaction(
                        tx.copy(
                            category = "Loans & EMI",
                            subcategory = resolvedSub
                        )
                    )
                }
            }
        }
    }

    suspend fun addAccount(name: String, type: AccountType, openingBalance: BigDecimal, last4: String = "") {
        database.withTransaction {
            val id = accountDao.insertAccount(
                AccountEntity(
                    name = name.trim(),
                    type = type,
                    openingBalance = openingBalance,
                    currentBalance = openingBalance,
                    accountNumberLast4 = last4.trim()
                )
            )
            accountDao.insertAccountHistory(
                AccountBalanceHistoryEntity(
                    accountId = id,
                    balanceAfter = openingBalance,
                    changeAmount = openingBalance,
                    reason = "Opening Balance"
                )
            )
        }
    }

    suspend fun updateAccount(
        account: AccountEntity,
        name: String,
        type: AccountType,
        newCurrentBalance: BigDecimal,
        last4: String
    ) {
        val scaledBalance = newCurrentBalance.setScale(2, RoundingMode.HALF_UP)
        val delta = (scaledBalance - account.currentBalance).setScale(2, RoundingMode.HALF_UP)
        database.withTransaction {
            accountDao.updateAccount(
                account.copy(
                    name = name.trim(),
                    type = type,
                    currentBalance = scaledBalance,
                    accountNumberLast4 = last4.trim()
                )
            )
            if (delta.compareTo(BigDecimal.ZERO) != 0) {
                accountDao.insertAccountHistory(
                    AccountBalanceHistoryEntity(
                        accountId = account.id,
                        balanceAfter = scaledBalance,
                        changeAmount = delta,
                        reason = "Manual Balance Edit"
                    )
                )
            }
        }
    }

    suspend fun deleteAccount(account: AccountEntity) = accountDao.deleteAccount(account)

    private suspend fun adjustAccountBalance(accountId: Long, delta: BigDecimal, reason: String) {
        val account = accountDao.getAccountById(accountId) ?: return
        val newBalance = (account.currentBalance + delta).setScale(2, RoundingMode.HALF_UP)
        accountDao.updateAccount(account.copy(currentBalance = newBalance))
        accountDao.insertAccountHistory(
            AccountBalanceHistoryEntity(
                accountId = accountId,
                balanceAfter = newBalance,
                changeAmount = delta,
                reason = reason
            )
        )
    }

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
        database.withTransaction {
            val old = if (existingId != null) transactionDao.getTransactionById(existingId) else null
            if (old != null) {
                revertTransactionFinancialEffect(old)
            }
            val entity = TransactionEntity(
                id = existingId ?: 0L,
                title = title.trim(),
                amount = amount.setScale(2, RoundingMode.HALF_UP),
                type = type,
                category = CategoryDefaults.normalizeCategoryName(category),
                subcategory = subcategory.trim(),
                paymentMethod = paymentMethod,
                accountId = accountId,
                toAccountId = if (type == TransactionType.TRANSFER) toAccountId else null,
                creditCardId = if (paymentMethod == PaymentMethod.CREDIT_CARD) creditCardId else null,
                isCardBillSettlement = old?.isCardBillSettlement ?: false,
                dateMillis = dateMillis,
                notes = notes.trim(),
                recurrence = recurrence,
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
                        id = 0L,
                        dateMillis = nextDate,
                        recurrence = RecurrenceFrequency.NONE,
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

    suspend fun addCustomCategory(name: String, isIncome: Boolean, subcategories: List<String>) {
        if (name.isBlank()) return
        categoryDao.insertCategory(
            CategoryEntity(
                name = CategoryDefaults.normalizeCategoryName(name),
                isIncome = isIncome,
                subcategoriesCsv = subcategories.filter { it.isNotBlank() }.joinToString(",") { it.trim() },
                isCustom = true
            )
        )
    }

    suspend fun deleteCategory(category: CategoryEntity) = categoryDao.deleteCategory(category)

    suspend fun addLoan(
        name: String,
        lenderName: String,
        principalAmount: BigDecimal,
        annualInterestRate: BigDecimal,
        tenureMonths: Int,
        startDateMillis: Long,
        linkedAccountId: Long?,
        alreadyPaidEmis: Int = 0
    ) {
        val emi = CurrencyUtils.calculateMonthlyEmi(principalAmount, annualInterestRate, tenureMonths)
        val paidCount = alreadyPaidEmis.coerceIn(0, tenureMonths)
        var remPrincipal = principalAmount.setScale(2, RoundingMode.HALF_UP)
        var interestAccum = BigDecimal.ZERO
        val monthlyRate = annualInterestRate.divide(BigDecimal("1200"), 10, RoundingMode.HALF_UP)

        for (i in 1..paidCount) {
            if (remPrincipal <= BigDecimal.ZERO) break
            val interestPart = remPrincipal.multiply(monthlyRate).setScale(2, RoundingMode.HALF_UP)
            val principalPart = (emi - interestPart).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
            remPrincipal = (remPrincipal - principalPart).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
            interestAccum = (interestAccum + interestPart).setScale(2, RoundingMode.HALF_UP)
        }

        val isClosed = remPrincipal <= BigDecimal("0.01") || paidCount >= tenureMonths
        val nextEmiDate = DateUtils.toEpochMillis(
            DateUtils.toLocalDate(startDateMillis).plusMonths((paidCount + 1).toLong())
        )

        database.withTransaction {
            val loanId = loanDao.insertLoan(
                LoanEntity(
                    name = name.trim(),
                    lenderName = lenderName.trim(),
                    principalAmount = principalAmount.setScale(2, RoundingMode.HALF_UP),
                    remainingPrincipal = if (isClosed) BigDecimal.ZERO else remPrincipal,
                    annualInterestRate = annualInterestRate.setScale(2, RoundingMode.HALF_UP),
                    tenureMonths = tenureMonths,
                    emiAmount = emi,
                    totalInterestPaid = interestAccum,
                    emisPaidCount = paidCount,
                    startDateMillis = startDateMillis,
                    nextEmiDateMillis = nextEmiDate,
                    linkedAccountId = linkedAccountId,
                    isClosed = isClosed
                )
            )
            if (paidCount > 0) {
                loanDao.insertLoanPayment(
                    LoanPaymentEntity(
                        loanId = loanId,
                        installmentNumber = paidCount,
                        emiPaid = emi.multiply(BigDecimal(paidCount)).setScale(2, RoundingMode.HALF_UP),
                        principalComponent = (principalAmount - remPrincipal).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP),
                        interestComponent = interestAccum,
                        remainingPrincipalAfter = if (isClosed) BigDecimal.ZERO else remPrincipal,
                        paidDateMillis = startDateMillis,
                        notes = "Pre-existing $paidCount EMIs already paid"
                    )
                )
            }
        }
    }

    /**
     * Updates an existing Loan / EMI in place without forcing the user to delete and re-enter it.
     */
    suspend fun updateLoan(
        loan: LoanEntity,
        name: String,
        lenderName: String,
        principalAmount: BigDecimal,
        annualInterestRate: BigDecimal,
        tenureMonths: Int,
        emisPaidCount: Int,
        startDateMillis: Long,
        nextEmiDateMillis: Long,
        linkedAccountId: Long?
    ) {
        val safeTenure = tenureMonths.coerceAtLeast(1)
        val safePaid = emisPaidCount.coerceIn(0, safeTenure)
        val emi = CurrencyUtils.calculateMonthlyEmi(principalAmount, annualInterestRate, safeTenure)
        var remPrincipal = principalAmount.setScale(2, RoundingMode.HALF_UP)
        var interestAccum = BigDecimal.ZERO
        val monthlyRate = annualInterestRate.divide(BigDecimal("1200"), 10, RoundingMode.HALF_UP)

        for (i in 1..safePaid) {
            if (remPrincipal <= BigDecimal.ZERO) break
            val interestPart = remPrincipal.multiply(monthlyRate).setScale(2, RoundingMode.HALF_UP)
            val principalPart = (emi - interestPart).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
            remPrincipal = (remPrincipal - principalPart).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
            interestAccum = (interestAccum + interestPart).setScale(2, RoundingMode.HALF_UP)
        }

        val isClosed = remPrincipal <= BigDecimal("0.01") || safePaid >= safeTenure

        loanDao.updateLoan(
            loan.copy(
                name = name.trim(),
                lenderName = lenderName.trim(),
                principalAmount = principalAmount.setScale(2, RoundingMode.HALF_UP),
                remainingPrincipal = if (isClosed) BigDecimal.ZERO else remPrincipal,
                annualInterestRate = annualInterestRate.setScale(2, RoundingMode.HALF_UP),
                tenureMonths = safeTenure,
                emiAmount = emi,
                totalInterestPaid = interestAccum,
                emisPaidCount = safePaid,
                startDateMillis = startDateMillis,
                nextEmiDateMillis = nextEmiDateMillis,
                linkedAccountId = linkedAccountId,
                isClosed = isClosed
            )
        )
    }

    suspend fun payLoanEmi(
        loan: LoanEntity,
        customPaymentAmount: BigDecimal? = null,
        accountId: Long? = loan.linkedAccountId,
        notes: String = ""
    ) {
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
                    emisPaidCount = newInst,
                    nextEmiDateMillis = nextDate,
                    isClosed = closed
                )
            )
            loanDao.insertLoanPayment(
                LoanPaymentEntity(
                    loanId = loan.id,
                    installmentNumber = newInst,
                    emiPaid = actualPay,
                    principalComponent = principalPart,
                    interestComponent = interest,
                    remainingPrincipalAfter = if (closed) BigDecimal.ZERO else newRemaining,
                    paidDateMillis = DateUtils.todayMillis(),
                    notes = notes.trim()
                )
            )
            if (accountId != null) {
                val sub = when {
                    loan.name.contains("LED", ignoreCase = true) ||
                        loan.name.contains("Appliance", ignoreCase = true) -> "Appliance EMI"
                    loan.name.contains("Car", ignoreCase = true) ||
                        loan.name.contains("Bike", ignoreCase = true) -> "Car / Bike EMI"
                    loan.name.contains("Home", ignoreCase = true) -> "Home Loan EMI"
                    else -> "Personal Loan EMI"
                }
                transactionDao.insertTransaction(
                    TransactionEntity(
                        title = "EMI #$newInst: ${loan.name}",
                        amount = actualPay,
                        type = TransactionType.EXPENSE,
                        category = "Loans & EMI",
                        subcategory = sub,
                        paymentMethod = PaymentMethod.NET_BANKING,
                        accountId = accountId,
                        dateMillis = System.currentTimeMillis(),
                        notes = "P: ${CurrencyUtils.formatInr(principalPart)} | I: ${CurrencyUtils.formatInr(interest)}"
                    )
                )
                adjustAccountBalance(accountId, actualPay.negate(), "Loan EMI: ${loan.name}")
            }
        }
    }

    suspend fun deleteLoan(loan: LoanEntity) = loanDao.deleteLoan(loan)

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

    suspend fun updateCreditCard(
        card: CreditCardEntity,
        cardName: String,
        bankName: String,
        last4Digits: String,
        creditLimit: BigDecimal,
        outstandingAmount: BigDecimal,
        billingCycleStartDay: Int,
        statementDay: Int,
        paymentDueDay: Int
    ) {
        creditCardDao.updateCreditCard(
            card.copy(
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

    suspend fun payCreditCardBill(card: CreditCardEntity, amount: BigDecimal, fromAccountId: Long?, notes: String = "") {
        database.withTransaction {
            val newOut = (card.outstandingAmount - amount).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
            creditCardDao.updateCreditCard(card.copy(outstandingAmount = newOut))
            creditCardDao.insertCardPayment(
                CreditCardPaymentEntity(
                    creditCardId = card.id,
                    amountPaid = amount.setScale(2, RoundingMode.HALF_UP),
                    paidDateMillis = System.currentTimeMillis(),
                    fromAccountId = fromAccountId,
                    notes = notes.trim()
                )
            )
            if (fromAccountId != null) {
                transactionDao.insertTransaction(
                    TransactionEntity(
                        title = "CC Bill Settlement: ${card.cardName}",
                        amount = amount.setScale(2, RoundingMode.HALF_UP),
                        type = TransactionType.TRANSFER,
                        category = "Loans & EMI",
                        subcategory = "Credit Card Bill",
                        paymentMethod = PaymentMethod.NET_BANKING,
                        accountId = fromAccountId,
                        creditCardId = card.id,
                        isCardBillSettlement = true,
                        dateMillis = System.currentTimeMillis(),
                        notes = notes.ifBlank { "Card bill paid (excluded from double expense)" }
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
                category = category,
                limitAmount = limitAmount.setScale(2, RoundingMode.HALF_UP),
                month = month,
                year = year,
                alertThresholdPercent = alertThresholdPercent.coerceIn(10, 100)
            )
        )
    }

    suspend fun deleteBudget(budget: BudgetEntity) = budgetDao.deleteBudget(budget)

    suspend fun generateTransactionsCsv(): String = backupManager.exportTransactionsToCsv()

    suspend fun generateFullBackupJson(): String = backupManager.exportFullBackupJson()

    suspend fun restoreFullBackupJson(json: String): Result<String> = backupManager.importFullBackupJson(json)
}
