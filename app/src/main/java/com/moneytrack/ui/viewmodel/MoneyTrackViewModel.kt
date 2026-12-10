package com.moneytrack.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.moneytrack.core.util.CurrencyUtils
import com.moneytrack.core.util.DateUtils
import com.moneytrack.data.backup.PdfExportManager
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
import com.moneytrack.data.preferences.AppAccentColor
import com.moneytrack.data.preferences.AppIconStyle
import com.moneytrack.data.preferences.AppPreferences
import com.moneytrack.data.preferences.AppThemeMode
import com.moneytrack.data.preferences.CalendarSpanMode
import com.moneytrack.data.preferences.UserSettingsState
import com.moneytrack.data.repository.MoneyTrackRepository
import com.moneytrack.data.update.AppReleaseInfo
import com.moneytrack.data.update.AppUpdateChecker
import com.moneytrack.domain.model.CategoryDefaults
import com.moneytrack.ui.components.CashFlowMonthRow
import com.moneytrack.ui.components.DonutGradientPalette
import com.moneytrack.ui.components.DonutSliceItem
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

data class CalendarDaySummary(
    val date: LocalDate,
    val income: BigDecimal = BigDecimal.ZERO,
    val expense: BigDecimal = BigDecimal.ZERO,
    val creditCardSpend: BigDecimal = BigDecimal.ZERO,
    val transferAmount: BigDecimal = BigDecimal.ZERO,
    val entryCount: Int = 0
) {
    val netAmount: BigDecimal get() = income - expense
}

data class DashboardSummary(
    val totalAvailableBalance: BigDecimal = BigDecimal.ZERO,
    val totalMonthlyIncome: BigDecimal = BigDecimal.ZERO,
    val totalMonthlyExpense: BigDecimal = BigDecimal.ZERO,
    val netSavingsThisMonth: BigDecimal = BigDecimal.ZERO,
    val outstandingLoans: BigDecimal = BigDecimal.ZERO,
    val totalCreditCardOutstanding: BigDecimal = BigDecimal.ZERO,
    val upcomingEmis: List<LoanEntity> = emptyList(),
    val recentTransactions: List<TransactionEntity> = emptyList(),
    val categoryExpenseMap: Map<String, BigDecimal> = emptyMap(),
    val dailyHighSpendThreshold: BigDecimal = BigDecimal("2000.00")
)

data class BudgetStatusItem(
    val budget: BudgetEntity,
    val spentThisMonth: BigDecimal,
    val spentPreviousMonth: BigDecimal,
    val progressRatio: Float,
    val isAlertTriggered: Boolean,
    val isOverBudget: Boolean
)

enum class ReportPeriod(val label: String) {
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    QUARTERLY("Quarterly"),
    YEARLY("Yearly")
}

data class AnalyticsSummary(
    val periodIncome: BigDecimal = BigDecimal.ZERO,
    val periodExpense: BigDecimal = BigDecimal.ZERO,
    val periodCreditCardSpend: BigDecimal = BigDecimal.ZERO,
    val savingsRatePercent: BigDecimal? = null,
    val isOverspent: Boolean = false,
    val overspentBy: BigDecimal = BigDecimal.ZERO,
    val expenseDonutSlices: List<DonutSliceItem> = emptyList(),
    val incomeDonutSlices: List<DonutSliceItem> = emptyList(),
    val largestExpenseTitle: String = "-",
    val largestExpenseAmount: BigDecimal = BigDecimal.ZERO,
    val expenseEntryCount: Int = 0,
    val topPaymentMethodLabel: String = "-",
    val topPaymentMethodShare: Int = 0,
    val largestIncomeTitle: String = "-",
    val largestIncomeAmount: BigDecimal = BigDecimal.ZERO,
    val incomeEntryCount: Int = 0,
    val topIncomeMethodLabel: String = "-",
    val topIncomeMethodShare: Int = 0,
    val monthlyTrends: List<CashFlowMonthRow> = emptyList(),
    val totalLoanPrincipalRemaining: BigDecimal = BigDecimal.ZERO,
    val totalLoanInterestPaid: BigDecimal = BigDecimal.ZERO
)

@OptIn(ExperimentalCoroutinesApi::class)
class MoneyTrackViewModel(
    private val repository: MoneyTrackRepository,
    private val preferences: AppPreferences,
    private val pdfManager: PdfExportManager
) : ViewModel() {

    val settings: StateFlow<UserSettingsState> = preferences.state

    private val _isUnlocked = MutableStateFlow(preferences.state.value.pinCode.isBlank())
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    fun unlockApp() { _isUnlocked.value = true }
    fun lockApp() { if (settings.value.pinCode.isNotBlank()) _isUnlocked.value = false }

    // Theme, color customization & profile actions
    fun setThemeMode(mode: AppThemeMode) = preferences.setThemeMode(mode)
    fun setAccentColor(color: AppAccentColor) = preferences.setAccentColor(color)
    fun setIconStyle(style: AppIconStyle) = preferences.setIconStyle(style)
    fun setCustomAccentHex(hex: Long) = preferences.setCustomAccentHex(hex)
    fun setCustomPrimaryTextHex(hex: Long) = preferences.setCustomPrimaryTextHex(hex)
    fun setCustomSecondaryTextHex(hex: Long) = preferences.setCustomSecondaryTextHex(hex)
    fun setCustomCardSurfaceHex(hex: Long) = preferences.setCustomCardSurfaceHex(hex)
    fun resetCustomColors() = preferences.resetCustomColors()
    fun togglePrivacyMask() = preferences.togglePrivacyMask()
    fun setSecureAppSwitcher(enabled: Boolean) = preferences.setSecureAppSwitcher(enabled)
    fun setUserName(name: String) = preferences.setUserName(name)
    fun setProfilePhotoPath(path: String) = preferences.setProfilePhotoPath(path)

    fun setPinCode(pin: String) {
        preferences.setPinCode(pin)
        if (pin.isBlank()) _isUnlocked.value = true
    }

    fun setBiometricEnabled(enabled: Boolean) = preferences.setBiometricEnabled(enabled)
    fun setBackupEmail(email: String) = preferences.setBackupEmail(email)
    fun setCalendarSpanMode(mode: CalendarSpanMode) = preferences.setCalendarMode(mode)

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()
    fun clearStatusMessage() { _statusMessage.value = null }

    // In-app GitHub Release Update state
    private val _availableUpdate = MutableStateFlow<AppReleaseInfo?>(null)
    val availableUpdate: StateFlow<AppReleaseInfo?> = _availableUpdate.asStateFlow()

    fun checkForAppUpdates(currentVersionName: String, manualTrigger: Boolean = false) {
        viewModelScope.launch {
            val result = AppUpdateChecker.checkForUpdate(currentVersionName)
            val release = result.getOrNull()
            if (release != null && (manualTrigger || release.tagName != settings.value.dismissedUpdateTag)) {
                _availableUpdate.value = release
            } else if (manualTrigger) {
                _statusMessage.value = "You're on the latest version ($currentVersionName)."
            }
        }
    }

    fun dismissUpdateSheet(rememberDismiss: Boolean = false) {
        val current = _availableUpdate.value
        if (rememberDismiss && current != null) {
            preferences.setDismissedUpdateTag(current.tagName)
        }
        _availableUpdate.value = null
    }

    val accounts = repository.allAccounts.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allTransactions = repository.allTransactions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val customCategories = repository.allCategories.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val loans = repository.allLoans.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val creditCards = repository.allCreditCards.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repository.migrateLegacyLoansCategory()
            repository.processDueRecurringTransactions()
        }
    }

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _focusedYearMonth = MutableStateFlow(YearMonth.now())
    val focusedYearMonth: StateFlow<YearMonth> = _focusedYearMonth.asStateFlow()

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
        _focusedYearMonth.value = YearMonth.from(date)
    }

    fun changeFocusedMonth(deltaMonths: Long) {
        _focusedYearMonth.value = _focusedYearMonth.value.plusMonths(deltaMonths)
    }

    val calendarDaySummaries = allTransactions.map { txs ->
        groupTransactionsByDate(txs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private fun groupTransactionsByDate(txs: List<TransactionEntity>): Map<LocalDate, CalendarDaySummary> {
        val zone = ZoneId.systemDefault()
        val grouped = txs.groupBy { Instant.ofEpochMilli(it.dateMillis).atZone(zone).toLocalDate() }
        val result = mutableMapOf<LocalDate, CalendarDaySummary>()
        for ((date, list) in grouped) {
            var inc = BigDecimal.ZERO
            var exp = BigDecimal.ZERO
            var cc = BigDecimal.ZERO
            var trf = BigDecimal.ZERO
            for (t in list) {
                val intermediary = CategoryDefaults.isIntermediaryTransaction(t)
                when {
                    t.isCardBillSettlement || intermediary -> trf += t.amount
                    t.type == TransactionType.INCOME -> inc += t.amount
                    t.type == TransactionType.EXPENSE && t.paymentMethod == PaymentMethod.CREDIT_CARD -> {
                        exp += t.amount
                        cc += t.amount
                    }
                    t.type == TransactionType.EXPENSE -> exp += t.amount
                    t.type == TransactionType.TRANSFER -> trf += t.amount
                }
            }
            result[date] = CalendarDaySummary(date, inc, exp, cc, trf, list.size)
        }
        return result
    }

    val selectedDateTransactions = combine(allTransactions, _selectedDate) { txs, date ->
        val zone = ZoneId.systemDefault()
        txs.filter { Instant.ofEpochMilli(it.dateMillis).atZone(zone).toLocalDate() == date }
            .sortedByDescending { it.dateMillis }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Ledger Search & Multi-Filters
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedTypeFilter = MutableStateFlow<TransactionType?>(null)
    val selectedTypeFilter: StateFlow<TransactionType?> = _selectedTypeFilter.asStateFlow()

    private val _selectedAccountFilter = MutableStateFlow<Long?>(null)
    val selectedAccountFilter: StateFlow<Long?> = _selectedAccountFilter.asStateFlow()

    private val _selectedCategoryFilter = MutableStateFlow<String?>(null)
    val selectedCategoryFilter: StateFlow<String?> = _selectedCategoryFilter.asStateFlow()

    fun updateSearchQuery(query: String) { _searchQuery.value = query }
    fun updateTypeFilter(type: TransactionType?) { _selectedTypeFilter.value = type }
    fun updateAccountFilter(accountId: Long?) { _selectedAccountFilter.value = accountId }
    fun updateCategoryFilter(categoryOrSub: String?) { _selectedCategoryFilter.value = categoryOrSub }

    fun clearTransactionFilters() {
        _searchQuery.value = ""
        _selectedTypeFilter.value = null
        _selectedAccountFilter.value = null
        _selectedCategoryFilter.value = null
    }

    val filteredTransactions = combine(
        allTransactions, _searchQuery, _selectedTypeFilter, _selectedAccountFilter, _selectedCategoryFilter
    ) { list, query, typeFilter, accFilter, catFilter ->
        list.filter { tx ->
            val matchesQuery = query.isBlank() ||
                tx.title.contains(query, ignoreCase = true) ||
                tx.category.contains(query, ignoreCase = true) ||
                tx.subcategory.contains(query, ignoreCase = true) ||
                tx.notes.contains(query, ignoreCase = true)
            val matchesType = typeFilter == null || tx.type == typeFilter
            val matchesAccount = accFilter == null || tx.accountId == accFilter || tx.toAccountId == accFilter
            val matchesCat = catFilter == null ||
                tx.category.equals(catFilter, ignoreCase = true) ||
                tx.subcategory.equals(catFilter, ignoreCase = true)
            matchesQuery && matchesType && matchesAccount && matchesCat
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun monthBounds(year: Int, month: Int): Pair<Long, Long> {
        val firstDay = LocalDate.of(year, month, 1)
        return DateUtils.toEpochMillis(firstDay) to (DateUtils.toEpochMillis(firstDay.plusMonths(1)) - 1L)
    }

    val dashboardSummary = combine(
        accounts, allTransactions, loans, creditCards
    ) { accList, txList, loanList, cardList ->
        val now = LocalDate.now()
        val (monthStart, monthEnd) = monthBounds(now.year, now.monthValue)
        val totalBalance = accList.fold(BigDecimal.ZERO) { acc, item -> acc + item.currentBalance }

        val monthlyTx = txList.filter { it.dateMillis in monthStart..monthEnd && !CategoryDefaults.isIntermediaryTransaction(it) }
        val monthlyIncome = monthlyTx.filter { it.type == TransactionType.INCOME }
            .fold(BigDecimal.ZERO) { acc, tx -> acc + tx.amount }
        val monthlyExpense = monthlyTx.filter { it.type == TransactionType.EXPENSE && !it.isCardBillSettlement }
            .fold(BigDecimal.ZERO) { acc, tx -> acc + tx.amount }

        val activeLoans = loanList.filter { !it.isClosed }
        val categoryMap = monthlyTx
            .filter { it.type == TransactionType.EXPENSE && !it.isCardBillSettlement }
            .groupBy { CategoryDefaults.normalizeCategoryName(it.category) }
            .mapValues { (_, list) -> list.fold(BigDecimal.ZERO) { acc, t -> acc + t.amount } }

        // Dynamic high-spend day threshold: 15% of monthly expense or ₹2,000 minimum
        val threshold = (monthlyExpense * BigDecimal("0.15")).max(BigDecimal("2000.00"))

        DashboardSummary(
            totalAvailableBalance = totalBalance,
            totalMonthlyIncome = monthlyIncome,
            totalMonthlyExpense = monthlyExpense,
            netSavingsThisMonth = monthlyIncome - monthlyExpense,
            outstandingLoans = activeLoans.fold(BigDecimal.ZERO) { acc, l -> acc + l.remainingPrincipal },
            totalCreditCardOutstanding = cardList.fold(BigDecimal.ZERO) { acc, c -> acc + c.outstandingAmount },
            upcomingEmis = activeLoans.sortedBy { it.nextEmiDateMillis }.take(3),
            recentTransactions = txList.take(8),
            categoryExpenseMap = categoryMap,
            dailyHighSpendThreshold = threshold
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardSummary())

    /**
     * Picks the last-used account that still has a positive balance, falling back
     * to the highest-balance account so Cash Wallet with ₹0 is never defaulted.
     */
    fun preferredDefaultAccountId(): Long {
        val accList = accounts.value
        val savedId = settings.value.lastUsedAccountId
        val savedAcc = accList.firstOrNull { it.id == savedId && it.currentBalance > BigDecimal.ZERO }
        if (savedAcc != null) return savedAcc.id
        return accList.firstOrNull { it.currentBalance > BigDecimal.ZERO }?.id
            ?: accList.firstOrNull()?.id
            ?: 0L
    }

    private val _selectedBudgetMonthYear = MutableStateFlow(LocalDate.now().let { it.monthValue to it.year })
    val selectedBudgetMonthYear = _selectedBudgetMonthYear.asStateFlow()
    fun setBudgetMonthYear(month: Int, year: Int) { _selectedBudgetMonthYear.value = month to year }

    val budgetStatusList = _selectedBudgetMonthYear.flatMapLatest { (month, year) ->
        combine(repository.observeBudgetsForMonth(month, year), allTransactions) { budgets, txs ->
            val (currStart, currEnd) = monthBounds(year, month)
            val prevDate = LocalDate.of(year, month, 1).minusMonths(1)
            val (prevStart, prevEnd) = monthBounds(prevDate.year, prevDate.monthValue)
            val currExpenses = txs.filter {
                it.type == TransactionType.EXPENSE && !it.isCardBillSettlement &&
                    !CategoryDefaults.isIntermediaryTransaction(it) && it.dateMillis in currStart..currEnd
            }
            val prevExpenses = txs.filter {
                it.type == TransactionType.EXPENSE && !it.isCardBillSettlement &&
                    !CategoryDefaults.isIntermediaryTransaction(it) && it.dateMillis in prevStart..prevEnd
            }

            budgets.map { budget ->
                val spentCurr = if (budget.category.equals("OVERALL", ignoreCase = true)) {
                    currExpenses.fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
                } else {
                    currExpenses.filter { CategoryDefaults.normalizeCategoryName(it.category).equals(budget.category, ignoreCase = true) }
                        .fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
                }
                val spentPrev = if (budget.category.equals("OVERALL", ignoreCase = true)) {
                    prevExpenses.fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
                } else {
                    prevExpenses.filter { CategoryDefaults.normalizeCategoryName(it.category).equals(budget.category, ignoreCase = true) }
                        .fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
                }
                val ratio = if (budget.limitAmount > BigDecimal.ZERO) {
                    spentCurr.divide(budget.limitAmount, 4, RoundingMode.HALF_UP).toFloat()
                } else 0f

                BudgetStatusItem(
                    budget = budget,
                    spentThisMonth = spentCurr,
                    spentPreviousMonth = spentPrev,
                    progressRatio = ratio,
                    isAlertTriggered = ratio >= (budget.alertThresholdPercent / 100f),
                    isOverBudget = spentCurr > budget.limitAmount
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedReportPeriod = MutableStateFlow(ReportPeriod.MONTHLY)
    val selectedReportPeriod: StateFlow<ReportPeriod> = _selectedReportPeriod.asStateFlow()
    fun setReportPeriod(period: ReportPeriod) { _selectedReportPeriod.value = period }

    val analyticsSummary = combine(
        allTransactions, loans, _selectedReportPeriod
    ) { txs, loanList, period ->
        val today = LocalDate.now()
        val (startMillis, endMillis) = when (period) {
            ReportPeriod.WEEKLY -> DateUtils.toEpochMillis(today.minusDays(6)) to (DateUtils.toEpochMillis(today) + 86_399_999L)
            ReportPeriod.MONTHLY -> monthBounds(today.year, today.monthValue)
            ReportPeriod.QUARTERLY -> DateUtils.toEpochMillis(today.minusMonths(3).withDayOfMonth(1)) to (DateUtils.toEpochMillis(today) + 86_399_999L)
            ReportPeriod.YEARLY -> DateUtils.toEpochMillis(today.withDayOfYear(1)) to (DateUtils.toEpochMillis(today) + 86_399_999L)
        }

        val periodTx = txs.filter { it.dateMillis in startMillis..endMillis && !CategoryDefaults.isIntermediaryTransaction(it) }
        val incomeList = periodTx.filter { it.type == TransactionType.INCOME }
        val expenseList = periodTx.filter { it.type == TransactionType.EXPENSE && !it.isCardBillSettlement }

        val pIncome = incomeList.fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
        val pExpense = expenseList.fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
        val pCardSpend = periodTx.filter { it.type == TransactionType.EXPENSE && it.paymentMethod == PaymentMethod.CREDIT_CARD }
            .fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }

        val net = pIncome - pExpense
        val isOverspent = net < BigDecimal.ZERO
        val savingsRate = if (pIncome > BigDecimal.ZERO) {
            net.divide(pIncome, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal("100"))
                .setScale(1, RoundingMode.HALF_UP)
        } else null

        val expenseSlices = buildDonutSlices(expenseList)
        val incomeSlices = buildDonutSlices(incomeList)

        val largestExp = expenseList.maxByOrNull { it.amount }
        val topExpMethod = topPaymentMethod(expenseList)

        val largestInc = incomeList.maxByOrNull { it.amount }
        val topIncMethod = topPaymentMethod(incomeList)

        val trends = (5 downTo 0).map { offset ->
            val targetMonth = today.minusMonths(offset.toLong())
            val (mStart, mEnd) = monthBounds(targetMonth.year, targetMonth.monthValue)
            val mTx = txs.filter { it.dateMillis in mStart..mEnd && !CategoryDefaults.isIntermediaryTransaction(it) }
            CashFlowMonthRow(
                monthLabel = DateUtils.formatMonthShort(targetMonth),
                income = mTx.filter { it.type == TransactionType.INCOME }.fold(BigDecimal.ZERO) { acc, t -> acc + t.amount },
                expense = mTx.filter { it.type == TransactionType.EXPENSE && !it.isCardBillSettlement }.fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
            )
        }

        AnalyticsSummary(
            periodIncome = pIncome,
            periodExpense = pExpense,
            periodCreditCardSpend = pCardSpend,
            savingsRatePercent = savingsRate,
            isOverspent = isOverspent,
            overspentBy = if (isOverspent) net.abs() else BigDecimal.ZERO,
            expenseDonutSlices = expenseSlices,
            incomeDonutSlices = incomeSlices,
            largestExpenseTitle = largestExp?.title ?: "-",
            largestExpenseAmount = largestExp?.amount ?: BigDecimal.ZERO,
            expenseEntryCount = expenseList.size,
            topPaymentMethodLabel = topExpMethod.first,
            topPaymentMethodShare = topExpMethod.second,
            largestIncomeTitle = largestInc?.title ?: "-",
            largestIncomeAmount = largestInc?.amount ?: BigDecimal.ZERO,
            incomeEntryCount = incomeList.size,
            topIncomeMethodLabel = topIncMethod.first,
            topIncomeMethodShare = topIncMethod.second,
            monthlyTrends = trends,
            totalLoanPrincipalRemaining = loanList.filter { !it.isClosed }.fold(BigDecimal.ZERO) { acc, l -> acc + l.remainingPrincipal },
            totalLoanInterestPaid = loanList.fold(BigDecimal.ZERO) { acc, l -> acc + l.totalInterestPaid }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnalyticsSummary())

    private fun buildDonutSlices(list: List<TransactionEntity>): List<DonutSliceItem> {
        if (list.isEmpty()) return emptyList()
        val distinctParents = list.map { CategoryDefaults.normalizeCategoryName(it.category) }.distinct()
        val useSubcategory = distinctParents.size == 1

        val grouped = list.groupBy { tx ->
            if (useSubcategory && tx.subcategory.isNotBlank()) tx.subcategory.trim()
            else CategoryDefaults.normalizeCategoryName(tx.category)
        }

        val sortedGroups = grouped.map { (name, items) ->
            val sum = items.fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
            val topMethod = items.groupingBy { it.paymentMethod.label }.eachCount().maxByOrNull { it.value }?.key ?: "UPI"
            Triple(name, sum, items.size to topMethod)
        }.sortedByDescending { it.second }

        val topFive = sortedGroups.take(5)
        val remainder = sortedGroups.drop(5)
        val combinedList = if (remainder.isNotEmpty()) {
            val otherSum = remainder.fold(BigDecimal.ZERO) { acc, item -> acc + item.second }
            val otherCount = remainder.sumOf { it.third.first }
            topFive + Triple("Other", otherSum, otherCount to "Mixed")
        } else {
            topFive
        }

        val percentages = CurrencyUtils.largestRemainderPercentages(combinedList.map { it.second })

        return combinedList.mapIndexed { index, item ->
            val colors = if (item.first == "Other") DonutGradientPalette.last()
            else DonutGradientPalette[index % (DonutGradientPalette.size - 1)]

            DonutSliceItem(
                name = item.first,
                amount = item.second,
                percentage = percentages.getOrElse(index) { 0 },
                entryCount = item.third.first,
                topPaymentMethod = item.third.second,
                startColor = colors.first,
                endColor = colors.second
            )
        }
    }

    private fun topPaymentMethod(list: List<TransactionEntity>): Pair<String, Int> {
        if (list.isEmpty()) return "-" to 0
        val counts = list.groupingBy { it.paymentMethod.label }.eachCount()
        val top = counts.maxByOrNull { it.value } ?: return "-" to 0
        val pct = ((top.value.toDouble() / list.size.toDouble()) * 100.0).toInt()
        return top.key to pct
    }

    fun observeAccountHistory(accountId: Long): Flow<List<AccountBalanceHistoryEntity>> = repository.observeAccountHistory(accountId)
    fun observeLoanPayments(loanId: Long): Flow<List<LoanPaymentEntity>> = repository.observeLoanPayments(loanId)
    fun observeCardPayments(cardId: Long): Flow<List<CreditCardPaymentEntity>> = repository.observeCardPayments(cardId)

    // Accounts (Add + Edit + Delete)
    fun addAccount(name: String, type: AccountType, openingBalance: BigDecimal, last4: String) {
        viewModelScope.launch {
            repository.addAccount(name, type, openingBalance, last4)
            _statusMessage.value = "Account '$name' added."
        }
    }

    fun editAccount(account: AccountEntity, name: String, type: AccountType, currentBalance: BigDecimal, last4: String) {
        viewModelScope.launch {
            repository.updateAccount(account, name, type, currentBalance, last4)
            _statusMessage.value = "Account '$name' updated."
        }
    }

    fun deleteAccount(account: AccountEntity) {
        viewModelScope.launch {
            repository.deleteAccount(account)
            _statusMessage.value = "Account '${account.name}' deleted."
        }
    }

    // Transactions (Add + Edit + Delete)
    fun saveTransaction(
        existingId: Long? = null, title: String, amount: BigDecimal, type: TransactionType,
        category: String, subcategory: String, paymentMethod: PaymentMethod, accountId: Long,
        toAccountId: Long? = null, creditCardId: Long? = null, dateMillis: Long,
        notes: String, recurrence: RecurrenceFrequency, isIntermediary: Boolean = false
    ) {
        viewModelScope.launch {
            val cleanNotes = notes.replace(CategoryDefaults.INTERMEDIARY_TAG, "").trim()
            val finalNotes = if (isIntermediary) {
                if (cleanNotes.isBlank()) CategoryDefaults.INTERMEDIARY_TAG else "$cleanNotes ${CategoryDefaults.INTERMEDIARY_TAG}"
            } else cleanNotes

            repository.saveTransaction(
                existingId = existingId,
                title = title,
                amount = amount,
                type = type,
                category = CategoryDefaults.normalizeCategoryName(category),
                subcategory = subcategory.trim(),
                paymentMethod = paymentMethod,
                accountId = accountId,
                toAccountId = toAccountId,
                creditCardId = creditCardId,
                dateMillis = dateMillis,
                notes = finalNotes,
                recurrence = recurrence
            )
            if (accountId > 0L) preferences.setLastUsedAccountId(accountId)
            _statusMessage.value = if (existingId == null) "Entry saved." else "Entry updated."
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(tx)
            _statusMessage.value = "Entry deleted."
        }
    }

    // Categories & Direct Subcategory Addition
    fun addCustomCategory(name: String, isIncome: Boolean, subcategories: List<String>) {
        viewModelScope.launch {
            repository.addCustomCategory(CategoryDefaults.normalizeCategoryName(name), isIncome, subcategories)
            _statusMessage.value = "Category '$name' saved."
        }
    }

    /**
     * Adds one or more new subcategories directly under an existing parent category
     * without requiring the user to recreate the parent category.
     */
    fun addSubcategoryToExistingCategory(parentCategory: String, isIncome: Boolean, newSubcategory: String) {
        val cleanSub = newSubcategory.trim()
        if (cleanSub.isBlank()) return
        viewModelScope.launch {
            val normalizedParent = CategoryDefaults.normalizeCategoryName(parentCategory)
            val existingEntity = customCategories.value.firstOrNull {
                it.isIncome == isIncome && CategoryDefaults.normalizeCategoryName(it.name).equals(normalizedParent, ignoreCase = true)
            }
            if (existingEntity != null) {
                val updatedSubs = (existingEntity.subcategoriesCsv.split(",").map { it.trim() }.filter { it.isNotBlank() } + cleanSub)
                    .distinct()
                repository.deleteCategory(existingEntity)
                repository.addCustomCategory(normalizedParent, isIncome, updatedSubs)
            } else {
                repository.addCustomCategory(normalizedParent, isIncome, listOf(cleanSub))
            }
            _statusMessage.value = "Added '$cleanSub' under $normalizedParent."
        }
    }

    fun deleteCustomCategory(cat: CategoryEntity) {
        viewModelScope.launch {
            repository.deleteCategory(cat)
            _statusMessage.value = "Category removed."
        }
    }

    // Loans & EMIs (Add + Edit + Pay EMI + Delete)
    fun addLoan(
        name: String, lenderName: String, principalAmount: BigDecimal,
        annualInterestRate: BigDecimal, tenureMonths: Int, startDateMillis: Long,
        linkedAccountId: Long?, alreadyPaidEmis: Int = 0
    ) {
        viewModelScope.launch {
            repository.addLoan(name, lenderName, principalAmount, annualInterestRate, tenureMonths, startDateMillis, linkedAccountId, alreadyPaidEmis)
            _statusMessage.value = "Loan '$name' added."
        }
    }

    fun editLoan(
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
        viewModelScope.launch {
            repository.updateLoan(
                loan = loan,
                name = name,
                lenderName = lenderName,
                principalAmount = principalAmount,
                annualInterestRate = annualInterestRate,
                tenureMonths = tenureMonths,
                emisPaidCount = emisPaidCount,
                startDateMillis = startDateMillis,
                nextEmiDateMillis = nextEmiDateMillis,
                linkedAccountId = linkedAccountId
            )
            _statusMessage.value = "Loan '$name' updated."
        }
    }

    fun payLoanEmi(loan: LoanEntity, customAmount: BigDecimal?, accountId: Long?, notes: String) {
        viewModelScope.launch {
            repository.payLoanEmi(loan, customAmount, accountId, notes)
            _statusMessage.value = "EMI recorded."
        }
    }

    fun deleteLoan(loan: LoanEntity) {
        viewModelScope.launch {
            repository.deleteLoan(loan)
            _statusMessage.value = "Loan deleted."
        }
    }

    // Credit Cards (Duplicate protection + Add + Edit + Pay + Delete)
    fun addCreditCard(
        cardName: String,
        bankName: String,
        last4Digits: String,
        creditLimit: BigDecimal,
        outstandingAmount: BigDecimal,
        billingCycleStartDay: Int,
        statementDay: Int,
        paymentDueDay: Int
    ) {
        val duplicate = creditCards.value.any { existing ->
            existing.cardName.equals(cardName.trim(), ignoreCase = true) &&
                existing.bankName.equals(bankName.trim(), ignoreCase = true) &&
                (last4Digits.isBlank() || existing.last4Digits == last4Digits.trim())
        }
        if (duplicate) {
            _statusMessage.value = "Credit card '$cardName' already exists."
            return
        }
        viewModelScope.launch {
            repository.addCreditCard(cardName, bankName, last4Digits, creditLimit, outstandingAmount, billingCycleStartDay, statementDay, paymentDueDay)
            _statusMessage.value = "Credit Card added."
        }
    }

    fun editCreditCard(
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
        viewModelScope.launch {
            repository.updateCreditCard(card, cardName, bankName, last4Digits, creditLimit, outstandingAmount, billingCycleStartDay, statementDay, paymentDueDay)
            _statusMessage.value = "Credit Card updated."
        }
    }

    fun payCreditCardBill(card: CreditCardEntity, amount: BigDecimal, fromAccountId: Long?, notes: String) {
        viewModelScope.launch {
            repository.payCreditCardBill(card, amount, fromAccountId, notes)
            _statusMessage.value = "Card bill settled."
        }
    }

    fun deleteCreditCard(card: CreditCardEntity) {
        viewModelScope.launch {
            repository.deleteCreditCard(card)
            _statusMessage.value = "Credit card deleted."
        }
    }

    // Budgets
    fun saveBudget(category: String, limitAmount: BigDecimal, month: Int, year: Int, alertThresholdPercent: Int) {
        viewModelScope.launch {
            repository.saveBudget(category, limitAmount, month, year, alertThresholdPercent)
            _statusMessage.value = "Budget saved."
        }
    }

    fun deleteBudget(budget: BudgetEntity) {
        viewModelScope.launch {
            repository.deleteBudget(budget)
            _statusMessage.value = "Budget removed."
        }
    }

    suspend fun generatePdfStatement(): File = pdfManager.generateFullReportPdf(settings.value.backupEmail)
    suspend fun getCsvExportData(): String = repository.generateTransactionsCsv()
    suspend fun getJsonBackupData(): String = repository.generateFullBackupJson()

    fun restoreFromBackupJson(json: String) {
        viewModelScope.launch {
            val result = repository.restoreFullBackupJson(json)
            _statusMessage.value = result.getOrElse { "Restore failed" }
        }
    }
}

class MoneyTrackViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MoneyTrackViewModel::class.java)) {
            val db = MoneyTrackDatabase.getInstance(context)
            val repo = MoneyTrackRepository(db)
            val prefs = AppPreferences(context)
            val pdf = PdfExportManager(context, db)
            return MoneyTrackViewModel(repo, prefs, pdf) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
