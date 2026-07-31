package com.budgetapp.tracker.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import com.budgetapp.tracker.MainActivity
import com.budgetapp.tracker.R
import com.budgetapp.tracker.data.entity.Transaction
import com.budgetapp.tracker.data.entity.TransactionDirection
import com.budgetapp.tracker.data.repository.TransactionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class PurposePromptManager(
    private val context: Context,
    private val repository: TransactionRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val notificationManager = NotificationManagerCompat.from(context)

    init {
        createChannels()
    }

    fun showPurposePrompt(transactionId: Long, amount: Double, direction: TransactionDirection, source: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
        }

        val directionLabel = if (direction == TransactionDirection.SPENT) "Spent" else "Received"
        val formattedAmount = NumberFormat.getNumberInstance(Locale.US).format(amount)

        val categories = listOf("Food", "Transport", "Bills", "Shopping", "Entertainment", "Other")

        val openAppIntent = PendingIntent.getActivity(
            context,
            transactionId.toInt(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_TRANSACTION_ID, transactionId)
                putExtra(EXTRA_OPEN_EDIT, true)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val remoteInput = RemoteInput.Builder(KEY_CATEGORY_INPUT)
            .setLabel("Enter purpose/category")
            .build()

        val categoryActions = categories.map { category ->
            val intent = Intent(context, PurposeActionReceiver::class.java).apply {
                action = PurposeActionReceiver.ACTION_SET_CATEGORY
                putExtra(EXTRA_TRANSACTION_ID, transactionId)
                putExtra(EXTRA_CATEGORY, category)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                (transactionId.toString() + category).hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            NotificationCompat.Action.Builder(0, category, pendingIntent).build()
        }

        val customInputIntent = Intent(context, PurposeActionReceiver::class.java).apply {
            action = PurposeActionReceiver.ACTION_CUSTOM_INPUT
            putExtra(EXTRA_TRANSACTION_ID, transactionId)
        }
        val customInputPending = PendingIntent.getBroadcast(
            context,
            transactionId.toInt() + 1000,
            customInputIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(context, PurposeActionReceiver::class.java).apply {
            action = PurposeActionReceiver.ACTION_DISMISS
            putExtra(EXTRA_TRANSACTION_ID, transactionId)
        }
        val dismissPending = PendingIntent.getBroadcast(
            context,
            transactionId.toInt() + 2000,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_PROMPT)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("$directionLabel Rs. $formattedAmount")
            .setContentText("From $source — What was this for?")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .setFullScreenIntent(openAppIntent, true)
            .addAction(
                NotificationCompat.Action.Builder(0, "Custom", customInputPending)
                    .addRemoteInput(remoteInput)
                    .build()
            )
            .addAction(0, "Skip", dismissPending)

        categoryActions.take(3).forEach { builder.addAction(it) }

        notificationManager.notify(transactionId.toInt(), builder.build())
    }

    fun dismissPrompt(transactionId: Long) {
        notificationManager.cancel(transactionId.toInt())
    }

    fun onTransactionDetected(transactionId: Long) {
        scope.launch {
            val transaction = repository.getTransaction(transactionId) ?: return@launch
            showPurposePrompt(
                transactionId = transaction.id,
                amount = transaction.amount,
                direction = transaction.direction,
                source = transaction.source
            )
        }
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val promptChannel = NotificationChannel(
                CHANNEL_PROMPT,
                "Transaction Purpose Prompts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Prompts to categorize detected transactions"
                enableVibration(true)
            }
            val serviceChannel = NotificationChannel(
                CHANNEL_SERVICE,
                "Background Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps transaction detection running"
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(promptChannel)
            manager.createNotificationChannel(serviceChannel)
        }
    }

    companion object {
        const val CHANNEL_PROMPT = "purpose_prompt"
        const val CHANNEL_SERVICE = "background_service"
        const val EXTRA_TRANSACTION_ID = "transaction_id"
        const val EXTRA_CATEGORY = "category"
        const val EXTRA_OPEN_EDIT = "open_edit"
        const val KEY_CATEGORY_INPUT = "category_input"
    }
}
