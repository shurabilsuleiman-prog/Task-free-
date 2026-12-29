package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.AdvertiserEntity
import com.example.data.local.entity.CampaignEntity
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySecondary
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusRejected
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.CampaignBudgetBreakdown
import com.example.util.CampaignDraftSpec
import com.example.util.SecurityUtils

@Composable
fun AdvertiserBusinessProfileCard(
    advertiser: AdvertiserEntity?,
    userEmail: String,
    userPhone: String,
    userName: String,
    onSaveProfile: (
        bizName: String,
        contactName: String,
        email: String,
        phone: String,
        regNo: String,
        category: String
    ) -> Unit
) {
    var editing by remember(advertiser?.id) { mutableStateOf(advertiser == null) }
    var bizName by remember(advertiser?.id) { mutableStateOf(advertiser?.businessName ?: "") }
    var contactName by remember(advertiser?.id) { mutableStateOf(advertiser?.contactName ?: userName) }
    var email by remember(advertiser?.id) { mutableStateOf(advertiser?.contactEmail ?: userEmail) }
    var phone by remember(advertiser?.id) { mutableStateOf(advertiser?.contactPhone ?: userPhone) }
    var regNo by remember(advertiser?.id) { mutableStateOf(advertiser?.registrationNumber ?: "") }
    var category by remember(advertiser?.id) { mutableStateOf(advertiser?.category ?: "Commerce") }

    Card(
        colors = CardDefaults.cardColors(containerColor = NavyCard),
        border = BorderStroke(1.dp, DarkBorder),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = GreenAccent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (advertiser == null) "Register Business Sponsor Profile" else "Business Profile & Escrow",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
                if (advertiser != null) {
                    val statusColor = when (advertiser.verificationStatus) {
                        AdvertiserEntity.STATUS_APPROVED -> GreenAccent
                        AdvertiserEntity.STATUS_SUSPENDED -> StatusRejected
                        else -> StatusPending
                    }
                    Surface(color = statusColor.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = advertiser.verificationStatus,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (!editing && advertiser != null) {
                Text("${advertiser.businessName} (${advertiser.category})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text("${advertiser.contactName} • ${advertiser.contactEmail} • ${advertiser.contactPhone}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                if (advertiser.registrationNumber.isNotBlank()) {
                    Text("CAC / Registration: ${advertiser.registrationNumber}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NavySecondary, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Verified Escrow Balance", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text(SecurityUtils.formatNaira(advertiser.escrowBalance), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = GreenAccent)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Allocated to Live Campaigns", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text(SecurityUtils.formatNaira(advertiser.totalSpentOnCampaigns), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = StatusBlue)
                    }
                }
                OutlinedButton(
                    onClick = { editing = true },
                    modifier = Modifier.align(Alignment.End).testTag("edit_advertiser_profile_button")
                ) {
                    Text("Update Business Details", style = MaterialTheme.typography.labelSmall, color = GreenAccent)
                }
            } else {
                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedBorderColor = GreenAccent,
                    unfocusedBorderColor = DarkBorder
                )
                OutlinedTextField(value = bizName, onValueChange = { bizName = it }, label = { Text("Business / Brand Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("adv_biz_name_input"), colors = fieldColors)
                OutlinedTextField(value = contactName, onValueChange = { contactName = it }, label = { Text("Contact Person *") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = fieldColors)
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Business Email *") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth(), colors = fieldColors)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number *") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth(), colors = fieldColors)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = regNo, onValueChange = { regNo = it }, label = { Text("CAC Reg (Optional)") }, singleLine = true, modifier = Modifier.weight(1f), colors = fieldColors)
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.weight(1f), colors = fieldColors)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (advertiser != null) {
                        OutlinedButton(onClick = { editing = false }, modifier = Modifier.weight(1f)) {
                            Text("Cancel", color = TextSecondary)
                        }
                    }
                    Button(
                        onClick = {
                            onSaveProfile(bizName, contactName, email, phone, regNo, category)
                            editing = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                        modifier = Modifier.weight(1f).testTag("save_advertiser_profile_button")
                    ) {
                        Text(if (advertiser == null) "Register Advertiser" else "Save Changes", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AdvertiserCampaignDraftCard(
    campaign: CampaignEntity,
    onSubmitProof: (CampaignEntity) -> Unit,
    onExportReport: (CampaignEntity) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val spec = remember(campaign.moderationNotes, campaign.rewardPoolAllocated, campaign.targetSlots) {
        CampaignDraftSpec.decode(campaign.moderationNotes, campaign.rewardPoolAllocated, campaign.targetSlots)
    }
    val progress = if (campaign.rewardPoolAllocated > 0.0) {
        (campaign.rewardPoolSpent / campaign.rewardPoolAllocated).toFloat().coerceIn(0f, 1f)
    } else 0f
    val statusColor = when {
        campaign.fundingVerified && campaign.status == CampaignEntity.STATUS_ACTIVE -> GreenAccent
        campaign.status == CampaignEntity.STATUS_COMPLETED -> StatusSuccess
        campaign.status == CampaignEntity.STATUS_REJECTED || campaign.status == CampaignEntity.STATUS_TERMINATED -> StatusRejected
        else -> StatusPending
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = NavyCard),
        border = BorderStroke(1.dp, if (campaign.fundingVerified) GreenAccent.copy(alpha = 0.5f) else DarkBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(campaign.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.weight(1f))
                Surface(color = statusColor.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = campaign.status,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = "Type: ${campaign.campaignType} • Slots: ${campaign.completedSlots}/${campaign.targetSlots} • Reward/Slot: ${SecurityUtils.formatNaira(spec.rewardPerSlot)}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Text(
                text = "Gross Budget: ${SecurityUtils.formatNaira(campaign.grossDepositAmount)} • Reward Pool: ${SecurityUtils.formatNaira(campaign.rewardPoolAllocated)} • Fee (15%): ${SecurityUtils.formatNaira(campaign.serviceFeeAmount)}",
                style = MaterialTheme.typography.labelSmall,
                color = StatusBlue
            )

            if (!campaign.fundingVerified) {
                Surface(
                    color = StatusPending.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, StatusPending.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("PAYMENT INSTRUCTIONS (UNVERIFIED DRAFT)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = StatusPending)
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(campaign.paymentReference ?: campaign.id))
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy Payment Ref", tint = StatusPending, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(
                            text = "1. Transfer ${SecurityUtils.formatNaira(campaign.grossDepositAmount)} to TASK FREE Escrow using Payment Ref: ${campaign.paymentReference ?: campaign.id}\n2. Submit transfer proof ref below. Tasks stay hidden & earn zero rewards until Admin verifies funds.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        if (spec.submittedProofRef.isNotBlank()) {
                            Text(
                                text = "Submitted Proof Ref: ${spec.submittedProofRef} (Pending Admin Verification)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = GreenAccent
                            )
                        }
                    }
                }
            } else {
                LinearProgressIndicator(
                    progress = { progress },
                    color = GreenAccent,
                    trackColor = DarkSurface,
                    modifier = Modifier.fillMaxWidth().height(6.dp)
                )
                Text(
                    text = "Verified Funding Ref: ${campaign.paymentReference} • Task ID: ${campaign.linkedTaskId ?: "Active"} • Pool Remaining: ${SecurityUtils.formatNaira(campaign.rewardPoolRemaining)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = GreenAccent
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!campaign.fundingVerified && campaign.status != CampaignEntity.STATUS_REJECTED && campaign.status != CampaignEntity.STATUS_TERMINATED) {
                    Button(
                        onClick = { onSubmitProof(campaign) },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                        modifier = Modifier.weight(1f).testTag("submit_funding_proof_${campaign.id}")
                    ) {
                        Icon(Icons.Default.AccountBalance, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Submit Payment Proof", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedButton(
                    onClick = { onExportReport(campaign) },
                    modifier = if (!campaign.fundingVerified) Modifier else Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Download, contentDescription = "Campaign Report", tint = GreenAccent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Report", style = MaterialTheme.typography.labelSmall, color = GreenAccent)
                }
            }
        }
    }
}

@Composable
fun CreateCampaignDraftDialog(
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        campaignType: String,
        grossBudget: Double,
        targetSlots: Int,
        rewardPerSlot: Double,
        deadlineDays: Int,
        taskCategory: String,
        taskDescription: String,
        taskInstructions: String,
        submitForFundingReview: Boolean
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var campaignType by remember { mutableStateOf(CampaignEntity.VALID_TYPES.first()) }
    var grossText by remember { mutableStateOf("10000") }
    var slotsText by remember { mutableStateOf("20") }
    var rewardText by remember { mutableStateOf("400") }
    var daysText by remember { mutableStateOf("14") }
    var taskCategory by remember { mutableStateOf("Sponsored") }
    var description by remember { mutableStateOf("") }
    var instructions by remember { mutableStateOf("") }

    val gross = grossText.toDoubleOrNull() ?: 0.0
    val slots = slotsText.toIntOrNull() ?: 0
    val reward = rewardText.toDoubleOrNull() ?: 0.0
    val breakdown = remember(gross, slots) { CampaignBudgetBreakdown.calculate(gross, slots, 0.15) }
    val requiredRewards = slots * reward
    val budgetCoversPool = gross >= 1000.0 && slots > 0 && reward > 0.0 && (breakdown.rewardPoolAllocated + 0.01 >= requiredRewards)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NavyCard,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Campaign, contentDescription = null, tint = GreenAccent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Prepare Campaign Draft", fontWeight = FontWeight.Bold, color = TextPrimary)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Campaign Title *") }, singleLine = true)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CampaignEntity.VALID_TYPES.forEach { t ->
                        FilterChip(
                            selected = campaignType == t,
                            onClick = { campaignType = t },
                            label = { Text(t, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GreenAccent, selectedLabelColor = NavyPrimary)
                        )
                    }
                }
                OutlinedTextField(
                    value = grossText,
                    onValueChange = { grossText = it },
                    label = { Text("Gross Campaign Budget (₦ min 1,000)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = slotsText,
                        onValueChange = { slotsText = it },
                        label = { Text("Slots") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = rewardText,
                        onValueChange = { rewardText = it },
                        label = { Text("Reward (₦)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = daysText,
                        onValueChange = { daysText = it },
                        label = { Text("Days") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                Surface(color = DarkSurface, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("15% Platform Service Fee: ${SecurityUtils.formatNaira(breakdown.serviceFeeAmount)}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text("Isolated Earner Reward Pool: ${SecurityUtils.formatNaira(breakdown.rewardPoolAllocated)}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = GreenAccent)
                        Text(
                            text = if (budgetCoversPool) "Budget valid (${SecurityUtils.formatNaira(requiredRewards)} needed). Draft stays unpublished until funded." else "Adjust slots/reward so total <= ${SecurityUtils.formatNaira(breakdown.rewardPoolAllocated)}.",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (budgetCoversPool) StatusBlue else StatusRejected
                        )
                    }
                }

                OutlinedTextField(value = taskCategory, onValueChange = { taskCategory = it }, label = { Text("Task Category") }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Task Description *") })
                OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("Step-by-Step Instructions *") })
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = {
                        onSave(title, campaignType, gross, slots, reward, daysText.toIntOrNull() ?: 14, taskCategory, description, instructions, false)
                    },
                    enabled = title.trim().length >= 3 && budgetCoversPool
                ) {
                    Text("Save Draft", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                }
                Button(
                    onClick = {
                        onSave(title, campaignType, gross, slots, reward, daysText.toIntOrNull() ?: 14, taskCategory, description, instructions, true)
                    },
                    enabled = title.trim().length >= 3 && budgetCoversPool,
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                ) {
                    Text("Submit Budget", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}
