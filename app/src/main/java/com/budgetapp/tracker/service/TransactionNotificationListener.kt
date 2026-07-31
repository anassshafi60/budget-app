package com.budgetapp.tracker.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.budgetapp.tracker.BudgetApp
import com.budgetapp.tracker.data.parser.ParserDebugLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TransactionNotificationListener : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val extras = sbn.notification.extras ?: return
        val title = extras.getCharSequence("android.title")?.toString().orEmpty()
        val text = extras.getCharSequence("android.text")?.toString().orEmpty()
        val bigText = extras.getCharSequence("android.bigText")?.toString().orEmpty()
        val combined = listOf(title, text, bigText).filter { it.isNotBlank() }.joinToString(" ")

        if (combined.isBlank()) return

        val packageName = sbn.packageName
        if (packageName == applicationContext.packageName) return

        ParserDebugLog.logNotificationRaw(
            packageName = packageName,
            title = title,
            text = text,
            bigText = bigText,
            combined = combined
        )

        val app = applicationContext as BudgetApp
        val appLabel = runCatching {
            packageManager.getApplicationLabel(
                packageManager.getApplicationInfo(packageName, 0)
            ).toString()
        }.getOrDefault(packageName)

        scope.launch {
            val parsed = app.repository.parseNotification(packageName, combined, appLabel)
                ?: return@launch

            val id = app.repository.saveDetectedTransaction(parsed, pendingPurpose = true)
            app.purposePromptManager.onTransactionDetected(id)
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        // Rebind ensures we stay connected after reboot / permission grant
    }
}
