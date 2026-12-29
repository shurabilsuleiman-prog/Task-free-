package com.example.ui.screens.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.AdvertiserEntity
import com.example.data.local.entity.BusinessLedgerEntity
import com.example.data.local.entity.CampaignEntity
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.SecurityUtils

@Composable
fun CreateAdvertiserDialog(
    onDismiss: () -> Unit,
    onSubmit: (
        businessName: String,
        contactName: String,
        contactEmail: String,
        contactPhone: String,
        registrationNumber: String,
        category: String,
        autoApprove: Boolean
    ) -> Unit
) {
    var businessName by remember { mutableStateOf("") }
    var contactName by remember { mutableStateOf("") }
    var contactEmail by remember { mutableStateOf("") }
    var contactPhone by remember { mutableStateOf("") }
    var regNumber by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Commerce") }
    var autoApprove by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NavyCard,
        title = { Text("Onboard Advertiser", fontWeight = FontWeight.Bold, color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = businessName, onValueChange = { businessName = it }, label = { Text("Business / Brand Name") }, singleLine = true)
                OutlinedTextField(value = contactName, onValueChange = { contactName = it }, label = { Text("Contact Person") }, singleLine = true)
                OutlinedTextField(
                    value = contactEmail,
                    onValueChange = { contactEmail = it },
                    label = { Text("Business Email") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true
                )
                OutlinedTextField(
                    value = contactPhone,
                    onValueChange = { contactPhone = it },
                    label = { Text("Phone Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true
                )
                OutlinedTextField(value = regNumber, onValueChange = { regNumber = it }, label = { Text("CAC / Reg No (Optional)") }, singleLine = true)
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Industry Category") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = autoApprove, onCheckedChange = { autoApprove = it })
                    Text("Approve verification status immediately", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(businessName, contactName, contactEmail, contactPhone, regNumber, category, autoApprove) },
                enabled = businessName.isNotBlank() && contactEmail.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
            ) { Text("Save Advertiser", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@Composable
fun AdvertiserEscrowDepositDialog(
    advertiser: AdvertiserEntity,
    onDismiss: () -> Unit,
    onSubmit: (amount: Double, reference: String, notes: String) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var refText by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("Verified Paystack / bank escrow transfer") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NavyCard,
        title = { Text("Record Escrow Deposit", fontWeight = FontWeight.Bold, color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Advertiser: ${advertiser.businessName}", style = MaterialTheme.typography.bodySmall, color = GreenAccent)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Deposit Amount (NGN)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                OutlinedTextField(
                    value = refText,
                    onValueChange = { refText = it },
                    label = { Text("Payment Reference ID") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it },
                    label = { Text("Verification Notes") }
                )
            }
        },
        confirmButton = {
            val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
            Button(
                onClick = { onSubmit(parsedAmount, refText, notesText) },
                enabled = parsedAmount > 0.0 && refText.trim().length >= 4,
                colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
            ) { Text("Credit Escrow", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@Composable
fun CreateCampaignDialog(
    approvedAdvertisers: List<AdvertiserEntity>,
    onDismiss: () -> Unit,
    onSubmit: (
        advertiserId: String,
        title: String,
        campaignType: String,
        grossDeposit: Double,
        feeRate: Double,
        targetSlots: Int,
        rewardPerSlot: Double,
        deadlineDays: Int,
        taskCategory: String,
        taskDescription: String,
        taskInstructions: String
    ) -> Unit
) {
    var selectedAdv by remember { mutableStateOf(approvedAdvertisers.firstOrNull()) }
    var title by remember { mutableStateOf("") }
    var campaignType by remember { mutableStateOf(CampaignEntity.VALID_TYPES.first()) }
    var grossText by remember { mutableStateOf("10000") }
    var feePctText by remember { mutableStateOf("15") }
    var slotsText by remember { mutableStateOf("20") }
    var rewardText by remember { mutableStateOf("400") }
    var daysText by remember { mutableStateOf("14") }
    var description by remember { mutableStateOf("") }
    var instructions by remember { mutableStateOf("") }

    val gross = grossText.toDoubleOrNull() ?: 0.0
    val feeRate = ((feePctText.toDoubleOrNull() ?: 15.0) / 100.0).coerceIn(0.0, 0.5)
    val feeAmount = gross * feeRate
    val poolAmount = gross - feeAmount

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NavyCard,
        title = { Text("Launch Funded Campaign", fontWeight = FontWeight.Bold, color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Select Approved Advertiser:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                approvedAdvertisers.forEach { adv ->
                    FilterChip(
                        selected = selectedAdv?.id == adv.id,
                        onClick = { selectedAdv = adv },
                        label = { Text("${adv.businessName} (Escrow: ${SecurityUtils.formatNaira(adv.escrowBalance)})", style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GreenAccent,
                            selectedLabelColor = NavyPrimary,
                            containerColor = DarkSurface,
                            labelColor = TextPrimary
                        )
                    )
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Campaign Title") }, singleLine = true)
                OutlinedTextField(
                    value = grossText,
                    onValueChange = { grossText = it },
                    label = { Text("Gross Escrow Allocation (NGN)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = feePctText,
                        onValueChange = { feePctText = it },
                        label = { Text("Fee %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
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
                        label = { Text("Reward") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                Surface(color = DarkSurface, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text("Service Fee (Cat 7 Revenue): ${SecurityUtils.formatNaira(feeAmount)}", style = MaterialTheme.typography.labelSmall, color = GreenAccent)
                        Text("Isolated Reward Pool: ${SecurityUtils.formatNaira(poolAmount)}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    }
                }
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Task Description") })
                OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("Verification Instructions") })
                OutlinedTextField(
                    value = daysText,
                    onValueChange = { daysText = it },
                    label = { Text("Duration (Days)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            val adv = selectedAdv
            val slots = slotsText.toIntOrNull() ?: 0
            val reward = rewardText.toDoubleOrNull() ?: 0.0
            val days = daysText.toIntOrNull() ?: 14
            Button(
                onClick = {
                    if (adv != null) {
                        onSubmit(adv.id, title, campaignType, gross, feeRate, slots, reward, days, "Sponsored", description, instructions)
                    }
                },
                enabled = adv != null && title.trim().length >= 3 && gross > 0 && slots > 0 && reward > 0,
                colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
            ) { Text("Launch Campaign", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@Composable
fun BusinessLedgerEntryDialog(
    category: String,
    onDismiss: () -> Unit,
    onSubmit: (direction: String, amount: Double, referenceId: String, description: String) -> Unit
) {
    val defaultDir = when (category) {
        BusinessLedgerEntity.CAT_OPERATING_EXPENSES -> BusinessLedgerEntity.DIR_OUTFLOW
        BusinessLedgerEntity.CAT_EMERGENCY_RESERVE -> BusinessLedgerEntity.DIR_ALLOCATION
        else -> BusinessLedgerEntity.DIR_INFLOW
    }
    var direction by remember { mutableStateOf(defaultDir) }
    var amountText by remember { mutableStateOf("") }
    var refText by remember { mutableStateOf("") }
    var descText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NavyCard,
        title = { Text("Record $category", fontWeight = FontWeight.Bold, color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val dirs = when (category) {
                        BusinessLedgerEntity.CAT_ADMIN_CAPITAL -> listOf(BusinessLedgerEntity.DIR_INFLOW, BusinessLedgerEntity.DIR_OUTFLOW)
                        BusinessLedgerEntity.CAT_EMERGENCY_RESERVE -> listOf(BusinessLedgerEntity.DIR_ALLOCATION, BusinessLedgerEntity.DIR_RELEASE)
                        BusinessLedgerEntity.CAT_OPERATING_EXPENSES -> listOf(BusinessLedgerEntity.DIR_OUTFLOW, BusinessLedgerEntity.DIR_RELEASE)
                        else -> listOf(BusinessLedgerEntity.DIR_INFLOW)
                    }
                    dirs.forEach { d ->
                        FilterChip(
                            selected = direction == d,
                            onClick = { direction = d },
                            label = { Text(d, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GreenAccent, selectedLabelColor = NavyPrimary)
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount (NGN)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                OutlinedTextField(
                    value = refText,
                    onValueChange = { refText = it },
                    label = { Text("Reference ID (e.g. CAP-2026-01)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = descText,
                    onValueChange = { descText = it },
                    label = { Text("Accounting Description") }
                )
            }
        },
        confirmButton = {
            val amt = amountText.toDoubleOrNull() ?: 0.0
            Button(
                onClick = { onSubmit(direction, amt, refText, descText) },
                enabled = amt > 0.0 && descText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
            ) { Text("Record Entry", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@Composable
fun VerifyCampaignFundingDialog(
    campaign: CampaignEntity,
    onDismiss: () -> Unit,
    onConfirm: (verifiedPaymentRef: String, confirmedGrossAmount: Double, approvalNotes: String) -> Unit
) {
    val draftSpec = com.example.util.CampaignDraftSpec.decode(
        campaign.moderationNotes,
        campaign.rewardPoolAllocated,
        campaign.targetSlots
    )
    var refText by remember {
        mutableStateOf(
            draftSpec.submittedProofRef.ifBlank { campaign.paymentReference ?: "" }
        )
    }
    var amountText by remember {
        mutableStateOf(campaign.grossDepositAmount.toLong().toString())
    }
    var notesText by remember {
        mutableStateOf("Verified advertiser escrow transfer & activated funded campaign")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NavyCard,
        title = { Text("Verify Campaign Funding", fontWeight = FontWeight.Bold, color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${campaign.title} (${campaign.advertiserName})",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = GreenAccent
                )
                if (draftSpec.submittedProofRef.isNotBlank()) {
                    Text(
                        text = "Advertiser Submitted Proof Ref: ${draftSpec.submittedProofRef}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                OutlinedTextField(
                    value = refText,
                    onValueChange = { refText = it },
                    label = { Text("Verified Bank / Gateway Ref") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Confirmed Gross Amount (NGN)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it },
                    label = { Text("Admin Verification Notes") }
                )
            }
        },
        confirmButton = {
            val parsedAmt = amountText.toDoubleOrNull() ?: 0.0
            Button(
                onClick = { onConfirm(refText, parsedAmt, notesText) },
                enabled = refText.trim().length >= 4 && parsedAmt > 0.0,
                colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
            ) { Text("Verify & Activate", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

