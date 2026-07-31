package com.budgetapp.tracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.budgetapp.tracker.data.repository.MonthlyReport
import com.budgetapp.tracker.data.repository.TransactionRepository
import com.budgetapp.tracker.data.repository.WeeklyReport
import com.budgetapp.tracker.data.repository.YearlyReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReportsUiState(
    val weekly: WeeklyReport? = null,
    val monthly: MonthlyReport? = null,
    val yearly: YearlyReport? = null,
    val isLoading: Boolean = true,
    val selectedTab: ReportTab = ReportTab.WEEKLY
)

enum class ReportTab { WEEKLY, MONTHLY, YEARLY }

class ReportsViewModel(
    private val repository: TransactionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReportsUiState())
    val uiState: StateFlow<ReportsUiState> = _uiState.asStateFlow()

    init {
        loadReports()
    }

    fun loadReports() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val weekly = repository.getWeeklySpending()
            val monthly = repository.getMonthlyReport()
            val yearly = repository.getYearlyReport()
            _uiState.update {
                it.copy(
                    weekly = weekly,
                    monthly = monthly,
                    yearly = yearly,
                    isLoading = false
                )
            }
        }
    }

    fun selectTab(tab: ReportTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }
}

class ReportsViewModelFactory(
    private val repository: TransactionRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ReportsViewModel::class.java)) {
            return ReportsViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
