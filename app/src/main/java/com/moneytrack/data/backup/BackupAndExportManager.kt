package com.moneytrack.data.backup

import com.moneytrack.core.util.DateUtils
import com.moneytrack.data.local.AccountEntity
import com.moneytrack.data.local.AccountType
import com.moneytrack.data.local.BudgetEntity
import com.moneytrack.data.local.CreditCardEntity
import com.moneytrack.data.local.InvestmentEntity
import com.moneytrack.data.local.InvestmentType
import com.moneytrack.data.local.LoanEntity
import com.moneytrack.data.local.MoneyTrackDatabase
import com.moneytrack.data.local.PaymentMethod
import com.moneytrack.data.local.RecurrenceFrequency
import com.moneytrack.data.local.SavingsGoalEntity
import com.moneytrack.data.local.TransactionEntity
import com.moneytrack.data.local.TransactionType
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal

class BackupAndExportManager(private val database: MoneyTrackDatabase) {

    suspend fun exportTransactionsToCsv(): String {
        val accountsMap = database.accountDao().getAllAccountsOnce().associateBy { it.id }
        val transactions = database.transactionDao().getAllTransactionsOnce()

        val sb = StringBuilder()
        sb.appendLine("ID,Date,Title,Type,Category,Subcategory,Amount_INR,Payment_Method,Account,To_Account,Recurrence,Notes")

        for (tx in transactions) {
            val dateStr = DateUtils.formatDate(tx.dateMillis)
            val fromAccount = accountsMap[tx.accountId]?.name ?: "Account #${tx.accountId}"
            val toAccount = tx.toAccountId?.let { accountsMap[it]?.name ?: "Account #$it" } ?: ""

            val row = listOf(
                tx.id.toString(),
                escapeCsv(dateStr),
                escapeCsv(tx.title),
                escapeCsv(tx.type.name),
                escapeCsv(tx.category),
                escapeCsv(tx.subcategory),
                tx.amount.toPlainString(),
                escapeCsv(tx.paymentMethod.label),
                escapeCsv(fromAccount),
                escapeCsv(toAccount),
                escapeCsv(tx.recurrence.name),
                escapeCsv(tx.notes)
            ).joinToString(",")

            sb.appendLine(row)
        }
        return sb.toString()
    }

    suspend fun exportFullBackupJson(): String {
        val root = JSONObject()
        root.put("app", "MoneyTrack")
        root.put("version", 1)
        root.put("exportedAtMillis", System.currentTimeMillis())

        val accountsArray = JSONArray()
        database.accountDao().getAllAccountsOnce().forEach { acc ->
            accountsArray.put(JSONObject().apply {
                put("id", acc.id)
                put("name", acc.name)
                put("type", acc.type.name)
                put("openingBalance", acc.openingBalance.toPlainString())
                put("currentBalance", acc.currentBalance.toPlainString())
                put("accountNumberLast4", acc.accountNumberLast4)
                put("createdAt", acc.createdAt)
            })
        }
        root.put("accounts", accountsArray)

        val txArray = JSONArray()
        database.transactionDao().getAllTransactionsOnce().forEach { tx ->
            txArray.put(JSONObject().apply {
                put("id", tx.id)
                put("title", tx.title)
                put("amount", tx.amount.toPlainString())
                put("type", tx.type.name)
                put("category", tx.category)
                put("subcategory", tx.subcategory)
                put("paymentMethod", tx.paymentMethod.name)
                put("accountId", tx.accountId)
                put("toAccountId", tx.toAccountId ?: JSONObject.NULL)
                put("creditCardId", tx.creditCardId ?: JSONObject.NULL)
                put("dateMillis", tx.dateMillis)
                put("notes", tx.notes)
                put("recurrence", tx.recurrence.name)
                put("nextRecurringDateMillis", tx.nextRecurringDateMillis ?: JSONObject.NULL)
            })
        }
        root.put("transactions", txArray)

        val loansArray = JSONArray()
        database.loanDao().getAllLoansOnce().forEach { loan ->
            loansArray.put(JSONObject().apply {
                put("id", loan.id)
                put("name", loan.name)
                put("lenderName", loan.lenderName)
                put("principalAmount", loan.principalAmount.toPlainString())
                put("remainingPrincipal", loan.remainingPrincipal.toPlainString())
                put("annualInterestRate", loan.annualInterestRate.toPlainString())
                put("tenureMonths", loan.tenureMonths)
                put("emiAmount", loan.emiAmount.toPlainString())
                put("totalInterestPaid", loan.totalInterestPaid.toPlainString())
                put("emisPaidCount", loan.emisPaidCount)
                put("startDateMillis", loan.startDateMillis)
                put("nextEmiDateMillis", loan.nextEmiDateMillis)
                put("linkedAccountId", loan.linkedAccountId ?: JSONObject.NULL)
                put("isClosed", loan.isClosed)
            })
        }
        root.put("loans", loansArray)

        val cardsArray = JSONArray()
        database.creditCardDao().getAllCreditCardsOnce().forEach { card ->
            cardsArray.put(JSONObject().apply {
                put("id", card.id)
                put("cardName", card.cardName)
                put("bankName", card.bankName)
                put("last4Digits", card.last4Digits)
                put("creditLimit", card.creditLimit.toPlainString())
                put("outstandingAmount", card.outstandingAmount.toPlainString())
                put("billingCycleStartDay", card.billingCycleStartDay)
                put("statementDay", card.statementDay)
                put("paymentDueDay", card.paymentDueDay)
            })
        }
        root.put("creditCards", cardsArray)

        val budgetsArray = JSONArray()
        database.budgetDao().getAllBudgetsOnce().forEach { budget ->
            budgetsArray.put(JSONObject().apply {
                put("id", budget.id)
                put("category", budget.category)
                put("limitAmount", budget.limitAmount.toPlainString())
                put("month", budget.month)
                put("year", budget.year)
                put("alertThresholdPercent", budget.alertThresholdPercent)
            })
        }
        root.put("budgets", budgetsArray)

        val goalsArray = JSONArray()
        database.savingsAndInvestmentDao().getAllSavingsGoalsOnce().forEach { goal ->
            goalsArray.put(JSONObject().apply {
                put("id", goal.id)
                put("name", goal.name)
                put("targetAmount", goal.targetAmount.toPlainString())
                put("savedAmount", goal.savedAmount.toPlainString())
                put("targetDateMillis", goal.targetDateMillis ?: JSONObject.NULL)
                put("notes", goal.notes)
            })
        }
        root.put("savingsGoals", goalsArray)

        val invArray = JSONArray()
        database.savingsAndInvestmentDao().getAllInvestmentsOnce().forEach { inv ->
            invArray.put(JSONObject().apply {
                put("id", inv.id)
                put("name", inv.name)
                put("type", inv.type.name)
                put("investedAmount", inv.investedAmount.toPlainString())
                put("currentValue", inv.currentValue.toPlainString())
                put("sipAmount", inv.sipAmount.toPlainString())
                put("sipDayOfMonth", inv.sipDayOfMonth ?: JSONObject.NULL)
                put("units", inv.units)
                put("notes", inv.notes)
            })
        }
        root.put("investments", invArray)

        return root.toString(2)
    }

    suspend fun importFullBackupJson(jsonString: String): Result<String> {
        return runCatching {
            val root = JSONObject(jsonString)
            require(root.optString("app") == "MoneyTrack") {
                "Invalid backup file: Not a MoneyTrack backup."
            }

            val accountsArr = root.optJSONArray("accounts") ?: JSONArray()
            for (i in 0 until accountsArr.length()) {
                val obj = accountsArr.getJSONObject(i)
                database.accountDao().insertAccount(
                    AccountEntity(
                        id = obj.getLong("id"),
                        name = obj.getString("name"),
                        type = AccountType.valueOf(obj.getString("type")),
                        openingBalance = BigDecimal(obj.getString("openingBalance")),
                        currentBalance = BigDecimal(obj.getString("currentBalance")),
                        accountNumberLast4 = obj.optString("accountNumberLast4", ""),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            val txArr = root.optJSONArray("transactions") ?: JSONArray()
            for (i in 0 until txArr.length()) {
                val obj = txArr.getJSONObject(i)
                database.transactionDao().insertTransaction(
                    TransactionEntity(
                        id = obj.getLong("id"),
                        title = obj.getString("title"),
                        amount = BigDecimal(obj.getString("amount")),
                        type = TransactionType.valueOf(obj.getString("type")),
                        category = obj.getString("category"),
                        subcategory = obj.optString("subcategory", ""),
                        paymentMethod = PaymentMethod.valueOf(obj.getString("paymentMethod")),
                        accountId = obj.getLong("accountId"),
                        toAccountId = if (obj.isNull("toAccountId")) null else obj.getLong("toAccountId"),
                        creditCardId = if (obj.isNull("creditCardId")) null else obj.getLong("creditCardId"),
                        dateMillis = obj.getLong("dateMillis"),
                        notes = obj.optString("notes", ""),
                        recurrence = RecurrenceFrequency.valueOf(obj.optString("recurrence", "NONE")),
                        nextRecurringDateMillis = if (obj.isNull("nextRecurringDateMillis")) null else obj.getLong("nextRecurringDateMillis")
                    )
                )
            }

            val loansArr = root.optJSONArray("loans") ?: JSONArray()
            for (i in 0 until loansArr.length()) {
                val obj = loansArr.getJSONObject(i)
                database.loanDao().insertLoan(
                    LoanEntity(
                        id = obj.getLong("id"),
                        name = obj.getString("name"),
                        lenderName = obj.getString("lenderName"),
                        principalAmount = BigDecimal(obj.getString("principalAmount")),
                        remainingPrincipal = BigDecimal(obj.getString("remainingPrincipal")),
                        annualInterestRate = BigDecimal(obj.getString("annualInterestRate")),
                        tenureMonths = obj.getInt("tenureMonths"),
                        emiAmount = BigDecimal(obj.getString("emiAmount")),
                        totalInterestPaid = BigDecimal(obj.getString("totalInterestPaid")),
                        emisPaidCount = obj.getInt("emisPaidCount"),
                        startDateMillis = obj.getLong("startDateMillis"),
                        nextEmiDateMillis = obj.getLong("nextEmiDateMillis"),
                        linkedAccountId = if (obj.isNull("linkedAccountId")) null else obj.getLong("linkedAccountId"),
                        isClosed = obj.optBoolean("isClosed", false)
                    )
                )
            }

            val cardsArr = root.optJSONArray("creditCards") ?: JSONArray()
            for (i in 0 until cardsArr.length()) {
                val obj = cardsArr.getJSONObject(i)
                database.creditCardDao().insertCreditCard(
                    CreditCardEntity(
                        id = obj.getLong("id"),
                        cardName = obj.getString("cardName"),
                        bankName = obj.getString("bankName"),
                        last4Digits = obj.optString("last4Digits", ""),
                        creditLimit = BigDecimal(obj.getString("creditLimit")),
                        outstandingAmount = BigDecimal(obj.getString("outstandingAmount")),
                        billingCycleStartDay = obj.getInt("billingCycleStartDay"),
                        statementDay = obj.getInt("statementDay"),
                        paymentDueDay = obj.getInt("paymentDueDay")
                    )
                )
            }

            val budgetsArr = root.optJSONArray("budgets") ?: JSONArray()
            for (i in 0 until budgetsArr.length()) {
                val obj = budgetsArr.getJSONObject(i)
                database.budgetDao().insertBudget(
                    BudgetEntity(
                        id = obj.getLong("id"),
                        category = obj.getString("category"),
                        limitAmount = BigDecimal(obj.getString("limitAmount")),
                        month = obj.getInt("month"),
                        year = obj.getInt("year"),
                        alertThresholdPercent = obj.optInt("alertThresholdPercent", 80)
                    )
                )
            }

            val goalsArr = root.optJSONArray("savingsGoals") ?: JSONArray()
            for (i in 0 until goalsArr.length()) {
                val obj = goalsArr.getJSONObject(i)
                database.savingsAndInvestmentDao().insertSavingsGoal(
                    SavingsGoalEntity(
                        id = obj.getLong("id"),
                        name = obj.getString("name"),
                        targetAmount = BigDecimal(obj.getString("targetAmount")),
                        savedAmount = BigDecimal(obj.getString("savedAmount")),
                        targetDateMillis = if (obj.isNull("targetDateMillis")) null else obj.getLong("targetDateMillis"),
                        notes = obj.optString("notes", "")
                    )
                )
            }

            val invArr = root.optJSONArray("investments") ?: JSONArray()
            for (i in 0 until invArr.length()) {
                val obj = invArr.getJSONObject(i)
                database.savingsAndInvestmentDao().insertInvestment(
                    InvestmentEntity(
                        id = obj.getLong("id"),
                        name = obj.getString("name"),
                        type = InvestmentType.valueOf(obj.getString("type")),
                        investedAmount = BigDecimal(obj.getString("investedAmount")),
                        currentValue = BigDecimal(obj.getString("currentValue")),
                        sipAmount = BigDecimal(obj.optString("sipAmount", "0")),
                        sipDayOfMonth = if (obj.isNull("sipDayOfMonth")) null else obj.getInt("sipDayOfMonth"),
                        units = obj.optString("units", ""),
                        notes = obj.optString("notes", "")
                    )
                )
            }

            "Restored ${accountsArr.length()} accounts and${txArr.length()} transactions successfully."
        }
    }

    private fun escapeCsv(value: String): String {
        val clean = value.replace("\"", "\"\"")
        return "\"$clean\""
    }
}
Arr)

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
      
