package com.budgetapp.tracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.budgetapp.tracker.data.entity.Transaction
import com.budgetapp.tracker.data.repository.TransactionRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

data class HistoryUiState(
    val transactions: List<Transaction> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: String = "",
    val categories: List<String> = emptyList(),
    val startDate: Long? = null,
    val endDate: Long? = null,
    val isLoading: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(
    private val repository: TransactionRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedCategory = MutableStateFlow("")
    private val startDate = MutableStateFlow<Long?>(null)
    private val endDate = MutableStateFlow<Long?>(null)

    val uiState: StateFlow<HistoryUiState> = combine(
        searchQuery,
        selectedCategory,
        startDate,
        endDate,
        repository.getAllCategories()
    ) { query, category, start, end, categories ->
        FilterParams(query, category, start, end, categories)
    }.flatMapLatest { params ->
        val startTime = params.start ?: 0L
        val endTime = params.end ?: Long.MAX_VALUE
        combine(
            repository.getFilteredTransactions(
                params.query,
                params.category,
                startTime,
                endTime
            )
        ) { transactions ->
            HistoryUiState(
                transactions = transactions,
                searchQuery = params.query,
                selectedCategory = params.category,
                categories = params.categories,
                startDate = params.start,
                endDate = params.end,
                isLoading = false
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HistoryUiState())

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setCategoryFilter(category: String) {
        selectedCategory.value = category
    }

    fun setDateRange(start: Long?, end: Long?) {
        startDate.value = start
        endDate.value = end
    }

    fun clearFilters() {
        searchQuery.value = ""
        selectedCategory.value = ""
        startDate.value = null
        endDate.value = null
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction)
        }
    }

    private data class FilterParams(
        val query: String,
        val category: String,
        val start: Long?,
        val end: Long?,
        val categories: List<String>
    )
}

class HistoryViewModelFactory(
    private val repository: TransactionRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HistoryViewModel::class.java)) {
            return HistoryViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
