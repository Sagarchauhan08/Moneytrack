package com.moneytrack.data.backup

import com.moneytrack.core.util.DateUtils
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode

class BackupAndExportManager(private val db: MoneyTrackDatabase) {

    suspend fun exportTransactionsToCsv(): String = withContext(Dispatchers.IO) {
        val accounts = db.accountDao().getAllAccountsOnce().associateBy { it.id }
        val transactions = db.transactionDao().getAllTransactionsOnce()

        val sb = StringBuilder()
        sb.appendLine("ID,Date,Title,Type,Category,Subcategory,Amount (INR),Payment Method,Account,To Account,Recurrence,Notes")

        for (tx in transactions) {
            val dateStr = DateUtils.formatDate(tx.dateMillis)
            val accountName = accounts[tx.accountId]?.name ?: "Unknown"
            val toAccountName = tx.toAccountId?.let { accounts[it]?.name ?: "" } ?: ""
            val row = listOf(
                tx.id.toString(),
                escapeCsv(dateStr),
                escapeCsv(tx.title),
                tx.type.name,
                escapeCsv(tx.category),
                escapeCsv(tx.subcategory),
                tx.amount.setScale(2, RoundingMode.HALF_UP).toPlainString(),
                tx.paymentMethod.label,
                escapeCsv(accountName),
                escapeCsv(toAccountName),
                tx.recurrence.label,
                escapeCsv(tx.notes)
            ).joinToString(",")
            sb.appendLine(row)
        }
        sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val cleaned = value.replace("\"", "\"\"")
        return "\"$cleaned\""
    }

    suspend fun exportFullBackupJson(): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("app", "MoneyTrack")
        root.put("schemaVersion", 1)
        root.put("exportedAtMillis", System.currentTimeMillis())

        // Accounts
        val accountsArr = JSONArray()
        db.accountDao().getAllAccountsOnce().forEach { a ->
            accountsArr.put(JSONObject().apply {
                put("id", a.id)
                put("name", a.name)
                put("type", a.type.name)
                put("openingBalance", a.openingBalance.toPlainString())
                put("currentBalance", a.currentBalance.toPlainString())
                put("accountNumberLast4", a.accountNumberLast4)
                put("createdAt", a.createdAt)
            })
        }
        root.put("accounts", accountsArr)

        // Account History
        val historyArr = JSONArray()
        db.accountDao().getAllBalanceHistoryOnce().forEach { h ->
            historyArr.put(JSONObject().apply {
                put("id", h.id)
                put("accountId", h.accountId)
                put("balanceAfter", h.balanceAfter.toPlainString())
                put("changeAmount", h.changeAmount.toPlainString())
                put("reason", h.reason)
                put("recordedAt", h.recordedAt)
            })
        }
        root.put("accountHistory", historyArr)

        // Transactions
        val txArr = JSONArray()
        db.transactionDao().getAllTransactionsOnce().forEach { t ->
            txArr.put(JSONObject().apply {
                put("id", t.id)
                put("title", t.title)
                put("amount", t.amount.toPlainString())
                put("type", t.type.name)
                put("category", t.category)
                put("subcategory", t.subcategory)
                put("paymentMethod", t.paymentMethod.name)
                put("accountId", t.accountId)
                put("toAccountId", t.toAccountId ?: JSONObject.NULL)
                put("creditCardId", t.creditCardId ?: JSONObject.NULL)
                put("dateMillis", t.dateMillis)
                put("notes", t.notes)
                put("recurrence", t.recurrence.name)
                put("nextRecurringDateMillis", t.nextRecurringDateMillis ?: JSONObject.NULL)
                put("createdAt", t.createdAt)
            })
        }
        root.put("transactions", txArr)

        // Loans
        val loansArr = JSONArray()
        db.loanDao().getAllLoansOnce().forEach { l ->
            loansArr.put(JSONObject().apply {
                put("id", l.id)
                put("name", l.name)
                put("lenderName", l.lenderName)
                put("principalAmount", l.principalAmount.toPlainString())
                put("annualInterestRate", l.annualInterestRate.toPlainString())
                put("tenureMonths", l.tenureMonths)
                put("emiAmount", l.emiAmount.toPlainString())
                put("remainingPrincipal", l.remainingPrincipal.toPlainString())
                put("totalInterestPaid", l.totalInterestPaid.toPlainString())
                put("emisPaidCount", l.emisPaidCount)
                put("startDateMillis", l.startDateMillis)
                put("nextEmiDateMillis", l.nextEmiDateMillis)
                put("linkedAccountId", l.linkedAccountId ?: JSONObject.NULL)
                put("isClosed", l.isClosed)
            })
        }
        root.put("loans", loansArr)

        // Loan Payments
        val loanPayArr = JSONArray()
        db.loanDao().getAllLoanPaymentsOnce().forEach { p ->
            loanPayArr.put(JSONObject().apply {
                put("id", p.id)
                put("loanId", p.loanId)
                put("installmentNumber", p.installmentNumber)
                put("emiPaid", p.emiPaid.toPlainString())
                put("principalComponent", p.principalComponent.toPlainString())
                put("interestComponent", p.interestComponent.toPlainString())
                put("remainingPrincipalAfter", p.remainingPrincipalAfter.toPlainString())
                put("paidDateMillis", p.paidDateMillis)
                put("notes", p.notes)
            })
        }
        root.put("loanPayments", loanPayArr)

        // Credit Cards
        val cardsArr = JSONArray()
        db.creditCardDao().getAllCreditCardsOnce().forEach { c ->
            cardsArr.put(JSONObject().apply {
                put("id", c.id)
                put("cardName", c.cardName)
                put("bankName", c.bankName)
                put("last4Digits", c.last4Digits)
                put("creditLimit", c.creditLimit.toPlainString())
                put("outstandingAmount", c.outstandingAmount.toPlainString())
                put("billingCycleStartDay", c.billingCycleStartDay)
                put("statementDay", c.statementDay)
                put("paymentDueDay", c.paymentDueDay)
                put("createdAt", c.createdAt)
            })
        }
        root.put("creditCards", cardsArr)

        // Credit Card Payments
        val cardPayArr = JSONArray()
        db.creditCardDao().getAllCardPaymentsOnce().forEach { cp ->
            cardPayArr.put(JSONObject().apply {
                put("id", cp.id)
                put("creditCardId", cp.creditCardId)
                put("amountPaid", cp.amountPaid.toPlainString())
                put("fromAccountId", cp.fromAccountId ?: JSONObject.NULL)
                put("paidDateMillis", cp.paidDateMillis)
                put("notes", cp.notes)
            })
        }
        root.put("creditCardPayments", cardPayArr)

        // Budgets
        val budgetsArr = JSONArray()
        db.budgetDao().getAllBudgetsOnce().forEach { b ->
            budgetsArr.put(JSONObject().apply {
                put("id", b.id)
                put("category", b.category)
                put("limitAmount", b.limitAmount.toPlainString())
                put("month", b.month)
                put("year", b.year)
                put("alertThresholdPercent", b.alertThresholdPercent)
            })
        }
        root.put("budgets", budgetsArr)

        // Savings Goals
        val goalsArr = JSONArray()
        db.savingsAndInvestmentDao().getAllSavingsGoalsOnce().forEach { g ->
            goalsArr.put(JSONObject().apply {
                put("id", g.id)
                put("name", g.name)
                put("targetAmount", g.targetAmount.toPlainString())
                put("savedAmount", g.savedAmount.toPlainString())
                put("targetDateMillis", g.targetDateMillis ?: JSONObject.NULL)
                put("notes", g.notes)
            })
        }
        root.put("savingsGoals", goalsArr)

        // Investments
        val invArr = JSONArray()
        db.savingsAndInvestmentDao().getAllInvestmentsOnce().forEach { i ->
            invArr.put(JSONObject().apply {
                put("id", i.id)
                put("name", i.name)
                put("type", i.type.name)
                put("investedAmount", i.investedAmount.toPlainString())
                put("currentValue", i.currentValue.toPlainString())
                put("sipAmount", i.sipAmount.toPlainString())
                put("sipDayOfMonth", i.sipDayOfMonth ?: JSONObject.NULL)
                put("units", i.units)
                put("lastUpdatedMillis", i.lastUpdatedMillis)
                put("notes", i.notes)
            })
        }
        root.put("investments", invArr)

        root.toString(2)
    }

    suspend fun importFullBackupJson(jsonString: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(jsonString)
            require(root.optString("app") == "MoneyTrack") {
                "Invalid backup file: Not a MoneyTrack backup."
            }

            // Clear existing records before restoring
            db.accountDao().deleteAllAccounts()
            db.accountDao().deleteAllBalanceHistory()
            db.transactionDao().deleteAllTransactions()
            db.loanDao().deleteAllLoans()
            db.loanDao().deleteAllLoanPayments()
            db.creditCardDao().deleteAllCreditCards()
            db.creditCardDao().deleteAllCardPayments()
            db.budgetDao().deleteAllBudgets()
            db.savingsAndInvestmentDao().deleteAllSavingsGoals()
            db.savingsAndInvestmentDao().deleteAllInvestments()

            // Restore Accounts
            val accountsArr = root.optJSONArray("accounts") ?: JSONArray()
            for (idx in 0 until accountsArr.length()) {
                val o = accountsArr.getJSONObject(idx)
                db.accountDao().insertAccount(
                    AccountEntity(
                        id = o.getLong("id"),
                        name = o.getString("name"),
                        type = AccountType.valueOf(o.getString("type")),
                        openingBalance = BigDecimal(o.getString("openingBalance")),
                        currentBalance = BigDecimal(o.getString("currentBalance")),
                        accountNumberLast4 = o.optString("accountNumberLast4", ""),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            // Restore Account History
            val historyArr = root.optJSONArray("accountHistory") ?: JSONArray()
            for (idx in 0 until historyArr.length()) {
                val o = historyArr.getJSONObject(idx)
                db.accountDao().insertBalanceHistory(
                    AccountBalanceHistoryEntity(
                        id = o.getLong("id"),
                        accountId = o.getLong("accountId"),
                        balanceAfter = BigDecimal(o.getString("balanceAfter")),
                        changeAmount = BigDecimal(o.getString("changeAmount")),
                        reason = o.getString("reason"),
                        recordedAt = o.optLong("recordedAt", System.currentTimeMillis())
                    )
                )
            }

            // Restore Transactions
            val txArr = root.optJSONArray("transactions") ?: JSONArray()
            for (idx in 0 until txArr.length()) {
                val o = txArr.getJSONObject(idx)
                db.transactionDao().insertTransaction(
                    TransactionEntity(
                        id = o.getLong("id"),
                        title = o.getString("title"),
                        amount = BigDecimal(o.getString("amount")),
                        type = TransactionType.valueOf(o.getString("type")),
                        category = o.getString("category"),
                        subcategory = o.optString("subcategory", ""),
                        paymentMethod = PaymentMethod.valueOf(o.getString("paymentMethod")),
                        accountId = o.getLong("accountId"),
                        toAccountId = if (o.isNull("toAccountId")) null else o.getLong("toAccountId"),
                        creditCardId = if (o.isNull("creditCardId")) null else o.getLong("creditCardId"),
                        dateMillis = o.getLong("dateMillis"),
                        notes = o.optString("notes", ""),
                        recurrence = RecurrenceFrequency.valueOf(o.optString("recurrence", "NONE")),
                        nextRecurringDateMillis = if (o.isNull("nextRecurringDateMillis")) null else o.getLong("nextRecurringDateMillis"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            // Restore Loans
            val loansArr = root.optJSONArray("loans") ?: JSONArray()
            for (idx in 0 until loansArr.length()) {
                val o = loansArr.getJSONObject(idx)
                db.loanDao().insertLoan(
                    LoanEntity(
                        id = o.getLong("id"),
                        name = o.getString("name"),
                        lenderName = o.getString("lenderName"),
                        principalAmount = BigDecimal(o.getString("principalAmount")),
                        annualInterestRate = BigDecimal(o.getString("annualInterestRate")),
                        tenureMonths = o.getInt("tenureMonths"),
                        emiAmount = BigDecimal(o.getString("emiAmount")),
                        remainingPrincipal = BigDecimal(o.getString("remainingPrincipal")),
                        totalInterestPaid = BigDecimal(o.getString("totalInterestPaid")),
                        emisPaidCount = o.getInt("emisPaidCount"),
                        startDateMillis = o.getLong("startDateMillis"),
                        nextEmiDateMillis = o.getLong("nextEmiDateMillis"),
                        linkedAccountId = if (o.isNull("linkedAccountId")) null else o.getLong("linkedAccountId"),
                        isClosed = o.optBoolean("isClosed", false)
                    )
                )
            }

            // Restore Loan Payments
            val loanPayArr = root.optJSONArray("loanPayments") ?: JSONArray()
            for (idx in 0 until loanPayArr.length()) {
                val o = loanPayArr.getJSONObject(idx)
                db.loanDao().insertLoanPayment(
                    LoanPaymentEntity(
                        id = o.getLong("id"),
                        loanId = o.getLong("loanId"),
                        installmentNumber = o.getInt("installmentNumber"),
                        emiPaid = BigDecimal(o.getString("emiPaid")),
                        principalComponent = BigDecimal(o.getString("principalComponent")),
                        interestComponent = BigDecimal(o.getString("interestComponent")),
                        remainingPrincipalAfter = BigDecimal(o.getString("remainingPrincipalAfter")),
                        paidDateMillis = o.getLong("paidDateMillis"),
                        notes = o.optString("notes", "")
                    )
                )
            }

            // Restore Credit Cards
            val cardsArr = root.optJSONArray("creditCards") ?: JSONArray()
            for (idx in 0 until cardsArr.length()) {
                val o = cardsArr.getJSONObject(idx)
                db.creditCardDao().insertCreditCard(
                    CreditCardEntity(
                        id = o.getLong("id"),
                        cardName = o.getString("cardName"),
                        bankName = o.getString("bankName"),
                        last4Digits = o.optString("last4Digits", ""),
                        creditLimit = BigDecimal(o.getString("creditLimit")),
                        outstandingAmount = BigDecimal(o.getString("outstandingAmount")),
                        billingCycleStartDay = o.getInt("billingCycleStartDay"),
                        statementDay = o.getInt("statementDay"),
                        paymentDueDay = o.getInt("paymentDueDay"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            // Restore Credit Card Payments
            val cardPayArr = root.optJSONArray("creditCardPayments") ?: JSONArray()
            for (idx in 0 until cardPayArr.length()) {
                val o = cardPayArr.getJSONObject(idx)
                db.creditCardDao().insertCardPayment(
                    CreditCardPaymentEntity(
                        id = o.getLong("id"),
                        creditCardId = o.getLong("creditCardId"),
                        amountPaid = BigDecimal(o.getString("amountPaid")),
                        fromAccountId = if (o.isNull("fromAccountId")) null else o.getLong("fromAccountId"),
                        paidDateMillis = o.getLong("paidDateMillis"),
                        notes = o.optString("notes", "")
                    )
                )
            }

            // Restore Budgets
            val budgetsArr = root.optJSONArray("budgets") ?: JSONArray()
            for (idx in 0 until budgetsArr.length()) {
                val o = budgetsArr.getJSONObject(idx)
                db.budgetDao().insertBudget(
                    BudgetEntity(
                        id = o.getLong("id"),
                        category = o.getString("category"),
                        limitAmount = BigDecimal(o.getString("limitAmount")),
                        month = o.getInt("month"),
                        year = o.getInt("year"),
                        alertThresholdPercent = o.optInt("alertThresholdPercent", 80)
                    )
                )
            }

            // Restore Savings Goals
            val goalsArr = root.optJSONArray("savingsGoals") ?: JSONArray()
            for (idx in 0 until goalsArr.length()) {
                val o = goalsArr.getJSONObject(idx)
                db.savingsAndInvestmentDao().insertSavingsGoal(
                    SavingsGoalEntity(
                        id = o.getLong("id"),
                        name = o.getString("name"),
                        targetAmount = BigDecimal(o.getString("targetAmount")),
                        savedAmount = BigDecimal(o.getString("savedAmount")),
                        targetDateMillis = if (o.isNull("targetDateMillis")) null else o.getLong("targetDateMillis"),
                        notes = o.optString("notes", "")
                    )
                )
            }

            // Restore Investments
      
