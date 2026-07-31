package com.budgetapp.tracker.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput
import com.budgetapp.tracker.BudgetApp
import com.budgetapp.tracker.data.entity.Transaction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PurposeActionReceiver : BroadcastReceiver() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as BudgetApp
        val transactionId = intent.getLongExtra(PurposePromptManager.EXTRA_TRANSACTION_ID, -1)
        if (transactionId < 0) return

        when (intent.action) {
            ACTION_SET_CATEGORY -> {
                val category = intent.getStringExtra(PurposePromptManager.EXTRA_CATEGORY)
                    ?: Transaction.DEFAULT_CATEGORY
                assignCategory(app, context, transactionId, category)
            }
            ACTION_CUSTOM_INPUT -> {
                val results = RemoteInput.getResultsFromIntent(intent)
                val category = results?.getCharSequence(PurposePromptManager.KEY_CATEGORY_INPUT)?.toString()
                    ?: Transaction.DEFAULT_CATEGORY
                assignCategory(app, context, transactionId, category)
            }
            ACTION_DISMISS -> {
                scope.launch {
                    app.repository.assignCategory(transactionId, Transaction.DEFAULT_CATEGORY)
                }
                app.purposePromptManager.dismissPrompt(transactionId)
            }
        }
    }

    private fun assignCategory(app: BudgetApp, context: Context, transactionId: Long, category: String) {
        scope.launch {
            app.repository.assignCategory(transactionId, category)
        }
        app.purposePromptManager.dismissPrompt(transactionId)
    }

    companion object {
        const val ACTION_SET_CATEGORY = "com.budgetapp.tracker.SET_CATEGORY"
        const val ACTION_CUSTOM_INPUT = "com.budgetapp.tracker.CUSTOM_INPUT"
        const val ACTION_DISMISS = "com.budgetapp.tracker.DISMISS"
    }
}
