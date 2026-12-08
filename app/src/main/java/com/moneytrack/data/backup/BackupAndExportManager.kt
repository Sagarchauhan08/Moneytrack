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

        
