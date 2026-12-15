package com.sagarchauhan.moneytrack.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sagarchauhan.moneytrack.data.local.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar

data class DashboardMetrics(
    val totalBankCash: Double = 0.0,
    val unpaidCardDebt: Double = 0.0,
    val safeToSpend: Double = 0.0,
    val monthlyIncome: Double = 0.0,
    val monthlyExpenses: Double = 0.0,
    val netMonthlyRemaining: Double = 0.0
)

class MoneyTrackViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = MoneyTrackDatabase.getInstance(application).financeDao()

    private val monthBounds: Pair<Long, Long> = run {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val start = cal.timeInMillis

        cal.add(Calendar.MONTH, 1)
        cal.add(Calendar.MILLISECOND, -1)
        val end = cal.timeInMillis
        start to end
    }

    val accounts: StateFlow<List<AccountEntity>> = dao.observeAllAccounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val categories: StateFlow<List<CategoryEntity>> = dao.observeAllCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val subCategories: StateFlow<List<SubCategoryEntity>> = dao.observeAllSubCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val transactions: StateFlow<List<TransactionEntity>> = dao.observeAllTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val loans: StateFlow<List<LoanEntity>> = dao.observeAllLoans()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        dao.observeLiquidCash(),
        dao.observeCreditCardLiability(),
        dao.observeMonthlyIncome(monthBounds.first, monthBounds.second),
        dao.observeMonthlyExpenses(monthBounds.first, monthBounds.second)
    ) { cash, cardDebt, income, expenses ->
        DashboardMetrics(
            totalBankCash = cash,
            unpaidCardDebt = cardDebt,
            safeToSpend = cash - cardDebt,
            monthlyIncome = income,
            monthlyExpenses = expenses,
            netMonthlyRemaining = income - expenses
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardMetrics()
    )

    // ==================== ACCOUNT ACTIONS ====================
    fun addAccount(account: AccountEntity) {
        viewModelScope.launch { dao.insertAccount(account) }
    }

    fun updateAccount(account: AccountEntity) {
        viewModelScope.launch { dao.updateAccount(account) }
    }

    fun deleteAccount(account: AccountEntity) {
        viewModelScope.launch { dao.deleteAccount(account) }
    }

    // ==================== CATEGORY ACTIONS ====================
    fun addCategory(name: String, type: TransactionType, iconName: String = "category", colorHex: String = "#C87D4B") {
        viewModelScope.launch {
            dao.insertCategory(CategoryEntity(name = name, type = type, iconName = iconName, colorHex = colorHex))
        }
    }

    fun addSubCategory(categoryId: Long, name: String) {
        viewModelScope.launch {
            dao.insertSubCategory(SubCategoryEntity(categoryId = categoryId, name = name))
        }
    }

    // ==================== TRANSACTION & CREDIT CARD ACTIONS ====================
    fun addTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            dao.recordTransactionAtomic(tx)
        }
    }

    fun updateTransaction(oldTx: TransactionEntity, newTx: TransactionEntity) {
        viewModelScope.launch {
            dao.updateTransactionAtomic(oldTx, newTx)
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            dao.deleteTransactionAtomic(tx)
        }
    }

    fun payCreditCardBill(
        fromBankAccountId: Long,
        creditCardAccountId: Long,
        amount: Double,
        note: String = "Credit Card Bill Payment"
    ) {
        if (amount <= 0.0) return
        viewModelScope.launch {
            dao.recordTransactionAtomic(
                TransactionEntity(
                    title = "Card Bill Payment",
                    amount = amount,
                    type = TransactionType.TRANSFER,
                    accountId = fromBankAccountId,
                    toAccountId = creditCardAccountId,
                    note = note
                )
            )
        }
    }

    // ==================== LOAN & EMI ACTIONS ====================
    fun addLoan(loan: LoanEntity) {
        viewModelScope.launch { dao.insertLoan(loan) }
    }

    fun updateLoan(loan: LoanEntity) {
        viewModelScope.launch { dao.updateLoan(loan) }
    }

    fun deleteLoan(loan: LoanEntity) {
        viewModelScope.launch { dao.deleteLoan(loan) }
    }
}
