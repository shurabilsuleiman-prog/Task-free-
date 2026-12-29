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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.ReferralEntity
import com.example.ui.TaskFreeViewModel
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySecondary
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusMoreInfo
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.SecurityUtils

@Composable
fun AdminReferralManagementTab(viewModel: TaskFreeViewModel) {
    val allReferrals by viewModel.allAdminReferrals.collectAsState()
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf("All") }
    var showSettingsModal by remember { mutableStateOf(false) }

    // Campaign config states hydrated from persisted Room system_settings
    val systemSettings by viewModel.systemSettings.collectAsState()
    var campaignEnabled by remember { mutableStateOf(true) }
    var rewardAmountInput by remember { mutableStateOf("500") }
    var conditionInput by remember { mutableStateOf("FIRST_APPROVED_TASK") }
    var maxRewardsInput by remember { mutableStateOf("50") }

    LaunchedEffect(systemSettings) {
        val settingsMap = systemSettings.associateBy({ it.key }, { it.value })
        settingsMap["referral_enabled"]?.let { campaignEnabled = it.equals("true", ignoreCase = true) }
        settingsMap["referral_reward_amount"]?.let { rewardAmountInput = it }
        settingsMap["referral_qualification_condition"]?.let { conditionInput = it }
        settingsMap["referral_max_rewards"]?.let { maxRewardsInput = it }
    }

    val statusFilters = listOf("All", "Pending", "Qualified", "Rewarded")

    val filteredReferrals = remember(allReferrals, searchQuery, selectedStatus) {
        allReferrals.filter { ref ->
            val matchesQuery = searchQuery.isBlank() ||
                    ref.referralCode.contains(searchQuery, ignoreCase = true) ||
                    ref.referrerName.contains(searchQuery, ignoreCase = true) ||
                    ref.referredName.contains(searchQuery, ignoreCase = true)
            val matchesStatus = selectedStatus == "All" || ref.status.equals(selectedStatus, ignoreCase = true)
            matchesQuery && matchesStatus
        }
    }

    val totalReferrals = allReferrals.size
    val totalRewarded = allReferrals.count { it.status == "Rewarded" || it.rewardStatus == "Paid" }
    val totalPending = allReferrals.count { it.status == "Pending" }
    val totalPaidOut = allReferrals.filter { it.status == "Rewarded" || it.rewardStatus == "Paid" }.sumOf { it.rewardAmount }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header & Configure Button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Referral & Rewards Management",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Manage campaign rules, payout conditions & anti-fraud",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                Button(
                    onClick = { showSettingsModal = true },
                    colors = ButtonDefaults.buttonColors(containerColor = NavySecondary, contentColor = GreenAccent),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GreenAccent.copy(alpha = 0.5f))
                ) {
                    Icon(Icons.Default.Settings, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Campaign Rules", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // Summary Metric Cards
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminRefStat(title = "Total Referred", value = "$totalReferrals", tint = StatusBlue, modifier = Modifier.weight(1f))
                AdminRefStat(title = "Rewarded", value = "$totalRewarded", tint = StatusSuccess, modifier = Modifier.weight(1f))
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminRefStat(title = "Pending Qualification", value = "$totalPending", tint = StatusPending, modifier = Modifier.weight(1f))
                AdminRefStat(title = "Total Rewards Paid", value = SecurityUtils.formatNaira(totalPaidOut), tint = GreenAccent, modifier = Modifier.weight(1f))
            }
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search by code, referrer, or referred user...", color = TextMuted) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = GreenAccent) },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = DarkSurface,
                    unfocusedContainerColor = DarkSurface,
                    focusedBorderColor = GreenAccent,
                    unfocusedBorderColor = DarkBorder
                ),
                shape = RoundedCornerShape(10.dp)
            )
        }

        // Status Filter Chips
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                statusFilters.forEach { status ->
                    FilterChip(
                        selected = selectedStatus == status,
                        onClick = { selectedStatus = status },
                        label = { Text(status, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GreenAccent,
                            selectedLabelColor = DarkBackground,
                            containerColor = DarkSurface,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedStatus == status,
                            borderColor = DarkBorder,
                            selectedBorderColor = GreenAccent
                        )
                    )
                }
            }
        }

        // List
        if (filteredReferrals.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No referrals matching search criteria.", color = TextSecondary)
                }
            }
        } else {
            items(filteredReferrals, key = { it.id }) { ref ->
                AdminReferralCard(ref = ref)
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    // Referral Campaign Settings Dialog
    if (showSettingsModal) {
        AlertDialog(
            onDismissRequest = { showSettingsModal = false },
            containerColor = NavyCard,
            title = { Text("Configure Referral Rules", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable Campaign", color = TextPrimary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Text("Master switch for rewards engine", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(
                            checked = campaignEnabled,
                            onCheckedChange = { campaignEnabled = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = GreenAccent, checkedTrackColor = NavySecondary)
                        )
                    }

                    OutlinedTextField(
                        value = rewardAmountInput,
                        onValueChange = { rewardAmountInput = it },
                        label = { Text("Reward Amount (₦)", color = TextSecondary) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )

                    Column {
                        Text("Active Qualification Condition", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        val conditions = listOf("FIRST_APPROVED_TASK", "FIRST_TASK_COMPLETED", "ACCOUNT_CREATED")
                        conditions.forEach { cond ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = conditionInput == cond,
                                    onClick = { conditionInput = cond },
                                    label = { Text(cond.replace("_", " "), style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = GreenAccent,
                                        selectedLabelColor = DarkBackground,
                                        containerColor = DarkSurface,
                                        labelColor = TextSecondary
                                    )
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = maxRewardsInput,
                        onValueChange = { maxRewardsInput = it },
                        label = { Text("Max Rewards Per User", color = TextSecondary) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = rewardAmountInput.toDoubleOrNull() ?: 500.0
                        val maxR = maxRewardsInput.toIntOrNull() ?: 50
                        viewModel.updateReferralSettings(campaignEnabled, amt, conditionInput, maxR, onSuccess = {
                            showSettingsModal = false
                            Toast.makeText(context, "Referral campaign settings saved.", Toast.LENGTH_SHORT).show()
                        }, onError = { err ->
                            Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                        })
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                ) {
                    Text("Save Rules", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSettingsModal = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}

@Composable
fun AdminRefStat(title: String, value: String, tint: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = NavyCard),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
        }
    }
}

@Composable
fun AdminReferralCard(ref: ReferralEntity) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Referrer: ${ref.referrerName}",
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Referred: ${ref.referredName} (${ref.referredUserId})",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = when (ref.status) {
                        "Rewarded" -> StatusSuccess.copy(alpha = 0.2f)
                        "Qualified" -> StatusMoreInfo.copy(alpha = 0.2f)
                        else -> StatusPending.copy(alpha = 0.2f)
                    }
                ) {
                    Text(
                        text = ref.status,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = when (ref.status) {
                            "Rewarded" -> StatusSuccess
                            "Qualified" -> StatusMoreInfo
                            else -> StatusPending
                        },
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Code: ${ref.referralCode}",
                    style = MaterialTheme.typography.labelSmall,
                    color = GreenAccent,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Reward: ${SecurityUtils.formatNaira(ref.rewardAmount)} (${ref.rewardStatus})",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (ref.rewardStatus == "Paid") StatusSuccess else TextSecondary
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Created: ${SecurityUtils.formatDate(ref.createdAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
    }
}
