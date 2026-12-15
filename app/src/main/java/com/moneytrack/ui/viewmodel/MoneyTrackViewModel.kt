package com.moneytrack.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.moneytrack.core.util.DateUtils
import com.moneytrack.data.local.*
import com.moneytrack.domain.model.CategoryDefaults
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate

data class DashboardMetrics(
    val totalBankCash: BigDecimal = BigDecimal.ZERO,
    val unpaidCardDebt: BigDecimal = BigDecimal.ZERO,
    val safeToSpend: BigDecimal = BigDecimal.ZERO,
    val monthlyIncome: BigDecimal = BigDecimal.ZERO,
    val monthlyExpenses: BigDecimal = BigDecimal.ZERO,
    val netMonthlyRemaining: BigDecimal = BigDecimal.ZERO
)

class MoneyTrackViewModel(application: Application) : AndroidViewModel(application) {

    val database: MoneyTrackDatabase = MoneyTrackDatabase.getInstance(application)

    val accounts: StateFlow<List<AccountEntity>> = database.accountDao().observeAllAccounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val transactions: StateFlow<List<TransactionEntity>> = database.transactionDao().observeAllTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val categories: StateFlow<List<CategoryEntity>> = database.categoryDao().observeAllCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val loans: StateFlow<List<LoanEntity>> = database.loanDao().observeAllLoans()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val creditCards: StateFlow<List<CreditCardEntity>> = database.creditCardDao().observeAllCreditCards()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val budgets: StateFlow<List<BudgetEntity>> = database.budgetDao().observeAllBudgets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        accounts,
        creditCards,
        transactions
    ) { accList, cardList, txList ->
        val today = LocalDate.now()
        val startMillis = DateUtils.startOfMonthMillis(today.year, today.monthValue)
        val endMillis = DateUtils.endOfMonthMillis(today.year, today.monthValue)

        val totalCash = accList.fold(BigDecimal.ZERO) { acc, item -> acc + item.currentBalance }
        val cardDebt = cardList.fold(BigDecimal.ZERO) { acc, card -> acc + card.outstandingAmount }

        val periodTxs = txList
            .filter { it.dateMillis in startMillis..endMillis }
            .filterNot { CategoryDefaults.isIntermediaryTransaction(it) }

        val income = periodTxs
            .filter { it.type == TransactionType.INCOME }
            .fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }

        val expenses = periodTxs
            .filter { it.type == TransactionType.EXPENSE && !it.isCardBillSettlement }
            .fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }

        DashboardMetrics(
            totalBankCash = totalCash,
            unpaidCardDebt = cardDebt,
            safeToSpend = totalCash - cardDebt,
            monthlyIncome = income,
            monthlyExpenses = expenses,
            netMonthlyRemaining = income - expenses
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardMetrics()
    )

    fun addAccount(account: AccountEntity) {
        viewModelScope.launch { database.accountDao().insertAccount(account) }
    }

    fun updateAccount(account: AccountEntity) {
        viewModelScope.launch { database.accountDao().updateAccount(account) }
    }

    fun deleteAccount(account: AccountEntity) {
        viewModelScope.launch { database.accountDao().deleteAccount(account) }
    }

    fun addCreditCard(card: CreditCardEntity) {
        viewModelScope.launch { database.creditCardDao().insertCreditCard(card) }
    }

    fun updateCreditCard(card: CreditCardEntity) {
        viewModelScope.launch { database.creditCardDao().updateCreditCard(card) }
    }

    fun deleteCreditCard(card: CreditCardEntity) {
        viewModelScope.launch { database.creditCardDao().deleteCreditCard(card) }
    }

    fun addTransaction(tx: TransactionEntity) {
        viewModelScope.launch { database.recordTransactionAtomic(tx) }
    }

    fun updateTransaction(oldTx: TransactionEntity, newTx: TransactionEntity) {
        viewModelScope.launch { database.updateTransactionAtomic(oldTx, newTx) }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch { database.deleteTransactionAtomic(tx) }
    }

    fun payCreditCardBill(
        fromBankAccountId: Long,
        creditCardId: Long,
        amount: BigDecimal,
        notes: String = "Credit Card Bill Settlement"
    ) {
        if (amount <= BigDecimal.ZERO) return
        viewModelScope.launch {
            database.recordTransactionAtomic(
                TransactionEntity(
                    title = "Credit Card Bill Payment",
                    amount = amount,
                    type = TransactionType.TRANSFER,
                    category = "Credit Card Bill",
                    paymentMethod = PaymentMethod.BANK_TRANSFER,
                    accountId = fromBankAccountId,
                    creditCardId = creditCardId,
                    isCardBillSettlement = true,
                    notes = notes
                )
            )
        }
    }

    fun addCategory(category: CategoryEntity) {
        viewModelScope.launch { database.categoryDao().insertCategory(category) }
    }

    fun updateCategory(category: CategoryEntity) {
        viewModelScope.launch { database.categoryDao().updateCategory(category) }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch { database.categoryDao().deleteCategory(category) }
    }

    fun addLoan(loan: LoanEntity) {
        viewModelScope.launch { database.loanDao().insertLoan(loan) }
    }

    fun updateLoan(loan: LoanEntity) {
        viewModelScope.launch { database.loanDao().updateLoan(loan) }
    }

    fun deleteLoan(loan: LoanEntity) {
        viewModelScope.launch { database.loanDao().deleteLoan(loan) }
    }

    fun addBudget(budget: BudgetEntity) {
        viewModelScope.launch { database.budgetDao().insertBudget(budget) }
    }
}
