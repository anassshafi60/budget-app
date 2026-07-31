package com.budgetapp.tracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.budgetapp.tracker.data.entity.Transaction
import com.budgetapp.tracker.data.entity.TransactionDirection
import com.budgetapp.tracker.data.repository.TransactionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditTransactionUiState(
    val id: Long = 0,
    val amount: String = "",
    val direction: TransactionDirection = TransactionDirection.SPENT,
    val source: String = "",
    val category: String = Transaction.DEFAULT_CATEGORY,
    val note: String = "",
    val merchant: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val isNew: Boolean = true,
    val isSaving: Boolean = false,
    val saveComplete: Boolean = false,
    val error: String? = null
)

class EditTransactionViewModel(
    private val repository: TransactionRepository,
    private val transactionId: Long?
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditTransactionUiState(isNew = transactionId == null))
    val uiState: StateFlow<EditTransactionUiState> = _uiState.asStateFlow()

    init {
        if (transactionId != null) {
            loadTransaction(transactionId)
        }
    }

    private fun loadTransaction(id: Long) {
        viewModelScope.launch {
            val transaction = repository.getTransaction(id) ?: return@launch
            _uiState.update {
                it.copy(
                    id = transaction.id,
                    amount = transaction.amount.toString(),
                    direction = transaction.direction,
                    source = transaction.source,
                    category = transaction.category,
                    note = transaction.note.orEmpty(),
                    merchant = transaction.merchant.orEmpty(),
                    timestamp = transaction.timestamp,
                    isNew = false
                )
            }
        }
    }

    fun updateAmount(value: String) = _uiState.update { it.copy(amount = value) }
    fun updateDirection(value: TransactionDirection) = _uiState.update { it.copy(direction = value) }
    fun updateSource(value: String) = _uiState.update { it.copy(source = value) }
    fun updateCategory(value: String) = _uiState.update { it.copy(category = value) }
    fun updateNote(value: String) = _uiState.update { it.copy(note = value) }
    fun updateMerchant(value: String) = _uiState.update { it.copy(merchant = value) }
    fun updateTimestamp(value: Long) = _uiState.update { it.copy(timestamp = value) }

    fun save() {
        val state = _uiState.value
        val amount = state.amount.toDoubleOrNull()
        if (amount == null || amount <= 0) {
            _uiState.update { it.copy(error = "Enter a valid amount") }
            return
        }
        if (state.source.isBlank()) {
            _uiState.update { it.copy(error = "Enter a source") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            val transaction = Transaction(
                id = state.id,
                amount = amount,
                direction = state.direction,
                source = state.source.trim(),
                category = state.category.ifBlank { Transaction.DEFAULT_CATEGORY },
                note = state.note.ifBlank { null },
                merchant = state.merchant.ifBlank { null },
                timestamp = state.timestamp,
                isManual = state.isNew,
                pendingPurpose = false
            )
            if (state.isNew) {
                repository.insertTransaction(transaction)
            } else {
                repository.updateTransaction(transaction)
            }
            _uiState.update { it.copy(isSaving = false, saveComplete = true) }
        }
    }

    fun clearError() = _uiState.update { it.copy(error = null) }
}

class EditTransactionViewModelFactory(
    private val repository: TransactionRepository,
    private val transactionId: Long?
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(EditTransactionViewModel::class.java)) {
            return EditTransactionViewModel(repository, transactionId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
