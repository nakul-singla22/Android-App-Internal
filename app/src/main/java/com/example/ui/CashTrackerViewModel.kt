package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CashTransaction
import com.example.data.CashTransactionRepository
import com.example.data.TransactionType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class Screen {
    HOME,
    HISTORY,
    ADD,
    EDIT,
    SUMMARY
}

class CashTrackerViewModel(private val repository: CashTransactionRepository) : ViewModel() {

    private val _currentScreen = MutableStateFlow(Screen.HOME)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    private val _selectedTransaction = MutableStateFlow<CashTransaction?>(null)
    val selectedTransaction: StateFlow<CashTransaction?> = _selectedTransaction.asStateFlow()

    // Search and filter states
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filterType = MutableStateFlow<String?>(null) // null, "DEPOSIT", "WITHDRAWAL"
    val filterType: StateFlow<String?> = _filterType.asStateFlow()

    private val _startDateFilter = MutableStateFlow<Long?>(null)
    val startDateFilter: StateFlow<Long?> = _startDateFilter.asStateFlow()

    private val _endDateFilter = MutableStateFlow<Long?>(null)
    val endDateFilter: StateFlow<Long?> = _endDateFilter.asStateFlow()

    val allTransactions: StateFlow<List<CashTransaction>> = repository.allTransactions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Derived filtered transactions
    val filteredTransactions: StateFlow<List<CashTransaction>> = combine(
        allTransactions,
        _searchQuery,
        _filterType,
        _startDateFilter,
        _endDateFilter
    ) { transactions, query, type, start, end ->
        transactions.filter { tx ->
            val matchesQuery = query.isEmpty() || 
                    tx.personName.contains(query, ignoreCase = true) || 
                    (tx.note?.contains(query, ignoreCase = true) == true)
            val matchesType = type == null || tx.transactionType == type
            
            val matchesDateRange = if (start != null && end != null) {
                tx.date in start..end
            } else if (start != null) {
                tx.date >= start
            } else if (end != null) {
                tx.date <= end
            } else {
                true
            }

            matchesQuery && matchesType && matchesDateRange
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Calculations derived reactively!
    val balanceState: StateFlow<BalanceSummary> = allTransactions
        .combine(filteredTransactions) { all, _ ->
            calculateBalanceSummary(all)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BalanceSummary())

    fun navigateTo(screen: Screen, transaction: CashTransaction? = null) {
        _selectedTransaction.value = transaction
        _currentScreen.value = screen
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilterType(type: String?) {
        _filterType.value = type
    }

    fun setDateFilter(start: Long?, end: Long?) {
        _startDateFilter.value = start
        _endDateFilter.value = end
    }

    fun clearFilters() {
        _searchQuery.value = ""
        _filterType.value = null
        _startDateFilter.value = null
        _endDateFilter.value = null
    }

    fun addTransaction(name: String, amount: Double, type: TransactionType, date: Long, note: String?) {
        viewModelScope.launch {
            repository.insert(
                CashTransaction(
                    personName = name,
                    amount = amount,
                    transactionType = type.name,
                    date = date,
                    note = note?.takeIf { it.isNotBlank() }
                )
            )
            _currentScreen.value = Screen.HOME
        }
    }

    fun updateTransaction(id: Int, name: String, amount: Double, type: TransactionType, date: Long, note: String?) {
        viewModelScope.launch {
            val existing = repository.getById(id)
            if (existing != null) {
                repository.update(
                    existing.copy(
                        personName = name,
                        amount = amount,
                        transactionType = type.name,
                        date = date,
                        note = note?.takeIf { it.isNotBlank() },
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
            _currentScreen.value = Screen.HOME
        }
    }

    fun deleteTransaction(transaction: CashTransaction) {
        viewModelScope.launch {
            repository.delete(transaction)
            _currentScreen.value = Screen.HOME
        }
    }

    private fun calculateBalanceSummary(transactions: List<CashTransaction>): BalanceSummary {
        var deposits = 0.0
        var withdrawals = 0.0
        transactions.forEach { tx ->
            if (tx.transactionType == TransactionType.DEPOSIT.name) {
                deposits += tx.amount
            } else {
                withdrawals += tx.amount
            }
        }
        val net = deposits - withdrawals
        return BalanceSummary(
            totalDeposits = deposits,
            totalWithdrawals = withdrawals,
            netBalance = net,
            count = transactions.size
        )
    }
}

data class BalanceSummary(
    val totalDeposits: Double = 0.0,
    val totalWithdrawals: Double = 0.0,
    val netBalance: Double = 0.0,
    val count: Int = 0
)

class CashTrackerViewModelFactory(private val repository: CashTransactionRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CashTrackerViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return CashTrackerViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
