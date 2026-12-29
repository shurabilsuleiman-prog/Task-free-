package com.example.ui.screens.admin

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.payment.GatewayConfigProvider
import com.example.ui.TaskFreeViewModel
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySecondary
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusMoreInfo
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusRejected
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.LaunchMode

@Composable
fun AdminSettingsTab(viewModel: TaskFreeViewModel) {
    val context = LocalContext.current
    val adminPendingSubmissions by viewModel.adminPendingSubmissions.collectAsState()
    val systemSettings by viewModel.systemSettings.collectAsState()
    val settingsMap = remember(systemSettings) { systemSettings.associate { it.key to it.value } }
    val currentLaunchMode by viewModel.currentLaunchMode.collectAsState()
    val launchReadiness by viewModel.launchReadiness.collectAsState()
    var pendingModeSwitch by remember { mutableStateOf<LaunchMode?>(null) }

    androidx.compose.runtime.LaunchedEffect(currentLaunchMode) {
        viewModel.refreshLaunchReadiness()
    }

    var minWithdrawalInput by remember { mutableStateOf("2000") }
    var hasLoadedMinWithdrawal by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(settingsMap) {
        val persistedMin = settingsMap["min_withdrawal"] ?: settingsMap["MIN_WITHDRAWAL_NGN"]
        if (!hasLoadedMinWithdrawal && !persistedMin.isNullOrBlank()) {
            minWithdrawalInput = persistedMin.toDoubleOrNull()?.toInt()?.toString() ?: persistedMin
            hasLoadedMinWithdrawal = true
        }
    }

    val fraudBotCheckActive = settingsMap["fraud_bot_check_active"]?.toBooleanStrictOrNull() ?: true
    val velocityGuardActive = settingsMap["velocity_guard_active"]?.toBooleanStrictOrNull() ?: true
    val maintenanceMode = settingsMap["maintenance_mode"]?.toBooleanStrictOrNull() ?: false

    val suspiciousCount = adminPendingSubmissions.count { it.fraudFlagged }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "System Settings & Anti-Fraud Engine",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "Configure global business rules, payment parameters, and security policies",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        // Anti-Fraud Health Banner
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = if (suspiciousCount > 0) NavySecondary else DarkSurface),
                border = androidx.compose.foundation.BorderStroke(1.dp, if (suspiciousCount > 0) StatusMoreInfo else GreenAccent.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(if (suspiciousCount > 0) StatusMoreInfo else GreenAccent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = NavyPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (suspiciousCount > 0) "Anti-Fraud Alert: $suspiciousCount Flagged Proofs" else "Anti-Fraud Engine Active & Enforcing",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = if (suspiciousCount > 0) "Submissions completed too quickly or showing repetitive patterns" else "Row-level locks, velocity guards, and duplicate checks operational",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Section: Dual Launch Control Center (Admin RBAC)
        item {
            Text(
                text = "Dual Launch Control Center (Non-Destructive)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }

        item {
            val readiness = launchReadiness
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = NavyCard),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (currentLaunchMode.isSandboxTestingActive) StatusPending else GreenAccent
                )
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Active Operational Phase", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = currentLaunchMode.displayLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (currentLaunchMode.isSandboxTestingActive) StatusPending else GreenAccent
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = (if (currentLaunchMode.isSandboxTestingActive) StatusPending else GreenAccent).copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = if (currentLaunchMode.isSandboxTestingActive) "TEST ONLY SAFE" else "FUNDED LIVE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (currentLaunchMode.isSandboxTestingActive) StatusPending else GreenAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = currentLaunchMode.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    if (readiness != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(NavySecondary, RoundedCornerShape(8.dp))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Funded Campaigns", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(
                                    "${readiness.verifiedFundedCampaignsCount} Active / ${readiness.pendingFundingCampaignsCount} Draft/Pending",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (readiness.verifiedFundedCampaignsCount > 0) GreenAccent else StatusPending
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Live Paystack Rail", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(
                                    if (readiness.productionDisbursementReady) "Verified Ready" else "Sandbox Guard Active",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (readiness.productionDisbursementReady) GreenAccent else StatusPending
                                )
                            }
                        }
                    }

                    LaunchMode.entries.forEach { mode ->
                        val selected = mode == currentLaunchMode
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) GreenAccent.copy(alpha = 0.14f) else DarkSurface,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (selected) GreenAccent else DarkBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mode.displayLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) GreenAccent else TextPrimary
                                    )
                                    Text(
                                        text = mode.shortBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (mode.isSandboxTestingActive) StatusPending else StatusBlue
                                    )
                                }
                                Button(
                                    onClick = { if (!selected) pendingModeSwitch = mode },
                                    enabled = !selected,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (selected) DarkBorder else GreenAccent,
                                        contentColor = NavyPrimary
                                    )
                                ) {
                                    Text(if (selected) "Active" else "Switch", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section: Payment Gateway Rail & Integration Readiness
        item {
            Text(
                text = "Payment Gateway Rail & Integration Readiness",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }

        item {
            val gatewayConfig = remember { GatewayConfigProvider.currentConfig() }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = NavyCard),
                border = androidx.compose.foundation.BorderStroke(1.dp, if (gatewayConfig.isLiveMode) GreenAccent else StatusPending.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Payment, contentDescription = null, tint = if (gatewayConfig.isLiveMode) GreenAccent else StatusPending, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(gatewayConfig.providerName, fontWeight = FontWeight.Bold, color = TextPrimary)
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = (if (gatewayConfig.isLiveMode) GreenAccent else StatusPending).copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = gatewayConfig.environmentLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (gatewayConfig.isLiveMode) GreenAccent else StatusPending,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = gatewayConfig.statusSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(NavySecondary, RoundedCornerShape(8.dp))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Secret Key Rail", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = if (gatewayConfig.hasSecretKey) "Configured (Secured)" else "Missing (AI Studio Secrets)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (gatewayConfig.hasSecretKey) GreenAccent else StatusPending
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Webhook Verification", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = "HMAC SHA-512 Ready",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = GreenAccent
                            )
                        }
                    }
                }
            }
        }

        // Section: Withdrawal & Payout Rules
        item {
            Text(
                text = "Withdrawal & Financial Parameters",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = NavyCard),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = minWithdrawalInput,
                        onValueChange = { minWithdrawalInput = it },
                        label = { Text("Minimum Withdrawal Limit (₦)", color = TextSecondary) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = GreenAccent,
                            unfocusedBorderColor = DarkBorder
                        )
                    )

                    Button(
                        onClick = {
                            val parsed = minWithdrawalInput.trim().toDoubleOrNull()
                            if (parsed == null || parsed < 500.0) {
                                Toast.makeText(context, "Enter a valid minimum limit (at least ₦500).", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            viewModel.updateSystemSetting("min_withdrawal", parsed.toString(), "Minimum withdrawal limit in NGN", onSuccess = {
                                hasLoadedMinWithdrawal = true
                                Toast.makeText(context, "Minimum withdrawal limit updated to ₦${parsed.toInt()}", Toast.LENGTH_SHORT).show()
                            }, onError = { err ->
                                Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                            })
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Save Limit", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Section: Active Anti-Fraud Defenses
        item {
            Text(
                text = "Automated Security & Integrity Controls",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = NavyCard),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    DefenseItem(
                        icon = Icons.Default.Speed,
                        title = "Abnormally Fast Completion Bot Guard",
                        desc = "Flags submissions completed in less than 50% of minimum required duration",
                        enabled = fraudBotCheckActive,
                        onToggle = { enabled ->
                            viewModel.updateSystemSetting(
                                key = "fraud_bot_check_active",
                                value = enabled.toString(),
                                description = "Anti-rush completion bot guard toggle",
                                onSuccess = {
                                    Toast.makeText(context, if (enabled) "Bot guard enabled" else "Bot guard paused", Toast.LENGTH_SHORT).show()
                                },
                                onError = { err -> Toast.makeText(context, err, Toast.LENGTH_SHORT).show() }
                            )
                        }
                    )

                    DefenseItem(
                        icon = Icons.Default.Lock,
                        title = "Atomic Balance Deductions & DB Locks",
                        desc = "Row-level database transactions prevent double payouts and negative balances",
                        enabled = true,
                        onToggle = {}
                    )

                    DefenseItem(
                        icon = Icons.Default.Warning,
                        title = "Rapid Withdrawal Velocity Limit",
                        desc = "Prevents more than 5 rapid withdrawal attempts per 24 hours per user",
                        enabled = velocityGuardActive,
                        onToggle = { enabled ->
                            viewModel.updateSystemSetting(
                                key = "velocity_guard_active",
                                value = enabled.toString(),
                                description = "Rapid withdrawal velocity guard toggle",
                                onSuccess = {
                                    Toast.makeText(context, if (enabled) "Velocity guard enabled" else "Velocity guard paused", Toast.LENGTH_SHORT).show()
                                },
                                onError = { err -> Toast.makeText(context, err, Toast.LENGTH_SHORT).show() }
                            )
                        }
                    )

                    DefenseItem(
                        icon = Icons.Default.CheckCircle,
                        title = "Self-Referral & Duplicate Account Guard",
                        desc = "Blocks cross-referrals between same emails, phones, and devices",
                        enabled = true,
                        onToggle = {}
                    )
                }
            }
        }

        // Section: Production Error Boundary & Exception Logging
        item {
            Text(
                text = "Production Error Boundary & Diagnostics",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }

        item {
            val errorLogs by viewModel.allAppErrorLogs.collectAsState()
            val totalErrors by viewModel.errorLogCount.collectAsState()
            val criticalErrors by viewModel.criticalErrorCount.collectAsState()
            var showLogsDialog by remember { mutableStateOf(false) }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = NavyCard),
                border = androidx.compose.foundation.BorderStroke(1.dp, if (criticalErrors > 0) StatusRejected.copy(alpha = 0.5f) else DarkBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (criticalErrors > 0) StatusRejected.copy(alpha = 0.15f) else GreenAccent.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = null,
                                    tint = if (criticalErrors > 0) StatusRejected else GreenAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Global Error Boundary Active", fontWeight = FontWeight.Bold, color = TextPrimary)
                                Text("Uncaught JVM crashes & task/wallet failures captured", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = (if (criticalErrors > 0) StatusRejected else GreenAccent).copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = if (criticalErrors > 0) "$criticalErrors Critical" else "Protected",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (criticalErrors > 0) StatusRejected else GreenAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(NavySecondary, RoundedCornerShape(8.dp))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Total Captured", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text("$totalErrors", fontWeight = FontWeight.Bold, color = TextPrimary)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Critical / Fatal", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text("$criticalErrors", fontWeight = FontWeight.Bold, color = if (criticalErrors > 0) StatusRejected else GreenAccent)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Storage", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text("SQLite + Disk", fontWeight = FontWeight.Bold, color = TextPrimary)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showLogsDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = NavySecondary, contentColor = TextPrimary),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Inspect Logs ($totalErrors)", style = MaterialTheme.typography.labelMedium)
                        }

                        Button(
                            onClick = {
                                viewModel.testTriggerErrorBoundary()
                                Toast.makeText(context, "Triggered test error boundary exception", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusRejected.copy(alpha = 0.2f), contentColor = StatusRejected),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Test Boundary", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    if (currentLaunchMode.isSandboxTestingActive) {
                        Button(
                            onClick = {
                                viewModel.sendTestNotification(
                                    title = "Mode 1 Notification Check",
                                    message = "Sandbox test alert verified in ${currentLaunchMode.displayLabel}.",
                                    onSuccess = {
                                        Toast.makeText(context, "Test notification queued for current user.", Toast.LENGTH_SHORT).show()
                                    },
                                    onError = { err ->
                                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                    }
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusBlue.copy(alpha = 0.2f), contentColor = StatusBlue),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Test Mode 1 Notification Delivery [TEST ONLY]", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (showLogsDialog) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { showLogsDialog = false },
                    confirmButton = {
                        Button(
                            onClick = { showLogsDialog = false },
                            colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                        ) {
                            Text("Done", fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        if (errorLogs.isNotEmpty()) {
                            androidx.compose.material3.TextButton(
                                onClick = {
                                    viewModel.clearAllErrorLogs()
                                    Toast.makeText(context, "Error logs cleared", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Text("Clear All", color = StatusRejected)
                            }
                        }
                    },
                    containerColor = NavyCard,
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = GreenAccent, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Persistent System Diagnostics (${errorLogs.size})", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                        }
                    },
                    text = {
                        if (errorLogs.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No application errors or uncaught exceptions recorded. All systems healthy.", color = TextMuted, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                            }
                        } else {
                            androidx.compose.foundation.lazy.LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(320.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(errorLogs.size) { index ->
                                    val log = errorLogs[index]
                                    Card(
                                        shape = RoundedCornerShape(8.dp),
                                        colors = CardDefaults.cardColors(containerColor = NavySecondary),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(log.id, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = GreenAccent)
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = (if (log.severity == "CRITICAL") StatusRejected else StatusPending).copy(alpha = 0.2f)
                                                ) {
                                                    Text(
                                                        log.severity,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (log.severity == "CRITICAL") StatusRejected else StatusPending,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "[${log.tag}] ${log.message}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextPrimary,
                                                modifier = Modifier.padding(vertical = 4.dp)
                                            )
                                            if (log.operationContext.isNotBlank()) {
                                                Text(
                                                    text = "Context: ${log.operationContext}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextMuted
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                )
            }
        }

        // Section: Maintenance
        item {
            Text(
                text = "System Maintenance",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = NavyCard),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Maintenance Mode", fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text("Temporarily pause new task submissions for database maintenance", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Switch(
                        checked = maintenanceMode,
                        onCheckedChange = { enabled ->
                            viewModel.updateSystemSetting(
                                key = "maintenance_mode",
                                value = enabled.toString(),
                                description = "Pause new task submissions during maintenance",
                                onSuccess = {
                                    Toast.makeText(context, if (enabled) "Maintenance mode enabled" else "Maintenance mode disabled", Toast.LENGTH_SHORT).show()
                                },
                                onError = { err -> Toast.makeText(context, err, Toast.LENGTH_SHORT).show() }
                            )
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = StatusRejected, checkedTrackColor = DarkBorder)
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    pendingModeSwitch?.let { target ->
        val readiness = launchReadiness
        val warningText = buildString {
            append("Switch active mode to ${target.displayLabel}? All existing users, balances, tasks, drafts, and ledger entries are preserved intact (no destructive reset).")
            if (target == LaunchMode.FUNDED_PUBLIC_LAUNCH_MODE && readiness != null) {
                if (readiness.verifiedFundedCampaignsCount == 0) {
                    append("\n\nNotice: There are 0 verified funded campaigns active yet. Unfunded drafts will stay hidden until Admin verifies advertiser funding.")
                }
                if (!readiness.productionDisbursementReady) {
                    append("\n\nPaystack Guard Notice: Live Paystack secret/public/webhook keys are not fully configured in AI Studio Secrets, so real disbursements remain safely blocked.")
                }
            }
        }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pendingModeSwitch = null },
            containerColor = NavyCard,
            title = { Text("Confirm Launch Mode Switch", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = { Text(warningText, style = MaterialTheme.typography.bodySmall, color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.setLaunchMode(
                            mode = target,
                            notes = "Switched via Admin Launch Control Center",
                            onSuccess = {
                                pendingModeSwitch = null
                                Toast.makeText(context, "Active mode: ${it.displayLabel}", Toast.LENGTH_SHORT).show()
                            },
                            onError = { err ->
                                pendingModeSwitch = null
                                Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                            }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                ) {
                    Text("Activate Mode", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { pendingModeSwitch = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
fun DefenseItem(
    icon: ImageVector,
    title: String,
    desc: String,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (enabled) GreenAccent.copy(alpha = 0.15f) else DarkBorder),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = if (enabled) GreenAccent else TextMuted, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(desc, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
        }
        Switch(
            checked = enabled,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(checkedThumbColor = GreenAccent, checkedTrackColor = NavySecondary)
        )
    }
}
