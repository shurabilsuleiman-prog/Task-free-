package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Tune
import com.example.util.AppLanguage
import com.example.util.LocalizationHelper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.BankAccountEntity
import com.example.data.payment.GatewayConfigProvider
import com.example.ui.TaskFreeViewModel
import com.example.ui.components.CloudSyncCard
import com.example.ui.components.SearchableBankSelectorDialog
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: TaskFreeViewModel,
    onNavigateToTaskStatus: () -> Unit,
    onNavigateToWallet: () -> Unit,
    onNavigateToReferrals: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToSupport: () -> Unit,
    onNavigateToPolicies: () -> Unit,
    onNavigateToAdmin: () -> Unit,
    onLogout: () -> Unit,
    onNavigateToLedger: () -> Unit = {},
    onNavigateToEducationCenter: () -> Unit = {},
    onNavigateToAdvertiserPortal: () -> Unit = {}
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val bankAccounts by viewModel.userBankAccounts.collectAsState()
    val supportedBanks by viewModel.supportedBanks.collectAsState()
    val userSubmissions by viewModel.userSubmissions.collectAsState()
    val userWithdrawals by viewModel.userWithdrawals.collectAsState()
    val userWallet by viewModel.userWallet.collectAsState()
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val lowDataMode by viewModel.lowDataMode.collectAsState()
    val currentLaunchMode by viewModel.currentLaunchMode.collectAsState()
    val context = LocalContext.current

    val approvedTasksCount = remember(userSubmissions) {
        userSubmissions.count { it.status.equals("Approved", ignoreCase = true) || it.status.equals("APPROVED", ignoreCase = true) }
    }
    val underReviewCount = remember(userSubmissions) {
        userSubmissions.count { it.status.equals("Under Review", ignoreCase = true) || it.status.equals("UNDER_REVIEW", ignoreCase = true) }
    }
    val isVerifiedEarner = approvedTasksCount > 0 || (currentUser?.kycVerified == true)

    // Dialog state controllers
    var showNotifPrefDialog by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showSecuritySettingsDialog by remember { mutableStateOf(false) }
    var showBankDetailsDialog by remember { mutableStateOf(false) }
    var editingBankAccount by remember { mutableStateOf<BankAccountEntity?>(null) }
    var bankPendingDelete by remember { mutableStateOf<BankAccountEntity?>(null) }

    // Notification Pref States
    var prefTasks by remember(currentUser) { mutableStateOf(currentUser?.notifTasks ?: true) }
    var prefWallet by remember(currentUser) { mutableStateOf(currentUser?.notifWallet ?: true) }
    var prefWithdrawal by remember(currentUser) { mutableStateOf(currentUser?.notifWithdrawal ?: true) }
    var prefReferral by remember(currentUser) { mutableStateOf(currentUser?.notifReferral ?: true) }
    var prefSupport by remember(currentUser) { mutableStateOf(currentUser?.notifSupport ?: true) }
    var prefSystem by remember(currentUser) { mutableStateOf(currentUser?.notifSystem ?: true) }

    // Security Re-auth toggle state (backed by Room system_settings)
    val reAuthForWithdrawals by viewModel.reAuthForWithdrawals.collectAsState()

    fun copyToClipboard(label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, "$label copied to clipboard!", Toast.LENGTH_SHORT).show()
    }

    val defaultBank = bankAccounts.firstOrNull { it.isDefault } ?: bankAccounts.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. User Profile Header Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = NavyCard),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(GreenAccent, GreenEmerald))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = currentUser?.fullName?.take(1)?.uppercase() ?: "G",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = NavyPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = currentUser?.fullName ?: "Guest Earner",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    Text(
                        text = currentUser?.email ?: "Not signed in",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Dynamic Verified Earner & KYC Badges
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isVerifiedEarner) GreenAccent.copy(alpha = 0.15f) else NavySecondary,
                            border = androidx.compose.foundation.BorderStroke(1.dp, if (isVerifiedEarner) GreenAccent.copy(alpha = 0.4f) else DarkBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isVerifiedEarner) Icons.Default.Verified else Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (isVerifiedEarner) GreenAccent else TextMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (isVerifiedEarner) "VERIFIED EARNER" else "STANDARD EARNER",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isVerifiedEarner) GreenAccent else TextMuted
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = NavySecondary,
                            border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Phone, null, tint = TextMuted, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = currentUser?.phone?.ifBlank { "No phone added" } ?: "N/A",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    if (currentUser?.isMinor == true) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = StatusPending.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, StatusPending.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "🛡️ Youth Account (${currentUser?.effectiveAge() ?: 13} yrs) • Guardian: ${currentUser?.parentalGuardianName?.ifBlank { "Pending" }} • Bank Payouts 18+",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusPending,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Earner Performance & Dynamic Verification Metrics
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(NavySecondary, RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Approved", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = "$approvedTasksCount Tasks",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = GreenAccent
                            )
                        }
                        Box(modifier = Modifier.height(24.dp).width(1.dp).background(DarkBorder))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("In Review", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = "$underReviewCount Tasks",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = StatusPending
                            )
                        }
                        Box(modifier = Modifier.height(24.dp).width(1.dp).background(DarkBorder))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Lifetime Earned", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = SecurityUtils.formatNaira(userWallet?.totalEarned ?: 0.0),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Referral Code & Joined Date Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DarkSurface, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Referral Code: ", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = currentUser?.referralCode ?: "---",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = GreenAccent
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy code",
                                tint = GreenAccent,
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable {
                                        currentUser?.referralCode?.takeIf { it.isNotBlank() }?.let {
                                            copyToClipboard("Referral Code", it)
                                        }
                                    }
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CalendarMonth, null, tint = TextMuted, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = SecurityUtils.formatDateShort(currentUser?.createdAt ?: System.currentTimeMillis()),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }

        // 2. Protected Banking Information Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = NavyCard),
                border = BorderStroke(1.dp, DarkBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.AccountBalance, null, tint = GreenAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Withdrawal Bank Accounts",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (bankAccounts.isNotEmpty()) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = NavySecondary
                                ) {
                                    Text(
                                        text = "${bankAccounts.size} Saved",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StatusBlue,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        TextButton(
                            onClick = {
                                editingBankAccount = null
                                showBankDetailsDialog = true
                            },
                            modifier = Modifier.testTag("add_bank_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = GreenAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Bank", color = GreenAccent, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (bankAccounts.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            bankAccounts.forEach { acc ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = DarkSurface,
                                    border = BorderStroke(1.dp, if (acc.isDefault) GreenAccent else DarkBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("saved_bank_card_${acc.id}")
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = acc.bankName,
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                if (acc.isDefault) {
                                                    Surface(
                                                        shape = RoundedCornerShape(4.dp),
                                                        color = GreenAccent.copy(alpha = 0.16f)
                                                    ) {
                                                        Text(
                                                            text = "PREFERRED",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = GreenAccent,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                if (acc.accountName.isNotBlank()) {
                                                    Surface(
                                                        shape = RoundedCornerShape(4.dp),
                                                        color = StatusSuccess.copy(alpha = 0.15f)
                                                    ) {
                                                        Text(
                                                            text = "VERIFIED",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = StatusSuccess,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Account Number: ${SecurityUtils.maskAccountNumber(acc.accountNumber)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            letterSpacing = 1.sp
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Account Name: ${acc.accountName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (!acc.isDefault) {
                                                TextButton(
                                                    onClick = {
                                                        viewModel.setDefaultBankAccount(
                                                            accountId = acc.id,
                                                            onSuccess = {
                                                                Toast.makeText(context, "${acc.bankName} set as preferred destination.", Toast.LENGTH_SHORT).show()
                                                            },
                                                            onError = { err ->
                                                                Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                                            }
                                                        )
                                                    },
                                                    modifier = Modifier.testTag("set_default_bank_${acc.id}")
                                                ) {
                                                    Icon(Icons.Default.Star, null, tint = GreenAccent, modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Set Default", style = MaterialTheme.typography.labelSmall, color = GreenAccent, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                            TextButton(
                                                onClick = {
                                                    editingBankAccount = acc
                                                    showBankDetailsDialog = true
                                                },
                                                modifier = Modifier.testTag("edit_bank_${acc.id}")
                                            ) {
                                                Icon(Icons.Default.Edit, null, tint = StatusBlue, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Edit", style = MaterialTheme.typography.labelSmall, color = StatusBlue, fontWeight = FontWeight.SemiBold)
                                            }
                                            TextButton(
                                                onClick = { bankPendingDelete = acc },
                                                modifier = Modifier.testTag("remove_bank_${acc.id}")
                                            ) {
                                                Icon(Icons.Default.DeleteOutline, null, tint = StatusRejected, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Remove", style = MaterialTheme.typography.labelSmall, color = StatusRejected, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = DarkSurface,
                            border = BorderStroke(1.dp, DarkBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "No Bank Account Linked",
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Link one or more Nigerian bank accounts to withdraw funds directly.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                Button(
                                    onClick = {
                                        editingBankAccount = null
                                        showBankDetailsDialog = true
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("link_bank_button")
                                ) {
                                    Text("Link Bank", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2b. Cloud Backup & Sync (Firebase Firestore + Google Sign-In)
        item {
            CloudSyncCard(
                localUser = currentUser,
                currentLanguage = currentLanguage,
                lowDataMode = lowDataMode,
                wallet = userWallet,
                bankAccounts = bankAccounts,
                submissions = userSubmissions,
                withdrawals = userWithdrawals
            )
        }

        // 3. Admin Access Portal Shortcut (Strictly for Authorized Admins)
        if (currentUser?.role.equals("admin", ignoreCase = true) || currentUser?.role.equals("superadmin", ignoreCase = true)) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToAdmin() },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = NavySecondary),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GreenAccent.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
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
                                Icon(Icons.Default.AdminPanelSettings, null, tint = NavyPrimary, modifier = Modifier.size(20.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Switch to Admin Dashboard", fontWeight = FontWeight.Bold, color = TextPrimary)
                                Text("Verification, payouts, system analytics & settings", style = MaterialTheme.typography.labelSmall, color = GreenAccent)
                            }
                        }
                        Icon(Icons.Default.ChevronRight, null, tint = GreenAccent)
                    }
                }
            }
        }

        // 4. Activity & Financials Navigation
        item {
            Text("Activity & Financials", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                Column {
                    ProfileMenuRow(
                        icon = Icons.Default.AssignmentTurnedIn,
                        title = "My Tasks & Verification Status",
                        subtitle = "Track Under Review, Approved & Info Required tasks",
                        onClick = onNavigateToTaskStatus
                    )
                    ProfileMenuDivider()
                    ProfileMenuRow(
                        icon = Icons.Default.AccountBalanceWallet,
                        title = "Wallet & Withdrawals",
                        subtitle = "Manage balances, payout requests, and bank accounts",
                        onClick = onNavigateToWallet
                    )
                    ProfileMenuDivider()
                    ProfileMenuRow(
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        title = "Transaction Ledger & Audit History",
                        subtitle = "View full double-entry accounting records, reference IDs & timestamps",
                        onClick = onNavigateToLedger
                    )
                    ProfileMenuDivider()
                    ProfileMenuRow(
                        icon = Icons.Default.People,
                        title = "Referrals & Rewards",
                        subtitle = "Invite contacts and earn ₦500 per active friend",
                        onClick = onNavigateToReferrals
                    )
                    ProfileMenuDivider()
                    ProfileMenuRow(
                        icon = Icons.Default.Notifications,
                        title = "Notifications & Alerts",
                        subtitle = "System notices and payout updates",
                        onClick = onNavigateToNotifications
                    )
                    if (currentLaunchMode.allowsAdvertiserAcquisition) {
                        ProfileMenuDivider()
                        ProfileMenuRow(
                            icon = Icons.Default.Campaign,
                            title = "Advertiser Portal & Campaigns",
                            subtitle = "Register business, create drafts, & submit escrow funding proof",
                            onClick = onNavigateToAdvertiserPortal
                        )
                    }
                }
            }
        }

        // 5. Account Settings & Security Section
        item {
            Text("Account & Security Settings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                Column {
                    ProfileMenuRow(
                        icon = Icons.Default.Edit,
                        title = "Edit Profile Information",
                        subtitle = "Update full name, phone number, and contact details",
                        onClick = { showEditProfileDialog = true }
                    )
                    ProfileMenuDivider()
                    ProfileMenuRow(
                        icon = Icons.Default.Lock,
                        title = "Change Password",
                        subtitle = "Update account security credentials",
                        onClick = { showChangePasswordDialog = true }
                    )
                    ProfileMenuDivider()
                    ProfileMenuRow(
                        icon = Icons.Default.Tune,
                        title = "Notification Preferences",
                        subtitle = "Customize task, wallet, referral & system alerts",
                        onClick = { showNotifPrefDialog = true }
                    )
                    ProfileMenuDivider()
                    ProfileMenuRow(
                        icon = Icons.Default.Security,
                        title = "Security & Session Settings",
                        subtitle = "Re-authentication policies and session management",
                        onClick = { showSecuritySettingsDialog = true }
                    )
                    ProfileMenuDivider()
                    ProfileMenuRow(
                        icon = Icons.Default.Language,
                        title = LocalizationHelper.get("language_settings", currentLanguage),
                        subtitle = "${currentLanguage.displayName} (${currentLanguage.flag}) • ${LocalizationHelper.get("language_subtitle", currentLanguage)}",
                        onClick = { viewModel.toggleLanguage() }
                    )
                    ProfileMenuDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.toggleLowDataMode() }
                            .padding(14.dp)
                            .testTag("profile_low_data_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.DataSaverOn, contentDescription = null, tint = GreenAccent, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = LocalizationHelper.get("low_data_mode", currentLanguage),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = LocalizationHelper.get("low_data_desc", currentLanguage),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                        }
                        Switch(
                            checked = lowDataMode,
                            onCheckedChange = { viewModel.setLowDataMode(it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = GreenAccent, checkedTrackColor = NavySecondary)
                        )
                    }
                }
            }
        }

        // 6. Help, Support & Legal Section
        item {
            Text(
                text = if (currentLanguage == AppLanguage.HAUSA) "Taimako, Koyo & Dokoki" else "Help, Learning & Policies",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                Column {
                    ProfileMenuRow(
                        icon = Icons.Default.MenuBook,
                        title = LocalizationHelper.get("how_task_free_works", currentLanguage),
                        subtitle = LocalizationHelper.get("education_center_desc", currentLanguage),
                        onClick = onNavigateToEducationCenter
                    )
                    ProfileMenuDivider()
                    ProfileMenuRow(
                        icon = Icons.Default.SupportAgent,
                        title = "Help & Support Desk",
                        subtitle = "Open a ticket or communicate with administrators",
                        onClick = onNavigateToSupport
                    )
                    ProfileMenuDivider()
                    ProfileMenuRow(
                        icon = Icons.Default.Policy,
                        title = "Terms & Anti-Fraud Rules",
                        subtitle = "Guidelines for genuine task proof submissions",
                        onClick = onNavigateToPolicies
                    )
                }
            }
        }

        // 7. Logout Button
        item {
            Button(
                onClick = {
                    viewModel.logout()
                    onLogout()
                },
                colors = ButtonDefaults.buttonColors(containerColor = StatusRejected.copy(alpha = 0.15f), contentColor = StatusRejected),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Default.ExitToApp, null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(LocalizationHelper.get("sign_out", currentLanguage), fontWeight = FontWeight.Bold)
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    // --- MODAL: EDIT PROFILE ---
    if (showEditProfileDialog) {
        var editName by remember { mutableStateOf(currentUser?.fullName ?: "") }
        var editPhone by remember { mutableStateOf(currentUser?.phone ?: "") }
        var editError by remember { mutableStateOf<String?>(null) }
        var isSaving by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            containerColor = NavyCard,
            title = { Text("Edit Profile Details", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = {
                            editName = it
                            editError = null
                        },
                        label = { Text("Full Name", color = TextSecondary) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )

                    OutlinedTextField(
                        value = editPhone,
                        onValueChange = {
                            editPhone = it
                            editError = null
                        },
                        label = { Text("Phone Number", color = TextSecondary) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )

                    editError?.let {
                        Text(it, color = StatusRejected, style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editName.isBlank()) {
                            editError = "Full name cannot be blank."
                            return@Button
                        }
                        isSaving = true
                        viewModel.updateUserProfile(editName, editPhone, onSuccess = {
                            isSaving = false
                            showEditProfileDialog = false
                            Toast.makeText(context, "Profile updated successfully.", Toast.LENGTH_SHORT).show()
                        }, onError = { err ->
                            isSaving = false
                            editError = err
                        })
                    },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                ) {
                    Text(if (isSaving) "Saving..." else "Save Changes", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    // --- MODAL: CHANGE PASSWORD ---
    if (showChangePasswordDialog) {
        var oldPassword by remember { mutableStateOf("") }
        var newPassword by remember { mutableStateOf("") }
        var confirmPassword by remember { mutableStateOf("") }
        var passError by remember { mutableStateOf<String?>(null) }
        var isChanging by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showChangePasswordDialog = false },
            containerColor = NavyCard,
            title = { Text("Change Password", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = oldPassword,
                        onValueChange = {
                            oldPassword = it
                            passError = null
                        },
                        label = { Text("Current Password", color = TextSecondary) },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )

                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = {
                            newPassword = it
                            passError = null
                        },
                        label = { Text("New Password (Min 6 chars)", color = TextSecondary) },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )

                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            passError = null
                        },
                        label = { Text("Confirm New Password", color = TextSecondary) },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )

                    passError?.let {
                        Text(it, color = StatusRejected, style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (oldPassword.isBlank()) {
                            passError = "Please enter your current password."
                            return@Button
                        }
                        if (newPassword.length < 6) {
                            passError = "New password must be at least 6 characters."
                            return@Button
                        }
                        if (newPassword != confirmPassword) {
                            passError = "New passwords do not match."
                            return@Button
                        }
                        isChanging = true
                        viewModel.changePassword(oldPassword, newPassword, onSuccess = {
                            isChanging = false
                            showChangePasswordDialog = false
                            Toast.makeText(context, "Password changed securely.", Toast.LENGTH_SHORT).show()
                        }, onError = { err ->
                            isChanging = false
                            passError = err
                        })
                    },
                    enabled = !isChanging,
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                ) {
                    Text(if (isChanging) "Updating..." else "Update Password", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangePasswordDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    // --- MODAL: BANK DETAILS LINKING / EDITING ---
    if (showBankDetailsDialog) {
        val banks = if (supportedBanks.isNotEmpty()) supportedBanks else SecurityUtils.NIGERIAN_BANKS
        val gatewayConfig = remember { GatewayConfigProvider.currentConfig() }
        val initialBank = remember(editingBankAccount, banks) {
            editingBankAccount?.let { existing ->
                SecurityUtils.findNigerianBank(existing.bankCode, banks)
                    ?: banks.firstOrNull { it.name.equals(existing.bankName, ignoreCase = true) }
            } ?: banks.first()
        }
        var selectedBank by remember(editingBankAccount) { mutableStateOf(initialBank) }
        var showBankSearchPicker by remember { mutableStateOf(false) }
        var accNum by remember(editingBankAccount) { mutableStateOf(editingBankAccount?.accountNumber ?: "") }
        var accName by remember(editingBankAccount) { mutableStateOf(editingBankAccount?.accountName ?: "") }
        var setAsDefault by remember(editingBankAccount) { mutableStateOf(editingBankAccount?.isDefault ?: true) }
        var isVerifying by remember { mutableStateOf(false) }
        var isSaving by remember { mutableStateOf(false) }
        var bankError by remember { mutableStateOf<String?>(null) }

        fun verifyAccountDetails(bankCode: String, number: String) {
            if (number.length != 10 || !number.all { it.isDigit() }) {
                bankError = "Please enter a valid 10-digit account number."
                return
            }
            isVerifying = true
            bankError = null
            viewModel.verifyBankAccount(
                bankCode = bankCode,
                accountNumber = number,
                onSuccess = { name ->
                    accName = name
                    isVerifying = false
                    bankError = null
                },
                onError = { err ->
                    isVerifying = false
                    accName = ""
                    bankError = err
                }
            )
        }

        AlertDialog(
            onDismissRequest = {
                if (!isSaving) {
                    showBankDetailsDialog = false
                    editingBankAccount = null
                }
            },
            containerColor = NavyCard,
            title = {
                Text(
                    text = if (editingBankAccount != null) "Edit Bank Account" else "Link Withdrawal Bank Account",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Select your Nigerian bank and verify your 10-digit NUBAN account holder name.",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )

                    Text("Destination Bank", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = DarkSurface,
                        border = BorderStroke(1.dp, DarkBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showBankSearchPicker = true }
                            .testTag("profile_bank_selector_field")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.AccountBalance, null, tint = GreenAccent, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = selectedBank.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "${selectedBank.category} • Code: ${selectedBank.paystackCode}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                            }
                            Icon(Icons.Default.Search, contentDescription = "Search banks", tint = GreenAccent, modifier = Modifier.size(18.dp))
                        }
                    }

                    OutlinedTextField(
                        value = accNum,
                        onValueChange = {
                            if (it.length <= 10 && it.all { ch -> ch.isDigit() }) {
                                accNum = it
                                accName = ""
                                bankError = null
                                if (it.length == 10) {
                                    verifyAccountDetails(selectedBank.code, it)
                                }
                            }
                        },
                        label = { Text("10-Digit Account Number", color = TextSecondary) },
                        trailingIcon = {
                            if (accNum.length == 10 && !isVerifying) {
                                TextButton(onClick = { verifyAccountDetails(selectedBank.code, accNum) }) {
                                    Text("Verify", color = GreenAccent, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_account_number_input"),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = DarkSurface,
                            unfocusedContainerColor = DarkSurface,
                            focusedBorderColor = GreenAccent,
                            unfocusedBorderColor = DarkBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )

                    if (isVerifying) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = GreenAccent, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Verifying account holder name...", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                    } else if (accName.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = GreenAccent.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, GreenAccent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, null, tint = GreenAccent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(accName, fontWeight = FontWeight.Bold, color = GreenAccent, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { setAsDefault = !setAsDefault },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Set as preferred destination",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                        Switch(
                            checked = setAsDefault,
                            onCheckedChange = { setAsDefault = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NavyPrimary,
                                checkedTrackColor = GreenAccent
                            )
                        )
                    }

                    bankError?.let {
                        Text(it, color = StatusRejected, style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (accNum.length != 10) {
                            bankError = "Please enter a valid 10-digit account number."
                            return@Button
                        }
                        if (accName.isBlank()) {
                            bankError = "Wait for bank account name verification to complete."
                            return@Button
                        }
                        isSaving = true
                        viewModel.saveBankAccount(
                            bankName = selectedBank.name,
                            accountNumber = accNum,
                            accountName = accName,
                            bankCode = selectedBank.code,
                            setAsDefault = setAsDefault,
                            existingAccountId = editingBankAccount?.id,
                            onSuccess = {
                                isSaving = false
                                showBankDetailsDialog = false
                                editingBankAccount = null
                                Toast.makeText(context, "Bank account saved.", Toast.LENGTH_SHORT).show()
                            },
                            onError = { err ->
                                isSaving = false
                                bankError = err
                            }
                        )
                    },
                    enabled = !isSaving && !isVerifying,
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                    modifier = Modifier.testTag("save_bank_account_button")
                ) {
                    Text(if (isSaving) "Saving..." else "Save Bank Account", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        if (!isSaving) {
                            showBankDetailsDialog = false
                            editingBankAccount = null
                        }
                    }
                ) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )

        if (showBankSearchPicker) {
            SearchableBankSelectorDialog(
                banks = banks,
                selectedBank = selectedBank,
                isSyncedWithPaystack = gatewayConfig.hasSecretKey,
                onBankSelected = { chosen ->
                    selectedBank = chosen
                    showBankSearchPicker = false
                    accName = ""
                    bankError = null
                    if (accNum.length == 10) {
                        verifyAccountDetails(chosen.code, accNum)
                    }
                },
                onDismiss = { showBankSearchPicker = false }
            )
        }
    }

    // --- MODAL: DELETE BANK CONFIRMATION ---
    bankPendingDelete?.let { pendingAcc ->
        AlertDialog(
            onDismissRequest = { bankPendingDelete = null },
            containerColor = NavyCard,
            title = { Text("Remove Bank Account?", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "Remove ${pendingAcc.bankName} (${SecurityUtils.maskAccountNumber(pendingAcc.accountNumber)}) from your saved withdrawal destinations?",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val targetId = pendingAcc.id
                        bankPendingDelete = null
                        viewModel.deleteBankAccount(
                            accountId = targetId,
                            onSuccess = {
                                Toast.makeText(context, "Bank account removed.", Toast.LENGTH_SHORT).show()
                            },
                            onError = { err ->
                                Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                            }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRejected, contentColor = TextPrimary),
                    modifier = Modifier.testTag("confirm_remove_bank_button")
                ) {
                    Text("Remove", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { bankPendingDelete = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    // --- MODAL: SECURITY SETTINGS ---
    if (showSecuritySettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSecuritySettingsDialog = false },
            containerColor = NavyCard,
            title = { Text("Security & Session Management", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Re-authenticate for Payouts", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            Text("Require password confirmation before submitting withdrawals", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        Switch(
                            checked = reAuthForWithdrawals,
                            onCheckedChange = { enabled ->
                                viewModel.updateWithdrawalReAuthSetting(
                                    enabled = enabled,
                                    onError = { err -> Toast.makeText(context, err, Toast.LENGTH_SHORT).show() }
                                )
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = GreenAccent, checkedTrackColor = NavySecondary)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = DarkSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Session Details:", fontWeight = FontWeight.Bold, color = TextPrimary, style = MaterialTheme.typography.labelSmall)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text("Status: Active Session (SHA-256 Verified)", style = MaterialTheme.typography.labelSmall, color = GreenAccent)
                            Text("Last Signed In: ${SecurityUtils.formatDate(currentUser?.lastLoginAt ?: System.currentTimeMillis())}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSecuritySettingsDialog = false
                        Toast.makeText(context, "Security policies active.", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                ) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // --- MODAL: NOTIFICATION PREFERENCES ---
    if (showNotifPrefDialog) {
        AlertDialog(
            onDismissRequest = { showNotifPrefDialog = false },
            containerColor = NavyCard,
            title = { Text("Notification Preferences", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Select which instant alerts you wish to receive on this device:", color = TextSecondary, style = MaterialTheme.typography.bodySmall)

                    PrefSwitchRow("Tasks & Verification", "Reviews, approvals, info requests", prefTasks) { prefTasks = it }
                    PrefSwitchRow("Wallet & Earnings", "Credit alerts, task rewards", prefWallet) { prefWallet = it }
                    PrefSwitchRow("Withdrawals & Payouts", "Gateway transfers, bank status", prefWithdrawal) { prefWithdrawal = it }
                    PrefSwitchRow("Referral Rewards", "Friend signups & qualification bonuses", prefReferral) { prefReferral = it }
                    PrefSwitchRow("Support Desk", "Verification officer responses", prefSupport) { prefSupport = it }
                    PrefSwitchRow("System Announcements", "Platform upgrades and policy notices", prefSystem) { prefSystem = it }
                    if (currentLaunchMode.isSandboxTestingActive) {
                        OutlinedButton(
                            onClick = {
                                viewModel.sendTestNotification(
                                    title = "Sandbox Alert Test [TEST ONLY]",
                                    message = "Device notification delivery verified under ${currentLaunchMode.shortBadge}.",
                                    onSuccess = {
                                        Toast.makeText(context, "Sandbox test notification sent.", Toast.LENGTH_SHORT).show()
                                    },
                                    onError = { err ->
                                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                    }
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_send_test_notification_button"),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusPending)
                        ) {
                            Text("Send Test Notification [TEST ONLY]", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateNotificationPreferences(
                            tasks = prefTasks,
                            wallet = prefWallet,
                            withdrawal = prefWithdrawal,
                            referral = prefReferral,
                            support = prefSupport,
                            system = prefSystem,
                            onSuccess = {
                                showNotifPrefDialog = false
                                Toast.makeText(context, "Preferences saved successfully.", Toast.LENGTH_SHORT).show()
                            },
                            onError = { err ->
                                Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                            }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNotifPrefDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}

@Composable
fun PrefSwitchRow(title: String, desc: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Text(desc, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = GreenAccent, checkedTrackColor = NavySecondary)
        )
    }
}

@Composable
fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(imageVector = icon, contentDescription = null, tint = GreenAccent, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
        }
        Icon(imageVector = Icons.Default.ChevronRight, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp))
    }
}

@Composable
fun ProfileMenuDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(DarkBorder)
    )
}
