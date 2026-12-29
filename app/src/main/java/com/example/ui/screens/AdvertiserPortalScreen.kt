package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.CampaignEntity
import com.example.ui.TaskFreeViewModel
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySecondary
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusRejected
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.SecurityUtils

/**
 * Mode 2: Parallel Advertiser Acquisition & Campaign Funding Portal.
 * Allows sponsors to register, save pre-funding drafts, review payment instructions,
 * submit payment proof references, track verification status, and export campaign reports.
 */
@Composable
fun AdvertiserPortalScreen(
    viewModel: TaskFreeViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val launchMode by viewModel.currentLaunchMode.collectAsState()
    val advertiser by viewModel.currentAdvertiserProfile.collectAsState()
    val campaigns by viewModel.currentAdvertiserCampaigns.collectAsState()

    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var isErrorFeedback by remember { mutableStateOf(false) }
    var showCreateDraftDialog by remember { mutableStateOf(false) }
    var proofTargetCampaign by remember { mutableStateOf<CampaignEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        // Header
        Surface(
            color = NavyCard,
            border = BorderStroke(1.dp, DarkBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("advertiser_portal_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Column {
                        Text("Advertiser & Sponsor Portal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text(
                            text = "${launchMode.displayLabel} • Parallel Acquisition",
                            style = MaterialTheme.typography.labelSmall,
                            color = GreenAccent
                        )
                    }
                }
                if (advertiser != null) {
                    Button(
                        onClick = { showCreateDraftDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                        modifier = Modifier.testTag("advertiser_new_campaign_draft_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Draft", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = NavySecondary),
                    border = BorderStroke(1.dp, StatusBlue.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = StatusBlue, modifier = Modifier.size(22.dp))
                        Text(
                            text = "Mode 2 Pre-Funding Policy: Prepare campaign drafts & budgets anytime. Campaigns stay UNPUBLISHED and earn zero user rewards until Admin verifies your escrow payment.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            feedbackMessage?.let { fbMsg ->
                item {
                    Surface(
                        color = if (isErrorFeedback) StatusRejected.copy(alpha = 0.14f) else GreenAccent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, if (isErrorFeedback) StatusRejected else GreenAccent),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = fbMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isErrorFeedback) StatusRejected else GreenAccent,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { feedbackMessage = null }) {
                                Text("Dismiss", color = TextSecondary)
                            }
                        }
                    }
                }
            }

            // Step 1: Advertiser Registration & Business Profile
            item {
                AdvertiserBusinessProfileCard(
                    advertiser = advertiser,
                    userEmail = currentUser?.email ?: "",
                    userPhone = currentUser?.phone ?: "",
                    userName = currentUser?.fullName ?: "",
                    onSaveProfile = { biz, contact, email, phone, cac, cat ->
                        viewModel.registerOrUpdateAdvertiserProfile(
                            businessName = biz,
                            contactName = contact,
                            contactEmail = email,
                            contactPhone = phone,
                            registrationNumber = cac,
                            category = cat,
                            onSuccess = { saved ->
                                isErrorFeedback = false
                                feedbackMessage = "Business profile saved for ${saved.businessName} (${saved.id}). You can now prepare campaign drafts."
                            },
                            onError = { err ->
                                isErrorFeedback = true
                                feedbackMessage = err
                            }
                        )
                    }
                )
            }

            // Step 2: Advertiser Dashboard & Summary Stats
            if (advertiser != null) {
                item {
                    val activeCount = campaigns.count { it.fundingVerified && it.status == CampaignEntity.STATUS_ACTIVE }
                    val pendingCount = campaigns.count { !it.fundingVerified && it.status in setOf(CampaignEntity.STATUS_DRAFT, CampaignEntity.STATUS_PENDING_FUNDING) }
                    val totalSpent = campaigns.filter { it.fundingVerified }.sumOf { it.rewardPoolSpent }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = NavyCard),
                        border = BorderStroke(1.dp, DarkBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Total Campaigns", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text("${campaigns.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Pending Funding", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text("$pendingCount", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StatusPending)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Verified Live", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text("$activeCount", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = GreenAccent)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Pool Spent", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(SecurityUtils.formatNaira(totalSpent), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = StatusBlue)
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Your Campaigns & Drafts (${campaigns.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }

                if (campaigns.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = NavyCard),
                            border = BorderStroke(1.dp, DarkBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Campaign, contentDescription = null, tint = GreenAccent, modifier = Modifier.size(34.dp))
                                Text("No Campaign Drafts Yet", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                                Text(
                                    text = "Tap 'New Draft' above to prepare your campaign budget, reward slots, and receive escrow funding instructions.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(campaigns, key = { it.id }) { camp ->
                        AdvertiserCampaignDraftCard(
                            campaign = camp,
                            onSubmitProof = { proofTargetCampaign = it },
                            onExportReport = { target ->
                                val report = buildString {
                                    appendLine("TASK FREE — ADVERTISER CAMPAIGN REPORT")
                                    appendLine("Campaign ID: ${target.id}")
                                    appendLine("Title: ${target.title}")
                                    appendLine("Business: ${target.advertiserName}")
                                    appendLine("Status: ${target.status} | Funding Verified: ${target.fundingVerified}")
                                    appendLine("Payment Reference: ${target.paymentReference ?: "Draft"}")
                                    appendLine("Gross Budget: ${SecurityUtils.formatNaira(target.grossDepositAmount)}")
                                    appendLine("Platform Fee (${(target.serviceFeeRate * 100).toInt()}%): ${SecurityUtils.formatNaira(target.serviceFeeAmount)}")
                                    appendLine("Reward Pool Allocated: ${SecurityUtils.formatNaira(target.rewardPoolAllocated)}")
                                    appendLine("Reward Pool Spent: ${SecurityUtils.formatNaira(target.rewardPoolSpent)}")
                                    appendLine("Reward Pool Remaining: ${SecurityUtils.formatNaira(target.rewardPoolRemaining)}")
                                    appendLine("Slots Filled: ${target.completedSlots}/${target.targetSlots}")
                                }
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "TASK FREE Campaign Report: ${target.title}")
                                    putExtra(Intent.EXTRA_TEXT, report)
                                }
                                val chooser = Intent.createChooser(sendIntent, "Share Campaign Report").apply {
                                    if (context !is android.app.Activity) {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                }
                                runCatching { context.startActivity(chooser) }.onFailure {
                                    Toast.makeText(context, "No share app available on this device.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    val activeAdvertiser = advertiser
    if (showCreateDraftDialog && activeAdvertiser != null) {
        val advId = activeAdvertiser.id
        CreateCampaignDraftDialog(
            onDismiss = { showCreateDraftDialog = false },
            onSave = { title, type, gross, slots, reward, days, cat, desc, instr, submitForReview ->
                val deadline = System.currentTimeMillis() + days * 86_400_000L
                viewModel.saveOrSubmitCampaignDraft(
                    advertiserId = advId,
                    title = title,
                    campaignType = type,
                    grossBudget = gross,
                    targetSlots = slots,
                    rewardPerSlot = reward,
                    deadline = deadline,
                    taskCategory = cat,
                    taskDescription = desc,
                    taskInstructions = instr,
                    submitForFundingReview = submitForReview,
                    onSuccess = { saved ->
                        showCreateDraftDialog = false
                        isErrorFeedback = false
                        feedbackMessage = if (submitForReview) {
                            "Campaign '${saved.title}' submitted for funding verification (${saved.paymentReference})."
                        } else {
                            "Saved pre-launch campaign draft '${saved.title}'."
                        }
                    },
                    onError = { err ->
                        isErrorFeedback = true
                        feedbackMessage = err
                    }
                )
            }
        )
    }

    proofTargetCampaign?.let { camp ->
        var transferRefInput by remember(camp.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { proofTargetCampaign = null },
            containerColor = NavyCard,
            title = { Text("Submit Funding Proof", fontWeight = FontWeight.Bold, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Campaign: ${camp.title}\nExpected Gross: ${SecurityUtils.formatNaira(camp.grossDepositAmount)}\nEscrow Ref: ${camp.paymentReference ?: camp.id}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = transferRefInput,
                        onValueChange = { transferRefInput = it },
                        label = { Text("Bank / Paystack Transfer Reference *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("funding_proof_reference_input")
                    )
                    Text(
                        text = "Note: Submitting proof flags your campaign PENDING_FUNDING for Admin settlement verification. Tasks remain unpublished until Admin verifies receipt.",
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusPending
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.submitCampaignFundingProof(
                            campaignId = camp.id,
                            paymentReference = transferRefInput,
                            onSuccess = {
                                proofTargetCampaign = null
                                isErrorFeedback = false
                                feedbackMessage = "Funding proof '$transferRefInput' submitted for Admin verification."
                            },
                            onError = { err ->
                                isErrorFeedback = true
                                feedbackMessage = err
                            }
                        )
                    },
                    enabled = transferRefInput.trim().length >= 4,
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                ) {
                    Text("Submit Proof", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { proofTargetCampaign = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}
