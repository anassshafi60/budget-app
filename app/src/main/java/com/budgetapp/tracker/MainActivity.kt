package com.budgetapp.tracker

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.budgetapp.tracker.service.PurposePromptManager
import com.budgetapp.tracker.ui.navigation.BudgetNavHost
import com.budgetapp.tracker.ui.theme.BudgetTrackerTheme

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* no-op */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()

        val transactionId = intent.getLongExtra(PurposePromptManager.EXTRA_TRANSACTION_ID, -1L)
            .takeIf { it >= 0 }
        val openEdit = intent.getBooleanExtra(PurposePromptManager.EXTRA_OPEN_EDIT, false)

        setContent {
            BudgetTrackerTheme {
                BudgetNavHost(
                    startTransactionId = transactionId,
                    openEdit = openEdit
                )
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
