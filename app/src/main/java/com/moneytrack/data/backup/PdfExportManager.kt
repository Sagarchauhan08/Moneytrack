package com.moneytrack.data.backup

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.moneytrack.core.util.CurrencyUtils
import com.moneytrack.data.local.MoneyTrackDatabase
import com.moneytrack.data.local.TransactionType
import java.io.File
import java.io.FileOutputStream
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PdfExportManager(
    private val context: Context,
    private val database: MoneyTrackDatabase
) {
    suspend fun generateFullReportPdf(userEmail: String = ""): File {
        val accounts = database.accountDao().getAllAccountsOnce()
        val accountsMap = accounts.associateBy { it.id }
        val transactions = database.transactionDao().getAllTransactionsOnce()
        val loans = database.loanDao().getAllLoansOnce()
        val cards = database.creditCardDao().getAllCreditCardsOnce()

        val totalBalance = accounts.fold(BigDecimal.ZERO) { a, item -> a + item.currentBalance }
        val totalIncome = transactions.filter { it.type == TransactionType.INCOME }
            .fold(BigDecimal.ZERO) { a, t -> a + t.amount }
        val totalExpense = transactions.filter { it.type == TransactionType.EXPENSE && !it.isCardBillSettlement }
            .fold(BigDecimal.ZERO) { a, t -> a + t.amount }
        val netSavings = totalIncome - totalExpense
        val totalLoanRemaining = loans.filter { !it.isClosed }
            .fold(BigDecimal.ZERO) { a, l -> a + l.remainingPrincipal }
        val totalCardDue = cards.fold(BigDecimal.ZERO) { a, c -> a + c.outstandingAmount }

        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = 40f

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D1FAE5")
            textSize = 10f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#065F46")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 9.5f
        }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > pageHeight - 40f) {
                pdf.finishPage(page)
                pageNumber++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = 42f
            }
        }

        // Premium Header Banner + Vector App Logo
        val headerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#065F46") }
        canvas.drawRoundRect(RectF(28f, 24f, pageWidth - 28f, 96f), 14f, 14f, headerBg)

        // Logo Emblem
        val logoBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(RectF(42f, 36f, 82f, 76f), 10f, 10f, logoBg)
        val chartPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#10B981")
            strokeWidth = 3.5f
            style = Paint.Style.STROKE
        }
        canvas.drawLine(49f, 66f, 57f, 55f, chartPaint)
        canvas.drawLine(57f, 55f, 64f, 61f, chartPaint)
        canvas.drawLine(64f, 61f, 74f, 46f, chartPaint)
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F59E0B") }
        canvas.drawCircle(74f, 46f, 3.5f, dotPaint)

        val dateNow = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
        canvas.drawText("MoneyTrack Financial Statement", 94f, 56f, titlePaint)
        val sub = if (userEmail.isNotBlank()) "Generated: $dateNow  |  Account: $userEmail" else "Generated: $dateNow"
        canvas.drawText(sub, 94f, 74f, subtitlePaint)
        y = 116f

        // Financial Tally Summary Box
        canvas.drawText("1. EXECUTIVE FINANCIAL TALLY", 32f, y, sectionPaint)
        y += 10f
        val tallyBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F1F5F9") }
        canvas.drawRoundRect(RectF(28f, y, pageWidth - 28f, y + 78f), 10f, 10f, tallyBg)

        val col1 = 42f
        val col2 = 220f
        val col3 = 395f
        canvas.drawText("Total Cash & Bank:", col1, y + 22f, bodyPaint)
        canvas.drawText(CurrencyUtils.formatInr(totalBalance), col1, y + 36f, boldBodyPaint)

        canvas.drawText("Total Income:", col2, y + 22f, bodyPaint)
        canvas.drawText(CurrencyUtils.formatInr(totalIncome), col2, y + 36f, boldBodyPaint)

        canvas.drawText("Total Expenses:", col3, y + 22f, bodyPaint)
        canvas.drawText(CurrencyUtils.formatInr(totalExpense), col3, y + 36f, boldBodyPaint)

        canvas.drawText("Net Surplus / Tally:", col1, y + 54f, bodyPaint)
        canvas.drawText(CurrencyUtils.formatInr(netSavings), col1, y + 68f, boldBodyPaint)

        canvas.drawText("Active Loan Principal:", col2, y + 54f, bodyPaint)
        canvas.drawText(CurrencyUtils.formatInr(totalLoanRemaining), col2, y + 68f, boldBodyPaint)

        canvas.drawText("Credit Card Due:", col3, y + 54f, bodyPaint)
        canvas.drawText(CurrencyUtils.formatInr(totalCardDue), col3, y + 68f, boldBodyPaint)
        y += 98f

        // Accounts Table
        ensureSpace(60f)
        canvas.drawText("2. ACCOUNTS & WALLETS (${accounts.size})", 32f, y, sectionPaint)
        y += 16f
        for (acc in accounts) {
            ensureSpace(20f)
            canvas.drawText("${acc.name} (${acc.type.label})", 34f, y, boldBodyPaint)
            canvas.drawText(CurrencyUtils.formatInr(acc.currentBalance), 430f, y, boldBodyPaint)
            y += 6f
            canvas.drawLine(32f, y, pageWidth - 32f, y, linePaint)
            y += 14f
        }
        y += 8f

        // Loans & Credit Cards
        if (loans.isNotEmpty() || cards.isNotEmpty()) {
            ensureSpace(60f)
            canvas.drawText("3. LOANS & CREDIT CARDS", 32f, y, sectionPaint)
            y += 16f
            for (l in loans) {
                ensureSpace(22f)
                canvas.drawText(
                    "${l.name} (${l.lenderName}) - Paid ${l.emisPaidCount}/${l.tenureMonths} EMIs",
                    34f, y, boldBodyPaint
                )
                canvas.drawText(
                    "Bal: ${CurrencyUtils.formatInr(l.remainingPrincipal)}",
                    420f, y, bodyPaint
                )
                y += 16f
            }
            for (c in cards) {
                ensureSpace(22f)
                canvas.drawText(
                    "Card: ${c.cardName} (${c.bankName}) - Limit ${CurrencyUtils.formatInr(c.creditLimit, false)}",
                    34f, y, boldBodyPaint
                )
                canvas.drawText(
                    "Due: ${CurrencyUtils.formatInr(c.outstandingAmount)}",
                    420f, y, bodyPaint
                )
                y += 16f
            }
            y += 8f
        }

        // Transactions Table
        ensureSpace(60f)
        canvas.drawText("4. COMPLETE TRANSACTION LEDGER (${transactions.size})", 32f, y, sectionPaint)
        y += 16f
        val txDateFmt = SimpleDateFormat("dd/MM/yy hh:mm a", Locale.getDefault())

        canvas.drawText("Date & Time", 32f, y, boldBodyPaint)
        canvas.drawText("Title / Category", 145f, y, boldBodyPaint)
        canvas.drawText("Account", 345f, y, boldBodyPaint)
        canvas.drawText("Amount", 475f, y, boldBodyPaint)
        y += 6f
        canvas.drawLine(32f, y, pageWidth - 32f, y, linePaint)
        y += 14f

        for (tx in transactions) {
            ensureSpace(22f)
            val dStr = txDateFmt.format(Date(tx.dateMillis))
            val label = "${tx.title.take(24)} (${tx.category.take(14)})"
            val accName = (accountsMap[tx.accountId]?.name ?: "Acc").take(16)
            val sign = when (tx.type) {
                TransactionType.INCOME -> "+"
                TransactionType.EXPENSE -> "-"
                TransactionType.TRANSFER -> "~"
            }
            canvas.drawText(dStr, 32f, y, bodyPaint)
            canvas.drawText(label, 145f, y, bodyPaint)
            canvas.drawText(accName, 345f, y, bodyPaint)
            canvas.drawText("$sign${CurrencyUtils.formatInr(tx.amount, false)}", 475f, y, boldBodyPaint)
            y += 6f
            canvas.drawLine(32f, y, pageWidth - 32f, y, linePaint)
            y += 13f
        }

        pdf.finishPage(page)
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "MoneyTrack_Statement_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        return file
    }
}
// END
