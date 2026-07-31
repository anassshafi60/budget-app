package com.budgetapp.tracker.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val amount: Double,
    val direction: TransactionDirection,
    val source: String,
    val category: String = DEFAULT_CATEGORY,
    val note: String? = null,
    val merchant: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val isManual: Boolean = false,
    val rawText: String? = null,
    val pendingPurpose: Boolean = false
) {
    companion object {
        const val DEFAULT_CATEGORY = "Uncategorized"
    }
}
