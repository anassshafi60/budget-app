package com.budgetapp.tracker

import android.app.Application
import com.budgetapp.tracker.data.database.BudgetDatabase
import com.budgetapp.tracker.data.repository.TransactionRepository
import com.budgetapp.tracker.service.PurposePromptManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BudgetApp : Application() {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database by lazy { BudgetDatabase.getInstance(this) }

    val repository by lazy {
        TransactionRepository(
            database.transactionDao(),
            database.parserPatternDao()
        )
    }

    val purposePromptManager by lazy { PurposePromptManager(this, repository) }

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            BudgetDatabase.seedDefaultPatternsIfNeeded(this@BudgetApp)
        }
    }
}
