package com.budgetapp.tracker.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.budgetapp.tracker.viewmodel.SettingsViewModel
import com.budgetapp.tracker.viewmodel.SettingsViewModelFactory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val viewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModelFactory(context)
    )
    var refreshKey by remember { mutableStateOf(0) }
    val uiState = remember(refreshKey) { viewModel.getUiState() }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { refreshKey++ }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(title = { Text("Settings") })

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "Permissions",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Grant these permissions so the app can detect transactions from banking and payment apps automatically.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            PermissionCard(
                title = "SMS Access",
                description = "Reads transaction alert SMS from banks and JazzCash/EasyPaisa. Required for SMS-based detection.",
                isGranted = uiState.smsPermissionGranted,
                buttonText = if (uiState.smsPermissionGranted) "Granted" else "Grant SMS Permission",
                enabled = !uiState.smsPermissionGranted,
                onClick = {
                    smsPermissionLauncher.launch(viewModel.getSmsPermissionIntent())
                }
            )

            PermissionCard(
                title = "Notification Access",
                description = "Reads notifications from banking apps to detect transactions. Enable in system settings — the app never sends your data anywhere.",
                isGranted = uiState.notificationListenerEnabled,
                buttonText = if (uiState.notificationListenerEnabled) "Enabled" else "Open Notification Settings",
                enabled = !uiState.notificationListenerEnabled,
                onClick = {
                    context.startActivity(viewModel.getNotificationListenerIntent())
                    refreshKey++
                }
            )

            PermissionCard(
                title = "Battery Optimization",
                description = "Disable battery optimization so the notification listener stays active in the background.",
                isGranted = uiState.batteryOptimizationDisabled,
                buttonText = if (uiState.batteryOptimizationDisabled) "Disabled" else "Disable Optimization",
                enabled = !uiState.batteryOptimizationDisabled,
                onClick = {
                    context.startActivity(viewModel.getBatteryOptimizationIntent())
                    refreshKey++
                }
            )

            Text(
                "Parser Patterns",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(
                "Default regex patterns for JazzCash, EasyPaisa, and generic bank SMS are pre-loaded. You can customize them later by editing the parser_patterns table or extending the Settings screen.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                "About",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(
                "Personal budget tracker — all data stays on this device. No cloud sync.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun PermissionCard(
    title: String,
    description: String,
    isGranted: Boolean,
    buttonText: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    if (isGranted) "✓" else "✗",
                    color = if (isGranted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                )
            }
            Text(description, style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onClick, enabled = enabled) {
                Text(buttonText)
            }
        }
    }
}
