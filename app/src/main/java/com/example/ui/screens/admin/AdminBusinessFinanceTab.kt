package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.AdvertiserEntity
import com.example.data.local.entity.BusinessLedgerEntity
import com.example.data.local.entity.CampaignEntity
import com.example.data.repository.BusinessAccountingSummary
import com.example.data.repository.BusinessReportType
import com.example.ui.TaskFreeViewModel
import com.example.ui.components.AdminExportDialog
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
import com.example.util.BusinessFinanceExportManager
import com.example.util.SecurityUtils

@Composable
fun AdminBusinessFinanceTab(viewModel: TaskFreeViewModel) {
    val currentAdmin by viewModel.currentAdmin.collectAsState()
    val advertisers by viewModel.allAdvertisers.collectAsState()
    val campaigns by viewModel.allCampaigns.collectAsState()
    val ledgerEntries by viewModel.allBusinessLedgerEntries.collectAsState()
    val withdrawals by viewModel.allAdminWithdrawals.collectAsState()
    val summary by viewModel.businessAccountingSummary.collectAsState()

    var subTab by remember { mutableIntStateOf(0) } // 0: 10-Cat P&L, 1: Advertisers, 2: Campaigns, 3: Capital & Expenses
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var isErrorFeedback by remember { mutableStateOf(false) }

    var showCreateAdvertiser by remember { mutableStateOf(false) }
    var depositTargetAdvertiser by remember { mutableStateOf<AdvertiserEntity?>(null) }
    var showCreateCampaign by remember { mutableStateOf(false) }
    var verifyFundingCampaign by remember { mutableStateOf<CampaignEntity?>(null) }
    var ledgerDialogCategory by remember { mutableStateOf<String?>(null) }
    var activeExportReport by remember { mutableStateOf<BusinessReportType?>(null) }

    LaunchedEffect(Unit) {
        viewModel.refreshBusinessAccounting()
    }

    val effectiveSummary = summary ?: BusinessAccountingSummary()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Sub-navigation Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val sections = listOf("10-Category P&L", "Advertisers (${advertisers.size})", "Campaigns (${campaigns.size})", "Capital & Expenses")
            sections.forEachIndexed { idx, label ->
                FilterChip(
                    selected = subTab == idx,
                    onClick = {
                        subTab = idx
                        viewModel.refreshBusinessAccounting()
                    },
                    label = { Text(label, fontWeight = if (subTab == idx) FontWeight.Bold else FontWeight.Normal) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GreenAccent,
                        selectedLabelColor = NavyPrimary,
                        containerColor = NavyCard,
                        labelColor = TextSecondary
                    ),
                    modifier = Modifier.testTag("biz_subtab_$idx")
                )
            }
            IconButton(
                onClick = { viewModel.refreshBusinessAccounting() },
                modifier = Modifier.testTag("biz_refresh_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh Financial Ledger", tint = GreenAccent)
            }
        }

        feedbackMessage?.let { fbMsg ->
            Surface(
                color = if (isErrorFeedback) StatusRejected.copy(alpha = 0.14f) else GreenAccent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (isErrorFeedback) StatusRejected else GreenAccent),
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

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (subTab) {
                0 -> {
                    item {
                        NetProfitHeroCard(effectiveSummary)
                    }
                    item {
                        SolvencyCheckCard(effectiveSummary)
                    }
                    item {
                        TenCategoryLedgerCard(effectiveSummary)
                    }
                    item {
                        BusinessExportsCard(
                            onSelectReport = { activeExportReport = it }
                        )
                    }
                }

                1 -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Verified Advertisers",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Button(
                                onClick = { showCreateAdvertiser = true },
                                colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                                modifier = Modifier.testTag("add_advertiser_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Onboard", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (advertisers.isEmpty()) {
                        item {
                            EmptyBusinessCard(
                                icon = Icons.Default.Business,
                                title = "No Advertisers Onboarded",
                                subtitle = "Onboard and verify sponsors to receive dedicated campaign escrow deposits."
                            )
                        }
                    } else {
                        items(advertisers, key = { it.id }) { adv ->
                            AdvertiserCard(
                                advertiser = adv,
                                onApprove = {
                                    viewModel.verifyAdvertiserStatus(
                                        advertiserId = adv.id,
                                        newStatus = AdvertiserEntity.STATUS_APPROVED,
                                        notes = "KYB & contact verified by admin",
                                        onSuccess = {
                                            isErrorFeedback = false
                                            feedbackMessage = "${adv.businessName} approved for campaigns."
                                        },
                                        onError = {
                                            isErrorFeedback = true
                                            feedbackMessage = it
                                        }
                                    )
                                },
                                onSuspend = {
                                    viewModel.verifyAdvertiserStatus(
                                        advertiserId = adv.id,
                                        newStatus = AdvertiserEntity.STATUS_SUSPENDED,
                                        notes = "Suspended by admin review",
                                        onSuccess = {
                                            isErrorFeedback = false
                                            feedbackMessage = "${adv.businessName} suspended."
                                        },
                                        onError = {
                                            isErrorFeedback = true
                                            feedbackMessage = it
                                        }
                                    )
                                },
                                onDeposit = { depositTargetAdvertiser = adv }
                            )
                        }
                    }
                }

                2 -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Isolated Campaigns",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            val hasApprovedAdv = advertisers.any { it.verificationStatus == AdvertiserEntity.STATUS_APPROVED }
                            Button(
                                onClick = { showCreateCampaign = true },
                                enabled = hasApprovedAdv,
                                colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                                modifier = Modifier.testTag("launch_campaign_button")
                            ) {
                                Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("New Campaign", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (campaigns.isEmpty()) {
                        item {
                            EmptyBusinessCard(
                                icon = Icons.Default.Campaign,
                                title = "No Sponsored Campaigns Yet",
                                subtitle = "Fund an approved advertiser escrow balance first, then launch a campaign with isolated reward pool & platform fee."
                            )
                        }
                    } else {
                        items(campaigns, key = { it.id }) { camp ->
                            CampaignCard(
                                campaign = camp,
                                onVerifyFunding = { verifyFundingCampaign = camp },
                                onStatusChange = { newStatus ->
                                    viewModel.setCampaignStatus(
                                        campaignId = camp.id,
                                        newStatus = newStatus,
                                        notes = "Status updated to $newStatus via admin dashboard",
                                        onSuccess = {
                                            isErrorFeedback = false
                                            feedbackMessage = "Campaign '${camp.title}' updated to $newStatus."
                                        },
                                        onError = {
                                            isErrorFeedback = true
                                            feedbackMessage = it
                                        }
                                    )
                                }
                            )
                        }
                    }
                }

                3 -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = NavyCard),
                            border = BorderStroke(1.dp, DarkBorder),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    "Record Capital, Expenses & Reserves",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { ledgerDialogCategory = BusinessLedgerEntity.CAT_ADMIN_CAPITAL },
                                        colors = ButtonDefaults.buttonColors(containerColor = StatusBlue, contentColor = Color.White),
                                        modifier = Modifier.weight(1f).testTag("record_capital_button")
                                    ) { Text("+ Admin Capital", style = MaterialTheme.typography.labelSmall) }
                                    Button(
                                        onClick = { ledgerDialogCategory = BusinessLedgerEntity.CAT_OPERATING_EXPENSES },
                                        colors = ButtonDefaults.buttonColors(containerColor = StatusRejected, contentColor = Color.White),
                                        modifier = Modifier.weight(1f).testTag("record_opex_button")
                                    ) { Text("+ Operating Expense", style = MaterialTheme.typography.labelSmall) }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { ledgerDialogCategory = BusinessLedgerEntity.CAT_EMERGENCY_RESERVE },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusPending),
                                        modifier = Modifier.weight(1f).testTag("record_reserve_button")
                                    ) { Text("Emergency Reserve", style = MaterialTheme.typography.labelSmall) }
                                    OutlinedButton(
                                        onClick = { ledgerDialogCategory = BusinessLedgerEntity.CAT_PLATFORM_SERVICE_REVENUE },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GreenAccent),
                                        modifier = Modifier.weight(1f).testTag("record_revenue_button")
                                    ) { Text("+ Service Revenue", style = MaterialTheme.typography.labelSmall) }
                                }
                            }
                        }
                    }
                    item {
                        Text(
                            "Immutable Business Ledger (${ledgerEntries.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                    items(ledgerEntries, key = { it.id }) { entry ->
                        LedgerEntryRowCard(entry)
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showCreateAdvertiser) {
        CreateAdvertiserDialog(
            onDismiss = { showCreateAdvertiser = false },
            onSubmit = { biz, contact, email, phone, cac, cat, approve ->
                viewModel.createAdvertiser(
                    businessName = biz,
                    contactName = contact,
                    contactEmail = email,
                    contactPhone = phone,
                    registrationNumber = cac,
                    category = cat,
                    notes = "",
                    autoApprove = approve,
                    onSuccess = {
                        showCreateAdvertiser = false
                        isErrorFeedback = false
                        feedbackMessage = "Registered ${it.businessName} (${it.id})."
                    },
                    onError = {
                        isErrorFeedback = true
                        feedbackMessage = it
                    }
                )
            }
        )
    }

    depositTargetAdvertiser?.let { adv ->
        AdvertiserEscrowDepositDialog(
            advertiser = adv,
            onDismiss = { depositTargetAdvertiser = null },
            onSubmit = { amt, ref, notes ->
                viewModel.recordAdvertiserDeposit(
                    advertiserId = adv.id,
                    amount = amt,
                    paymentReference = ref,
                    notes = notes,
                    onSuccess = {
                        depositTargetAdvertiser = null
                        isErrorFeedback = false
                        feedbackMessage = "Credited ${SecurityUtils.formatNaira(amt)} to ${adv.businessName} escrow."
                    },
                    onError = {
                        isErrorFeedback = true
                        feedbackMessage = it
                    }
                )
            }
        )
    }

    if (showCreateCampaign) {
        val approvedAdvs = advertisers.filter { it.verificationStatus == AdvertiserEntity.STATUS_APPROVED }
        CreateCampaignDialog(
            approvedAdvertisers = approvedAdvs,
            onDismiss = { showCreateCampaign = false },
            onSubmit = { advId, title, type, gross, feeRate, slots, reward, days, cat, desc, instr ->
                viewModel.createCampaign(
                    advertiserId = advId,
                    title = title,
                    campaignType = type,
                    grossDepositAmount = gross,
                    serviceFeeRate = feeRate,
                    targetSlots = slots,
                    rewardPerSlot = reward,
                    deadlineDays = days,
                    taskCategory = cat,
                    taskDescription = desc,
                    taskInstructions = instr,
                    onSuccess = {
                        showCreateCampaign = false
                        isErrorFeedback = false
                        feedbackMessage = "Campaign '${it.title}' live with ${SecurityUtils.formatNaira(it.rewardPoolAllocated)} isolated pool."
                    },
                    onError = {
                        isErrorFeedback = true
                        feedbackMessage = it
                    }
                )
            }
        )
    }

    verifyFundingCampaign?.let { pendingCamp ->
        VerifyCampaignFundingDialog(
            campaign = pendingCamp,
            onDismiss = { verifyFundingCampaign = null },
            onConfirm = { verifiedRef, confirmedGross, notes ->
                viewModel.adminVerifyCampaignFundingAndActivate(
                    campaignId = pendingCamp.id,
                    verifiedPaymentRef = verifiedRef,
                    confirmedGrossAmount = confirmedGross,
                    approvalNotes = notes,
                    onSuccess = { activated ->
                        verifyFundingCampaign = null
                        isErrorFeedback = false
                        feedbackMessage = "Verified ${SecurityUtils.formatNaira(activated.grossDepositAmount)} & activated task ${activated.linkedTaskId}."
                    },
                    onError = { err ->
                        isErrorFeedback = true
                        feedbackMessage = err
                    }
                )
            }
        )
    }

    ledgerDialogCategory?.let { cat ->
        BusinessLedgerEntryDialog(
            category = cat,
            onDismiss = { ledgerDialogCategory = null },
            onSubmit = { direction, amount, ref, desc ->
                viewModel.recordBusinessLedgerEntry(
                    category = cat,
                    direction = direction,
                    amount = amount,
                    referenceId = ref,
                    description = desc,
                    onSuccess = {
                        ledgerDialogCategory = null
                        isErrorFeedback = false
                        feedbackMessage = "Recorded $cat entry (${SecurityUtils.formatNaira(amount)})."
                    },
                    onError = {
                        isErrorFeedback = true
                        feedbackMessage = it
                    }
                )
            }
        )
    }

    activeExportReport?.let { reportType ->
        val recordCount = when (reportType) {
            BusinessReportType.CAMPAIGN_EXPENSES -> campaigns.size
            BusinessReportType.ADVERTISER_PAYMENTS -> advertisers.size
            BusinessReportType.ADMIN_INVESTMENT -> ledgerEntries.count { it.category == BusinessLedgerEntity.CAT_ADMIN_CAPITAL }
            BusinessReportType.PLATFORM_REVENUE -> campaigns.count { it.fundingVerified && it.serviceFeeAmount > 0 } +
                withdrawals.count { it.status == "Paid" && it.fee > 0 } +
                ledgerEntries.count { it.category == BusinessLedgerEntity.CAT_PLATFORM_SERVICE_REVENUE }
            BusinessReportType.PROFIT_AND_LOSS -> 10 + ledgerEntries.size
        }.coerceAtLeast(1) // P&L and summary headers always produce a valid financial statement

        AdminExportDialog(
            title = reportType.title,
            reportType = reportType.title,
            recordCount = recordCount,
            filterDescription = "10-Category Accounting Snapshot | Live DB",
            csvContentProvider = {
                val admin = currentAdmin ?: throw SecurityException("Unauthorized: Admin session required.")
                BusinessFinanceExportManager.generateReportCsv(
                    reportType = reportType,
                    adminUser = admin,
                    summary = effectiveSummary,
                    advertisers = advertisers,
                    campaigns = campaigns,
                    ledgerEntries = ledgerEntries,
                    withdrawals = withdrawals
                )
            },
            xlsxFileProvider = { ctx ->
                val admin = currentAdmin ?: throw SecurityException("Unauthorized: Admin session required.")
                BusinessFinanceExportManager.exportReportToXlsxFile(
                    context = ctx,
                    reportType = reportType,
                    adminUser = admin,
                    summary = effectiveSummary,
                    advertisers = advertisers,
                    campaigns = campaigns,
                    ledgerEntries = ledgerEntries,
                    withdrawals = withdrawals
                )
            },
            filePrefix = reportType.filePrefix,
            viewModel = viewModel,
            adminUser = currentAdmin,
            onDismiss = { activeExportReport = null }
        )
    }
}

@Composable
private fun NetProfitHeroCard(summary: BusinessAccountingSummary) {
    val isProfit = summary.netBusinessProfitLoss >= 0.0
    Card(
        colors = CardDefaults.cardColors(containerColor = NavyCard),
        border = BorderStroke(1.dp, if (isProfit) GreenAccent.copy(alpha = 0.6f) else StatusRejected),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("NET BUSINESS PROFIT / LOSS", style = MaterialTheme.typography.labelSmall, color = TextMuted, fontWeight = FontWeight.Bold)
                Surface(color = NavySecondary, shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = "Cat 7 Revenue - Cat 8 OpEx",
                        style = MaterialTheme.typography.labelSmall,
                        color = GreenAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = SecurityUtils.formatNaira(summary.netBusinessProfitLoss),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = if (isProfit) GreenAccent else StatusRejected
            )
            Text(
                text = "Admin Capital, Advertiser Escrow, Unpaid User Rewards, and Emergency Reserves are strictly excluded from Net Profit.",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun SolvencyCheckCard(summary: BusinessAccountingSummary) {
    val solvent = summary.solvencyBuffer >= -0.01
    Card(
        colors = CardDefaults.cardColors(containerColor = NavyCard),
        border = BorderStroke(1.dp, DarkBorder),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Security, contentDescription = null, tint = if (solvent) GreenAccent else StatusRejected, modifier = Modifier.size(18.dp))
                Text("Escrow & Liability Solvency Guard", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
            }
            AccountingLine("Platform Liabilities (Escrow + Pending + Unpaid Wallets)", summary.totalUserLiabilities, StatusPending)
            AccountingLine("Backed Platform Liquidity (Capital + Escrow + Reserve + P&L)", summary.totalLiquidityBacked, StatusBlue)
            AccountingLine("Net Coverage Buffer", summary.solvencyBuffer, if (solvent) GreenAccent else StatusRejected)
        }
    }
}

@Composable
private fun TenCategoryLedgerCard(summary: BusinessAccountingSummary) {
    Card(
        colors = CardDefaults.cardColors(containerColor = NavyCard),
        border = BorderStroke(1.dp, DarkBorder),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("10-Category Accounting Separation", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
            HorizontalDivider(color = DarkBorder)
            AccountingLine("1. Admin Capital (Not Profit)", summary.adminCapitalTotal, StatusBlue)
            AccountingLine("2. Advertiser Escrow Funds (Liability)", summary.advertiserEscrowFundsTotal, StatusPending)
            AccountingLine("3. Reserved User Rewards (Pending Review)", summary.reservedUserRewardsTotal, StatusPending)
            AccountingLine("4. Approved User Rewards (Unpaid Wallets)", summary.approvedUserRewardsUnpaidTotal, StatusPending)
            AccountingLine("5. Paid User Rewards (Settled Payouts)", summary.paidUserRewardsTotal, TextSecondary)
            AccountingLine("6. Campaign Expenses (Executed Pool Cost)", summary.campaignExpensesTotal, StatusBlue)
            AccountingLine("7. Platform Service Revenue (Fees Earned)", summary.platformServiceRevenueTotal, GreenAccent)
            AccountingLine("8. Operating Expenses (Servers, Ops, Fees)", summary.operatingExpensesTotal, StatusRejected)
            AccountingLine("9. Emergency Reserve (Ring-Fenced)", summary.emergencyReserveTotal, StatusBlue)
            HorizontalDivider(color = DarkBorder)
            AccountingLine("10. Net Business Profit / Loss", summary.netBusinessProfitLoss, if (summary.netBusinessProfitLoss >= 0) GreenAccent else StatusRejected, bold = true)
        }
    }
}

@Composable
private fun AccountingLine(label: String, amount: Double, color: Color, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = if (bold) TextPrimary else TextSecondary,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
        Text(
            text = SecurityUtils.formatNaira(amount),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun BusinessExportsCard(onSelectReport: (BusinessReportType) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = NavyCard),
        border = BorderStroke(1.dp, DarkBorder),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Download, contentDescription = null, tint = GreenAccent, modifier = Modifier.size(18.dp))
                Text("Export Financial Reports (CSV & XLSX)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
            }
            BusinessReportType.entries.forEach { report ->
                OutlinedButton(
                    onClick = { onSelectReport(report) },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GreenAccent),
                    border = BorderStroke(1.dp, DarkBorder),
                    modifier = Modifier.fillMaxWidth().testTag("export_${report.filePrefix}")
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(report.title, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                        Text("CSV / XLSX", style = MaterialTheme.typography.labelSmall, color = GreenAccent, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdvertiserCard(
    advertiser: AdvertiserEntity,
    onApprove: () -> Unit,
    onSuspend: () -> Unit,
    onDeposit: () -> Unit
) {
    val badgeColor = when (advertiser.verificationStatus) {
        AdvertiserEntity.STATUS_APPROVED -> GreenAccent
        AdvertiserEntity.STATUS_SUSPENDED -> StatusRejected
        else -> StatusPending
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = NavyCard),
        border = BorderStroke(1.dp, DarkBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(advertiser.businessName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                Surface(color = badgeColor.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                    Text(
                        advertiser.verificationStatus,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text("${advertiser.contactName} • ${advertiser.contactEmail} • ${advertiser.contactPhone}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            AccountingLine("Available Escrow Balance", advertiser.escrowBalance, GreenAccent)
            AccountingLine("Total Escrow Deposited", advertiser.totalDeposited, StatusBlue)
            AccountingLine("Allocated to Campaigns", advertiser.totalSpentOnCampaigns, TextSecondary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (advertiser.verificationStatus != AdvertiserEntity.STATUS_APPROVED) {
                    Button(
                        onClick = onApprove,
                        colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Verify", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
                Button(
                    onClick = onDeposit,
                    enabled = advertiser.verificationStatus != AdvertiserEntity.STATUS_SUSPENDED,
                    colors = ButtonDefaults.buttonColors(containerColor = StatusBlue, contentColor = Color.White),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.AccountBalance, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Escrow", style = MaterialTheme.typography.labelSmall)
                }
                if (advertiser.verificationStatus == AdvertiserEntity.STATUS_APPROVED) {
                    OutlinedButton(
                        onClick = onSuspend,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusRejected),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Suspend", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun CampaignCard(
    campaign: CampaignEntity,
    onVerifyFunding: () -> Unit,
    onStatusChange: (String) -> Unit
) {
    val progress = if (campaign.rewardPoolAllocated > 0) (campaign.rewardPoolSpent / campaign.rewardPoolAllocated).toFloat().coerceIn(0f, 1f) else 0f
    val statusColor = when (campaign.status) {
        CampaignEntity.STATUS_ACTIVE -> GreenAccent
        CampaignEntity.STATUS_COMPLETED -> StatusSuccess
        CampaignEntity.STATUS_TERMINATED, CampaignEntity.STATUS_REJECTED -> StatusRejected
        else -> StatusPending
    }
    val draftSpec = remember(campaign.moderationNotes, campaign.rewardPoolAllocated, campaign.targetSlots) {
        com.example.util.CampaignDraftSpec.decode(campaign.moderationNotes, campaign.rewardPoolAllocated, campaign.targetSlots)
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = NavyCard),
        border = BorderStroke(1.dp, if (!campaign.fundingVerified) StatusPending.copy(alpha = 0.7f) else DarkBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(campaign.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.weight(1f))
                Surface(color = statusColor.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                    Text(campaign.status, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = statusColor, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                }
            }
            Text(
                text = "Sponsor: ${campaign.advertiserName} • Type: ${campaign.campaignType} • Funding: ${if (campaign.fundingVerified) "VERIFIED" else "UNVERIFIED (Task Hidden)"}",
                style = MaterialTheme.typography.labelSmall,
                color = if (campaign.fundingVerified) GreenAccent else StatusPending
            )
            Text("Task: ${campaign.linkedTaskId ?: "Not Published Yet"} • Ref: ${campaign.paymentReference ?: "Draft"}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            if (draftSpec.submittedProofRef.isNotBlank() && !campaign.fundingVerified) {
                Text("Submitted Proof Ref: ${draftSpec.submittedProofRef}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = GreenAccent)
            }
            AccountingLine("Gross Escrow Allocation", campaign.grossDepositAmount, TextPrimary)
            AccountingLine("Platform Service Fee (${(campaign.serviceFeeRate * 100).toInt()}%)", campaign.serviceFeeAmount, GreenAccent)
            AccountingLine("Remaining Isolated Reward Pool", campaign.rewardPoolRemaining, StatusBlue)
            LinearProgressIndicator(
                progress = { progress },
                color = GreenAccent,
                trackColor = DarkSurface,
                modifier = Modifier.fillMaxWidth().height(6.dp)
            )
            Text("Slots Filled: ${campaign.completedSlots}/${campaign.targetSlots} • Spent: ${SecurityUtils.formatNaira(campaign.rewardPoolSpent)}", style = MaterialTheme.typography.labelSmall, color = TextMuted)

            if (!campaign.fundingVerified && (campaign.status == CampaignEntity.STATUS_DRAFT || campaign.status == CampaignEntity.STATUS_PENDING_FUNDING)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onVerifyFunding,
                        colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Verify Funding & Activate", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onStatusChange(CampaignEntity.STATUS_REJECTED) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusRejected)
                    ) {
                        Text("Reject", style = MaterialTheme.typography.labelSmall)
                    }
                }
            } else if (campaign.status == CampaignEntity.STATUS_ACTIVE || campaign.status == CampaignEntity.STATUS_PAUSED) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (campaign.status == CampaignEntity.STATUS_ACTIVE) {
                        OutlinedButton(onClick = { onStatusChange(CampaignEntity.STATUS_PAUSED) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Pause", style = MaterialTheme.typography.labelSmall)
                        }
                    } else {
                        Button(
                            onClick = { onStatusChange(CampaignEntity.STATUS_ACTIVE) },
                            colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Resume", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(
                        onClick = { onStatusChange(CampaignEntity.STATUS_TERMINATED) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusRejected),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.StopCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Terminate & Refund", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun LedgerEntryRowCard(entry: BusinessLedgerEntity) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = BorderStroke(1.dp, DarkBorder),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${entry.category} (${entry.direction})", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = GreenAccent)
                Text(SecurityUtils.formatNaira(entry.amount), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
            }
            Text(entry.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Text("Ref: ${entry.referenceId} • ${SecurityUtils.formatDate(entry.timestamp)}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
        }
    }
}

@Composable
private fun EmptyBusinessCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = NavyCard),
        border = BorderStroke(1.dp, DarkBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(24.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = GreenAccent, modifier = Modifier.size(36.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}
