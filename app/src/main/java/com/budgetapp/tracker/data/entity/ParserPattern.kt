package com.budgetapp.tracker.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Customizable regex patterns per banking/payment app or SMS sender.
 * Edit these from Settings to match your local bank notification formats.
 */
@Entity(tableName = "parser_patterns")
data class ParserPattern(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sourceName: String,
    val packageName: String? = null,
    val smsSenderPattern: String? = null,
    val amountRegex: String,
    val merchantRegex: String? = null,
    val debitKeywords: String = "debited,paid,sent,withdrawn,spent,purchase",
    val creditKeywords: String = "credited,received,deposited,refund",
    val enabled: Boolean = true
)
