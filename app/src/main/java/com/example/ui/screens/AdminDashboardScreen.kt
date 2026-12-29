package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.ceil
import kotlin.math.min
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.SupportTicketEntity
import com.example.data.local.entity.TaskCategoryEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.WithdrawalEntity
import com.example.data.payment.GatewayConfigProvider
import com.example.ui.TaskFreeViewModel
import com.example.ui.theme.AccentPurple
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
import com.example.ui.theme.StatusRejected
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.SecurityUtils
import com.example.ui.components.AdminExportDialog
import com.example.util.AdminExportManager
import com.example.ui.components.AdminTransactionExportDialog
import com.example.util.AdminTransactionExportManager
import com.example.util.AdminTransactionExportManager.TransactionFilterCriteria
import com.example.util.EasyTaskInteractiveData
import com.example.util.EasyTaskPayloadParser
import com.example.ui.screens.admin.AdminReferralManagementTab
import com.example.ui.screens.admin.AdminSettingsTab
import com.example.ui.screens.admin.AdminAnalyticsTab
import com.example.ui.screens.admin.AdminUserManagementTab
import com.example.ui.screens.admin.AdminBusinessFinanceTab

@Composable
fun AdminDashboardScreen(
    viewModel: TaskFreeViewModel,
    onNavigateToVerification: () -> Unit,
    onLogout: () -> Unit,
    onReturnToApp: () -> Unit
) {
    val currentAdmin by viewModel.currentAdmin.collectAsState()

    // Guard against unauthenticated access
    val adminSession = currentAdmin
    if (adminSession == null || (adminSession.role != "admin" && adminSession.role != "superadmin")) {
        AdminAccessDeniedGuard(
            onLogin = { viewModel.navigateTo("admin_login") }
        )
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "Overview", "Analytics", "Business & P&L", "Tasks", "Withdrawals", "Referrals", "Users",
        "Transactions", "Broadcast", "Support", "Settings", "Audit Logs"
    )

    Scaffold(
        containerColor = DarkBackground,
        topBar = {
            AdminTopBar(
                admin = adminSession,
                onLogout = {
                    viewModel.adminLogout()
                    onLogout()
                },
                onReturnToApp = onReturnToApp
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Tab Selector
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = DarkSurface,
                contentColor = GreenAccent,
                edgePadding = 16.dp,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = GreenAccent
                    )
                }
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedTab == index) GreenAccent else TextSecondary
                            )
                        }
                    )
                }
            }

            // Tab Content
            when (selectedTab) {
                0 -> AdminOverviewTab(viewModel, onNavigateToVerification, onNavigateToAnalytics = { selectedTab = 1 })
                1 -> AdminAnalyticsTab(viewModel)
                2 -> AdminBusinessFinanceTab(viewModel)
                3 -> AdminTaskManagementTab(viewModel)
                4 -> AdminWithdrawalManagementTab(viewModel)
                5 -> AdminReferralManagementTab(viewModel)
                6 -> AdminUserManagementTab(viewModel)
                7 -> AdminTransactionsTab(viewModel)
                8 -> AdminBroadcastTab(viewModel)
                9 -> AdminSupportDeskTab(viewModel)
                10 -> AdminSettingsTab(viewModel)
                11 -> AdminAuditLogsTab(viewModel)
            }
        }
    }
}

@Composable
fun AdminTopBar(
    admin: UserEntity,
    onLogout: () -> Unit,
    onReturnToApp: () -> Unit
) {
    Surface(
        color = NavyCard,
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(GreenAccent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AdminPanelSettings,
                        contentDescription = "Admin",
                        tint = NavyPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "TASK FREE ADMIN",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "${admin.fullName} (${admin.role.uppercase()})",
                        style = MaterialTheme.typography.labelSmall,
                        color = GreenAccent
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onReturnToApp) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "User App",
                        tint = TextSecondary
                    )
                }
                IconButton(onClick = onLogout) {
                    Icon(
                        imageVector = Icons.Default.ExitToApp,
                        contentDescription = "Logout",
                        tint = StatusRejected
                    )
                }
            }
        }
    }
}

@Composable
fun AdminOverviewTab(
    viewModel: TaskFreeViewModel,
    onNavigateToVerification: () -> Unit,
    onNavigateToAnalytics: (() -> Unit)? = null
) {
    val totalUsers by viewModel.totalUsersCount.collectAsState()
    val activeUsers by viewModel.activeUsersCount.collectAsState()
    val totalTasks by viewModel.totalTasksCount.collectAsState()
    val pendingSubs by viewModel.pendingSubmissionsCount.collectAsState()
    val approvedSubs by viewModel.approvedSubmissionsCount.collectAsState()
    val pendingWithdrawals by viewModel.pendingWithdrawalsCount.collectAsState()
    val totalRewards by viewModel.totalPlatformEarned.collectAsState()
    val totalWithdrawals by viewModel.totalPlatformWithdrawn.collectAsState()

    val timeFilters = listOf("All time", "Today", "Yesterday", "Last 7 days", "Last 30 days")
    val selectedFilter by viewModel.analyticsFilter.collectAsState()
    val analyticsData by viewModel.adminAnalytics.collectAsState()

    val txns by viewModel.allAdminTransactions.collectAsState()
    val allUsers by viewModel.allAdminUsers.collectAsState()
    val currentAdminUser by viewModel.currentAdmin.collectAsState()
    var showOverviewExportDialog by remember { mutableStateOf(false) }

    val userMap = remember(allUsers) {
        allUsers.associate { it.id to it.fullName }
    }

    val enrichedRecords = remember(txns, userMap) {
        AdminTransactionExportManager.enrichTransactionsWithLedgerBalances(txns, userMap)
    }

    val filteredOverviewRecords = remember(enrichedRecords, selectedFilter) {
        val cal = java.util.Calendar.getInstance()
        val startMillis: Long? = when (selectedFilter) {
            "Today" -> {
                cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
                cal.set(java.util.Calendar.MINUTE, 0)
                cal.set(java.util.Calendar.SECOND, 0)
                cal.set(java.util.Calendar.MILLISECOND, 0)
                cal.timeInMillis
            }
            "Yesterday" -> {
                cal.add(java.util.Calendar.DAY_OF_YEAR, -1)
                cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
                cal.set(java.util.Calendar.MINUTE, 0)
                cal.set(java.util.Calendar.SECOND, 0)
                cal.set(java.util.Calendar.MILLISECOND, 0)
                cal.timeInMillis
            }
            "Last 7 days" -> {
                cal.add(java.util.Calendar.DAY_OF_YEAR, -7)
                cal.timeInMillis
            }
            "Last 30 days" -> {
                cal.add(java.util.Calendar.DAY_OF_YEAR, -30)
                cal.timeInMillis
            }
            else -> null
        }

        if (startMillis == null) {
            enrichedRecords
        } else {
            enrichedRecords.filter { it.createdAt >= startMillis }
        }
    }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.refreshAdminAnalytics(selectedFilter)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Time Filter Selector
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
                        label = { Text(filter, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GreenAccent,
                            selectedLabelColor = DarkBackground,
                            containerColor = DarkSurface,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedFilter == filter,
                            borderColor = DarkBorder,
                            selectedBorderColor = GreenAccent
                        )
                    )
                }
            }
        }

        // Verification Banner Alert if pending submissions exist
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateToVerification() },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = if (pendingSubs > 0) NavySecondary else DarkSurface),
                border = androidx.compose.foundation.BorderStroke(1.dp, if (pendingSubs > 0) GreenAccent else DarkBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(if (pendingSubs > 0) GreenAccent else DarkBorder),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.RateReview,
                                contentDescription = null,
                                tint = if (pendingSubs > 0) NavyPrimary else TextSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Task Verification Queue",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "$pendingSubs submissions awaiting verification checklist",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (pendingSubs > 0) GreenAccent else TextSecondary
                            )
                        }
                    }

                    Button(
                        onClick = onNavigateToVerification,
                        colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                    ) {
                        Text("Open Review →", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Advanced Analytics Shortcut Banner
        if (onNavigateToAnalytics != null) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToAnalytics() },
                    shape = RoundedCornerShape(16.dp),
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
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(DarkSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.TrendingUp,
                                    contentDescription = null,
                                    tint = GreenAccent,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Advanced Admin Analytics",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Deep financial reporting, user growth charts & multi-format exports",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        Button(
                            onClick = onNavigateToAnalytics,
                            colors = ButtonDefaults.buttonColors(containerColor = DarkSurface, contentColor = GreenAccent),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GreenAccent)
                        ) {
                            Text("Explore →", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Metrics Grid (Section 2)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Platform Performance ($selectedFilter)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminMetricCard(
                    title = "Total Users",
                    value = "$totalUsers",
                    icon = Icons.Default.People,
                    tint = GreenAccent,
                    modifier = Modifier.weight(1f)
                )
                AdminMetricCard(
                    title = "Active Users",
                    value = "$activeUsers",
                    icon = Icons.Default.VerifiedUser,
                    tint = StatusSuccess,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminMetricCard(
                    title = "Total Tasks",
                    value = "$totalTasks",
                    icon = Icons.Default.Assignment,
                    tint = StatusBlue,
                    modifier = Modifier.weight(1f)
                )
                AdminMetricCard(
                    title = "Pending Proofs",
                    value = "$pendingSubs",
                    icon = Icons.Default.RateReview,
                    tint = StatusPending,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminMetricCard(
                    title = "Approved Tasks",
                    value = "$approvedSubs",
                    icon = Icons.Default.CheckCircle,
                    tint = StatusSuccess,
                    modifier = Modifier.weight(1f)
                )
                AdminMetricCard(
                    title = "Pending Payouts",
                    value = "$pendingWithdrawals",
                    icon = Icons.Default.AccountBalanceWallet,
                    tint = StatusMoreInfo,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminMetricCard(
                    title = "Total Rewards Paid",
                    value = SecurityUtils.formatNaira(totalRewards),
                    icon = Icons.Default.TrendingUp,
                    tint = GreenAccent,
                    modifier = Modifier.weight(1f)
                )
                AdminMetricCard(
                    title = "Total Withdrawals",
                    value = SecurityUtils.formatNaira(totalWithdrawals),
                    icon = Icons.Default.History,
                    tint = AccentPurple,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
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
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.TableChart, contentDescription = null, tint = GreenAccent, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Transaction Ledger Export",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Export ${filteredOverviewRecords.size} financial transaction records in CSV or XLSX format ($selectedFilter).",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = { showOverviewExportDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("overview_download_transactions_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = "Download Transactions", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Download Transactions", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showOverviewExportDialog) {
        val filterDesc = "Admin Overview ($selectedFilter) - ${filteredOverviewRecords.size} Records"
        AdminTransactionExportDialog(
            records = filteredOverviewRecords,
            filterDescription = filterDesc,
            viewModel = viewModel,
            adminUser = currentAdminUser,
            onDismiss = { showOverviewExportDialog = false }
        )
    }
}

@Composable
fun AdminMetricCard(
    title: String,
    value: String,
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
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }
    }
}

@Composable
fun AdminTaskManagementTab(viewModel: TaskFreeViewModel) {
    val tasks by viewModel.allAdminTasks.collectAsState()
    val categories by viewModel.allAdminCategories.collectAsState()

    var showCreateTaskDialog by remember { mutableStateOf(false) }
    var taskToEdit by remember { mutableStateOf<TaskEntity?>(null) }
    var showCreateCategoryDialog by remember { mutableStateOf(false) }
    var categoryToEdit by remember { mutableStateOf<TaskCategoryEntity?>(null) }
    var selectedSection by remember { mutableIntStateOf(0) } // 0: Tasks, 1: Categories

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Task & Category Management", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text("${tasks.size} tasks • ${categories.size} categories configured", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (selectedSection == 0) {
                    Button(
                        onClick = { showCreateTaskDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                    ) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Create Task", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = { showCreateCategoryDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                    ) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Category", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Section Toggle: Tasks vs Categories
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = selectedSection == 0,
                onClick = { selectedSection = 0 },
                label = { Text("Tasks (${tasks.size})", fontWeight = FontWeight.Bold) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = GreenAccent,
                    selectedLabelColor = NavyPrimary,
                    containerColor = DarkSurface,
                    labelColor = TextPrimary
                )
            )
            FilterChip(
                selected = selectedSection == 1,
                onClick = { selectedSection = 1 },
                label = { Text("Categories (${categories.size})", fontWeight = FontWeight.Bold) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = GreenAccent,
                    selectedLabelColor = NavyPrimary,
                    containerColor = DarkSurface,
                    labelColor = TextPrimary
                )
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (selectedSection == 0) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(tasks) { task ->
                    AdminTaskRow(
                        task = task,
                        viewModel = viewModel,
                        onEdit = { taskToEdit = task }
                    )
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(categories) { cat ->
                    AdminCategoryRow(
                        category = cat,
                        viewModel = viewModel,
                        onEdit = { categoryToEdit = cat }
                    )
                }
            }
        }
    }

    var taskErrorMessage by remember { mutableStateOf<String?>(null) }

    if (showCreateTaskDialog || taskToEdit != null) {
        val editing = taskToEdit
        AdminCreateOrEditTaskDialog(
            existingTask = editing,
            categories = categories,
            errorMessage = taskErrorMessage,
            onDismiss = {
                taskErrorMessage = null
                showCreateTaskDialog = false
                taskToEdit = null
            },
            onSave = { task ->
                viewModel.createOrUpdateTask(task, onSuccess = {
                    taskErrorMessage = null
                    showCreateTaskDialog = false
                    taskToEdit = null
                }, onError = { err ->
                    taskErrorMessage = err
                })
            }
        )
    }

    if (showCreateCategoryDialog || categoryToEdit != null) {
        val editingCat = categoryToEdit
        AdminCreateOrEditCategoryDialog(
            existingCategory = editingCat,
            onDismiss = {
                showCreateCategoryDialog = false
                categoryToEdit = null
            },
            onSave = { category ->
                viewModel.createOrUpdateCategory(category, onSuccess = {
                    showCreateCategoryDialog = false
                    categoryToEdit = null
                }, onError = {})
            }
        )
    }
}

@Composable
fun AdminTaskRow(
    task: TaskEntity,
    viewModel: TaskFreeViewModel,
    onEdit: () -> Unit
) {
    var showFundBudgetDialog by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = NavyCard),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (task.isEasyTask()) GreenAccent.copy(alpha = 0.16f) else StatusBlue.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = if (task.isEasyTask()) "EASY" else "SKILL",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (task.isEasyTask()) GreenAccent else StatusBlue,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(task.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = when (task.taskStatus.uppercase()) {
                        "ACTIVE" -> StatusSuccess.copy(alpha = 0.2f)
                        "PAUSED" -> StatusPending.copy(alpha = 0.2f)
                        "COMPLETED" -> GreenAccent.copy(alpha = 0.2f)
                        "ARCHIVED" -> StatusRejected.copy(alpha = 0.2f)
                        else -> DarkBorder
                    }
                ) {
                    Text(
                        text = task.taskStatus.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = when (task.taskStatus.uppercase()) {
                            "ACTIVE" -> StatusSuccess
                            "PAUSED" -> StatusPending
                            "COMPLETED" -> GreenAccent
                            "ARCHIVED" -> StatusRejected
                            else -> TextSecondary
                        },
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${task.category}${task.easyTaskType?.let { " ($it)" } ?: ""} • Reward: ${SecurityUtils.formatNaira(task.reward)} • Slots: ${task.completedSlots}/${task.totalSlots}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Text(
                text = "Sponsor: ${task.sponsorName} • Budget Left: ${SecurityUtils.formatNaira(task.rewardBudgetRemaining)} / ${SecurityUtils.formatNaira(task.rewardBudgetTotal)} • Age ${task.minAgeRequired}+",
                style = MaterialTheme.typography.labelSmall,
                color = StatusBlue
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (task.taskStatus.equals("Active", ignoreCase = true)) {
                    Button(
                        onClick = { viewModel.setTaskStatus(task.id, "Paused") },
                        colors = ButtonDefaults.buttonColors(containerColor = StatusPending, contentColor = NavyPrimary),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text("Pause", style = MaterialTheme.typography.labelSmall)
                    }
                } else {
                    Button(
                        onClick = { viewModel.setTaskStatus(task.id, "Active") },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text("Activate", style = MaterialTheme.typography.labelSmall)
                    }
                }

                OutlinedButton(
                    onClick = { showFundBudgetDialog = true },
                    modifier = Modifier.height(34.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GreenAccent)
                ) {
                    Text("+ Fund", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier.height(34.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Edit", style = MaterialTheme.typography.labelSmall)
                }

                IconButton(
                    onClick = { viewModel.deleteTask(task.id) },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = StatusRejected, modifier = Modifier.size(18.dp))
                }
            }
        }
    }

    if (showFundBudgetDialog) {
        var addedStr by remember { mutableStateOf("10000") }
        var fundError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showFundBudgetDialog = false },
            containerColor = NavyCard,
            title = { Text("Top Up Task Budget", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${task.title}\nCurrent Remaining: ${SecurityUtils.formatNaira(task.rewardBudgetRemaining)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = addedStr,
                        onValueChange = {
                            addedStr = it
                            fundError = null
                        },
                        label = { Text("Amount to Add (₦)", color = TextSecondary) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                    fundError?.let { Text(it, color = StatusRejected, style = MaterialTheme.typography.labelSmall) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = addedStr.toDoubleOrNull() ?: 0.0
                        viewModel.adminTopUpTaskBudget(
                            taskId = task.id,
                            addedBudget = amt,
                            onSuccess = { showFundBudgetDialog = false },
                            onError = { fundError = it }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                ) {
                    Text("Add Funds", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showFundBudgetDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
fun AdminCategoryRow(
    category: TaskCategoryEntity,
    viewModel: TaskFreeViewModel,
    onEdit: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = NavyCard),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(category.name, fontWeight = FontWeight.Bold, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (category.status == "ACTIVE") StatusSuccess.copy(alpha = 0.2f) else StatusPending.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = category.status,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (category.status == "ACTIVE") StatusSuccess else StatusPending,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                if (category.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(category.description, color = TextSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (category.status == "ACTIVE") {
                    TextButton(onClick = { viewModel.setCategoryStatus(category.id, "PAUSED") }) {
                        Text("Pause", color = StatusPending, style = MaterialTheme.typography.labelSmall)
                    }
                } else {
                    TextButton(onClick = { viewModel.setCategoryStatus(category.id, "ACTIVE") }) {
                        Text("Activate", color = GreenAccent, style = MaterialTheme.typography.labelSmall)
                    }
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = TextPrimary, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
fun AdminCreateOrEditTaskDialog(
    existingTask: TaskEntity?,
    categories: List<TaskCategoryEntity>,
    errorMessage: String? = null,
    onDismiss: () -> Unit,
    onSave: (TaskEntity) -> Unit
) {
    val parsedPayload = remember(existingTask) {
        EasyTaskPayloadParser.parse(existingTask?.interactivePayloadJson)
    }

    var taskMode by remember { mutableStateOf(existingTask?.taskMode ?: TaskEntity.MODE_EASY) }
    var easyTaskType by remember { mutableStateOf(existingTask?.easyTaskType ?: TaskEntity.EASY_WATCH_EARN) }
    var title by remember { mutableStateOf(existingTask?.title ?: "") }
    var hausaTitle by remember { mutableStateOf(existingTask?.hausaTitle ?: "") }
    var description by remember { mutableStateOf(existingTask?.description ?: "") }
    var hausaDescription by remember { mutableStateOf(existingTask?.hausaDescription ?: "") }
    var category by remember { mutableStateOf(existingTask?.category ?: if (categories.isNotEmpty()) categories.first().name else "Watch & Earn") }
    var rewardStr by remember { mutableStateOf(existingTask?.reward?.toInt()?.toString() ?: "350") }
    var slotsStr by remember { mutableStateOf(existingTask?.totalSlots?.toString() ?: "100") }
    var requirements by remember { mutableStateOf(existingTask?.requirements ?: "") }
    var instructions by remember { mutableStateOf(existingTask?.instructions ?: existingTask?.requirements ?: "") }
    var hausaInstructions by remember { mutableStateOf(existingTask?.hausaInstructions ?: "") }
    var hausaAudioScript by remember { mutableStateOf(existingTask?.hausaAudioScript ?: "") }
    var estimatedMinutesStr by remember { mutableStateOf(existingTask?.estimatedMinutes?.toString() ?: "3") }
    var dataUsageMbStr by remember { mutableStateOf(existingTask?.dataUsageMb?.toString() ?: "2.5") }
    var sponsorName by remember { mutableStateOf(existingTask?.sponsorName ?: "TASK FREE Partner Pool") }
    var budgetTotalStr by remember {
        mutableStateOf(
            if (existingTask != null && existingTask.rewardBudgetTotal > 0.0) {
                existingTask.rewardBudgetTotal.toInt().toString()
            } else {
                "50000"
            }
        )
    }
    var minAgeStr by remember { mutableStateOf(existingTask?.minAgeRequired?.toString() ?: "13") }
    var videoUrl by remember { mutableStateOf(existingTask?.videoUrl ?: "") }
    var proofRequirements by remember { mutableStateOf(existingTask?.proofRequirements ?: "Submit verified answer or proof") }
    var questionEn by remember { mutableStateOf(parsedPayload.questionEn) }
    var questionHa by remember { mutableStateOf(parsedPayload.questionHa) }
    var optionsEnCsv by remember { mutableStateOf(parsedPayload.optionsEn.joinToString(" | ")) }
    var optionsHaCsv by remember { mutableStateOf(parsedPayload.optionsHa.joinToString(" | ")) }
    var voiceSentenceHa by remember { mutableStateOf(parsedPayload.voiceSentenceHa) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NavyCard,
        title = {
            Text(if (existingTask == null) "Create Easy / Skill Task" else "Edit Task", color = TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!errorMessage.isNullOrBlank()) {
                    item {
                        Surface(shape = RoundedCornerShape(8.dp), color = StatusRejected.copy(alpha = 0.15f), modifier = Modifier.fillMaxWidth()) {
                            Text(errorMessage, color = StatusRejected, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(8.dp))
                        }
                    }
                }
                item {
                    Text("Task Mode", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(TaskEntity.MODE_EASY to "Easy Task", TaskEntity.MODE_SKILL to "Skill Task").forEach { (mode, label) ->
                            FilterChip(
                                selected = taskMode == mode,
                                onClick = { taskMode = mode },
                                label = { Text(label, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GreenAccent,
                                    selectedLabelColor = NavyPrimary,
                                    containerColor = DarkSurface,
                                    labelColor = TextPrimary
                                )
                            )
                        }
                    }
                }
                if (taskMode == TaskEntity.MODE_EASY) {
                    item {
                        Text("Easy Task Subtype", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TaskEntity.EASY_SUBTYPES.forEach { subtype ->
                                FilterChip(
                                    selected = easyTaskType == subtype,
                                    onClick = {
                                        easyTaskType = subtype
                                        if (category.isBlank() || category == "Surveys") {
                                            category = subtype.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
                                        }
                                    },
                                    label = { Text(subtype, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = GreenAccent,
                                        selectedLabelColor = NavyPrimary,
                                        containerColor = DarkSurface,
                                        labelColor = TextPrimary
                                    )
                                )
                            }
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("English Title *", color = TextSecondary) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                }
                item {
                    OutlinedTextField(
                        value = hausaTitle,
                        onValueChange = { hausaTitle = it },
                        label = { Text("Hausa Title (Taken Aiki da Hausa)", color = TextSecondary) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                }
                item {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category", color = TextSecondary) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = rewardStr,
                            onValueChange = { rewardStr = it },
                            label = { Text("Reward (₦)", color = TextSecondary) },
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                        )
                        OutlinedTextField(
                            value = slotsStr,
                            onValueChange = { slotsStr = it },
                            label = { Text("Slots", color = TextSecondary) },
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = sponsorName,
                            onValueChange = { sponsorName = it },
                            label = { Text("Sponsor / Client", color = TextSecondary) },
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                        )
                        OutlinedTextField(
                            value = budgetTotalStr,
                            onValueChange = { budgetTotalStr = it },
                            label = { Text("Funded Budget (₦)", color = TextSecondary) },
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = estimatedMinutesStr,
                            onValueChange = { estimatedMinutesStr = it },
                            label = { Text("Mins", color = TextSecondary) },
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                        )
                        OutlinedTextField(
                            value = dataUsageMbStr,
                            onValueChange = { dataUsageMbStr = it },
                            label = { Text("Data (MB)", color = TextSecondary) },
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                        )
                        OutlinedTextField(
                            value = minAgeStr,
                            onValueChange = { minAgeStr = it },
                            label = { Text("Min Age", color = TextSecondary) },
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("English Description *", color = TextSecondary) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                }
                item {
                    OutlinedTextField(
                        value = hausaDescription,
                        onValueChange = { hausaDescription = it },
                        label = { Text("Hausa Description (Bayani da Hausa)", color = TextSecondary) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                }
                item {
                    OutlinedTextField(
                        value = instructions,
                        onValueChange = { instructions = it },
                        label = { Text("Step-by-Step Instructions (EN)", color = TextSecondary) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                }
                item {
                    OutlinedTextField(
                        value = hausaInstructions,
                        onValueChange = { hausaInstructions = it },
                        label = { Text("Hausa Instructions (Ka'idojin Aiki)", color = TextSecondary) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                }
                item {
                    OutlinedTextField(
                        value = hausaAudioScript,
                        onValueChange = { hausaAudioScript = it },
                        label = { Text("Hausa Audio Voice Guidance Script", color = TextSecondary) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                }
                if (taskMode == TaskEntity.MODE_EASY) {
                    item {
                        OutlinedTextField(
                            value = videoUrl,
                            onValueChange = { videoUrl = it },
                            label = { Text("Video URL (Watch & Earn optional)", color = TextSecondary) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = questionHa,
                            onValueChange = { questionHa = it },
                            label = { Text("Interactive Quiz Question (HA)", color = TextSecondary) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = optionsHaCsv,
                            onValueChange = { optionsHaCsv = it },
                            label = { Text("Hausa Options separated by |", color = TextSecondary) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = voiceSentenceHa,
                            onValueChange = { voiceSentenceHa = it },
                            label = { Text("Hausa Sentence for Voice Recording", color = TextSecondary) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = proofRequirements,
                        onValueChange = { proofRequirements = it },
                        label = { Text("Proof Requirements", color = TextSecondary) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val reward = rewardStr.toDoubleOrNull() ?: 350.0
                    val slots = slotsStr.toIntOrNull() ?: 50
                    val estMins = estimatedMinutesStr.toIntOrNull() ?: 3
                    val dataMb = dataUsageMbStr.toDoubleOrNull() ?: 1.5
                    val budgetTotal = budgetTotalStr.toDoubleOrNull() ?: (reward * slots)
                    val minAge = minAgeStr.toIntOrNull()?.coerceIn(13, 21) ?: 13
                    val now = System.currentTimeMillis()

                    val optsEn = optionsEnCsv.split("|").map { it.trim() }.filter { it.isNotBlank() }
                    val optsHa = optionsHaCsv.split("|").map { it.trim() }.filter { it.isNotBlank() }
                    val newPayload = if (taskMode == TaskEntity.MODE_EASY) {
                        EasyTaskPayloadParser.encode(
                            parsedPayload.copy(
                                questionEn = questionEn.ifBlank { parsedPayload.questionEn },
                                questionHa = questionHa.ifBlank { parsedPayload.questionHa },
                                optionsEn = if (optsEn.isNotEmpty()) optsEn else parsedPayload.optionsEn,
                                optionsHa = if (optsHa.isNotEmpty()) optsHa else parsedPayload.optionsHa,
                                voiceSentenceHa = voiceSentenceHa.ifBlank { parsedPayload.voiceSentenceHa }
                            )
                        )
                    } else {
                        existingTask?.interactivePayloadJson ?: ""
                    }

                    val proofType = when {
                        taskMode == TaskEntity.MODE_EASY && easyTaskType == TaskEntity.EASY_VOICE_TASK -> "AUDIO"
                        taskMode == TaskEntity.MODE_EASY && easyTaskType == TaskEntity.EASY_PHOTO_TASK -> "PHOTO"
                        taskMode == TaskEntity.MODE_EASY && easyTaskType == TaskEntity.EASY_WATCH_EARN -> "VIDEO_QUIZ"
                        else -> existingTask?.requiredProofType ?: "TEXT"
                    }

                    val task = TaskEntity(
                        id = existingTask?.id ?: SecurityUtils.generateTaskId(),
                        title = title.trim(),
                        description = description.trim(),
                        category = category.trim(),
                        reward = reward,
                        totalSlots = slots,
                        completedSlots = existingTask?.completedSlots ?: 0,
                        taskStatus = existingTask?.taskStatus ?: "Active",
                        deadline = existingTask?.deadline ?: (now + (7 * 86400000L)),
                        requirements = instructions.ifBlank { requirements }.trim(),
                        instructions = instructions.trim(),
                        proofRequirements = proofRequirements.trim(),
                        estimatedMinutes = estMins,
                        minCompletionSeconds = existingTask?.minCompletionSeconds ?: 15,
                        requiredProofType = proofType,
                        createdAt = existingTask?.createdAt ?: now,
                        updatedAt = now,
                        expiresAt = existingTask?.expiresAt ?: (now + (7 * 86400000L)),
                        taskMode = taskMode,
                        easyTaskType = if (taskMode == TaskEntity.MODE_EASY) easyTaskType else null,
                        hausaTitle = hausaTitle.trim(),
                        hausaDescription = hausaDescription.trim(),
                        hausaInstructions = hausaInstructions.trim(),
                        hausaAudioScript = hausaAudioScript.trim(),
                        illustrationKey = when (easyTaskType) {
                            TaskEntity.EASY_WATCH_EARN -> "watch"
                            TaskEntity.EASY_VOICE_TASK, TaskEntity.EASY_LISTEN_ANSWER -> "voice"
                            TaskEntity.EASY_EDUCATIONAL_GAME -> "games"
                            else -> "photo"
                        },
                        videoUrl = videoUrl.trim(),
                        dataUsageMb = dataMb,
                        sponsorName = sponsorName.trim().ifBlank { "TASK FREE Partner Pool" },
                        rewardBudgetTotal = budgetTotal,
                        rewardBudgetRemaining = existingTask?.rewardBudgetRemaining ?: budgetTotal,
                        minAgeRequired = minAge,
                        interactivePayloadJson = newPayload
                    )
                    onSave(task)
                },
                enabled = title.isNotBlank() && description.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
            ) {
                Text(if (existingTask == null) "Publish Task" else "Save Changes", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@Composable
fun AdminCreateOrEditCategoryDialog(
    existingCategory: TaskCategoryEntity?,
    onDismiss: () -> Unit,
    onSave: (TaskCategoryEntity) -> Unit
) {
    var name by remember { mutableStateOf(existingCategory?.name ?: "") }
    var description by remember { mutableStateOf(existingCategory?.description ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NavyCard,
        title = {
            Text(if (existingCategory == null) "Add Category" else "Edit Category", color = TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Category Name (e.g. Data Entry, Surveys)", color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description", color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val now = System.currentTimeMillis()
                    val cat = TaskCategoryEntity(
                        id = existingCategory?.id ?: SecurityUtils.generateId("CAT"),
                        name = name.trim(),
                        description = description.trim(),
                        status = existingCategory?.status ?: "ACTIVE",
                        createdAt = existingCategory?.createdAt ?: now,
                        updatedAt = now
                    )
                    onSave(cat)
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
            ) {
                Text(if (existingCategory == null) "Create Category" else "Save Changes", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@Composable
fun AdminWithdrawalManagementTab(viewModel: TaskFreeViewModel) {
    val withdrawals by viewModel.allAdminWithdrawals.collectAsState()
    val currentAdminUser by viewModel.currentAdmin.collectAsState()
    val gwConfig = remember { GatewayConfigProvider.currentConfig() }
    var selectedFilter by remember { mutableStateOf("Processing") }
    val filters = listOf("All", "Pending", "Processing", "Paid", "Failed", "Rejected")

    var activeWthForAction by remember { mutableStateOf<WithdrawalEntity?>(null) }
    var actionType by remember { mutableStateOf<String?>(null) } // "APPROVE_PAY", "REJECT"
    var selectedGateway by remember { mutableStateOf("Paystack") }
    val gatewayOptions = listOf("Paystack", "NIBSS", "Flutterwave")
    var rejectReason by remember { mutableStateOf("") }
    var actionToast by remember { mutableStateOf<String?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }

    val filtered = if (selectedFilter == "All") {
        withdrawals
    } else {
        withdrawals.filter { it.status.equals(selectedFilter, ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Withdrawal & Payout Gateway",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "Gateway (${gwConfig.environmentLabel}): Provider-confirmed disbursement with atomic auto-refunds",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            OutlinedButton(
                onClick = { showExportDialog = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = GreenAccent),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Export Data", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filters.forEach { f ->
                val isSelected = selectedFilter == f
                val count = if (f == "All") withdrawals.size else withdrawals.count { it.status.equals(f, ignoreCase = true) }
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedFilter = f },
                    label = {
                        Text(
                            text = "$f ($count)",
                            color = if (isSelected) NavyPrimary else TextPrimary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GreenAccent,
                        containerColor = DarkSurface
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        borderColor = if (isSelected) GreenAccent else DarkBorder,
                        selectedBorderColor = GreenAccent,
                        enabled = true,
                        selected = isSelected
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.AccountBalanceWallet,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (selectedFilter == "All") "No payout requests yet." else "No $selectedFilter payout requests.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtered, key = { it.id }) { wth ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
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
                                Text(
                                    text = "ID: ${wth.id}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = GreenAccent
                                )
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = when (wth.status) {
                                        "Paid" -> StatusSuccess.copy(alpha = 0.2f)
                                        "Rejected", "Failed" -> StatusRejected.copy(alpha = 0.2f)
                                        else -> StatusPending.copy(alpha = 0.2f)
                                    }
                                ) {
                                    Text(
                                        text = wth.status,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = when (wth.status) {
                                            "Paid" -> StatusSuccess
                                            "Rejected", "Failed" -> StatusRejected
                                            else -> StatusPending
                                        },
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = wth.userName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = SecurityUtils.formatNaira(wth.amount),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = GreenAccent
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Bank: ${wth.bankName} (${wth.bankCode}) • ${SecurityUtils.maskAccountNumber(wth.accountNumber)} (${wth.accountName})",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Fee: ${SecurityUtils.formatNaira(wth.fee)} • Net Payout: ${SecurityUtils.formatNaira(wth.netAmount)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = GreenAccent
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Requested: ${SecurityUtils.formatDate(wth.requestedAt)} • User ID: ${wth.userId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )

                            if (wth.status == "Paid" && !wth.paymentReference.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = GreenAccent.copy(alpha = 0.1f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.CheckCircle, null, tint = GreenAccent, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Confirmed Paid • Transfer Ref: ${wth.paymentReference}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = GreenAccent
                                        )
                                    }
                                }
                            } else if (wth.status == "Processing" && !wth.paymentReference.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = StatusBlue.copy(alpha = 0.12f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Info, null, tint = StatusBlue, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Provider Transfer Ref: ${wth.paymentReference} — Awaiting Provider Confirmation",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = StatusBlue
                                        )
                                    }
                                }
                            } else if (wth.status == "Rejected" || wth.status == "Failed") {
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = StatusRejected.copy(alpha = 0.1f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Warning, null, tint = StatusRejected, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "${wth.status} Reason: ${wth.rejectionReason ?: "Provider transfer failed"} (Auto-Refunded)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StatusRejected
                                        )
                                    }
                                }
                            }

                            if ((wth.status == "Pending" || wth.status == "Processing") && wth.paymentReference.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            activeWthForAction = wth
                                            actionType = "APPROVE_PAY"
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = GreenAccent,
                                            contentColor = NavyPrimary
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Approve & Pay", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }

                                    Button(
                                        onClick = {
                                            activeWthForAction = wth
                                            actionType = "REJECT"
                                            rejectReason = ""
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = StatusRejected,
                                            contentColor = TextPrimary
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Close, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Reject & Refund", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                            } else if (wth.status == "Processing" && !wth.paymentReference.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.adminVerifyWithdrawalStatus(
                                                withdrawalId = wth.id,
                                                onSuccess = { msg -> actionToast = msg },
                                                onError = { err -> actionError = err }
                                            )
                                        },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusBlue),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.VerifiedUser, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Verify Provider Status", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }

                                    if (!gwConfig.isLiveMode) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = {
                                                    viewModel.adminConfirmSandboxWebhook(
                                                        withdrawalId = wth.id,
                                                        approve = true,
                                                        onSuccess = { msg -> actionToast = msg },
                                                        onError = { err -> actionError = err }
                                                    )
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = GreenAccent,
                                                    contentColor = NavyPrimary
                                                ),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("Confirm Sandbox", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                            }

                                            OutlinedButton(
                                                onClick = {
                                                    viewModel.adminConfirmSandboxWebhook(
                                                        withdrawalId = wth.id,
                                                        approve = false,
                                                        failureReason = "Sandbox simulated bank reversal",
                                                        onSuccess = { msg -> actionToast = msg },
                                                        onError = { err -> actionError = err }
                                                    )
                                                },
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusRejected),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("Fail Sandbox", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal: Automated Transfer API Payout (Section 2, 3)
    val approvePayWth = activeWthForAction
    if (actionType == "APPROVE_PAY" && approvePayWth != null) {
        val wth = approvePayWth
        AlertDialog(
            onDismissRequest = { actionType = null },
            containerColor = NavyCard,
            icon = { Icon(Icons.Default.AccountBalanceWallet, null, tint = GreenAccent, modifier = Modifier.size(46.dp)) },
            title = {
                Text(
                    text = "Approve & Pay via Gateway API",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        text = "Authorized administrative disbursement (${gwConfig.environmentLabel} mode). ${gwConfig.statusSummary} Transfer remains Processing until confirmed settled by the provider.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(shape = RoundedCornerShape(8.dp), color = NavySecondary, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("• Payout ID: ${wth.id}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text("• Beneficiary: ${wth.userName}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Text("• Bank: ${wth.bankName} (${SecurityUtils.maskAccountNumber(wth.accountNumber)})", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text("• Resolved Name: ${wth.accountName}", style = MaterialTheme.typography.labelSmall, color = GreenAccent)
                            Text("• Amount: ${SecurityUtils.formatNaira(wth.amount)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.ExtraBold, color = GreenAccent)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Select Disbursement Gateway:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        gatewayOptions.forEach { g ->
                            FilterChip(
                                selected = selectedGateway == g,
                                onClick = { selectedGateway = g },
                                label = { Text(g, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GreenAccent,
                                    selectedLabelColor = NavyPrimary
                                )
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        actionType = null
                        val wId = wth.id
                        val amt = wth.amount
                        val gtw = selectedGateway
                        activeWthForAction = null
                        viewModel.adminApproveAndPayWithdrawal(
                            withdrawalId = wId,
                            gateway = gtw,
                            onSuccess = { ref ->
                                actionToast = "Transfer of ${SecurityUtils.formatNaira(amt)} initiated via $gtw! Reference: $ref. Status stays Processing until provider settlement confirmation."
                            },
                            onError = { err ->
                                actionError = err
                            }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                ) {
                    Text("Disburse Payout Now", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { actionType = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    // Modal: Reject with Reason & Auto-Refund (Section 2, 4)
    val rejectWth = activeWthForAction
    if (actionType == "REJECT" && rejectWth != null) {
        val wth = rejectWth
        AlertDialog(
            onDismissRequest = { actionType = null },
            containerColor = NavyCard,
            icon = { Icon(Icons.Default.Warning, null, tint = StatusRejected, modifier = Modifier.size(46.dp)) },
            title = {
                Text(
                    text = "Reject & Auto-Refund Payout",
                    color = StatusRejected,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        text = "A rejection reason is mandatory. ₦${wth.amount} will be automatically refunded back to ${wth.userName}'s wallet balance in an atomic transaction.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = rejectReason,
                        onValueChange = { rejectReason = it },
                        label = { Text("Rejection Reason (Required)", color = TextSecondary) },
                        placeholder = { Text("e.g. Account name mismatch or bank USSD server unresponsive", color = TextMuted) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = DarkSurface,
                            unfocusedContainerColor = DarkSurface,
                            focusedBorderColor = StatusRejected,
                            unfocusedBorderColor = DarkBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (rejectReason.isNotBlank()) {
                            actionType = null
                            val wId = wth.id
                            val amt = wth.amount
                            val reason = rejectReason
                            activeWthForAction = null
                            viewModel.adminRejectAndRefundWithdrawal(
                                withdrawalId = wId,
                                reason = reason,
                                onSuccess = {
                                    actionToast = "Withdrawal $wId rejected. ${SecurityUtils.formatNaira(amt)} has been automatically refunded to earner's wallet."
                                },
                                onError = { err ->
                                    actionError = err
                                }
                            )
                        }
                    },
                    enabled = rejectReason.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRejected, contentColor = TextPrimary)
                ) {
                    Text("Reject & Refund Wallet", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { actionType = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    // Feedback Alerts
    actionToast?.let { msg ->
        AlertDialog(
            onDismissRequest = { actionToast = null },
            containerColor = NavyCard,
            icon = { Icon(Icons.Default.CheckCircle, null, tint = GreenAccent) },
            title = { Text("Payout Operation Completed", color = TextPrimary) },
            text = { Text(msg, color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = { actionToast = null },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                ) {
                    Text("OK")
                }
            }
        )
    }

    actionError?.let { err ->
        AlertDialog(
            onDismissRequest = { actionError = null },
            containerColor = NavyCard,
            icon = { Icon(Icons.Default.Warning, null, tint = StatusRejected) },
            title = { Text("Payout Operation Failed", color = StatusRejected) },
            text = { Text(err, color = TextPrimary) },
            confirmButton = {
                Button(
                    onClick = { actionError = null },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                ) {
                    Text("OK")
                }
            }
        )
    }

    if (showExportDialog) {
        val filterDesc = "Status: $selectedFilter"
        AdminExportDialog(
            title = "Export Withdrawals",
            reportType = "Withdrawal Disbursements",
            recordCount = filtered.size,
            filterDescription = filterDesc,
            csvContentProvider = {
                val admin = currentAdminUser ?: throw SecurityException("Unauthorized: Admin session required.")
                AdminExportManager.generateWithdrawalsCsv(
                    adminUser = admin,
                    withdrawals = filtered,
                    filterDescription = filterDesc
                )
            },
            xlsxFileProvider = { ctx ->
                val admin = currentAdminUser ?: throw SecurityException("Unauthorized: Admin session required.")
                AdminExportManager.exportWithdrawalsToXlsxFile(
                    context = ctx,
                    adminUser = admin,
                    withdrawals = filtered,
                    filterDescription = filterDesc
                )
            },
            filePrefix = "Withdrawals_$selectedFilter",
            viewModel = viewModel,
            adminUser = currentAdminUser,
            onDismiss = { showExportDialog = false }
        )
    }
}



@Composable
fun AdminTransactionsTab(viewModel: TaskFreeViewModel) {
    val txns by viewModel.allAdminTransactions.collectAsState()
    val allUsers by viewModel.allAdminUsers.collectAsState()
    val currentAdminUser by viewModel.currentAdmin.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var filterUserId by remember { mutableStateOf("") }
    var filterTxnId by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf("ALL") }
    var selectedStatusFilter by remember { mutableStateOf("ALL") }
    var filterStartDateStr by remember { mutableStateOf("") }
    var filterEndDateStr by remember { mutableStateOf("") }
    var filterMinAmountStr by remember { mutableStateOf("") }
    var filterMaxAmountStr by remember { mutableStateOf("") }

    var showAdvancedFilters by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }

    val userMap = remember(allUsers) {
        allUsers.associate { it.id to it.fullName }
    }

    // Reconstruct ledger running balances per earner
    val enrichedRecords = remember(txns, userMap) {
        AdminTransactionExportManager.enrichTransactionsWithLedgerBalances(txns, userMap)
    }

    val filterCriteria = remember(
        searchQuery, filterUserId, filterTxnId, selectedTypeFilter, selectedStatusFilter,
        filterStartDateStr, filterEndDateStr, filterMinAmountStr, filterMaxAmountStr
    ) {
        val startMillis = AdminTransactionExportManager.parseDateInput(filterStartDateStr, isEndOfDay = false)
        val endMillis = AdminTransactionExportManager.parseDateInput(filterEndDateStr, isEndOfDay = true)
        val minAmt = filterMinAmountStr.toDoubleOrNull()
        val maxAmt = filterMaxAmountStr.toDoubleOrNull()

        TransactionFilterCriteria(
            query = searchQuery,
            userId = filterUserId,
            transactionId = filterTxnId,
            type = selectedTypeFilter,
            status = selectedStatusFilter,
            startDate = startMillis,
            endDate = endMillis,
            minAmount = minAmt,
            maxAmount = maxAmt
        )
    }

    val filteredRecords = remember(enrichedRecords, filterCriteria) {
        AdminTransactionExportManager.filterRecords(enrichedRecords, filterCriteria)
    }

    val summary = remember(filteredRecords) {
        AdminTransactionExportManager.calculateSummary(filteredRecords)
    }

    val activeFilterCount = remember(
        filterUserId, filterTxnId, selectedTypeFilter, selectedStatusFilter,
        filterStartDateStr, filterEndDateStr, filterMinAmountStr, filterMaxAmountStr
    ) {
        var count = 0
        if (filterUserId.isNotBlank()) count++
        if (filterTxnId.isNotBlank()) count++
        if (selectedTypeFilter != "ALL") count++
        if (selectedStatusFilter != "ALL") count++
        if (filterStartDateStr.isNotBlank()) count++
        if (filterEndDateStr.isNotBlank()) count++
        if (filterMinAmountStr.isNotBlank()) count++
        if (filterMaxAmountStr.isNotBlank()) count++
        count
    }

    fun applyDatePreset(preset: String) {
        val cal = java.util.Calendar.getInstance()
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
        when (preset) {
            "TODAY" -> {
                val todayStr = sdf.format(cal.time)
                filterStartDateStr = todayStr
                filterEndDateStr = todayStr
            }
            "LAST_7" -> {
                filterEndDateStr = sdf.format(cal.time)
                cal.add(java.util.Calendar.DAY_OF_YEAR, -7)
                filterStartDateStr = sdf.format(cal.time)
            }
            "LAST_30" -> {
                filterEndDateStr = sdf.format(cal.time)
                cal.add(java.util.Calendar.DAY_OF_YEAR, -30)
                filterStartDateStr = sdf.format(cal.time)
            }
            "CLEAR" -> {
                filterStartDateStr = ""
                filterEndDateStr = ""
            }
        }
    }

    fun resetAllFilters() {
        searchQuery = ""
        filterUserId = ""
        filterTxnId = ""
        selectedTypeFilter = "ALL"
        selectedStatusFilter = "ALL"
        filterStartDateStr = ""
        filterEndDateStr = ""
        filterMinAmountStr = ""
        filterMaxAmountStr = ""
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Global Transaction Ledger", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text("${filteredRecords.size} of ${enrichedRecords.size} transactions • Verified Ledger", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showAdvancedFilters = !showAdvancedFilters },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (activeFilterCount > 0) GreenAccent else TextSecondary
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (activeFilterCount > 0) "Filters ($activeFilterCount)" else "Filters", style = MaterialTheme.typography.labelSmall)
                    }

                    Button(
                        onClick = { showExportDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("download_transactions_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = "Download Transactions", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Download Transactions", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Live Ledger Summary Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DarkSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Credits Inflow", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = SecurityUtils.formatNaira(summary.totalCredits),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = GreenAccent
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DarkSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Debits Outflow", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = SecurityUtils.formatNaira(summary.totalDebits),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = StatusRejected
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DarkSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Net Volume", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = SecurityUtils.formatNaira(summary.netTotal),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (summary.netTotal >= 0) GreenAccent else StatusRejected
                        )
                    }
                }
            }
        }

        // Search Input
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search by Reference, User, Description...", color = TextSecondary) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = GreenAccent) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextMuted)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = DarkSurface,
                    unfocusedContainerColor = DarkSurface,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedBorderColor = GreenAccent,
                    unfocusedBorderColor = DarkBorder
                )
            )
        }

        // Advanced Filter Panel (Collapsible)
        if (showAdvancedFilters) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GreenAccent.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Advanced Filters & Audit Criteria",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = GreenAccent
                            )
                            TextButton(onClick = { resetAllFilters() }) {
                                Text("Reset All", color = StatusRejected, style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        // User ID & Txn ID Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = filterUserId,
                                onValueChange = { filterUserId = it },
                                label = { Text("User ID (e.g. USR-001)", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = NavyCard,
                                    unfocusedContainerColor = NavyCard,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )
                            OutlinedTextField(
                                value = filterTxnId,
                                onValueChange = { filterTxnId = it },
                                label = { Text("Txn ID / Ref", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = NavyCard,
                                    unfocusedContainerColor = NavyCard,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )
                        }

                        // Date Range Row (Start Date & End Date)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = filterStartDateStr,
                                onValueChange = { filterStartDateStr = it },
                                label = { Text("Start Date (YYYY-MM-DD)", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = NavyCard,
                                    unfocusedContainerColor = NavyCard,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )
                            OutlinedTextField(
                                value = filterEndDateStr,
                                onValueChange = { filterEndDateStr = it },
                                label = { Text("End Date (YYYY-MM-DD)", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = NavyCard,
                                    unfocusedContainerColor = NavyCard,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )
                        }

                        // Date Quick Presets
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = filterStartDateStr.isBlank() && filterEndDateStr.isBlank(),
                                onClick = { applyDatePreset("CLEAR") },
                                label = { Text("All Time", style = MaterialTheme.typography.labelSmall) }
                            )
                            FilterChip(
                                selected = false,
                                onClick = { applyDatePreset("TODAY") },
                                label = { Text("Today", style = MaterialTheme.typography.labelSmall) }
                            )
                            FilterChip(
                                selected = false,
                                onClick = { applyDatePreset("LAST_7") },
                                label = { Text("Last 7 Days", style = MaterialTheme.typography.labelSmall) }
                            )
                            FilterChip(
                                selected = false,
                                onClick = { applyDatePreset("LAST_30") },
                                label = { Text("Last 30 Days", style = MaterialTheme.typography.labelSmall) }
                            )
                        }

                        // Amount Range Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = filterMinAmountStr,
                                onValueChange = { filterMinAmountStr = it },
                                label = { Text("Min Amount (₦)", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = NavyCard,
                                    unfocusedContainerColor = NavyCard,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )
                            OutlinedTextField(
                                value = filterMaxAmountStr,
                                onValueChange = { filterMaxAmountStr = it },
                                label = { Text("Max Amount (₦)", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = NavyCard,
                                    unfocusedContainerColor = NavyCard,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )
                        }
                    }
                }
            }
        }

        // Type & Status Filters
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Type: ", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                listOf("ALL" to "All", "REWARDS" to "Rewards", "WITHDRAWALS" to "Withdrawals", "REFERRALS" to "Referrals", "ADJUSTMENTS" to "Adjustments").forEach { (k, label) ->
                    FilterChip(
                        selected = selectedTypeFilter == k,
                        onClick = { selectedTypeFilter = k },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GreenAccent,
                            selectedLabelColor = NavyPrimary,
                            containerColor = DarkSurface,
                            labelColor = TextSecondary
                        )
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))
                Text("Status: ", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                listOf("ALL", "COMPLETED", "PENDING", "FAILED").forEach { st ->
                    FilterChip(
                        selected = selectedStatusFilter == st,
                        onClick = { selectedStatusFilter = st },
                        label = { Text(st, style = MaterialTheme.typography.labelSmall) },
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

        // Active Filter Badges
        if (activeFilterCount > 0) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Applied:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    if (filterUserId.isNotBlank()) {
                        FilterChip(selected = true, onClick = { filterUserId = "" }, label = { Text("User: $filterUserId ×") })
                    }
                    if (filterTxnId.isNotBlank()) {
                        FilterChip(selected = true, onClick = { filterTxnId = "" }, label = { Text("Txn: $filterTxnId ×") })
                    }
                    if (filterStartDateStr.isNotBlank() || filterEndDateStr.isNotBlank()) {
                        FilterChip(
                            selected = true,
                            onClick = { filterStartDateStr = ""; filterEndDateStr = "" },
                            label = { Text("Date: ${filterStartDateStr.ifBlank { "..." }} to ${filterEndDateStr.ifBlank { "..." }} ×") }
                        )
                    }
                    if (filterMinAmountStr.isNotBlank() || filterMaxAmountStr.isNotBlank()) {
                        FilterChip(
                            selected = true,
                            onClick = { filterMinAmountStr = ""; filterMaxAmountStr = "" },
                            label = { Text("Amount: ₦${filterMinAmountStr.ifBlank { "0" }} - ₦${filterMaxAmountStr.ifBlank { "∞" }} ×") }
                        )
                    }
                }
            }
        }

        // Empty State
        if (filteredRecords.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DarkSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.History, null, tint = TextMuted, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No Transactions Match Filter Criteria", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Try resetting filters or adjusting search parameters.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(onClick = { resetAllFilters() }) {
                            Text("Clear All Filters", color = GreenAccent)
                        }
                    }
                }
            }
        }

        // Transaction Ledger Items with Ledger Balances
        items(filteredRecords) { record ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = NavyCard),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = record.description,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "${record.userName} • ID: ${record.userId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = GreenAccent
                            )
                            Text(
                                text = "Ref: ${record.referenceId} • ${SecurityUtils.formatDate(record.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = (if (record.amount >= 0) "+" else "") + SecurityUtils.formatNaira(record.amount),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (record.amount >= 0) GreenAccent else StatusRejected
                            )
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = when {
                                    record.status.equals("Completed", true) || record.status.equals("Approved", true) -> StatusSuccess.copy(alpha = 0.2f)
                                    record.status.equals("Pending", true) -> StatusPending.copy(alpha = 0.2f)
                                    else -> StatusRejected.copy(alpha = 0.2f)
                                }
                            ) {
                                Text(
                                    text = record.status.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        record.status.equals("Completed", true) || record.status.equals("Approved", true) -> StatusSuccess
                                        record.status.equals("Pending", true) -> StatusPending
                                        else -> StatusRejected
                                    },
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    // Ledger running balance tracker line
                    androidx.compose.material3.HorizontalDivider(color = DarkBorder.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Ledger: Prev ${SecurityUtils.formatNaira(record.previousBalance)} → New ${SecurityUtils.formatNaira(record.newBalance)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        Text(
                            text = record.type.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }

    if (showExportDialog) {
        val filterDesc = buildString {
            append("Query: '${searchQuery.ifBlank { "All" }}'")
            if (filterUserId.isNotBlank()) append(" | User: $filterUserId")
            if (filterTxnId.isNotBlank()) append(" | Txn: $filterTxnId")
            append(" | Type: $selectedTypeFilter")
            append(" | Status: $selectedStatusFilter")
            if (filterStartDateStr.isNotBlank() || filterEndDateStr.isNotBlank()) {
                append(" | Dates: ${filterStartDateStr.ifBlank { "start" }} to ${filterEndDateStr.ifBlank { "end" }}")
            }
            if (filterMinAmountStr.isNotBlank() || filterMaxAmountStr.isNotBlank()) {
                append(" | Amount: ₦${filterMinAmountStr.ifBlank { "0" }} - ₦${filterMaxAmountStr.ifBlank { "∞" }}")
            }
        }

        AdminTransactionExportDialog(
            records = filteredRecords,
            filterDescription = filterDesc,
            viewModel = viewModel,
            adminUser = currentAdminUser,
            onDismiss = { showExportDialog = false }
        )
    }
}

@Composable
fun AdminBroadcastTab(viewModel: TaskFreeViewModel) {
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Admin") }
    var targetRoute by remember { mutableStateOf("") }
    var successMsg by remember { mutableStateOf<String?>(null) }
    var isBroadcasting by remember { mutableStateOf(false) }

    val categories = listOf("Admin", "System", "Tasks", "Wallet", "Referral")
    val routes = listOf(
        "" to "None (General Notification)",
        "tasks" to "Tasks Marketplace",
        "wallet" to "Wallet & Payouts",
        "referrals" to "Referral Page",
        "support" to "Support Desk"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Broadcast Notification Management", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
        Text("Broadcast verified announcements with instant push alerts to all registered earners", style = MaterialTheme.typography.bodySmall, color = TextSecondary)

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Announcement Title", color = TextSecondary) },
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
        )

        Column {
            Text("Notification Category", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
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
            value = message,
            onValueChange = { message = it },
            label = { Text("Announcement Message", color = TextSecondary) },
            modifier = Modifier.fillMaxWidth(),
            minLines = 4,
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
        )

        Column {
            Text("Deep-link Target Screen", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                routes.forEach { (route, label) ->
                    FilterChip(
                        selected = targetRoute == route,
                        onClick = { targetRoute = route },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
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

        Button(
            onClick = {
                isBroadcasting = true
                viewModel.broadcastAnnouncement(
                    title = title,
                    message = message,
                    category = category,
                    targetRoute = targetRoute,
                    onSuccess = { count ->
                        isBroadcasting = false
                        title = ""
                        message = ""
                        successMsg = "Broadcast sent successfully to $count registered earners!"
                    },
                    onError = {
                        isBroadcasting = false
                    }
                )
            },
            enabled = title.isNotBlank() && message.isNotBlank() && !isBroadcasting,
            colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Notifications, null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (isBroadcasting) "Dispatching..." else "Send Announcement", fontWeight = FontWeight.Bold)
        }

        successMsg?.let { msg ->
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = GreenAccent.copy(alpha = 0.15f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = msg,
                    color = GreenAccent,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}

@Composable
fun AdminSupportDeskTab(viewModel: TaskFreeViewModel) {
    val tickets by viewModel.allAdminTickets.collectAsState()
    var activeTicketForReply by remember { mutableStateOf<SupportTicketEntity?>(null) }
    var replyText by remember { mutableStateOf("") }
    var selectedStatusToAssign by remember { mutableStateOf("RESOLVED") }
    var ticketStatusFilter by remember { mutableStateOf("All") }

    val statusFilters = listOf("All", "OPEN", "IN PROGRESS", "WAITING FOR USER", "RESOLVED")

    val filteredTickets = remember(tickets, ticketStatusFilter) {
        if (ticketStatusFilter == "All") tickets
        else tickets.filter { it.status.equals(ticketStatusFilter, ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Support Desk Management", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text("Review earner inquiries, send official responses & resolve tickets", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Status Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            statusFilters.forEach { status ->
                FilterChip(
                    selected = ticketStatusFilter == status,
                    onClick = { ticketStatusFilter = status },
                    label = { Text(status, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GreenAccent,
                        selectedLabelColor = DarkBackground,
                        containerColor = DarkSurface,
                        labelColor = TextSecondary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (filteredTickets.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No support tickets in this filter.", color = TextSecondary)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filteredTickets, key = { it.id }) { ticket ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = NavyCard),
                        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("#${ticket.id} • ${ticket.subject}", fontWeight = FontWeight.Bold, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = when (ticket.status) {
                                        "OPEN" -> StatusPending.copy(alpha = 0.2f)
                                        "RESOLVED", "CLOSED" -> StatusSuccess.copy(alpha = 0.2f)
                                        else -> StatusMoreInfo.copy(alpha = 0.2f)
                                    }
                                ) {
                                    Text(
                                        text = ticket.status,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when (ticket.status) {
                                            "OPEN" -> StatusPending
                                            "RESOLVED", "CLOSED" -> StatusSuccess
                                            else -> StatusMoreInfo
                                        },
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text("By: ${ticket.userName} (${ticket.userEmail}) • Cat: ${ticket.category}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(ticket.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)

                            if (!ticket.adminResponse.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = DarkSurface,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text("Official Response (${ticket.assignedTo ?: "Admin"}):", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = GreenAccent)
                                        Text(ticket.adminResponse, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(SecurityUtils.formatDate(ticket.createdAt), style = MaterialTheme.typography.labelSmall, color = TextMuted)

                                Button(
                                    onClick = {
                                        activeTicketForReply = ticket
                                        replyText = ""
                                        selectedStatusToAssign = if (ticket.status == "OPEN") "WAITING FOR USER" else "RESOLVED"
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Text(if (ticket.status == "RESOLVED" || ticket.status == "CLOSED") "Update / Reopen" else "Respond & Status", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    activeTicketForReply?.let { ticket ->
        AlertDialog(
            onDismissRequest = { activeTicketForReply = null },
            containerColor = NavyCard,
            title = { Text("Respond to Ticket #${ticket.id}", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Subject: ${ticket.subject}", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                    Text("User: ${ticket.userName} (${ticket.userEmail})", color = TextMuted, style = MaterialTheme.typography.labelSmall)

                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        label = { Text("Response to User", color = TextSecondary) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )

                    Column {
                        Text("Update Ticket Status", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        val statuses = listOf("WAITING FOR USER", "IN PROGRESS", "RESOLVED", "CLOSED")
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            statuses.forEach { st ->
                                FilterChip(
                                    selected = selectedStatusToAssign == st,
                                    onClick = { selectedStatusToAssign = st },
                                    label = { Text(st, style = MaterialTheme.typography.labelSmall) },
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
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val tId = ticket.id
                        val r = replyText
                        val s = selectedStatusToAssign
                        activeTicketForReply = null
                        viewModel.adminReplyTicket(tId, r, s, {}, {})
                    },
                    enabled = replyText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                ) {
                    Text("Send Response", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { activeTicketForReply = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}

@Composable
fun AdminAuditLogsTab(viewModel: TaskFreeViewModel) {
    val logs by viewModel.allAdminAuditLogs.collectAsState()
    val clipboardManager = LocalClipboardManager.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedActionFilter by remember { mutableStateOf("ALL") }
    var selectedStatusFilter by remember { mutableStateOf("ALL") }
    var selectedDateRange by remember { mutableStateOf("ALL") }
    var selectedUserFilter by remember { mutableStateOf("ALL") }
    var currentPage by remember { mutableIntStateOf(1) }
    val pageSize = 10

    var showAdjustDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    val currentAdminUser by viewModel.currentAdmin.collectAsState()
    var selectedLogForDetails by remember { mutableStateOf<AuditLogEntity?>(null) }
    var copyNotice by remember { mutableStateOf<String?>(null) }

    // Reset page to 1 whenever any filter or search query changes
    LaunchedEffect(searchQuery, selectedActionFilter, selectedStatusFilter, selectedDateRange, selectedUserFilter) {
        currentPage = 1
    }

    val now = System.currentTimeMillis()

    // Distinct user IDs in audit logs for quick filtering
    val uniqueUserIds = remember(logs) {
        logs.mapNotNull { it.userId }.filter { it.isNotBlank() }.distinct()
    }

    val filteredLogs = remember(logs, searchQuery, selectedActionFilter, selectedStatusFilter, selectedDateRange, selectedUserFilter) {
        logs.filter { log ->
            // Search query matches audit ID, reference, user ID, details, reason, target ID, or admin
            val matchesQuery = searchQuery.isBlank() ||
                log.id.contains(searchQuery, ignoreCase = true) ||
                log.transactionReference.contains(searchQuery, ignoreCase = true) ||
                log.targetId.contains(searchQuery, ignoreCase = true) ||
                (log.userId != null && log.userId.contains(searchQuery, ignoreCase = true)) ||
                log.details.contains(searchQuery, ignoreCase = true) ||
                (log.reason != null && log.reason.contains(searchQuery, ignoreCase = true)) ||
                log.adminName.contains(searchQuery, ignoreCase = true) ||
                log.adminUserId.contains(searchQuery, ignoreCase = true)

            // Action type filter
            val matchesAction = when (selectedActionFilter) {
                "ALL" -> true
                "REWARDS" -> log.action.contains("REWARD", ignoreCase = true)
                "WITHDRAWALS" -> log.action.contains("WITHDRAWAL", ignoreCase = true)
                "PAYOUTS" -> log.action.contains("PAYOUT", ignoreCase = true)
                "REJECTIONS" -> log.action.contains("REJECT", ignoreCase = true)
                "FAILED" -> log.action.contains("FAIL", ignoreCase = true)
                "ADJUSTMENTS" -> log.action.contains("ADJUSTMENT", ignoreCase = true)
                else -> log.action.equals(selectedActionFilter, ignoreCase = true)
            }

            // Status filter
            val matchesStatus = when (selectedStatusFilter) {
                "ALL" -> true
                "APPROVED" -> log.newStatus.equals("Approved", ignoreCase = true)
                "REJECTED" -> log.newStatus.equals("Rejected", ignoreCase = true)
                "PAID" -> log.newStatus.equals("Paid", ignoreCase = true)
                "FAILED" -> log.newStatus.equals("Failed", ignoreCase = true)
                "PROCESSING" -> log.newStatus.equals("Processing", ignoreCase = true)
                "PENDING" -> log.newStatus.equals("Pending", ignoreCase = true) || log.newStatus.equals("Under Review", ignoreCase = true)
                else -> true
            }

            // Date filter
            val matchesDate = when (selectedDateRange) {
                "ALL" -> true
                "24H" -> (now - log.timestamp) <= 86400000L
                "7D" -> (now - log.timestamp) <= 7 * 86400000L
                "30D" -> (now - log.timestamp) <= 30 * 86400000L
                else -> true
            }

            // User filter
            val matchesUser = when (selectedUserFilter) {
                "ALL" -> true
                else -> log.userId.equals(selectedUserFilter, ignoreCase = true)
            }

            matchesQuery && matchesAction && matchesStatus && matchesDate && matchesUser
        }
    }

    // Pagination calculations
    val totalPages = maxOf(1, ceil(filteredLogs.size.toDouble() / pageSize).toInt())
    val safePage = currentPage.coerceIn(1, totalPages)
    val startIndex = (safePage - 1) * pageSize
    val endIndex = min(filteredLogs.size, safePage * pageSize)
    val paginatedLogs = if (filteredLogs.isEmpty()) emptyList() else filteredLogs.subList(startIndex, endIndex)

    val isFilterActive = searchQuery.isNotBlank() || selectedActionFilter != "ALL" || selectedStatusFilter != "ALL" || selectedDateRange != "ALL" || selectedUserFilter != "ALL"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = GreenAccent, modifier = Modifier.size(20.dp))
                        Text("Admin Transaction Audit Log", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                    }
                    Text(
                        text = if (filteredLogs.isEmpty()) "0 audit records" else "Showing ${startIndex + 1}–$endIndex of ${filteredLogs.size} records (${logs.size} total in ledger)",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { showExportDialog = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GreenAccent),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Export Data", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { showAdjustDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Authorize Adjustment", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Search Input
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search by Audit ID, Ref, User ID, Target ID, Actor, Details...", color = TextSecondary) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = GreenAccent) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search", tint = TextMuted)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = DarkSurface,
                    unfocusedContainerColor = DarkSurface,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedBorderColor = GreenAccent,
                    unfocusedBorderColor = DarkBorder
                )
            )
        }

        // Action Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Action Type Filter", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    if (isFilterActive) {
                        TextButton(
                            onClick = {
                                searchQuery = ""
                                selectedActionFilter = "ALL"
                                selectedStatusFilter = "ALL"
                                selectedDateRange = "ALL"
                                selectedUserFilter = "ALL"
                            }
                        ) {
                            Text("Reset All Filters", style = MaterialTheme.typography.labelSmall, color = GreenAccent)
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val actionOptions = listOf(
                        "ALL" to "All Actions",
                        "REWARDS" to "Task Credits",
                        "WITHDRAWALS" to "Withdrawals",
                        "PAYOUTS" to "Confirmed Payouts",
                        "REJECTIONS" to "Rejections",
                        "FAILED" to "Failed Attempts",
                        "ADJUSTMENTS" to "Adjustments"
                    )
                    actionOptions.forEach { (key, label) ->
                        FilterChip(
                            selected = selectedActionFilter == key,
                            onClick = { selectedActionFilter = key },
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

        // Status & Date Range Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Status: ", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    listOf("ALL", "APPROVED", "REJECTED", "PAID", "FAILED", "PROCESSING", "PENDING").forEach { st ->
                        FilterChip(
                            selected = selectedStatusFilter == st,
                            onClick = { selectedStatusFilter = st },
                            label = { Text(st, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GreenAccent,
                                selectedLabelColor = NavyPrimary,
                                containerColor = DarkSurface,
                                labelColor = TextSecondary
                            )
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Date: ", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    listOf("ALL" to "All", "24H" to "Last 24h", "7D" to "7 Days", "30D" to "30 Days").forEach { (dKey, dLabel) ->
                        FilterChip(
                            selected = selectedDateRange == dKey,
                            onClick = { selectedDateRange = dKey },
                            label = { Text(dLabel, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GreenAccent,
                                selectedLabelColor = NavyPrimary,
                                containerColor = DarkSurface,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }

                // User ID filter chips if users are present
                if (uniqueUserIds.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("User Filter: ", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        FilterChip(
                            selected = selectedUserFilter == "ALL",
                            onClick = { selectedUserFilter = "ALL" },
                            label = { Text("All Users", style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GreenAccent,
                                selectedLabelColor = NavyPrimary,
                                containerColor = DarkSurface,
                                labelColor = TextSecondary
                            )
                        )
                        uniqueUserIds.forEach { uid ->
                            FilterChip(
                                selected = selectedUserFilter == uid,
                                onClick = { selectedUserFilter = uid },
                                label = { Text(uid, style = MaterialTheme.typography.labelSmall) },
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
        }

        // Empty state
        if (filteredLogs.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DarkSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.History, null, tint = TextMuted, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No Audit Records Found Matching Filters", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text("Try broadening your search term or resetting the action filters.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }

        // List of paginated audit log records
        items(paginatedLogs) { log ->
            val actionResult = when {
                log.action.contains("FAIL", true) || log.newStatus?.equals("Failed", true) == true -> "Failed"
                log.action.contains("REJECT", true) || log.newStatus?.equals("Rejected", true) == true -> "Rejected"
                log.newStatus?.equals("Processing", true) == true || log.newStatus?.equals("Pending", true) == true -> "Processing"
                else -> "Success"
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedLogForDetails = log },
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = NavyCard),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Header row: Action Badge + Action Result + Date
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = when (actionResult) {
                                    "Failed" -> StatusRejected.copy(alpha = 0.2f)
                                    "Rejected" -> StatusRejected.copy(alpha = 0.2f)
                                    "Processing" -> StatusPending.copy(alpha = 0.2f)
                                    else -> GreenAccent.copy(alpha = 0.2f)
                                }
                            ) {
                                Text(
                                    text = log.action,
                                    fontWeight = FontWeight.Bold,
                                    color = when (actionResult) {
                                        "Failed" -> StatusRejected
                                        "Rejected" -> StatusRejected
                                        "Processing" -> StatusPending
                                        else -> GreenAccent
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = when (actionResult) {
                                    "Failed" -> StatusRejected
                                    "Rejected" -> StatusRejected
                                    "Processing" -> StatusPending
                                    else -> GreenAccent
                                }
                            ) {
                                Text(
                                    text = actionResult,
                                    color = NavyPrimary,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = SecurityUtils.formatDate(log.timestamp),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }

                    // Audit ID & Amount
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Audit ID: #${log.id}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary
                        )

                        if (log.amount != null) {
                            Text(
                                text = SecurityUtils.formatNaira(log.amount),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (log.amount >= 0) GreenAccent else StatusRejected
                            )
                        }
                    }

                    // Reference & Target ID
                    Text(
                        text = "Ref: ${if (log.transactionReference.isNotBlank()) log.transactionReference else log.targetId}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    // Status change transition
                    if (log.previousStatus != null || log.newStatus != null) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = DarkSurface
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Status: ", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(log.previousStatus ?: "None", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text("➔", style = MaterialTheme.typography.labelSmall, color = GreenAccent)
                                Text(
                                    log.newStatus ?: "Updated",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = when (actionResult) {
                                        "Failed" -> StatusRejected
                                        "Rejected" -> StatusRejected
                                        else -> GreenAccent
                                    }
                                )
                            }
                        }
                    }

                    // Details text preview
                    Text(log.details, style = MaterialTheme.typography.bodySmall, color = TextSecondary)

                    // Reason if recorded
                    if (!log.reason.isNullOrBlank()) {
                        Text("Reason: ${log.reason}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }

                    // Actor metadata footer and View Detail affordance
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Actor: ${log.adminName} (${log.adminUserId})",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            if (log.userId != null) {
                                Text(
                                    text = "User: ${log.userId}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GreenAccent
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Visibility, contentDescription = "View Details", tint = GreenAccent, modifier = Modifier.size(16.dp))
                            Text("View Details", style = MaterialTheme.typography.labelSmall, color = GreenAccent, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Pagination Bar (at bottom of the list)
        if (filteredLogs.isNotEmpty() && totalPages > 1) {
            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DarkSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { if (safePage > 1) currentPage = safePage - 1 },
                            enabled = safePage > 1,
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = GreenAccent)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous Page", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Prev", style = MaterialTheme.typography.labelSmall)
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = NavyCard
                        ) {
                            Text(
                                text = "Page $safePage of $totalPages",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = GreenAccent,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }

                        OutlinedButton(
                            onClick = { if (safePage < totalPages) currentPage = safePage + 1 },
                            enabled = safePage < totalPages,
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = GreenAccent)
                        ) {
                            Text("Next", style = MaterialTheme.typography.labelSmall)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next Page", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }

    // Modal: Detailed Audit-Record Viewing
    val selectedLogEntry = selectedLogForDetails
    if (selectedLogEntry != null) {
        val selectedLog = selectedLogEntry
        val actionResult = when {
            selectedLog.action.contains("FAIL", true) || selectedLog.newStatus?.equals("Failed", true) == true -> "Failed"
            selectedLog.action.contains("REJECT", true) || selectedLog.newStatus?.equals("Rejected", true) == true -> "Rejected"
            selectedLog.newStatus?.equals("Processing", true) == true || selectedLog.newStatus?.equals("Pending", true) == true -> "Processing"
            else -> "Success"
        }

        AlertDialog(
            onDismissRequest = {
                selectedLogForDetails = null
                copyNotice = null
            },
            containerColor = NavyCard,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = GreenAccent)
                        Text("Audit Record Details", fontWeight = FontWeight.Bold, color = TextPrimary)
                    }
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = NavySecondary
                    ) {
                        Text(
                            text = "IMMUTABLE RECORD",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = GreenAccent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Audit ID Card with Copy Button
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = DarkSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("AUDIT RECORD ID", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(selectedLog.id, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = GreenAccent)
                            }
                            IconButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(selectedLog.id))
                                    copyNotice = "Audit ID copied to clipboard"
                                }
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy ID", tint = GreenAccent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    copyNotice?.let { notice ->
                        Text(notice, color = GreenAccent, style = MaterialTheme.typography.labelSmall)
                    }

                    // Key-Value Grid
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = DarkSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Timestamp:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text("${SecurityUtils.formatDate(selectedLog.timestamp)} (${selectedLog.timestamp}ms)", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Action Type:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(selectedLog.action, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = GreenAccent)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Action Result:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(
                                    actionResult,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = when (actionResult) {
                                        "Failed" -> StatusRejected
                                        "Rejected" -> StatusRejected
                                        "Processing" -> StatusPending
                                        else -> GreenAccent
                                    }
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Reference / Txn ID:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(
                                    if (selectedLog.transactionReference.isNotBlank()) selectedLog.transactionReference else selectedLog.targetId,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Target Entity:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text("${selectedLog.targetEntity} (${selectedLog.targetId})", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Earner / User ID:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(selectedLog.userId ?: "N/A (System Internal)", style = MaterialTheme.typography.labelSmall, color = GreenAccent)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Authorized Actor:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text("${selectedLog.adminName} (${selectedLog.adminUserId})", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                            if (selectedLog.amount != null) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Amount:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    Text(
                                        SecurityUtils.formatNaira(selectedLog.amount),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selectedLog.amount >= 0) GreenAccent else StatusRejected
                                    )
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Status Transition:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text("${selectedLog.previousStatus ?: "None"} ➔ ${selectedLog.newStatus ?: "Updated"}", style = MaterialTheme.typography.labelSmall, color = GreenAccent)
                            }
                        }
                    }

                    // Reason block
                    if (!selectedLog.reason.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = DarkSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("COMPLIANCE REASON", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(selectedLog.reason, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                        }
                    }

                    // Full description payload
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = DarkSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("SYSTEM EVENT DESCRIPTION", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(selectedLog.details, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }

                    // Immutable Security Notice
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = NavySecondary.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = GreenAccent, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Immutable record preserved in local SQLite database. System security rules strictly prohibit editing, modifying, or deleting audit logs.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedLogForDetails = null
                        copyNotice = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                ) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Modal to authorize wallet adjustment
    if (showAdjustDialog) {
        var targetUserId by remember { mutableStateOf("USR-DEMO-02") }
        var adjustmentAmountStr by remember { mutableStateOf("") }
        var isCredit by remember { mutableStateOf(true) }
        var adjustReason by remember { mutableStateOf("") }
        var dialogError by remember { mutableStateOf<String?>(null) }
        var dialogSuccess by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAdjustDialog = false },
            containerColor = NavyCard,
            title = {
                Text("Authorize Wallet Adjustment", fontWeight = FontWeight.Bold, color = TextPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Authorized administrative ledger adjustment. All changes are written immutably to the audit trail.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    OutlinedTextField(
                        value = targetUserId,
                        onValueChange = { targetUserId = it },
                        label = { Text("Target User ID *", color = TextSecondary) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = isCredit,
                            onClick = { isCredit = true },
                            label = { Text("Credit (+)", fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GreenAccent,
                                selectedLabelColor = NavyPrimary,
                                containerColor = DarkSurface,
                                labelColor = TextSecondary
                            )
                        )
                        FilterChip(
                            selected = !isCredit,
                            onClick = { isCredit = false },
                            label = { Text("Debit (-)", fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StatusRejected,
                                selectedLabelColor = Color.White,
                                containerColor = DarkSurface,
                                labelColor = TextSecondary
                            )
                        )
                    }

                    OutlinedTextField(
                        value = adjustmentAmountStr,
                        onValueChange = { adjustmentAmountStr = it },
                        label = { Text("Adjustment Amount (₦) *", color = TextSecondary) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )

                    OutlinedTextField(
                        value = adjustReason,
                        onValueChange = { adjustReason = it },
                        label = { Text("Compliance Reason *", color = TextSecondary) },
                        placeholder = { Text("e.g. Compensation for dispute #TKT-4412", color = TextMuted) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )

                    dialogError?.let { err ->
                        Text(err, color = StatusRejected, style = MaterialTheme.typography.bodySmall)
                    }
                    dialogSuccess?.let { msg ->
                        Text(msg, color = GreenAccent, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = adjustmentAmountStr.toDoubleOrNull()
                        if (amt == null || amt <= 0.0) {
                            dialogError = "Please enter a valid amount greater than 0."
                            return@Button
                        }
                        if (adjustReason.isBlank()) {
                            dialogError = "Mandatory compliance reason required."
                            return@Button
                        }

                        val finalAmount = if (isCredit) amt else -amt
                        viewModel.adminAdjustUserWallet(
                            targetUserId = targetUserId.trim(),
                            amount = finalAmount,
                            reason = adjustReason.trim(),
                            onSuccess = { txn ->
                                dialogSuccess = "Adjustment successfully recorded (Ref: ${txn.referenceId})"
                                dialogError = null
                                showAdjustDialog = false
                            },
                            onError = { err ->
                                dialogError = err
                                dialogSuccess = null
                            }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                ) {
                    Text("Apply Adjustment", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAdjustDialog = false }) {
                    Text("Close", color = TextSecondary)
                }
            }
        )
    }

    if (showExportDialog) {
        val filterDesc = buildString {
            append("Query: '${searchQuery.ifBlank { "All" }}'")
            append(" | Action: $selectedActionFilter")
            append(" | Status: $selectedStatusFilter")
            append(" | Date: $selectedDateRange")
            append(" | User: $selectedUserFilter")
        }
        AdminExportDialog(
            title = "Export Audit Logs",
            reportType = "Admin Audit Logs",
            recordCount = filteredLogs.size,
            filterDescription = filterDesc,
            csvContentProvider = {
                val admin = currentAdminUser ?: throw SecurityException("Unauthorized: Admin session required.")
                AdminExportManager.generateAuditLogsCsv(
                    adminUser = admin,
                    logs = filteredLogs,
                    filterDescription = filterDesc
                )
            },
            xlsxFileProvider = { ctx ->
                val admin = currentAdminUser ?: throw SecurityException("Unauthorized: Admin session required.")
                AdminExportManager.exportAuditLogsToXlsxFile(
                    context = ctx,
                    adminUser = admin,
                    logs = filteredLogs,
                    filterDescription = filterDesc
                )
            },
            filePrefix = "AuditLogs",
            viewModel = viewModel,
            adminUser = currentAdminUser,
            onDismiss = { showExportDialog = false }
        )
    }
}

@Composable
fun AdminAccessDeniedGuard(
    onLogin: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Security,
                contentDescription = null,
                tint = StatusRejected,
                modifier = Modifier.size(64.dp)
            )
            Text(
                text = "Restricted Administrator Area",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = "Sign in with verified administrator credentials to access task verification, user management, and financial authorization.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            Button(
                onClick = onLogin,
                colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Admin Login", fontWeight = FontWeight.Bold)
            }
        }
    }
}
