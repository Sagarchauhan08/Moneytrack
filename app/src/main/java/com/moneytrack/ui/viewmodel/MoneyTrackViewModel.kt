package com.moneytrack.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.moneytrack.core.util.DateUtils
import com.moneytrack.data.local.AccountBalanceHistoryEntity
import com.moneytrack.data.local.AccountEntity
import com.moneytrack.data.local.AccountType
import com.moneytrack.data.local.BudgetEntity
import com.moneytrack.data.local.CategoryEntity
import com.moneytrack.data.local.CreditCardEntity
import com.moneytrack.data.local.CreditCardPaymentEntity
import com.moneytrack.data.local.InvestmentEntity
import com.moneytrack.data.local.InvestmentType
import com.moneytrack.data.local.LoanEntity
import com.moneytrack.data.local.LoanPaymentEntity
import com.moneytrack.data.local.PaymentMethod
import com.moneytrack.data.local.RecurrenceFrequency
import com.moneytrack.data.local.SavingsGoalEntity
import com.moneytrack.data.local.TransactionEntity
import com.moneytrack.data.local.TransactionType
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
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class DashboardSummary(
    val totalAvailableBalance: BigDecimal = BigDecimal.ZERO,
    val totalMonthlyIncome: BigDecimal = BigDecimal.ZERO,
    val totalMonthlyExpense: BigDecimal = BigDecimal.ZERO,
    val currentSavings: BigDecimal = BigDecimal.ZERO,
    val totalInvestmentsCurrentValue: BigDecimal = BigDecimal.ZERO,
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
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

data class MonthlyTrendPoint(
    val label: String,
    val income: BigDecimal,
    val expense: BigDecimal
)

data class AnalyticsSummary(
    val periodIncome: BigDecimal = BigDecimal.ZERO,
    val periodExpense: BigDecimal = BigDecimal.ZERO,
    val savingsRatePercent: BigDecimal = BigDecimal.ZERO,
    val categorySpending: List<Pair<String, BigDecimal>> = emptyList(),
    val monthlyTrends: List<MonthlyTrendPoint> = emptyList(),
    val totalLoanPrincipalRemaining: BigDecimal = BigDecimal.ZERO,
    val totalLoanInterestPaid: BigDecimal = BigDecimal.ZERO
)

@OptIn(ExperimentalCoroutinesApi::class)
class MoneyTrackViewModel(private val repository: MoneyTrackRepository) : ViewModel() {

    // Theme override: null = follow system, true = dark, false = light
    private val _darkThemeOverride = MutableStateFlow<Boolean?>(null)
    val darkThemeOverride: StateFlow<Boolean?> = _darkThemeOverride.asStateFlow()

    fun toggleTheme() {
        _darkThemeOverride.value = when (_darkThemeOverride.value) {
            null -> true
            true -> false
            false -> null
        }
    }

    // Status message for snackbar feedback
    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    // Core Data StateFlows
    val accounts: StateFlow<List<AccountEntity>> = repository.allAccounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTransactions: StateFlow<List<TransactionEntity>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<CategoryEntity>> = repository.allCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val loans: StateFlow<List<LoanEntity>> = repository.allLoans
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val creditCards: StateFlow<List<CreditCardEntity>> = repository.allCreditCards
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savingsGoals: StateFlow<List<SavingsGoalEntity>> = repository.allSavingsGoals
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val investments: StateFlow<List<InvestmentEntity>> = repository.allInvestments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repository.processDueRecurringTransactions()
        }
    }

    // =========================================================================
    // TRANSACTION FILTERS & SEARCH
    // =========================================================================

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedTypeFilter = MutableStateFlow<TransactionType?>(null)
    val selectedTypeFilter: StateFlow<TransactionType?> = _selectedTypeFilter.asStateFlow()

    private val _selectedCategoryFilter = MutableStateFlow<String?>(null)
    val selectedCategoryFilter: StateFlow<String?> = _selectedCategoryFilter.asStateFlow()

    private val _selectedAccountFilter = MutableStateFlow<Long?>(null)
    val selectedAccountFilter: StateFlow<Long?> = _selectedAccountFilter.asStateFlow()

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateTypeFilter(type: TransactionType?) {
        _selectedTypeFilter.value = type
    }

    fun updateCategoryFilter(category: String?) {
        _selectedCategoryFilter.value = category
    }

    fun updateAccountFilter(accountId: Long?) {
        _selectedAccountFilter.value = accountId
    }

    fun clearTransactionFilters() {
        _searchQuery.value = ""
        _selectedTypeFilter.value = null
        _selectedCategoryFilter.value = null
        _selectedAccountFilter.value = null
    }

    val filteredTransactions: StateFlow<List<TransactionEntity>> = combine(
        allTransactions,
        _searchQuery,
        _selectedTypeFilter,
        _selectedCategoryFilter,
        _selectedAccountFilter
    ) { list, query, typeFilter, catFilter, accFilter ->
        list.filter { tx ->
            val matchesQuery = query.isBlank() ||
                tx.title.contains(query, ignoreCase = true) ||
                tx.category.contains(query, ignoreCase = true) ||
                tx.subcategory.contains(query, ignoreCase = true) ||
                tx.notes.contains(query, ignoreCase = true)

            val matchesType = typeFilter == null || tx.type == typeFilter
            val matchesCategory = catFilter == null || tx.category.equals(catFilter, ignoreCase = true)
            val matchesAccount = accFilter == null || tx.accountId == accFilter || tx.toAccountId == accFilter

            matchesQuery && matchesType && matchesCategory && matchesAccount
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // =========================================================================
    // DASHBOARD SUMMARY
    // =========================================================================

    val dashboardSummary: StateFlow<DashboardSummary> = combine(
        accounts,
        allTransactions,
        loans,
        creditCards,
        combine(savingsGoals, investments) { g, i -> g to i }
    ) { accList, txList, loanList, cardList, (goalList, invList) ->
        val now = LocalDate.now()
        val (monthStart, monthEnd) = DateUtils.monthBoundsMillis(now.year, now.monthValue)

        val totalBalance = accList.fold(BigDecimal.ZERO) { acc, item -> acc + item.currentBalance }

        val monthlyTx = txList.filter { it.dateMillis in monthStart..monthEnd }
        val monthlyIncome = monthlyTx
            .filter { it.type == TransactionType.INCOME }
            .fold(BigDecimal.ZERO) { acc, tx -> acc + tx.amount }
        val monthlyExpense = monthlyTx
            .filter { it.type == TransactionType.EXPENSE }
            .fold(BigDecimal.ZERO) { acc, tx -> acc + tx.amount }

        val totalGoalSavings = goalList.fold(BigDecimal.ZERO) { acc, g -> acc + g.savedAmount }
        val totalInvCurrent = invList.fold(BigDecimal.ZERO) { acc, inv -> acc + inv.currentValue }
        val currentSavingsCombined = totalGoalSavings + totalInvCurrent

        val activeLoans = loanList.filter { !it.isClosed }
        val totalLoansRemaining = activeLoans.fold(BigDecimal.ZERO) { acc, l -> acc + l.remainingPrincipal }
        val totalCardOutstanding = cardList.fold(BigDecimal.ZERO) { acc, c -> acc + c.outstandingAmount }

        val categoryMap = monthlyTx
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.category }
            .mapValues { (_, list) -> list.fold(BigDecimal.ZERO) { acc, t -> acc + t.amount } }

        DashboardSummary(
            totalAvailableBalance = totalBalance,
            totalMonthlyIncome = monthlyIncome,
            totalMonthlyExpense = monthlyExpense,
            currentSavings = currentSavingsCombined,
            totalInvestmentsCurrentValue = totalInvCurrent,
            outstandingLoans = totalLoansRemaining,
            totalCreditCardOutstanding = totalCardOutstanding,
            upcomingEmis = activeLoans.sortedBy { it.nextEmiDateMillis }.take(3),
            recentTransactions = txList.take(6),
            categoryExpenseMap = categoryMap
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardSummary())

    // =========================================================================
    // BUDGETS WITH PREVIOUS-MONTH COMPARISON & ALERTS
    // =========================================================================

    private val _selectedBudgetMonthYear = MutableStateFlow(
        LocalDate.now().let { it.monthValue to it.year }
    )
    val selectedBudgetMonthYear: StateFlow<Pair<Int, Int>> = _selectedBudgetMonthYear.asStateFlow()

    fun setBudgetMonthYear(month: Int, year: Int) {
        _selectedBudgetMonthYear.value = month to year
    }

    val budgetStatusList: StateFlow<List<BudgetStatusItem>> = _selectedBudgetMonthYear
        .flatMapLatest { (month, year) ->
            combine(
                repository.observeBudgetsForMonth(month, year),
                allTransactions
            ) { budgets, txs ->
                val (currStart, currEnd) = DateUtils.monthBoundsMillis(year, month)
                val prevDate = LocalDate.of(year, month, 1).minusMonths(1)
                val (prevStart, prevEnd) = DateUtils.monthBoundsMillis(prevDate.year, prevDate.monthValue)

                val currExpenses = txs.filter { it.type == TransactionType.EXPENSE && it.dateMillis in currStart..currEnd }
                val prevExpenses = txs.filter { it.type == TransactionType.EXPENSE && it.dateMillis in prevStart..prevEnd }

                budgets.map { budget ->
                    val spentCurr = if (budget.category.equals("OVERALL", ignoreCase = true)) {
                        currExpenses.fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
                    } else {
                        currExpenses.filter { it.category.equals(budget.category, ignoreCase = true) }
                            .fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
                    }

                    val spentPrev = if (budget.category.equals("OVERALL", ignoreCase = true)) {
                        prevExpenses.fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
                    } else {
                        prevExpenses.filter { it.category.equals(budget.category, ignoreCase = true) }
                            .fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
                    }

                    val ratio = if (budget.limitAmount > BigDecimal.ZERO) {
                        spentCurr.divide(budget.limitAmount, 4, RoundingMode.HALF_UP).toFloat()
                    } else 0f

                    val thresholdRatio = budget.alertThresholdPercent / 100f

                    BudgetStatusItem(
                        budget = budget,
                        spentThisMonth = spentCurr,
                        spentPreviousMonth = spentPrev,
                        progressRatio = ratio,
                        isAlertTriggered = ratio >= thresholdRatio,
                        isOverBudget = spentCurr > budget.limitAmount
                    )
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // =========================================================================
    // REPORTS & ANALYTICS
    // =========================================================================

    private val _selectedReportPeriod = MutableStateFlow(ReportPeriod.MONTHLY)
    val selectedReportPeriod: StateFlow<ReportPeriod> = _selectedReportPeriod.asStateFlow()

    fun setReportPeriod(period: ReportPeriod) {
        _selectedReportPeriod.value = period
    }

    val analyticsSummary: StateFlow<AnalyticsSummary> = combine(
        allTransactions,
        loans,
        _selectedReportPeriod
    ) { txs, loanList, period ->
        val today = LocalDate.now()
        val (startMillis, endMillis) = when (period) {
            ReportPeriod.DAILY -> {
                val m = DateUtils.toEpochMillis(today)
                m to (m + 86_399_999L)
            }
            ReportPeriod.WEEKLY -> {
                val weekStart = today.minusDays(6)
                DateUtils.toEpochMillis(weekStart) to (DateUtils.toEpochMillis(today) + 86_399_999L)
            }
            ReportPeriod.MONTHLY -> {
                DateUtils.monthBoundsMillis(today.year, today.monthValue)
            }
        }

        val periodTx = txs.filter { it.dateMillis in startMillis..endMillis }
        val pIncome = periodTx.filter { it.type == TransactionType.INCOME }
            .fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
        val pExpense = periodTx.filter { it.type == TransactionType.EXPENSE }
            .fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }

        val savingsRate = if (pIncome > BigDecimal.ZERO) {
            val saved = (pIncome - pExpense).max(BigDecimal.ZERO)
            saved.divide(pIncome, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal("100"))
                .setScale(1, RoundingMode.HALF_UP)
        } else {
            BigDecimal.ZERO
        }

        val catSpending = periodTx
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.category }
            .map { (cat, items) ->
                cat to items.fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
            }
            .sortedByDescending { it.second }

        val monthFormatter = DateTimeFormatter.ofPattern("MMM")
        val trends = (5 downTo 0).map { offset ->
            val targetMonth = today.minusMonths(offset.toLong())
            val (mStart, mEnd) = DateUtils.monthBoundsMillis(targetMonth.year, targetMonth.monthValue)
            val mTx = txs.filter { it.dateMillis in mStart..mEnd }
            val inc = mTx.filter { it.type == TransactionType.INCOME }
                .fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
            val exp = mTx.filter { it.type == TransactionType.EXPENSE }
                .fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
            MonthlyTrendPoint(
                label = targetMonth.format(monthFormatter),
                income = inc,
                expense = exp
            )
        }

        val totalRemainingPrincipal = loanList.filter { !it.isClosed }
            .fold(BigDecimal.ZERO) { acc, l -> acc + l.remainingPrincipal }
        val totalInterestPaid = loanList
            .fold(BigDecimal.ZERO) { acc, l -> acc + l.totalInterestPaid }

        AnalyticsSummary(
            periodIncome = pIncome,
            periodExpense = pExpense,
            savingsRatePercent = savingsRate,
            categorySpending = catSpending,
            monthlyTrends = trends,
            totalLoanPrincipalRemaining = totalRemainingPrincipal,
            totalLoanInterestPaid = totalInterestPaid
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnalyticsSummary())

    // =========================================================================
    // ACTIONS
    // =========================================================================

    fun observeAccountHistory(accountId: Long): Flow<List<AccountBalanceHistoryEntity>> =
        repository.observeAccountHistory(accountId)

    fun observeLoanPayments(loanId: Long): Flow<List<LoanPaymentEntity>> =
        repository.observeLoanPayments(loanId)

    fun observeCardPayments(cardId: Long): Flow<List<CreditCardPaymentEntity>> =
        repository.observeCardPayments(cardId)

    fun addAccount(name: String, type: AccountType, openingBalance: BigDecimal, last4: String) {
        viewModelScope.launch {
            repository.addAccount(name, type, openingBalance, last4)
            _statusMessage.value = "Account '$name' added."
        }
    }

    fun deleteAccount(account: AccountEntity) {
        viewModelScope.launch {
            repository.deleteAccount(account)
            _statusMessage.value = "Account '${account.name}' deleted."
        }
    }

    fun saveTransaction(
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
        viewModelScope.launch {
            repository.saveTransaction(
                existingId = existingId,
                title = title,
                amount = amount,
                type = type,
                category = category,
                subcategory = subcategory,
                paymentMethod = paymentMethod,
                accountId = accountId,
                toAccountId = toAccountId,
                creditCardId = creditCardId,
                dateMillis = dateMillis,
                notes = notes,
                recurrence = recurrence
            )
            _statusMessage.value = if (existingId == null) "Transaction saved." else "Transaction updated."
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(tx)
            _statusMessage.value = "Transaction deleted."
        }
    }

    fun addLoan(
        name: String,
        lenderName: String,
        principalAmount: BigDecimal,
        annualInterestRate: BigDecimal,
        tenureMonths: Int,
        startDateMillis: Long,
        linkedAccountId: Long?
    ) {
        viewModelScope.launch {
            repository.addLoan(
                name, lenderName, principalAmount, annualInterestRate,
                tenureMonths, startDateMillis, linkedAccountId
            )
            _statusMessage.value = "Loan '$name' added."
        }
    }

    fun payLoanEmi(loan: LoanEntityt<BudgetStatusItem>> = combine(
        _selectedBudgetMonthYear.flatMapLatest { (m, y) -> repository.observeBudgetsForMonth(m, y) },
        allTransactions,
        _selectedBudgetMonthYear
    ) { budgets, txs, (month, year) ->
        val curStart = DateUtils.startOfMonthMillis(year, month)
        val curEnd = DateUtils.endOfMonthMillis(year, month)

        val prevDate = LocalDate.of(year, month, 1).minusMonths(1)
        val prevStart = DateUtils.startOfMonthMillis(prevDate.year, prevDate.monthValue)
        val prevEnd = DateUtils.endOfMonthMillis(prevDate.year, prevDate.monthValue)

        val curExpenses = txs.filter { it.type == TransactionType.EXPENSE && it.dateMillis in curStart..curEnd }
        val prevExpenses = txs.filter { it.type == TransactionType.EXPENSE && it.dateMillis in prevStart..prevEnd }

        budgets.map { b ->
            val spentCur = if (b.category == "OVERALL") {
                curExpenses.fold(BigDecimal.ZERO) { acc, tx -> acc + tx.amount }
            } else {
                curExpenses.filter { it.category == b.category }
                    .fold(BigDecimal.ZERO) { acc, tx -> acc + tx.amount }
            }

            val spentPrev = if (b.category == "OVERALL") {
                prevExpenses.fold(BigDecimal.ZERO) { acc, tx -> acc + tx.amount }
            } else {
                prevExpenses.filter { it.category == b.category }
                    .fold(BigDecimal.ZERO) { acc, tx -> acc + tx.amount }
            }

            val ratio = if (b.limitAmount > BigDecimal.ZERO) {
                spentCur.divide(b.limitAmount, 4, RoundingMode.HALF_UP).toFloat()
            } else {
                0f
            }

            val alertRatio = b.alertThresholdPercent / 100f
            BudgetStatusItem(
                budget = b,
                spentThisMonth = spentCur.setScale(2, RoundingMode.HALF_UP),
                spentPreviousMonth = spentPrev.setScale(2, RoundingMode.HALF_UP),
                progressRatio = ratio.coerceIn(0f, 1.5f),
                isAlertTriggered = ratio >= alertRatio,
                isOverBudget = spentCur > b.limitAmount
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Reports & Analytics
    private val _selectedReportPeriod = MutableStateFlow(ReportPeriod.MONTHLY)
    val selectedReportPeriod: StateFlow<ReportPeriod> = _selectedReportPeriod.asStateFlow()

    fun setReportPeriod(period: ReportPeriod) {
        _selectedReportPeriod.value = period
    }

    val analyticsSummary: StateFlow<AnalyticsSummary> = combine(
        allTransactions,
        loans,
        _selectedReportPeriod
    ) { txs, loanList, period ->
        val today = LocalDate.now()
        val (startMillis, endMillis) = when (period) {
            ReportPeriod.DAILY -> DateUtils.toEpochMillis(today) to System.currentTimeMillis()
            ReportPeriod.WEEKLY -> DateUtils.toEpochMillis(today.minusDays(6)) to System.currentTimeMillis()
            ReportPeriod.MONTHLY -> DateUtils.startOfMonthMillis(today.year, today.monthValue) to
                DateUtils.endOfMonthMillis(today.year, today.monthValue)
        }

        val periodTxs = txs.filter { it.dateMillis in startMillis..endMillis }
        val pIncome = periodTxs.filter { it.type == TransactionType.INCOME }
            .fold(BigDecimal.ZERO) { acc, tx -> acc + tx.amount }
        val pExpense = periodTxs.filter { it.type == TransactionType.EXPENSE }
            .fold(BigDecimal.ZERO) { acc, tx -> acc + tx.amount }

        val savingsRate = if (pIncome > BigDecimal.ZERO) {
            ((pIncome - pExpense).divide(pIncome, 4, RoundingMode.HALF_UP) * BigDecimal("100"))
                .setScale(1, RoundingMode.HALF_UP)
        } else {
            BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP)
        }

        val catSpending = periodTxs
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.category }
            .map { (cat, list) ->
                cat to list.fold(BigDecimal.ZERO) { acc, tx -> acc + tx.amount }.setScale(2, RoundingMode.HALF_UP)
            }
            .sortedByDescending { it.second }

        // Last 6 months trend
        val trends = (5 downTo 0).map { offset ->
            val targetMonth = today.minusMonths(offset.toLong())
            val mStart = DateUtils.startOfMonthMillis(targetMonth.year, targetMonth.monthValue)
            val mEnd = DateUtils.endOfMonthMillis(targetMonth.year, targetMonth.monthValue)
            val mTxs = txs.filter { it.dateMillis in mStart..mEnd }
            val inc = mTxs.filter { it.type == TransactionType.INCOME }
                .fold(BigDecimal.ZERO) { acc, tx -> acc + tx.amount }
            val exp = mTxs.filter { it.type == TransactionType.EXPENSE }
                .fold(BigDecimal.ZERO) { acc, tx -> acc + tx.amount }
            val shortLabel = targetMonth.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
            MonthlyTrendPoint(label = shortLabel, income = inc, expense = exp)
        }

        val remainingPrincipal = loanList.filter { !it.isClosed }
            .fold(BigDecimal.ZERO) { acc, l -> acc + l.remainingPrincipal }
        val interestPaid = loanList.fold(BigDecimal.ZERO) { acc, l -> acc + l.totalInterestPaid }

        AnalyticsSummary(
            periodIncome = pIncome.setScale(2, RoundingMode.HALF_UP),
            periodExpense = pExpense.setScale(2, RoundingMode.HALF_UP),
            savingsRatePercent = savingsRate,
            categorySpending = catSpending,
            monthlyTrends = trends,
            totalLoanPrincipalRemaining = remainingPrincipal.setScale(2, RoundingMode.HALF_UP),
            totalLoanInterestPaid = interestPaid.setScale(2, RoundingMode.HALF_UP)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnalyticsSummary())

    // Status message for snackbars / feedback
    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    init {
        viewModelScope.launch {
            repository.processDueRecurringTransactions()
        }
    }

    // Sub-list Observers
    fun observeAccountHistory(accountId: Long): Flow<List<AccountBalanceHistoryEntity>> =
        repository.observeAccountHistory(accountId)

    fun observeLoanPayments(loanId: Long): Flow<List<LoanPaymentEntity>> =
        repository.observeLoanPayments(loanId)

    fun observeCardPayments(cardId: Long): Flow<List<CreditCardPaymentEntity>> =
        repository.observeCardPayments(cardId)

    // Actions
    fun addAccount(name: String, type: AccountType, openingBalance: BigDecimal, last4: String) {
        viewModelScope.launch {
            repository.addAccount(name, type, openingBalance, last4)
            _statusMessage.value = "Account '$name' added"
        }
    }

    fun deleteAccount(account: AccountEntity) {
        viewModelScope.launch {
            repository.deleteAccount(account)
            _statusMessage.value = "Account deleted"
        }
    }

    fun saveTransaction(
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
        viewModelScope.launch {
            repository.saveTransaction(
                existingId = existingId,
                title = title,
                amount = amount,
                type = type,
                category = category,
                subcategory = subcategory,
                paymentMethod = paymentMethod,
                accountId = accountId,
                toAccountId = toAccountId,
                creditCardId = creditCardId,
                dateMillis = dateMillis,
                notes = notes,
                recurrence = recurrence
            )
            _statusMessage.value = if (existingId != null && existingId > 0L) {
                "Transaction updated"
            } else {
                "Transaction saved"
            }
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(tx)
            _statusMessage.value = "Transaction deleted"
        }
    }

    fun addLoan(
        name: String,
        lenderName: String,
        principalAmount: BigDecimal,
        annualInterestRate: BigDecimal,
        tenureMonths: Int,
        startDateMillis: Long,
        linkedAccountId: Long?
    ) {
        viewModelScope.launch {
            repository.addLoan(
                name = name,
                lenderName = lenderName,
                principalAmount = principalAmount,
                annualInterestRate = annualInterestRate,
                tenureMonths = tenureMonths,
                startDateMillis = startDateMillis,
                linkedAccountId = linkedAccountId
            )
            _statusMessage.value = "Loan '$name' added"
        }
    }

    fun payLoanEmi(loan: LoanEntity, customAmount: BigDecimal?, accountId: Long?, notes: String) {
        viewModelScope.launch {
            repository.recordLoanEmiPayment(
                loan = loan,
                customAmount = customAmount,
                deductFromAccountId = accountId,
                notes = notes
            )
            _statusMessage.value = "EMI recorded for ${loan.name}"
        }
    }

    fun deleteLoan(loan: LoanEntity) {
        viewModelScope.launch {
            repository.deleteLoan(loan)
            _statusMessage.value = "Loan removed"
        }
    }

    fun addCreditCard(
        cardName: String,
        bankName: String,
        las
