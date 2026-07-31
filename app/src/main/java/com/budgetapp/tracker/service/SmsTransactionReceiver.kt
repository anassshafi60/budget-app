package com.budgetapp.tracker.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.budgetapp.tracker.BudgetApp
import com.budgetapp.tracker.data.parser.ParserDebugLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SmsTransactionReceiver : BroadcastReceiver() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val app = context.applicationContext as BudgetApp
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)

        for (sms in messages) {
            val sender = sms.originatingAddress ?: continue
            val body = sms.messageBody ?: continue

            ParserDebugLog.logSmsRaw(sender = sender, body = body)

            scope.launch {
                val parsed = app.repository.parseSms(sender, body) ?: return@launch
                val id = app.repository.saveDetectedTransaction(parsed, pendingPurpose = true)
                app.purposePromptManager.onTransactionDetected(id)
            }
        }
    }
}
