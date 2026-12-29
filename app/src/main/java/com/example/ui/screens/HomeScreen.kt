package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.AssignmentLate
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TransactionEntity
import com.example.ui.TaskFreeViewModel
import com.example.ui.components.AudioGuideButton
import com.example.ui.components.SystemConnectionBanner
import com.example.ui.components.TaskFeed
import com.example.util.AppLanguage
import com.example.util.LaunchMode
import com.example.util.LocalizationHelper
import com.example.util.TaskFreeAudioPlayer
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.GreenEmerald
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
import com.example.util.SecurityUtils

@Composable
fun HomeScreen(
    viewModel: TaskFreeViewModel,
    onNavigateToTasks: () -> Unit,
    onNavigateToWallet: () -> Unit,
    onNavigateToWithdrawal: () -> Unit,
    onNavigateToReferrals: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToAdmin: () -> Unit,
    onNavigateToTaskDetails: (TaskEntity) -> Unit,
    onNavigateToEducationCenter: () -> Unit = {},
    onNavigateToEasyTasks: () -> Unit = {},
    onNavigateToAdvertiserPortal: () -> Unit = {}
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val wallet by viewModel.userWallet.collectAsState()
    val tasks by viewModel.allActiveTasks.collectAsState()
    val transactions by viewModel.userTransactions.collectAsState()
    val userSubmissions by viewModel.userSubmissions.collectAsState()
    val unreadNotifs by viewModel.unreadNotifCount.collectAsState()
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val lowDataMode by viewModel.lowDataMode.collectAsState()
    val currentLaunchMode by viewModel.currentLaunchMode.collectAsState()

    val context = LocalContext.current
    val audioPlayer = remember(context) { TaskFreeAudioPlayer(context) }
    DisposableEffect(Unit) {
        onDispose { audioPlayer.release() }
    }

    var isBalanceVisible by remember { mutableStateOf(true) }

    val isAdmin = currentUser?.let { it.role.equals("admin", ignoreCase = true) || it.role.equals("superadmin", ignoreCase = true) } == true

    // Real Under Review amount strictly from non-sandbox pending submissions
    val underReviewAmount = remember(userSubmissions, wallet) {
        val pendingFromSubs = userSubmissions.filter {
            !it.isSandbox && (
                it.status.equals("Under Review", ignoreCase = true) ||
                it.status.equals("UNDER_REVIEW", ignoreCase = true) ||
                it.status.equals("Pending", ignoreCase = true)
            )
        }.sumOf { it.rewardAmount }
        if (pendingFromSubs > 0.0) pendingFromSubs else (wallet?.pendingBalance ?: 0.0)
    }

    // Real Total Lifetime Earned strictly from non-sandbox approved credit transactions
    val totalLifetimeEarned = remember(transactions, wallet) {
        val earnedFromTxns = transactions.filter {
            !it.isSandbox && (
                it.type.contains("reward", ignoreCase = true) ||
                it.type.contains("bonus", ignoreCase = true) ||
                it.type.contains("referral", ignoreCase = true) ||
                it.type.contains("credit", ignoreCase = true)
            ) && (
                it.status.equals("Completed", ignoreCase = true) ||
                it.status.equals("SUCCESS", ignoreCase = true) ||
                it.status.equals("Approved", ignoreCase = true)
            ) && it.amount > 0.0
        }.sumOf { it.amount }
        if (earnedFromTxns > 0.0) earnedFromTxns else (wallet?.totalEarned ?: 0.0)
    }

    // Mode-scoped active eligible tasks (hides demo tasks in Funded Public Launch Mode)
    val now = System.currentTimeMillis()
    val eligibleTasks = remember(tasks, userSubmissions, currentLaunchMode) {
        val modeFiltered = if (currentLaunchMode.allowsDemoTasks) tasks else tasks.filter { !it.isDemoTask }
        val submittedTaskIds = userSubmissions.map { it.taskId }.toSet()
        val notSubmitted = modeFiltered.filter { task ->
            task.taskStatus.equals("Active", ignoreCase = true) &&
            task.deadline > now &&
            task.completedSlots < task.totalSlots &&
            !submittedTaskIds.contains(task.id)
        }
        if (notSubmitted.isNotEmpty()) notSubmitted
        else modeFiltered.filter { task ->
            task.taskStatus.equals("Active", ignoreCase = true) &&
            task.deadline > now &&
            task.completedSlots < task.totalSlots
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        // 1. Profile & Welcome Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(GreenAccent, GreenEmerald)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = currentUser?.fullName?.take(1) ?: "S",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = NavyPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    val user = currentUser
                    val greetingName = when {
                        user == null -> "Shur"
                        user.fullName.contains("Shur", ignoreCase = true) -> "Shur"
                        else -> user.fullName.split(" ").firstOrNull() ?: "Shur"
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        val greetingPrefix = LocalizationHelper.get("hello", currentLanguage)
                        Text(
                            text = "$greetingPrefix, $greetingName 👋",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Verified",
                                tint = GreenAccent,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (user?.kycVerified == true) LocalizationHelper.get("verified_earner", currentLanguage) else "Tier 1 Verified",
                                style = MaterialTheme.typography.labelSmall,
                                color = GreenAccent
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onNavigateToNotifications) {
                        BadgedBox(
                            badge = {
                                if (unreadNotifs > 0) {
                                    Badge(
                                        containerColor = GreenAccent,
                                        contentColor = NavyPrimary
                                    ) {
                                        Text("$unreadNotifs")
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Notifications",
                                tint = TextPrimary
                            )
                        }
                    }
                    if (isAdmin) {
                        IconButton(onClick = onNavigateToAdmin) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = "Admin Portal",
                                tint = GreenAccent
                            )
                        }
                    }
                }
            }
        }

        // 1.5 System & Gateway Live Connectivity Banner with Language, Low-Data & Launch Mode
        item {
            SystemConnectionBanner(
                currentLanguage = currentLanguage,
                onToggleLanguage = { viewModel.toggleLanguage() },
                activeUser = currentUser,
                lowDataMode = lowDataMode,
                onToggleLowDataMode = { viewModel.toggleLowDataMode() },
                launchMode = currentLaunchMode
            )
        }

        // 1.75 Accessible Audio Guidance & Easy Tasks / Education Spotlights
        item {
            val welcomeAudioScript = if (currentLanguage == AppLanguage.HAUSA) {
                "Barka da zuwa TASK FREE. Danna Ayyuka Masu Sauƙi don kallon bidiyo, murya, hoto, ko wasannin ilimi. Danna Yadda TASK FREE Ke Aiki don koyon komai."
            } else {
                "Welcome to TASK FREE. Tap Easy Tasks for short videos, Hausa voice, photo, or picture games. Tap How TASK FREE Works for step-by-step guidance."
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AudioGuideButton(
                        script = welcomeAudioScript,
                        currentLanguage = currentLanguage,
                        audioPlayer = audioPlayer,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (lowDataMode) GreenAccent.copy(alpha = 0.18f) else DarkSurface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, if (lowDataMode) GreenAccent else DarkBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable { viewModel.toggleLowDataMode() }
                            .testTag("home_low_data_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.DataSaverOn,
                                contentDescription = LocalizationHelper.get("low_data_mode", currentLanguage),
                                tint = if (lowDataMode) GreenAccent else StatusBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (lowDataMode) "Data Saver ON" else LocalizationHelper.get("low_data_mode", currentLanguage),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (lowDataMode) GreenAccent else TextPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Easy Tasks Promo Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToEasyTasks() }
                        .testTag("home_easy_tasks_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = NavyCard),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GreenAccent.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(GreenAccent.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayCircleFilled,
                                    contentDescription = null,
                                    tint = GreenAccent,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "${LocalizationHelper.get("easy_tasks", currentLanguage)} • Hausa & EN",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = GreenAccent
                                )
                                Text(
                                    text = if (currentLanguage == AppLanguage.HAUSA) {
                                        "Bidiyo, murya, hoto, tambayoyi & wasanni—ba a buƙatar karatun boko!"
                                    } else {
                                        "Watch & Earn, Hausa Voice, Photos & Picture Games—no formal schooling needed!"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 2
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Open Easy Tasks",
                            tint = GreenAccent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // HOW TASK FREE WORKS Education Center Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToEducationCenter() }
                        .testTag("home_how_it_works_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, StatusBlue.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(StatusBlue.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MenuBook,
                                    contentDescription = null,
                                    tint = StatusBlue,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = LocalizationHelper.get("how_task_free_works", currentLanguage),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = LocalizationHelper.get("education_center_desc", currentLanguage),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 2
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Open Guide",
                            tint = StatusBlue,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // Mode 2: Parallel Advertiser Acquisition & Campaign Portal CTA
                if (currentLaunchMode.allowsAdvertiserAcquisition) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToAdvertiserPortal() }
                            .testTag("home_advertiser_portal_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = NavyCard),
                        border = androidx.compose.foundation.BorderStroke(1.dp, StatusPending.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(StatusPending.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Campaign,
                                        contentDescription = null,
                                        tint = StatusPending,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = if (currentLanguage == AppLanguage.HAUSA) "Sashen Masu Talla" else "Advertiser & Campaign Portal",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = StatusPending.copy(alpha = 0.18f)
                                        ) {
                                            Text(
                                                text = if (currentLaunchMode == LaunchMode.ADVERTISER_ACQUISITION_MODE) "OPEN" else "SPONSORS",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = StatusPending,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (currentLanguage == AppLanguage.HAUSA) {
                                            "Yi rajistar kasuwanci, tsara kamfen, kuma gabatar da shaidar biyan kuɗi."
                                        } else {
                                            "Register business, prepare campaign drafts (85% pool / 15% fee), & submit funding proof."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 2
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Open Advertiser Portal",
                                tint = StatusPending,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. Real Live Wallet Card (Strictly separated from Sandbox TEST ONLY rewards)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = NavyCard),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = NavySecondary
                            ) {
                                Text(
                                    text = "NGN WALLET",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = GreenAccent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            IconButton(
                                onClick = { isBalanceVisible = !isBalanceVisible },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = if (isBalanceVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = "Toggle Balance",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (currentLaunchMode.isSandboxTestingActive) StatusPending.copy(alpha = 0.14f) else NavySecondary
                        ) {
                            Text(
                                text = if (currentLaunchMode.isSandboxTestingActive) currentLaunchMode.shortBadge else "Instant Payout",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (currentLaunchMode.isSandboxTestingActive) StatusPending else TextMuted,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = if (isBalanceVisible) SecurityUtils.formatNaira(wallet?.availableBalance ?: 0.0) else "₦ • • • • • •",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary,
                        fontSize = 32.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(NavySecondary, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Under Review",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isBalanceVisible) SecurityUtils.formatNaira(underReviewAmount) else "₦ • • •",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = StatusPending,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = "Total Lifetime Earned",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isBalanceVisible) SecurityUtils.formatNaira(totalLifetimeEarned) else "₦ • • •",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = GreenAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    val sandboxAvail = wallet?.sandboxAvailableBalance ?: 0.0
                    val sandboxPending = wallet?.sandboxPendingBalance ?: 0.0
                    if (currentLaunchMode.isSandboxTestingActive || sandboxAvail > 0.0 || sandboxPending > 0.0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = StatusPending.copy(alpha = 0.12f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, StatusPending.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigateToWallet() }
                                .testTag("home_sandbox_balance_strip")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Sandbox Testing [TEST ONLY]: ${if (isBalanceVisible) SecurityUtils.formatNaira(sandboxAvail) else "₦ • • •"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = StatusPending,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Non-Withdrawable",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Quick Action Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionButton(
                    icon = Icons.Default.Assignment,
                    title = LocalizationHelper.get("browse_tasks", currentLanguage),
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToTasks
                )
                QuickActionButton(
                    icon = Icons.Default.AccountBalanceWallet,
                    title = LocalizationHelper.get("withdraw", currentLanguage),
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToWithdrawal
                )
                QuickActionButton(
                    icon = Icons.Default.People,
                    title = LocalizationHelper.get("referrals", currentLanguage),
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToReferrals
                )
                if (isAdmin) {
                    QuickActionButton(
                        icon = Icons.Default.AdminPanelSettings,
                        title = "Admin",
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToAdmin
                    )
                } else {
                    QuickActionButton(
                        icon = Icons.Default.AccountBalanceWallet,
                        title = LocalizationHelper.get("wallet", currentLanguage),
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToWallet
                    )
                }
            }
        }

        // 4. Recommended Tasks Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = LocalizationHelper.get("recommended_tasks", currentLanguage),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = if (currentLanguage == AppLanguage.HAUSA) "Duba Duka" else "View All",
                    style = MaterialTheme.typography.labelMedium,
                    color = GreenAccent,
                    modifier = Modifier.clickable { onNavigateToTasks() }
                )
            }
        }

        if (eligibleTasks.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.AssignmentLate,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No Eligible Tasks Right Now",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "New verified micro-tasks and surveys are added regularly. Check back soon!",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(eligibleTasks.take(4)) { task ->
                        RecommendedTaskCard(
                            task = task,
                            currentLanguage = currentLanguage,
                            onClick = { onNavigateToTaskDetails(task) }
                        )
                    }
                }
            }
        }

        // 5. Live Task Feed (Available Tasks with Claim CTA)
        item {
            TaskFeed(
                tasks = eligibleTasks.take(3),
                onClaimTask = { onNavigateToTaskDetails(it) },
                headerTitle = LocalizationHelper.get("available_tasks", currentLanguage),
                emptyMessage = if (currentLanguage == AppLanguage.HAUSA) "Babu ayyuka a yanzu. Dawo anjima!" else "No micro-tasks waiting right now. Refresh shortly!",
                currentLanguage = currentLanguage
            )
        }

        // 6. Recent Activity & Transactions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Recent Transactions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Ledger for ${currentUser?.fullName ?: "Shurabil Suleiman"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "See Ledger",
                    style = MaterialTheme.typography.labelMedium,
                    color = GreenAccent,
                    modifier = Modifier.clickable { onNavigateToWallet() }
                )
            }
        }

        if (transactions.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.ReceiptLong,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No Recent Transactions",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Complete your first task from the marketplace to earn rewards!",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(transactions.take(4)) { txn ->
                TransactionRowItem(transaction = txn)
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
fun QuickActionButton(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = GreenAccent,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun RecommendedTaskCard(
    task: TaskEntity,
    onClick: () -> Unit,
    currentLanguage: AppLanguage = AppLanguage.ENGLISH
) {
    Card(
        modifier = Modifier
            .width(230.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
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
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = NavySecondary
                    ) {
                        Text(
                            text = if (task.isEasyTask()) "${LocalizationHelper.get("easy_tasks", currentLanguage)} • ${task.category}" else task.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = GreenAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (task.isDemoTask) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = StatusPending.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "TEST ONLY",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = StatusPending,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "${task.estimatedMinutes}m",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = task.displayTitle(currentLanguage),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = SecurityUtils.formatNaira(task.reward),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = GreenAccent
                )
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Details",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun TransactionRowItem(transaction: TransactionEntity) {
    val isPositive = transaction.amount >= 0.0
    val absAmount = kotlin.math.abs(transaction.amount)
    val sign = if (isPositive) "+" else "-"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon Indicator
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (isPositive) NavySecondary else NavyCard),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPositive) Icons.Default.TrendingUp else Icons.Default.AccountBalanceWallet,
                    contentDescription = transaction.type,
                    tint = if (isPositive) GreenAccent else StatusRejected,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Transaction Description & Reference Metadata (takes remaining space, ellipses if long)
            Column(
                modifier = Modifier
                    .weight(1f, fill = true)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = transaction.description,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (transaction.isSandbox) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = StatusPending.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "TEST ONLY",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = StatusPending,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = SecurityUtils.formatDate(transaction.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Text(
                        text = "Ref: ${transaction.referenceId}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Amount & Status (right-aligned, fixed minimum width, never wrapped vertically, never clipped)
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.defaultMinSize(minWidth = 72.dp)
            ) {
                Text(
                    text = "$sign${SecurityUtils.formatNaira(absAmount)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isPositive) GreenAccent else StatusRejected,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.End
                )
                Spacer(modifier = Modifier.height(2.dp))
                val isCompleted = transaction.status.equals("Completed", ignoreCase = true) ||
                                  transaction.status.equals("SUCCESS", ignoreCase = true) ||
                                  transaction.status.equals("Approved", ignoreCase = true)
                val isPending = transaction.status.equals("Pending", ignoreCase = true) ||
                                transaction.status.equals("Under Review", ignoreCase = true) ||
                                transaction.status.equals("PROCESSING", ignoreCase = true)
                val statusText = when {
                    isCompleted -> "COMPLETED"
                    isPending -> "PENDING"
                    else -> "FAILED"
                }
                val badgeColor = when {
                    isCompleted -> GreenAccent
                    isPending -> StatusPending
                    else -> StatusRejected
                }
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = badgeColor.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}
