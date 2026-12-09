package com.moneytrack.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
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
import com.moneytrack.data.preferences.AppPreferences
import com.moneytrack.data.preferences.AppThemeMode
import com.moneytrack.data.preferences.CalendarSpanMode
import com.moneytrack.data.preferences.UserSettingsState
import com.moneytrack.data.repository.MoneyTrackRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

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
    val categoryExpenseMap: Map<String, BigDecimal> = emptyMap()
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

data class MonthlyTrendPoint(
    val label: String,
    val income: BigDecimal,
    val expense: BigDecimal
)

data class AnalyticsSummary(
    val periodIncome: BigDecimal = BigDecimal.ZERO,
    val periodExpense: BigDecimal = BigDecimal.ZERO,
    val periodCreditCardSpend: BigDecimal = BigDecimal.ZERO,
    val savingsRatePercent: BigDecimal = BigDecimal.ZERO,
    val categorySpending: List<Pair<String, BigDecimal>> = emptyList(),
    val monthlyTrends: List<MonthlyTrendPoint> = emptyList(),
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

    fun setThemeMode(mode: AppThemeMode) = preferences.setThemeMode(mode)
    fun setAccentColor(color: AppAccentColor) = preferences.setAccentColor(color)
    fun setBlurIntensity(value: Float) = preferences.setBlurIntensity(value)
    fun togglePrivacyMask() = preferences.togglePrivacyMask()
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

    val accounts: StateFlow<List<AccountEntity>> = repository.allAccounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTransactions: StateFlow<List<TransactionEntity>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customCategories: StateFlow<List<CategoryEntity>> = repository.allCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val loans: StateFlow<List<LoanEntity>> = repository.allLoans
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val creditCards: StateFlow<List<CreditCardEntity>> = repository.allCreditCards
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch { repository.processDueRecurringTransactions() }
    }

    // Calendar Hub State
    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _focusedYearMonth = MutableStateFlow(YearMonth.now())
    val focusedYearMonth: StateFlow<YearMonth> = _focusedYearMonth.asStateFlow()

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
        _focusedYearMonth.value = YearMonth.from(date)
    }

    fun changeFocusedMonth(deltaMonths: Long) {
        val next = _focusedYearMonth.value.plusMonths(deltaMonths)
        _focusedYearMonth.value = next
    }

    val calendarDaySummaries: StateFlow> = allTransactions
        .combine(_selectedDate) { txs, _ ->
            val zone = ZoneId.systemDefault()
            txs.groupBy { Instant.ofEpochMilli(it.dateMillis).atZone(zone).toLocalDate() }
                .mapValues { (date, list) ->
                    var inc = BigDecimal.ZERO
                    var exp = BigDecimal.ZERO
                    var cc = BigDecimal.ZERO
                    var trf = BigDecimal.ZERO
                    for (t in list) {
                        when {
                            t.isCardBillSettlement -> trf += t.amount
                            t.type == TransactionType.INCOME -> inc += t.amount
                            t.type == TransactionType.EXPENSE && t.paymentMethod == PaymentMethod.CREDIT_CARD -> {
                                exp += t.amount
                                cc += t.amount
                            }
                            t.type == TransactionType.EXPENSE -> exp += t.amount
                            t.type == TransactionType.TRANSFER -> trf += t.amount
                        }
                    }
                    CalendarDaySummary(
                        date = date,
                        income = inc,
                        expense = exp,
                        creditCardSpend = cc,
                        transferAmount = trf,
                        entryCount = list.size
                    )
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val selectedDateTransactions: StateFlow<List<TransactionEntity>> = combine(
        allTransactions, _selectedDate
    ) { txs, date ->
        val zone = ZoneId.systemDefault()
        txs.filter { Instant.ofEpochMilli(it.dateMillis).atZone(zone).toLocalDate() == date }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Search & Filters
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedTypeFilter = MutableStateFlow<TransactionType?>(null)
    val selectedTypeFilter: StateFlow<TransactionType?> = _selectedTypeFilter.asStateFlow()

    private val _selectedAccountFilter = MutableStateFlow<Long?>(null)
    val selectedAccountFilter: StateFlow<Long?> = _selectedAccountFilter.asStateFlow()

    fun updateSearchQuery(query: String) { _searchQuery.value = query }
    fun updateTypeFilter(type: TransactionType?) { _selectedTypeFilter.value = type }
    fun updateAccountFilter(accountId: Long?) { _selectedAccountFilter.value = accountId }
    fun clearTransactionFilters() {
        _searchQuery.value = ""
        _selectedTypeFilter.value = null
        _selectedAccountFilter.value = null
    }

    val filteredTransactions: StateFlow<List<TransactionEntity>> = combine(
        allTransactions, _searchQuery, _selectedTypeFilter, _selectedAccountFilter
    ) { list, query, typeFilter, accFilter ->
        list.filter { tx ->
            val matchesQuery = query.isBlank() ||
                tx.title.contains(query, ignoreCase = true) ||
                tx.category.contains(query, ignoreCase = true) ||
                tx.subcategory.contains(query, ignoreCase = true) ||
                tx.notes.contains(query, ignoreCase = true)
            val matchesType = typeFilter == null || tx.type == typeFilter
            val matchesAccount = accFilter == null || tx.accountId == accFilter || tx.toAccountId == accFilter
            matchesQuery && matchesType && matchesAccount
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun monthBounds(year: Int, month: Int): Pair<Long, Long> {
        val firstDay = LocalDate.of(year, month, 1)
        return DateUtils.toEpochMillis(firstDay) to (DateUtils.toEpochMillis(firstDay.plusMonths(1)) - 1L)
    }

    val dashboardSummary: StateFlow<DashboardSummary> = combine(
        accounts, allTransactions, loans, creditCards
    ) { accList, txList, loanList, cardList ->
        val now = LocalDate.now()
        val (monthStart, monthEnd) = monthBounds(now.year, now.monthValue)
        val totalBalance = accList.fold(BigDecimal.ZERO) { acc, item -> acc + item.currentBalance }
        val monthlyTx = txList.filter { it.dateMillis in monthStart..monthEnd }
        val monthlyIncome = monthlyTx.filter { it.type == TransactionType.INCOME }
            .fold(BigDecimal.ZERO) { acc, tx -> acc + tx.amount }
        val monthlyExpense = monthlyTx.filter { it.type == TransactionType.EXPENSE && !it.isCardBillSettlement }
            .fold(BigDecimal.ZERO) { acc, tx -> acc + tx.amount }
        val activeLoans = loanList.filter { !it.isClosed }
        val categoryMap = monthlyTx.filter { it.type == TransactionType.EXPENSE && !it.isCardBillSettlement }
            .groupBy { it.category }.mapValues { (_, list) -> list.fold(BigDecimal.ZERO) { acc, t -> acc + t.amount } }

        DashboardSummary(
            totalAvailableBalance = totalBalance,
            totalMonthlyIncome = monthlyIncome,
            totalMonthlyExpense = monthlyExpense,
            netSavingsThisMonth = monthlyIncome - monthlyExpense,
            outstandingLoans = activeLoans.fold(BigDecimal.ZERO) { acc, l -> acc + l.remainingPrincipal },
            totalCreditCardOutstanding = cardList.fold(BigDecimal.ZERO) { acc, c -> acc + c.outstandingAmount },
            upcomingEmis = activeLoans.sortedBy { it.nextEmiDateMillis }.take(3),
            recentTransactions = txList.take(8),
            categoryExpenseMap = categoryMap
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardSummary())

    // Budgets
    private val _selectedBudgetMonthYear = MutableStateFlow(LocalDate.now().let { it.monthValue to it.year })
    val selectedBudgetMonthYear: StateFlow<Pair<Int, Int>> = _selectedBudgetMonthYear.asStateFlow()
    fun setBudgetMonthYear(month: Int, year: Int) { _selectedBudgetMonthYear.value = month to year }

    val budgetStatusList: StateFlow<List<BudgetStatusItem>> = _selectedBudgetMonthYear
        .flatMapLatest { (month, year) ->
            combine(repository.observeBudgetsForMonth(month, year), allTransactions) { budgets, txs ->
                val (currStart, currEnd) = monthBounds(year, month)
                val prevDate = LocalDate.of(year, month, 1).minusMonths(1)
                val (prevStart, prevEnd) = monthBounds(prevDate.year, prevDate.monthValue)
                val currExpenses = txs.filter { it.type == TransactionType.EXPENSE && !it.isCardBillSettlement && it.dateMillis in currStart..currEnd }
                val prevExpenses = txs.filter { it.type == TransactionType.EXPENSE && !it.isCardBillSettlement && it.dateMillis in prevStart..prevEnd }

                budgets.map { budget ->
                    val spentCurr = if (budget.category.equals("OVERALL", ignoreCase = true)) {
                        currExpenses.fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
                    } else {
                        currExpenses.filter { it.category.equals(budget.category, ignoreCase = true) }.fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
                    }
                    val spentPrev = if (budget.category.equals("OVERALL", ignoreCase = true)) {
                        prevExpenses.fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
                    } else {
                        prevExpenses.filter { it.category.equals(budget.category, ignoreCase = true) }.fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
                    }
                    val ratio = if (budget.limitAmount > BigDecimal.ZERO) spentCurr.divide(budget.limitAmount, 4, RoundingMode.HALF_UP).toFloat() else 0f
                    BudgetStatusItem(
                        budget = budget, spentThisMonth = spentCurr, spentPreviousMonth = spentPrev,
                        progressRatio = ratio, isAlertTriggered = ratio >= (budget.alertThresholdPercent / 100f),
                        isOverBudget = spentCurr > budget.limitAmount
                    )
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Reports & Analytics
    private val _selectedReportPeriod = MutableStateFlow(ReportPeriod.MONTHLY)
    val selectedReportPeriod: StateFlow<ReportPeriod> = _selectedReportPeriod.asStateFlow()
    fun setReportPeriod(period: ReportPeriod) { _selectedReportPeriod.value = period }

    val analyticsSummary: StateFlow<AnalyticsSummary> = combine(
        allTransactions, loans, _selectedReportPeriod
    ) { txs, loanList, period ->
        val today = LocalDate.now()
        val (startMillis, endMillis) = when (period) {
            ReportPeriod.WEEKLY -> DateUtils.toEpochMillis(today.minusDays(6)) to (DateUtils.toEpochMillis(today) + 86_399_999L)
            ReportPeriod.MONTHLY -> monthBounds(today.year, today.monthValue)
            ReportPeriod.QUARTERLY -> DateUtils.toEpochMillis(today.minusMonths(3).withDayOfMonth(1)) to (DateUtils.toEpochMillis(today) + 86_399_999L)
            ReportPeriod.YEARLY -> DateUtils.toEpochMillis(today.withDayOfYear(1)) to (DateUtils.toEpochMillis(today) + 86_399_999L)
        }
        val periodTx = txs.filter { it.dateMillis in startMillis..endMillis }
        val pIncome = periodTx.filter { it.type == TransactionType.INCOME }.fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
        val pExpense = periodTx.filter { it.type == TransactionType.EXPENSE && !it.isCardBillSettlement }.fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
        val pCardSpend = periodTx.filter { it.type == TransactionType.EXPENSE && it.paymentMethod == PaymentMethod.CREDIT_CARD }.fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
        val savingsRate = if (pIncome > BigDecimal.ZERO) {
            (pIncome - pExpense).max(BigDecimal.ZERO).divide(pIncome, 4, RoundingMode.HALF_UP).multiply(BigDecimal("100")).setScale(1, RoundingMode.HALF_UP)
        } else BigDecimal.ZERO

        val catSpending = periodTx.filter { it.type == TransactionType.EXPENSE && !it.isCardBillSettlement }
            .groupBy { it.category }.map { (cat, items) -> cat to items.fold(BigDecimal.ZERO) { acc, t -> acc + t.amount } }
            .sortedByDescending { it.second }

        val monthFormatter = DateTimeFormatter.ofPattern("MMM")
        val trends = (5 downTo 0).map { offset ->
            val targetMonth = today.minusMonths(offset.toLong())
            val (mStart, mEnd) = monthBounds(targetMonth.year, targetMonth.monthValue)
            val mTx = txs.filter { it.dateMillis in mStart..mEnd }
            MonthlyTrendPoint(
                label = targetMonth.format(monthFormatter),
                income = mTx.filter { it.type == TransactionType.INCOME }.fold(BigDecimal.ZERO) { acc, t -> acc + t.amount },
                expense = mTx.filter { it.type == TransactionType.EXPENSE && !it.isCardBillSettlement }.fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
            )
        }

        AnalyticsSummary(
            periodIncome = pIncome, periodExpense = pExpense, periodCreditCardSpend = pCardSpend,
            savingsRatePercent = savingsRate, categorySpending = catSpending, monthlyTrends = trends,
            totalLoanPrincipalRemaining = loanList.filter { !it.isClosed }.fold(BigDecimal.ZERO) { acc, l -> acc + l.remainingPrincipal },
            totalLoanInterestPaid = loanList.fold(BigDecimal.ZERO) { acc, l -> acc + l.totalInterestPaid }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnalyticsSummary())

    fun observeAccountHistory(accountId: Long): Flow<List<AccountBalanceHistoryEntity>> = repository.observeAccountHistory(accountId)
    fun observeLoanPayments(loanId: Long): Flow<List<LoanPaymentEntity>> = repository.observeLoanPayments(loanId)
    fun observeCardPayments(cardId: Long): Flow<List<CreditCardPaymentEntity>> = repository.observeCardPayments(cardId)

    fun addAccount(name: String, type: AccountType, openingBalance: BigDecimal, last4: String) {
        viewModelScope.launch { repository.addAccount(name, type, openingBalance, last4); _statusMessage.value = "Account '$name' added." }
    }

    fun deleteAccount(account: AccountEntity) {
        viewModelScope.launch { repository.deleteAccount(account); _statusMessage.value = "Account '${account.name}' deleted." }
    }

    fun saveTransaction(
        existingId: Long? = null, title: String, amount: BigDecimal, type: TransactionType,
        category: String, subcategory: String, paymentMethod: PaymentMethod, accountId: Long,
        toAccountId: Long? = null, creditCardId: Long? = null, dateMillis: Long,
        notes: String, recurrence: RecurrenceFrequency
    ) {
        viewModelScope.launch {
            repository.saveTransaction(existingId, title, amount, type, category, subcategory, paymentMethod, accountId, toAccountId, creditCardId, dateMillis, notes, recurrence)
            _statusMessage.value = if (existingId == null) "Entry saved." else "Entry updated."
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch { repository.deleteTransaction(tx); _statusMessage.value = "Entry deleted." }
    }

    fun addCustomCategory(name: String, isIncome: Boolean, subcategories: List<String>) {
        viewModelScope.launch {
            repository.addCustomCategory(name, isIncome, subcategories)
            _statusMessage.value = "Category '$name' added."
        }
    }

    fun deleteCustomCategory(cat: CategoryEntity) {
        viewModelScope.launch { repository.deleteCategory(cat); _statusMessage.value = "Category removed." }
    }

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

    fun payLoanEmi(loan: LoanEntity, customAmount: BigDecimal?, accountId: Long?, notes: String) {
        viewModelScope.launch { repository.payLoanEmi(loan, customAmount, accountId, notes); _statusMessage.value = "EMI recorded." }
    }

    fun deleteLoan(loan: LoanEntity) {
        viewModelScope.launch { repository.deleteLoan(loan); _statusMessage.value = "Loan deleted." }
    }

    fun addCreditCard(cardName: String, bankName: String, last4Digits: String, creditLimit: BigDecimal, outstandingAmount: BigDecimal, billingCycleStartDay: Int, statementDay: Int, paymentDueDay: Int) {
        viewModelScope.launch { repository.addCreditCard(cardName, bankName, last4Digits, creditLimit, outstandingAmount, billingCycleStartDay, statementDay, paymentDueDay); _statusMessage.value = "Credit Card added." }
    }

    fun payCreditCardBill(card: CreditCardEntity, amount: BigDecimal, fromAccountId: Long?, notes: String) {
        viewModelScope.launch { repository.payCreditCardBill(card, amount, fromAccountId, notes); _statusMessage.value = "Card bill settled (no double-counting)." }
    }

    fun deleteCreditCard(card: CreditCardEntity) {
        viewModelScope.launch { repository.deleteCreditCard(card); _statusMessage.value = "Credit card deleted." }
    }

    fun saveBudget(category: String, limitAmount: BigDecimal, month: Int, year: Int, alertThresholdPercent: Int) {
        viewModelScope.launch { repository.saveBudget(category, limitAmount, month, year, alertThresholdPercent); _statusMessage.value = "Budget saved." }
    }

    fun deleteBudget(budget: BudgetEntity) {
        viewModelScope.launch { repository.deleteBudget(budget); _statusMessage.value = "Budget removed." }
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
// END
