package com.moneytrack.data.backup

import android.content.Context
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.moneytrack.core.util.CurrencyUtils
import com.moneytrack.core.util.DateUtils
import com.moneytrack.data.local.AccountType
import com.moneytrack.data.local.MoneyTrackDatabase
import com.moneytrack.data.local.TransactionType
import com.moneytrack.domain.model.CategoryDefaults
import java.io.File
import java.io.FileOutputStream
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class PdfExportManager(
    private val context: Context,
    private val database: MoneyTrackDatabase
) {
    suspend fun generateFullReportPdf(userEmail: String = ""): File {
        val accounts = database.accountDao().getAllAccountsOnce()
        val accountsMap = accounts.associateBy { it.id }
        val allTxs = database.transactionDao().getAllTransactionsOnce()
        val loans = database.loanDao().getAllLoansOnce()
        val cards = database.creditCardDao().getAllCreditCardsOnce()
        val cardsMap = cards.associateBy { it.id }

        val today = LocalDate.now()
        val periodStart = today.withDayOfMonth(1)
        val periodEnd = today.withDayOfMonth(today.lengthOfMonth())
        val startMillis = DateUtils.startOfMonthMillis(today.year, today.monthValue)
        val endMillis = DateUtils.endOfMonthMillis(today.year, today.monthValue)

        val periodTxs = allTxs
            .filter { it.dateMillis in startMillis..endMillis }
            .sortedByDescending { it.dateMillis }

        val nonIntermediaryTxs = periodTxs.filterNot { CategoryDefaults.isIntermediaryTransaction(it) }

        val totalBalance = accounts.fold(BigDecimal.ZERO) { a, item -> a + item.currentBalance }
        val totalIncome = nonIntermediaryTxs.filter { it.type == TransactionType.INCOME }
            .fold(BigDecimal.ZERO) { a, t -> a + t.amount }
        val expenseTxs = nonIntermediaryTxs.filter { it.type == TransactionType.EXPENSE && !it.isCardBillSettlement }
        val totalExpense = expenseTxs.fold(BigDecimal.ZERO) { a, t -> a + t.amount }
        val netSavings = totalIncome - totalExpense
        val loanEmisPaid = expenseTxs.filter {
            CategoryDefaults.normalizeCategoryName(it.category).equals("Loans & EMI", ignoreCase = true)
        }.fold(BigDecimal.ZERO) { a, t -> a + t.amount }
        val totalLoanPrincipal = loans.filter { !it.isClosed }
            .fold(BigDecimal.ZERO) { a, l -> a + l.remainingPrincipal }
        val totalCardDue = cards.fold(BigDecimal.ZERO) { a, c -> a + c.outstandingAmount }

        // A4 portrait: 595 x 842 pt, margins 32 pt top/bottom and 40 pt sides
        val pageWidth = 595
        val pageHeight = 842
        val marginX = 40f
        val marginTop = 32f
        val marginBottom = 32f
        val contentWidth = pageWidth - (marginX * 2)

        val pdf = PdfDocument()
        val pages = mutableListOf<PdfDocument.Page>()

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val headerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val primaryTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val boldTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val secondaryTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val expensePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#BE123C")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val incomePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#047857")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 0.8f
            style = Paint.Style.STROKE
        }
        val tableHeaderBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F1F5F9")
            style = Paint.Style.FILL
        }

        var currentPage = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        pages.add(currentPage)
        var canvas = currentPage.canvas
        var y = marginTop

        fun startNextPage(): Unit {
            currentPage = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pages.size + 1).create())
            pages.add(currentPage)
            canvas = currentPage.canvas
            y = marginTop
        }

        fun ensureSpace(needed: Float, onNewPage: (() -> Unit)? = null) {
            if (y + needed > pageHeight - marginBottom - 22f) {
                startNextPage()
                onNewPage?.invoke()
            }
        }

        // HEADER BLOCK (#16164A -> #0F2A4A -> #BE1E45)
        val headerHeight = 76f
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                marginX,
                y,
                pageWidth - marginX,
                y + headerHeight,
                intArrayOf(
                    Color.parseColor("#16164A"),
                    Color.parseColor("#0F2A4A"),
                    Color.parseColor("#BE1E45")
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(marginX, y, pageWidth - marginX, y + headerHeight), 14f, 14f, headerPaint)

        // White logo tile with coral trend-line
        val tileRect = RectF(marginX + 14f, y + 16f, marginX + 56f, y + 58f)
        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(tileRect, 10f, 10f, whitePaint)

        val trendPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E11D48")
            strokeWidth = 3f
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(marginX + 21f, y + 48f, marginX + 30f, y + 37f, trendPaint)
        canvas.drawLine(marginX + 30f, y + 37f, marginX + 38f, y + 42f, trendPaint)
        canvas.drawLine(marginX + 38f, y + 42f, marginX + 49f, y + 26f, trendPaint)

        val periodFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)
        val generatedTime = DateUtils.formatListTime(System.currentTimeMillis())
        val generatedDate = today.format(periodFormatter)
        val periodLine = "Period: ${periodStart.format(periodFormatter)} - ${periodEnd.format(periodFormatter)}   Generated $generatedDate, $generatedTime"

        canvas.drawText("Money Track Financial Statement", marginX + 68f, y + 35f, titlePaint)
        canvas.drawText(periodLine, marginX + 68f, y + 53f, headerSubPaint)
        y += headerHeight + 18f

        // SECTION 1: FINANCIAL SUMMARY (3x2 tiles + optional 7th loan principal tile)
        canvas.drawText("1. Financial summary", marginX, y, sectionTitlePaint)
        y += 10f

        val summaryTiles = buildList {
            add("Total balance (cash & bank)" to CurrencyUtils.formatInr(totalBalance))
            add("Total income" to CurrencyUtils.formatInr(totalIncome))
            add("Total expenses" to CurrencyUtils.formatInr(totalExpense))
            add("Net savings" to CurrencyUtils.formatInr(netSavings))
            add("Loan EMIs paid" to CurrencyUtils.formatInr(loanEmisPaid))
            add("Credit card due" to CurrencyUtils.formatInr(totalCardDue))
            if (totalLoanPrincipal > BigDecimal.ZERO) {
                add("Loan principal outstanding" to CurrencyUtils.formatInr(totalLoanPrincipal))
            }
        }

        val colGap = 8f
        val tileW = (contentWidth - colGap * 2) / 3f
        val tileH = 44f
        summaryTiles.chunked(3).forEach { rowTiles ->
            ensureSpace(tileH + 8f)
            rowTiles.forEachIndexed { colIdx, (label, value) ->
                val left = marginX + colIdx * (tileW + colGap)
                val rect = RectF(left, y, left + tileW, y + tileH)
                canvas.drawRoundRect(rect, 8f, 8f, tableHeaderBgPaint)
                canvas.drawRoundRect(rect, 8f, 8f, borderPaint)
                canvas.drawText(label, left + 8f, y + 16f, secondaryTextPaint)
                canvas.drawText(value, left + 8f, y + 33f, boldTextPaint)
            }
            y += tileH + 8f
        }
        y += 8f

        // SECTION 2: ACCOUNTS & WALLETS (n)
        ensureSpace(56f)
        canvas.drawText("2. Accounts & wallets (${accounts.size})", marginX, y, sectionTitlePaint)
        y += 10f

        if (accounts.isEmpty()) {
            canvas.drawText("No data for this period", marginX, y + 12f, secondaryTextPaint)
            y += 24f
        } else {
            val col1W = contentWidth * 0.45f
            val col2W = contentWidth * 0.30f
            val rowH = 22f

            // Header row
            canvas.drawRect(marginX, y, marginX + contentWidth, y + rowH, tableHeaderBgPaint)
            canvas.drawRect(marginX, y, marginX + contentWidth, y + rowH, borderPaint)
            canvas.drawText("Account", marginX + 8f, y + 15f, boldTextPaint)
            canvas.drawText("Type", marginX + col1W + 8f, y + 15f, boldTextPaint)
            val balHeader = "Balance"
            canvas.drawText(balHeader, marginX + contentWidth - 8f - boldTextPaint.measureText(balHeader), y + 15f, boldTextPaint)
            y += rowH

            for (acc in accounts) {
                ensureSpace(rowH)
                canvas.drawRect(marginX, y, marginX + contentWidth, y + rowH, borderPaint)
                val cleanType = when (acc.type) {
                    AccountType.CASH -> "Cash"
                    AccountType.BANK -> "Bank account"
                    AccountType.UPI -> "UPI wallet"
                    AccountType.OTHER -> "Other"
                }
                canvas.drawText(acc.name, marginX + 8f, y + 15f, primaryTextPaint)
                canvas.drawText(cleanType, marginX + col1W + 8f, y + 15f, secondaryTextPaint)
                val balStr = CurrencyUtils.formatInr(acc.currentBalance)
                canvas.drawText(balStr, marginX + contentWidth - 8f - boldTextPaint.measureText(balStr), y + 15f, boldTextPaint)
                y += rowH
            }

            // Total row
            ensureSpace(rowH)
            canvas.drawRect(marginX, y, marginX + contentWidth, y + rowH, tableHeaderBgPaint)
            canvas.drawRect(marginX, y, marginX + contentWidth, y + rowH, borderPaint)
            canvas.drawText("Total", marginX + 8f, y + 15f, boldTextPaint)
            val totalStr = CurrencyUtils.formatInr(totalBalance)
            canvas.drawText(totalStr, marginX + contentWidth - 8f - boldTextPaint.measureText(totalStr), y + 15f, boldTextPaint)
            y += rowH + 14f
        }

        // SECTION 3: SPENDING BY CATEGORY (Donut on left + Table Category 50% | Amount 30% | Share 20% on right)
        ensureSpace(140f)
        canvas.drawText("3. Spending by category", marginX, y, sectionTitlePaint)
        y += 10f

        if (expenseTxs.isEmpty()) {
            canvas.drawText("No data for this period", marginX, y + 12f, secondaryTextPaint)
            y += 24f
        } else {
            val grouped = expenseTxs
                .groupBy { CategoryDefaults.normalizeCategoryName(it.category) }
                .map { (cat, list) -> cat to list.fold(BigDecimal.ZERO) { a, t -> a + t.amount } }
                .sortedByDescending { it.second }

            val shares = CurrencyUtils.largestRemainderPercentages(grouped.map { it.second })
            val sliceColors = intArrayOf(
                Color.parseColor("#E11D48"),
                Color.parseColor("#6366F1"),
                Color.parseColor("#2563EB"),
                Color.parseColor("#0D9488"),
                Color.parseColor("#D97706"),
                Color.parseColor("#64748B")
            )

            // Draw Donut Chart on left (110 pt diameter)
            val donutSize = 104f
            val donutLeft = marginX + 6f
            val donutTop = y + 8f
            val arcRect = RectF(donutLeft + 12f, donutTop + 12f, donutLeft + donutSize - 12f, donutTop + donutSize - 12f)
            val totalFloat = totalExpense.toFloat().coerceAtLeast(1f)
            var startAngle = -90f
            grouped.forEachIndexed { idx, (_, amt) ->
                val sweep = (amt.toFloat() / totalFloat) * 360f
                val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = sliceColors[idx.coerceAtMost(sliceColors.lastIndex)]
                    style = Paint.Style.STROKE
                    strokeWidth = 16f
                }
                canvas.drawArc(arcRect, startAngle, sweep, false, arcPaint)
                startAngle += sweep
            }

            // Right-side Table: Category 50% | Amount 30% | Share 20%
            val tableLeft = marginX + 128f
            val tableW = contentWidth - 128f
            val c1 = tableW * 0.50f
            val rowH = 20f
            var ty = y

            canvas.drawRect(tableLeft, ty, tableLeft + tableW, ty + rowH, tableHeaderBgPaint)
            canvas.drawRect(tableLeft, ty, tableLeft + tableW, ty + rowH, borderPaint)
            canvas.drawText("Category", tableLeft + 6f, ty + 14f, boldTextPaint)
            val amtH = "Amount"
            canvas.drawText(amtH, tableLeft + c1 + (tableW * 0.30f) - 6f - boldTextPaint.measureText(amtH), ty + 14f, boldTextPaint)
            val shH = "Share"
            canvas.drawText(shH, tableLeft + tableW - 6f - boldTextPaint.measureText(shH), ty + 14f, boldTextPaint)
            ty += rowH

            grouped.forEachIndexed { idx, (cat, amt) ->
                canvas.drawRect(tableLeft, ty, tableLeft + tableW, ty + rowH, borderPaint)
                val dotP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sliceColors[idx.coerceAtMost(sliceColors.lastIndex)] }
                canvas.drawCircle(tableLeft + 10f, ty + 10f, 3.5f, dotP)
                canvas.drawText(cat.take(20), tableLeft + 18f, ty + 14f, primaryTextPaint)

                val amtStr = CurrencyUtils.formatInr(amt)
                canvas.drawText(amtStr, tableLeft + c1 + (tableW * 0.30f) - 6f - primaryTextPaint.measureText(amtStr), ty + 14f, primaryTextPaint)

                val shStr = "${shares.getOrElse(idx) { 0 }}%"
                canvas.drawText(shStr, tableLeft + tableW - 6f - secondaryTextPaint.measureText(shStr), ty + 14f, secondaryTextPaint)
                ty += rowH
            }

            // Total row
            canvas.drawRect(tableLeft, ty, tableLeft + tableW, ty + rowH, tableHeaderBgPaint)
            canvas.drawRect(tableLeft, ty, tableLeft + tableW, ty + rowH, borderPaint)
            canvas.drawText("Total spending", tableLeft + 6f, ty + 14f, boldTextPaint)
            val totExpStr = CurrencyUtils.formatInr(totalExpense)
            canvas.drawText(totExpStr, tableLeft + c1 + (tableW * 0.30f) - 6f - boldTextPaint.measureText(totExpStr), ty + 14f, boldTextPaint)
            val hundredStr = "100%"
            canvas.drawText(hundredStr, tableLeft + tableW - 6f - boldTextPaint.measureText(hundredStr), ty + 14f, boldTextPaint)
            ty += rowH

            y = maxOf(donutTop + donutSize + 10f, ty + 14f)
        }

        // SECTION 4: TRANSACTIONS (n)
        // Columns: Date & time 18% | Title 14% | Category 30% | Account 16% | Amount 22%
        val colDateW = contentWidth * 0.18f
        val colTitleW = contentWidth * 0.14f
        val colCatW = contentWidth * 0.30f
        val colAccW = contentWidth * 0.16f
        val txHeaderH = 22f
        val txRowH = 28f

        fun drawTransactionsHeader() {
            canvas.drawRect(marginX, y, marginX + contentWidth, y + txHeaderH, tableHeaderBgPaint)
            canvas.drawRect(marginX, y, marginX + contentWidth, y + txHeaderH, borderPaint)
            canvas.drawText("Date & time", marginX + 5f, y + 15f, boldTextPaint)
            canvas.drawText("Title", marginX + colDateW + 5f, y + 15f, boldTextPaint)
            canvas.drawText("Category", marginX + colDateW + colTitleW + 5f, y + 15f, boldTextPaint)
            canvas.drawText("Account", marginX + colDateW + colTitleW + colCatW + 5f, y + 15f, boldTextPaint)
            val amtLabel = "Amount"
            canvas.drawText(amtLabel, marginX + contentWidth - 6f - boldTextPaint.measureText(amtLabel), y + 15f, boldTextPaint)
            y += txHeaderH
        }

        ensureSpace(64f)
        canvas.drawText("4. Transactions (${periodTxs.size})", marginX, y, sectionTitlePaint)
        y += 10f

        if (periodTxs.isEmpty()) {
            canvas.drawText("No data for this period", marginX, y + 12f, secondaryTextPaint)
            y += 24f
        } else {
            drawTransactionsHeader()

            for (tx in periodTxs) {
                ensureSpace(txRowH) {
                    drawTransactionsHeader()
                }
                canvas.drawRect(marginX, y, marginX + contentWidth, y + txRowH, borderPaint)

                val datePart = DateUtils.formatShortDate(tx.dateMillis)
                val timePart = DateUtils.formatListTime(tx.dateMillis)
                canvas.drawText(datePart, marginX + 5f, y + 12f, primaryTextPaint)
                canvas.drawText(timePart, marginX + 5f, y + 23f, secondaryTextPaint)

                canvas.drawText(tx.title.take(12), marginX + colDateW + 5f, y + 16f, primaryTextPaint)

                val catText = CategoryDefaults.normalizeCategoryName(tx.category)
                val subText = tx.subcategory.ifBlank { "General" }
                canvas.drawText(catText.take(24), marginX + colDateW + colTitleW + 5f, y + 12f, primaryTextPaint)
                canvas.drawText(subText.take(24), marginX + colDateW + colTitleW + 5f, y + 23f, secondaryTextPaint)

                val accName = when {
    tx.isCardBillSettlement -> "${accountsMap[tx.accountId]?.name ?: "Bank"} → ${cardsMap[tx.creditCardId]?.cardName ?: "Card"}"
    tx.creditCardId != null -> cardsMap[tx.creditCardId]?.cardName ?: "Credit Card"
    else -> accountsMap[tx.accountId]?.name ?: "Account"
}

                canvas.drawText(accName.take(13), marginX + colDateW + colTitleW + colCatW + 5f, y + 12f, primaryTextPaint)
                canvas.drawText(tx.paymentMethod.label.take(13), marginX + colDateW + colTitleW + colCatW + 5f, y + 23f, secondaryTextPaint)

                val isInc = tx.type == TransactionType.INCOME
                val isNeutral = tx.type == TransactionType.TRANSFER || tx.isCardBillSettlement
                val amtFormatted = CurrencyUtils.formatSignedInr(tx.amount, isIncome = isInc, isNeutral = isNeutral)
                val amtPaint = when {
                    isNeutral -> boldTextPaint
                    isInc -> incomePaint
                    else -> expensePaint
                }
                canvas.drawText(
                    amtFormatted,
                    marginX + contentWidth - 6f - amtPaint.measureText(amtFormatted),
                    y + 16f,
                    amtPaint
                )

                y += txRowH
            }

            // Final "Net for period" row on the last page
            ensureSpace(txHeaderH)
            canvas.drawRect(marginX, y, marginX + contentWidth, y + txHeaderH, tableHeaderBgPaint)
            canvas.drawRect(marginX, y, marginX + contentWidth, y + txHeaderH, borderPaint)
            canvas.drawText("Net for period", marginX + 6f, y + 15f, boldTextPaint)
            val netStr = CurrencyUtils.formatSignedInr(
                amount = netSavings.abs(),
                isIncome = netSavings >= BigDecimal.ZERO
            )
            val netPaint = if (netSavings >= BigDecimal.ZERO) incomePaint else expensePaint
            canvas.drawText(netStr, marginX + contentWidth - 6f - netPaint.measureText(netStr), y + 15f, netPaint)
            y += txHeaderH
        }

        // FOOTER ON EVERY PAGE: "Generated by Money Track · Amounts in INR (₹)" + "Page X of Y"
        val totalPages = pages.size
        pages.forEachIndexed { idx, pg ->
            val pgCanvas = pg.canvas
            val footerY = pageHeight - 16f
            pgCanvas.drawText("Generated by Money Track · Amounts in INR (₹)", marginX, footerY, secondaryTextPaint)
            val pageLabel = "Page ${idx + 1} of $totalPages"
            pgCanvas.drawText(pageLabel, pageWidth - marginX - secondaryTextPaint.measureText(pageLabel), footerY, secondaryTextPaint)
            pdf.finishPage(pg)
        }

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val fileName = "MoneyTrack_Statement_${today.format(DateTimeFormatter.ofPattern("yyyy-MM"))}.pdf"
        val file = File(exportDir, fileName)
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        return file
    }
}
