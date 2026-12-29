package com.example.ui.screens.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.repository.AdminAnalyticsData
import com.example.data.repository.FinancialPeriodActivity
import com.example.ui.TaskFreeViewModel
import com.example.ui.components.AdminAnalyticsExportDialog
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
import com.example.util.SecurityUtils

/**
 * TASK FREE E13: Professional Advanced Admin Analytics Dashboard.
 *
 * Implements 6 comprehensive sections:
 * 1. Dashboard Overview (Users, Deposits, Withdrawals, Rewards, Pending, Rejected)
 * 2. Financial Analytics (Daily, Weekly, Monthly activity, Inflows vs Outflows, Revenue)
 * 3. Task Analytics (Available tasks, Completed, Verification queue, Submissions, Categories)
 * 4. User Analytics (New signups, Active/Inactive, Growth visual charts)
 * 5. Admin Monitoring & Audit (Activity logs, Export count, RBAC breakdown)
 * 6. Reports & Export (CSV & OpenXML XLSX downloads with date filters)
 */
@Composable
fun AdminAnalyticsTab(viewModel: TaskFreeViewModel) {
    val analyticsData by viewModel.adminAnalytics.collectAsState()
    val selectedFilter by viewModel.analyticsFilter.collectAsState()
    val currentAdminUser by viewModel.currentAdmin.collectAsState()

    var showExportDialog by remember { mutableStateOf(false) }
    var selectedSection by remember { mutableIntStateOf(0) } // 0: All, 1: Overview, 2: Financials, 3: Tasks, 4: Users, 5: Admin
    var financialGranularity by remember { mutableIntStateOf(0) } // 0: Daily (7d), 1: Weekly (4w), 2: Monthly (6m)

    val timeFilters = listOf("All time", "Today", "Yesterday", "Last 7 days", "Last 30 days", "This month")

    LaunchedEffect(Unit) {
        viewModel.refreshAdminAnalytics(selectedFilter)
    }

    if (analyticsData == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(color = GreenAccent, strokeWidth = 3.dp)
                Text(
                    text = "Aggregating Real-Time Database Analytics...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
        return
    }

    val data = analyticsData ?: return

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Row: Title & Quick Export Button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Analytics, contentDescription = null, tint = GreenAccent, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Admin Analytics Intelligence",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                    Text(
                        text = "Verified financial metrics & real-time platform telemetry",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = { viewModel.refreshAdminAnalytics(selectedFilter) },
                        modifier = Modifier.testTag("analytics_refresh_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = GreenAccent)
                    }

                    Button(
                        onClick = { showExportDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("analytics_export_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Export Report", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Time Range Filter Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                timeFilters.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { viewModel.setAnalyticsFilter(filter) },
                        label = { Text(filter, style = MaterialTheme.typography.labelSmall, fontWeight = if (selectedFilter == filter) FontWeight.Bold else FontWeight.Normal) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GreenAccent,
                            selectedLabelColor = NavyPrimary,
                            containerColor = DarkSurface,
                            labelColor = TextSecondary
                        )
                    )
                }
            }
        }

        // Section Tabs Filter Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("All Metrics", "Overview", "Financials", "Tasks", "Users", "Admin Audit").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedSection == idx,
                        onClick = { selectedSection = idx },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NavySecondary,
                            selectedLabelColor = GreenAccent,
                            containerColor = DarkSurface,
                            labelColor = TextMuted
                        )
                    )
                }
            }
        }

        // =========================================================================
        // 1. DASHBOARD OVERVIEW SECTION
        // =========================================================================
        if (selectedSection == 0 || selectedSection == 1) {
            item {
                AnalyticsSectionHeader(
                    title = "1. Executive Dashboard Overview",
                    subtitle = "High-level summary of accounts, transactions, and balances"
                )
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnalyticsStatCard(
                        title = "Registered Users",
                        value = "${data.totalUsers}",
                        subtitle = "${data.activeUsers} Active • ${data.inactiveUsers} Inactive",
                        icon = Icons.Default.People,
                        tint = GreenAccent,
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsStatCard(
                        title = "Available Tasks",
                        value = "${data.totalTasks}",
                        subtitle = "${data.activeTasks} Active • ${data.completedTasks} Done",
                        icon = Icons.Default.Assignment,
                        tint = StatusBlue,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnalyticsStatCard(
                        title = "Total Deposits",
                        value = SecurityUtils.formatNaira(data.totalDepositsSum),
                        subtitle = "${data.totalDepositsCount} deposits / credits",
                        icon = Icons.Default.TrendingUp,
                        tint = GreenAccent,
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsStatCard(
                        title = "Total Withdrawals",
                        value = SecurityUtils.formatNaira(data.totalWithdrawalsSum),
                        subtitle = "${data.totalWithdrawalsCount} paid settlements",
                        icon = Icons.Default.TrendingDown,
                        tint = StatusRejected,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnalyticsStatCard(
                        title = "Approved Rewards",
                        value = SecurityUtils.formatNaira(data.totalApprovedRewardsSum),
                        subtitle = "${data.totalApprovedRewardsCount} approved credits",
                        icon = Icons.Default.CheckCircle,
                        tint = StatusSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsStatCard(
                        title = "Pending Pipeline",
                        value = SecurityUtils.formatNaira(data.totalPendingTransactionsSum),
                        subtitle = "${data.totalPendingTransactionsCount} pending actions",
                        icon = Icons.Default.HourglassTop,
                        tint = StatusPending,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnalyticsStatCard(
                        title = "Rejected Operations",
                        value = SecurityUtils.formatNaira(data.totalRejectedTransactionsSum),
                        subtitle = "${data.totalRejectedTransactionsCount} rejected records",
                        icon = Icons.Default.History,
                        tint = StatusRejected,
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsStatCard(
                        title = "Platform Fee Revenue",
                        value = SecurityUtils.formatNaira(data.platformNetRevenue),
                        subtitle = "Net collected processing fees",
                        icon = Icons.Default.MonetizationOn,
                        tint = GreenAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // =========================================================================
        // 2. FINANCIAL ANALYTICS SECTION
        // =========================================================================
        if (selectedSection == 0 || selectedSection == 2) {
            item {
                AnalyticsSectionHeader(
                    title = "2. Financial Analytics & Volume Trends",
                    subtitle = "Daily, weekly, and monthly cash flow distribution"
                )
            }

            // Financial Granularity Toggle
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Activity Granularity:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Daily (7d)", "Weekly (4w)", "Monthly (6m)").forEachIndexed { idx, label ->
                            FilterChip(
                                selected = financialGranularity == idx,
                                onClick = { financialGranularity = idx },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GreenAccent,
                                    selectedLabelColor = NavyPrimary,
                                    containerColor = DarkSurface,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            }

            // Visual Period Bar Chart
            item {
                val currentActivityList = when (financialGranularity) {
                    1 -> data.weeklyFinancialActivity
                    2 -> data.monthlyFinancialActivity
                    else -> data.dailyFinancialActivity
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = NavyCard),
                    border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Inflow vs Outflow Comparison",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )

                        if (currentActivityList.isEmpty()) {
                            Text("No financial transactions recorded for this window.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        } else {
                            val maxVolume = currentActivityList.maxOfOrNull { Math.max(it.inflowCredits, it.outflowDebits) }?.takeIf { it > 0 } ?: 1.0

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                currentActivityList.forEach { period ->
                                    PeriodActivityBarRow(period = period, maxVolume = maxVolume)
                                }
                            }
                        }

                        HorizontalDivider(color = DarkBorder, modifier = Modifier.padding(vertical = 4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(GreenAccent))
                                Text("Inflow (Credits)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(StatusRejected))
                                Text("Outflow (Debits)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                        }
                    }
                }
            }

            // Inflow vs Outflow Ratio Card
            item {
                val totalInflow = data.approvedTaskRewardsSum + data.referralRewardsSum + data.totalDepositsSum
                val totalOutflow = data.successfulPayoutsSum
                val totalGross = totalInflow + totalOutflow
                val inflowRatio = if (totalGross > 0) (totalInflow / totalGross).toFloat() else 0.5f

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = NavyCard),
                    border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Cash Flow Distribution Ratio", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Text("${(inflowRatio * 100).toInt()}% Inflow", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = GreenAccent)
                        }

                        LinearProgressIndicator(
                            progress = { inflowRatio },
                            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
                            color = GreenAccent,
                            trackColor = StatusRejected
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Inflow: ${SecurityUtils.formatNaira(totalInflow)}", style = MaterialTheme.typography.labelSmall, color = GreenAccent)
                            Text("Total Outflow: ${SecurityUtils.formatNaira(totalOutflow)}", style = MaterialTheme.typography.labelSmall, color = StatusRejected)
                        }
                    }
                }
            }
        }

        // =========================================================================
        // 3. TASK ANALYTICS SECTION
        // =========================================================================
        if (selectedSection == 0 || selectedSection == 3) {
            item {
                AnalyticsSectionHeader(
                    title = "3. Task Performance & Verification Pipeline",
                    subtitle = "Marketplace engagement and proof verification metrics"
                )
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnalyticsStatCard(
                        title = "Pending Verification",
                        value = "${data.pendingSubmissions}",
                        subtitle = "Proofs awaiting review",
                        icon = Icons.Default.HourglassTop,
                        tint = StatusPending,
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsStatCard(
                        title = "Approved Proofs",
                        value = "${data.approvedSubmissions}",
                        subtitle = "${data.rejectedSubmissions} rejected proofs",
                        icon = Icons.Default.CheckCircle,
                        tint = StatusSuccess,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Category breakdown cards
            if (data.taskCategoryCounts.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = NavyCard),
                        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Category, contentDescription = null, tint = GreenAccent, modifier = Modifier.size(18.dp))
                                Text("Task Category Distribution", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                data.taskCategoryCounts.forEach { (cat, count) ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = DarkSurface,
                                        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                            Text(cat, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                            Text("$count tasks", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // =========================================================================
        // 4. USER ANALYTICS & GROWTH SECTION
        // =========================================================================
        if (selectedSection == 0 || selectedSection == 4) {
            item {
                AnalyticsSectionHeader(
                    title = "4. User Growth & Retention Trends",
                    subtitle = "Earner registration trajectory and activity ratios"
                )
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = NavyCard),
                    border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Registration Growth (Recent 7 Days)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Text("+${data.newUsers} New in Window", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = GreenAccent)
                        }

                        if (data.userGrowthTrend.isEmpty()) {
                            Text("No new registrations recorded in current window.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        } else {
                            val maxCount = data.userGrowthTrend.maxOfOrNull { it.count }?.takeIf { it > 0 } ?: 1

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp)
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                data.userGrowthTrend.forEach { point ->
                                    val heightFraction = (point.count.toFloat() / maxCount).coerceIn(0.15f, 1f)
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Bottom,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("${point.count}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = GreenAccent)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Box(
                                            modifier = Modifier
                                                .width(22.dp)
                                                .fillMaxHeight(heightFraction)
                                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                                .background(GreenAccent)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(point.periodLabel.takeLast(5), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // =========================================================================
        // 5. ADMIN MONITORING & GOVERNANCE SECTION
        // =========================================================================
        if (selectedSection == 0 || selectedSection == 5) {
            item {
                AnalyticsSectionHeader(
                    title = "5. Administrative Monitoring & Governance",
                    subtitle = "Immutable audit log records and role distribution"
                )
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnalyticsStatCard(
                        title = "Audit Logs Logged",
                        value = "${data.adminAuditLogsCount}",
                        subtitle = "Immutable database entries",
                        icon = Icons.Default.Security,
                        tint = GreenAccent,
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsStatCard(
                        title = "Export Operations",
                        value = "${data.exportActivityCount}",
                        subtitle = "CSV & XLSX audit exports",
                        icon = Icons.Default.Download,
                        tint = StatusMoreInfo,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Role breakdown
            if (data.roleBreakdown.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = NavyCard),
                        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("User Role Breakdown & Access Control", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                data.roleBreakdown.forEach { (role, count) ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (role.contains("admin")) NavySecondary else DarkSurface,
                                        border = androidx.compose.foundation.BorderStroke(1.dp, if (role.contains("admin")) GreenAccent else DarkBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (role.contains("admin")) Icons.Default.VerifiedUser else Icons.Default.People,
                                                contentDescription = null,
                                                tint = if (role.contains("admin")) GreenAccent else TextSecondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "${role.uppercase()}: $count",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = TextPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // =========================================================================
        // 6. REPORTS & EXPORTS CARD
        // =========================================================================
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = NavySecondary),
                border = androidx.compose.foundation.BorderStroke(1.dp, GreenAccent.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.TableChart, contentDescription = null, tint = GreenAccent, modifier = Modifier.size(20.dp))
                            Text("Export Complete Analytics Dossier", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Download comprehensive financial & platform report in Excel XLSX or CSV format for ${data.filterName}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = { showExportDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("download_analytics_report_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Download", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showExportDialog) {
        AdminAnalyticsExportDialog(
            data = data,
            viewModel = viewModel,
            adminUser = currentAdminUser,
            onDismiss = { showExportDialog = false }
        )
    }
}

@Composable
private fun AnalyticsSectionHeader(title: String, subtitle: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextMuted)
    }
}

@Composable
private fun AnalyticsStatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = NavyCard),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = title, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun PeriodActivityBarRow(period: FinancialPeriodActivity, maxVolume: Double) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(period.periodLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text(
                text = "Net: ${(if (period.netVolume >= 0) "+" else "") + SecurityUtils.formatNaira(period.netVolume)}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (period.netVolume >= 0) GreenAccent else StatusRejected
            )
        }

        // Inflow Bar
        val inflowFraction = (period.inflowCredits / maxVolume).toFloat().coerceIn(0f, 1f)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(inflowFraction.coerceAtLeast(0.01f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(GreenAccent)
            )
            if (inflowFraction < 0.99f) {
                Spacer(modifier = Modifier.weight((1f - inflowFraction).coerceAtLeast(0.01f)))
            }
        }

        // Outflow Bar
        val outflowFraction = (period.outflowDebits / maxVolume).toFloat().coerceIn(0f, 1f)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(outflowFraction.coerceAtLeast(0.01f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(StatusRejected)
            )
            if (outflowFraction < 0.99f) {
                Spacer(modifier = Modifier.weight((1f - outflowFraction).coerceAtLeast(0.01f)))
            }
        }
    }
}
