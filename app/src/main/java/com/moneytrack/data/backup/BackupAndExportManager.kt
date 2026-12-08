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
            val fromAcc = accountsMap[tx.accountId]?.name ?: "Account #${tx.accountId}"
            val toAcc = tx.toAccountId?.let { accountsMap[it]?.name ?: "Account #$it" } ?: ""
            sb.appendLine(
                listOf(
                    tx.id.toString(),
                    csv(DateUtils.formatDate(tx.dateMillis)),
                    csv(tx.title),
                    csv(tx.type.name),
                    csv(tx.category),
                    csv(tx.subcategory),
                    tx.amount.toPlainString(),
                    csv(tx.paymentMethod.label),
                    csv(fromAcc),
                    csv(toAcc),
                    csv(tx.recurrence.name),
                    csv(tx.notes)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    suspend fun exportFullBackupJson(): String {
        val root = JSONObject().apply {
            put("app", "MoneyTrack")
            put("version", 1)
            put("exportedAtMillis", System.currentTimeMillis())
        }
        root.put("accounts", JSONArray().apply {
            database.accountDao().getAllAccountsOnce().forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id); put("name", a.name); put("type", a.type.name)
                    put("openingBalance", a.openingBalance.toPlainString())
                    put("currentBalance", a.currentBalance.toPlainString())
                    put("accountNumberLast4", a.accountNumberLast4); put("createdAt", a.createdAt)
                })
            }
        })
        root.put("transactions", JSONArray().apply {
            database.transactionDao().getAllTransactionsOnce().forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id); put("title", t.title); put("amount", t.amount.toPlainString())
                    put("type", t.type.name); put("category", t.category); put("subcategory", t.subcategory)
                    put("paymentMethod", t.paymentMethod.name); put("accountId", t.accountId)
                    put("toAccountId", t.toAccountId ?: JSONObject.NULL)
                    put("creditCardId", t.creditCardId ?: JSONObject.NULL)
                    put("dateMillis", t.dateMillis); put("notes", t.notes)
                    put("recurrence", t.recurrence.name)
                    put("nextRecurringDateMillis", t.nextRecurringDateMillis ?: JSONObject.NULL)
                })
            }
        })
        root.put("loans", JSONArray().apply {
            database.loanDao().getAllLoansOnce().forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id); put("name", l.name); put("lenderName", l.lenderName)
                    put("principalAmount", l.principalAmount.toPlainString())
                    put("remainingPrincipal", l.remainingPrincipal.toPlainString())
                    put("annualInterestRate", l.annualInterestRate.toPlainString())
                    put("tenureMonths", l.tenureMonths); put("emiAmount", l.emiAmount.toPlainString())
                    put("totalInterestPaid", l.totalInterestPaid.toPlainString())
                    put("emisPaidCount", l.emisPaidCount); put("startDateMillis", l.startDateMillis)
                    put("nextEmiDateMillis", l.nextEmiDateMillis)
                    put("linkedAccountId", l.linkedAccountId ?: JSONObject.NULL); put("isClosed", l.isClosed)
                })
            }
        })
        root.put("creditCards", JSONArray().apply {
            database.creditCardDao().getAllCreditCardsOnce().forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id); put("cardName", c.cardName); put("bankName", c.bankName)
                    put("last4Digits", c.last4Digits); put("creditLimit", c.creditLimit.toPlainString())
                    put("outstandingAmount", c.outstandingAmount.toPlainString())
                    put("billingCycleStartDay", c.billingCycleStartDay)
                    put("statementDay", c.statementDay); put("paymentDueDay", c.paymentDueDay)
                })
            }
        })
        root.put("budgets", JSONArray().apply {
            database.budgetDao().getAllBudgetsOnce().forEach { b ->
                put(JSONObject().apply {
                    put("id", b.id); put("category", b.category)
                    put("limitAmount", b.limitAmount.toPlainString())
                    put("month", b.month); put("year", b.year)
                    put("alertThresholdPercent", b.alertThresholdPercent)
                })
            }
        })
        root.put("savingsGoals", JSONArray().apply {
            database.savingsAndInvestmentDao().getAllSavingsGoalsOnce().forEach { g ->
                put(JSONObject().apply {
                    put("id", g.id); put("name", g.name)
                    put("targetAmount", g.targetAmount.toPlainString())
                    put("savedAmount", g.savedAmount.toPlainString())
                    put("targetDateMillis", g.targetDateMillis ?: JSONObject.NULL); put("notes", g.notes)
                })
            }
        })
        root.put("investments", JSONArray().apply {
            database.savingsAndInvestmentDao().getAllInvestmentsOnce().forEach { inv ->
                put(JSONObject().apply {
                    put("id", inv.id); put("name", inv.name); put("type", inv.type.name)
                    put("investedAmount", inv.investedAmount.toPlainString())
                    put("currentValue", inv.currentValue.toPlainString())
                    put("sipAmount", inv.sipAmount.toPlainString())
                    put("sipDayOfMonth", inv.sipDayOfMonth ?: JSONObject.NULL)
                    put("units", inv.units); put("notes", inv.notes)
                })
            }
        })
        return root.toString(2)
    }

    suspend fun importFullBackupJson(jsonString: String): Result<String> = runCatching {
        val root = JSONObject(jsonString)
        require(root.optString("app") == "MoneyTrack") { "Invalid MoneyTrack backup file." }

        val accountsArr = root.optJSONArray("accounts") ?: JSONArray()
        for (i in 0 until accountsArr.length()) {
            val o = accountsArr.getJSONObject(i)
            database.accountDao().insertAccount(
                AccountEntity(
                    id = o.getLong("id"), name = o.getString("name"),
                    type = AccountType.valueOf(o.getString("type")),
                    openingBalance = BigDecimal(o.getString("openingBalance")),
                    currentBalance = BigDecimal(o.getString("currentBalance")),
                    accountNumberLast4 = o.optString("accountNumberLast4", ""),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
        val txArr = root.optJSONArray("transactions") ?: JSONArray()
        for (i in 0 until txArr.length()) {
            val o = txArr.getJSONObject(i)
            database.transactionDao().insertTransaction(
                TransactionEntity(
                    id = o.getLong("id"), title = o.getString("title"),
                    amount = BigDecimal(o.getString("amount")),
                    type = TransactionType.valueOf(o.getString("type")),
                    category = o.getString("category"), subcategory = o.optString("subcategory", ""),
                    paymentMethod = PaymentMethod.valueOf(o.getString("paymentMethod")),
                    accountId = o.getLong("accountId"),
                    toAccountId = if (o.isNull("toAccountId")) null else o.getLong("toAccountId"),
                    creditCardId = if (o.isNull("creditCardId")) null else o.getLong("creditCardId"),
                    dateMillis = o.getLong("dateMillis"), notes = o.optString("notes", ""),
                    recurrence = RecurrenceFrequency.valueOf(o.optString("recurrence", "NONE")),
                    nextRecurringDateMillis = if (o.isNull("nextRecurringDateMillis")) null else o.getLong("nextRecurringDateMillis")
                )
            )
        }
        val loansArr = root.optJSONArray("loans") ?: JSONArray()
        for (i in 0 until loansArr.length()) {
            val o = loansArr.getJSONObject(i)
            database.loanDao().insertLoan(
                LoanEntity(
                    id = o.getLong("id"), name = o.getString("name"), lenderName = o.getString("lenderName"),
                    principalAmount = BigDecimal(o.getString("principalAmount")),
                    remainingPrincipal = BigDecimal(o.getString("remainingPrincipal")),
                    annualInterestRate = BigDecimal(o.getString("annualInterestRate")),
                    tenureMonths = o.getInt("tenureMonths"), emiAmount = BigDecimal(o.getString("emiAmount")),
                    totalInterestPaid = BigDecimal(o.getString("totalInterestPaid")),
                    emisPaidCount = o.getInt("emisPaidCount"), startDateMillis = o.getLong("startDateMillis"),
                    nextEmiDateMillis = o.getLong("nextEmiDateMillis"),
                    linkedAccountId = if (o.isNull("linkedAccountId")) null else o.getLong("linkedAccountId"),
                    isClosed = o.optBoolean("isClosed", false)
                )
            )
        }
        val cardsArr = root.optJSONArray("creditCards") ?: JSONArray()
        for (i in 0 until cardsArr.length()) {
            val o = cardsArr.getJSONObject(i)
            database.creditCardDao().insertCreditCard(
                CreditCardEntity(
                    id = o.getLong("id"), cardName = o.getString("cardName"), bankName = o.getString("bankName"),
                    last4Digits = o.optString("last4Digits", ""),
                    creditLimit = BigDecimal(o.getString("creditLimit")),
                    outstandingAmount = BigDecimal(o.getString("outstandingAmount")),
                    billingCycleStartDay = o.getInt("billingCycleStartDay"),
                    statementDay = o.getInt("statementDay"), paymentDueDay = o.getInt("paymentDueDay")
                )
            )
        }
        val budgetsArr = root.optJSONArray("budgets") ?: JSONArray()
        for (i in 0 until budgetsArr.length()) {
            val o = budgetsArr.getJSONObject(i)
            database.budgetDao().insertBudget(
                BudgetEntity(
                    id = o.getLong("id"), category = o.getString("category"),
                    limitAmount = BigDecimal(o.getString("limitAmount")),
                    month = o.getInt("month"), year = o.getInt("year"),
                    alertThresholdPercent = o.optInt("alertThresholdPercent", 80)
                )
            )
        }
        val goalsArr = root.optJSONArray("savingsGoals") ?: JSONArray()
        for (i in 0 until goalsArr.length()) {
            val o = goalsArr.getJSONObject(i)
            database.savingsAndInvestmentDao().insertSavingsGoal(
                SavingsGoalEntity(
                    id = o.getLong("id"), name = o.getString("name"),
                    targetAmount = BigDecimal(o.getString("targetAmount")),
                    savedAmount = BigDecimal(o.getString("savedAmount")),
                    targetDateMillis = if (o.isNull("targetDateMillis")) null else o.getLong("targetDateMillis"),
                    notes = o.optString("notes", "")
                )
            )
        }
        val invArr = root.optJSONArray("investments") ?: JSONArray()
        for (i in 0 until invArr.length()) {
            val o = invArr.getJSONObject(i)
            database.savingsAndInvestmentDao().insertInvestment(
                InvestmentEntity(
                    id = o.getLong("id"), name = o.getString("name"),
                    type = InvestmentType.valueOf(o.getString("type")),
                    investedAmount = BigDecimal(o.getString("investedAmount")),
                    currentValue = BigDecimal(o.getString("currentValue")),
                    sipAmount = BigDecimal(o.optString("sipAmount", "0")),
                    sipDayOfMonth = if (o.isNull("sipDayOfMonth")) null else o.getInt("sipDayOfMonth"),
                    units = o.optString("units", ""), notes = o.optString("notes", "")
                )
            )
        }
        "Restored ${accountsArr.length()} accounts and ${txArr.length()} transactions."
    }

    private fun csv(value: String): String = "\"${value.replace("\"", "\"\"")}\""
}
// END
