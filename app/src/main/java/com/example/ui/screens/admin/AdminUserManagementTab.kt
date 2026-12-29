package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.TaskSubmissionEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.WalletEntity
import com.example.data.repository.AdminUserDetails
import com.example.ui.TaskFreeViewModel
import com.example.ui.components.AdminExportDialog
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySecondary
import com.example.ui.theme.StatusMoreInfo
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusRejected
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.AdminExportManager
import com.example.util.SecurityUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max

/**
 * TASK FREE E14: Advanced Admin User Management System.
 *
 * Implements:
 * 1. Overview metrics: Total Registered, Active, Inactive, Suspended, and Verified accounts.
 * 2. Search by User ID, full name, email, and referral code.
 * 3. Multi-dimensional filtering (Status, Role, Verification) with pagination.
 * 4. Detailed User Profile dialog with wallet reconciliation, task submissions, and transaction ledger.
 * 5. Account lifecycle controls: Activate, Deactivate, Suspend, and Restore with confirmation prompts.
 * 6. Profile edits: Full name, phone, role (superadmin-gated), and KYC verification.
 * 7. Immutable audit logging of all administrative actions.
 */
@Composable
fun AdminUserManagementTab(viewModel: TaskFreeViewModel) {
    val users by viewModel.allAdminUsers.collectAsState()
    val currentAdminUser by viewModel.currentAdmin.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedStatusFilter by remember { mutableStateOf("ALL") }
    var selectedRoleFilter by remember { mutableStateOf("ALL") }
    var selectedVerificationFilter by remember { mutableStateOf("ALL") }

    var currentPage by remember { mutableIntStateOf(1) }
    val pageSize = 10

    var selectedUserForDetail by remember { mutableStateOf<UserEntity?>(null) }
    var userToConfirmAction by remember { mutableStateOf<Pair<UserEntity, String>?>(null) }
    var userToEditProfile by remember { mutableStateOf<UserEntity?>(null) }
    var userToAdjustWallet by remember { mutableStateOf<UserEntity?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }

    // Overview Counts
    val totalCount = users.size
    val activeCount = users.count { it.status == "ACTIVE" }
    val inactiveCount = users.count { it.status == "INACTIVE" }
    val suspendedCount = users.count { it.status == "SUSPENDED" || it.status == "BANNED" }
    val verifiedCount = users.count { it.kycVerified }

    // Filtering
    val filteredUsers = remember(users, searchQuery, selectedStatusFilter, selectedRoleFilter, selectedVerificationFilter) {
        users.filter { user ->
            val matchesSearch = searchQuery.isBlank() ||
                user.id.contains(searchQuery, ignoreCase = true) ||
                user.fullName.contains(searchQuery, ignoreCase = true) ||
                user.email.contains(searchQuery, ignoreCase = true) ||
                user.phone.contains(searchQuery, ignoreCase = true) ||
                user.referralCode.contains(searchQuery, ignoreCase = true)

            val matchesStatus = when (selectedStatusFilter) {
                "ACTIVE" -> user.status == "ACTIVE"
                "INACTIVE" -> user.status == "INACTIVE"
                "SUSPENDED" -> user.status == "SUSPENDED" || user.status == "BANNED"
                else -> true
            }

            val matchesRole = when (selectedRoleFilter) {
                "ALL" -> true
                else -> user.role.equals(selectedRoleFilter, ignoreCase = true)
            }

            val matchesVerification = when (selectedVerificationFilter) {
                "VERIFIED" -> user.kycVerified
                "UNVERIFIED" -> !user.kycVerified
                else -> true
            }

            matchesSearch && matchesStatus && matchesRole && matchesVerification
        }
    }

    // Pagination
    val totalPages = max(1, ceil(filteredUsers.size / pageSize.toDouble()).toInt())
    LaunchedEffect(filteredUsers.size) {
        if (currentPage > totalPages) currentPage = 1
    }
    val paginatedUsers = remember(filteredUsers, currentPage) {
        val fromIndex = (currentPage - 1) * pageSize
        val toIndex = minOf(fromIndex + pageSize, filteredUsers.size)
        if (fromIndex in filteredUsers.indices) {
            filteredUsers.subList(fromIndex, toIndex)
        } else {
            emptyList()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // --- 1. Top Header & Metrics Banner ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Advanced User Management",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "Manage registered earner profiles, account statuses & verification compliance",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            OutlinedButton(
                onClick = { showExportDialog = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = GreenAccent),
                border = BorderStroke(1.dp, GreenAccent),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("admin_users_export_button")
            ) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Export Directory", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Metrics Summary Cards
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            UserSummaryMetricCard("Total Registered", "$totalCount", Icons.Default.People, TextPrimary)
            UserSummaryMetricCard("Active Accounts", "$activeCount", Icons.Default.CheckCircle, StatusSuccess)
            UserSummaryMetricCard("Inactive Accounts", "$inactiveCount", Icons.Default.Pause, TextMuted)
            UserSummaryMetricCard("Suspended", "$suspendedCount", Icons.Default.Warning, StatusRejected)
            UserSummaryMetricCard("Verified Earners", "$verifiedCount", Icons.Default.VerifiedUser, GreenAccent)
        }

        Spacer(modifier = Modifier.height(14.dp))

        // --- 2. Search & Multi-Filters ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = NavyCard),
            border = BorderStroke(1.dp, DarkBorder)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        currentPage = 1
                    },
                    placeholder = { Text("Search by User ID, Name, Email, Phone, Referral Code...", color = TextMuted) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = GreenAccent) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = ""; currentPage = 1 }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextSecondary)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_users_search_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = GreenAccent,
                        unfocusedBorderColor = DarkBorder,
                        focusedContainerColor = DarkSurface,
                        unfocusedContainerColor = DarkSurface
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Filter Chips Rows
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Status:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    listOf("ALL" to "All", "ACTIVE" to "Active", "SUSPENDED" to "Suspended", "INACTIVE" to "Inactive").forEach { (key, label) ->
                        FilterChip(
                            selected = selectedStatusFilter == key,
                            onClick = { selectedStatusFilter = key; currentPage = 1 },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GreenAccent,
                                selectedLabelColor = NavyPrimary,
                                containerColor = DarkSurface,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedStatusFilter == key,
                                borderColor = DarkBorder,
                                selectedBorderColor = GreenAccent
                            )
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Role:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    listOf("ALL" to "All", "user" to "Users", "admin" to "Admins", "superadmin" to "Superadmins").forEach { (key, label) ->
                        FilterChip(
                            selected = selectedRoleFilter == key,
                            onClick = { selectedRoleFilter = key; currentPage = 1 },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GreenAccent,
                                selectedLabelColor = NavyPrimary,
                                containerColor = DarkSurface,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedRoleFilter == key,
                                borderColor = DarkBorder,
                                selectedBorderColor = GreenAccent
                            )
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))
                    Text("KYC:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    listOf("ALL" to "All", "VERIFIED" to "Verified", "UNVERIFIED" to "Unverified").forEach { (key, label) ->
                        FilterChip(
                            selected = selectedVerificationFilter == key,
                            onClick = { selectedVerificationFilter = key; currentPage = 1 },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GreenAccent,
                                selectedLabelColor = NavyPrimary,
                                containerColor = DarkSurface,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedVerificationFilter == key,
                                borderColor = DarkBorder,
                                selectedBorderColor = GreenAccent
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // --- 3. User Accounts List ---
        if (paginatedUsers.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.People, contentDescription = null, tint = TextMuted, modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("No user accounts found matching criteria.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(paginatedUsers, key = { it.id }) { user ->
                    AdminUserCard(
                        user = user,
                        currentAdmin = currentAdminUser,
                        onViewProfile = { selectedUserForDetail = user },
                        onAction = { action -> userToConfirmAction = Pair(user, action) },
                        onEdit = { userToEditProfile = user },
                        onAdjustWallet = { userToAdjustWallet = user }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // --- 4. Pagination Bar ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Showing ${paginatedUsers.size} of ${filteredUsers.size} accounts (Page $currentPage of $totalPages)",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = { if (currentPage > 1) currentPage-- },
                    enabled = currentPage > 1,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Previous Page",
                        tint = if (currentPage > 1) GreenAccent else DarkBorder
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = DarkSurface,
                    border = BorderStroke(1.dp, DarkBorder)
                ) {
                    Text(
                        text = "$currentPage",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                IconButton(
                    onClick = { if (currentPage < totalPages) currentPage++ },
                    enabled = currentPage < totalPages,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Next Page",
                        tint = if (currentPage < totalPages) GreenAccent else DarkBorder
                    )
                }
            }
        }
    }

    // --- Detail Sheet Dialog ---
    selectedUserForDetail?.let { user ->
        AdminUserProfileDialog(
            user = user,
            viewModel = viewModel,
            currentAdmin = currentAdminUser,
            onDismiss = { selectedUserForDetail = null },
            onAction = { action ->
                userToConfirmAction = Pair(user, action)
            },
            onEdit = {
                userToEditProfile = user
            },
            onAdjustWallet = {
                userToAdjustWallet = user
            }
        )
    }

    // --- Action Confirmation Dialog ---
    userToConfirmAction?.let { (targetUser, action) ->
        AdminUserActionConfirmationDialog(
            targetUser = targetUser,
            action = action,
            onConfirm = { reason ->
                val newStatus = when (action) {
                    "ACTIVATE", "RESTORE" -> "ACTIVE"
                    "DEACTIVATE" -> "INACTIVE"
                    "SUSPEND" -> "SUSPENDED"
                    "BAN" -> "BANNED"
                    else -> "ACTIVE"
                }
                viewModel.setUserStatus(
                    userId = targetUser.id,
                    status = newStatus,
                    reason = reason,
                    onSuccess = {
                        userToConfirmAction = null
                        if (selectedUserForDetail?.id == targetUser.id) {
                            selectedUserForDetail = targetUser.copy(status = newStatus)
                        }
                    }
                )
            },
            onDismiss = { userToConfirmAction = null }
        )
    }

    // --- Edit Profile Dialog ---
    userToEditProfile?.let { targetUser ->
        AdminEditUserProfileDialog(
            targetUser = targetUser,
            currentAdmin = currentAdminUser,
            onSave = { fullName, phone, role, kyc, reason ->
                viewModel.adminUpdateUserProfile(
                    userId = targetUser.id,
                    fullName = fullName,
                    phone = phone,
                    role = role,
                    kycVerified = kyc,
                    reason = reason,
                    onSuccess = { updated ->
                        userToEditProfile = null
                        if (selectedUserForDetail?.id == targetUser.id) {
                            selectedUserForDetail = updated
                        }
                    }
                )
            },
            onDismiss = { userToEditProfile = null }
        )
    }

    // --- Export Dialog ---
    if (showExportDialog) {
        val filterDesc = buildString {
            append("Query: '${searchQuery.ifBlank { "All" }}'")
            append(" | Status: $selectedStatusFilter")
            append(" | Role: $selectedRoleFilter")
            append(" | KYC: $selectedVerificationFilter")
        }
        AdminExportDialog(
            title = "Export User Directory",
            reportType = "Registered Users Directory",
            recordCount = filteredUsers.size,
            filterDescription = filterDesc,
            csvContentProvider = {
                val admin = currentAdminUser ?: throw SecurityException("Unauthorized: Admin session required.")
                AdminExportManager.generateUsersCsv(
                    adminUser = admin,
                    users = filteredUsers,
                    filterDescription = filterDesc
                )
            },
            xlsxFileProvider = { ctx ->
                val admin = currentAdminUser ?: throw SecurityException("Unauthorized: Admin session required.")
                AdminExportManager.exportUsersToXlsxFile(
                    context = ctx,
                    adminUser = admin,
                    users = filteredUsers,
                    filterDescription = filterDesc
                )
            },
            filePrefix = "TaskFree_Users",
            viewModel = viewModel,
            adminUser = currentAdminUser,
            onDismiss = { showExportDialog = false }
        )
    }

    // --- Wallet Adjustment Dialog ---
    userToAdjustWallet?.let { targetUser ->
        AdminWalletAdjustmentDialog(
            targetUser = targetUser,
            currentAdmin = currentAdminUser,
            viewModel = viewModel,
            onSuccess = { txn ->
                userToAdjustWallet = null
                if (selectedUserForDetail?.id == targetUser.id) {
                    selectedUserForDetail = targetUser.copy()
                }
            },
            onDismiss = { userToAdjustWallet = null }
        )
    }
}

@Composable
private fun UserSummaryMetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    tint: Color
) {
    Card(
        modifier = Modifier.widthIn(min = 140.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = NavyCard),
        border = BorderStroke(1.dp, DarkBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                Text(title, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
        }
    }
}

@Composable
private fun AdminUserCard(
    user: UserEntity,
    currentAdmin: UserEntity?,
    onViewProfile: () -> Unit,
    onAction: (String) -> Unit,
    onEdit: () -> Unit,
    onAdjustWallet: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val isSuperAdmin = currentAdmin?.role == "superadmin"
    val isTargetSuperAdmin = user.role == "superadmin"
    val isSelf = currentAdmin?.id == user.id

    val statusColor = when (user.status) {
        "ACTIVE" -> StatusSuccess
        "INACTIVE" -> StatusPending
        "SUSPENDED" -> StatusRejected
        "BANNED" -> StatusRejected
        else -> TextMuted
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_user_card_${user.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = NavyCard),
        border = BorderStroke(1.dp, DarkBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: User Info & Badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(DarkSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = user.fullName.take(2).uppercase(),
                            color = GreenAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(user.fullName, fontWeight = FontWeight.Bold, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                            if (user.kycVerified) {
                                Surface(
                                    color = GreenAccent.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text("VERIFIED", color = GreenAccent, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                                }
                            }
                        }
                        Text(user.email, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }

                // Status Badge
                Surface(
                    color = statusColor.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = user.status.uppercase(),
                        color = statusColor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // User Identity Details
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("ID: ${user.id}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    IconButton(
                        onClick = { clipboard.setText(AnnotatedString(user.id)) },
                        modifier = Modifier.size(20.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy ID", tint = TextMuted, modifier = Modifier.size(12.dp))
                    }
                }

                Text("Phone: ${user.phone}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Text("Role: ${user.role.uppercase()}", style = MaterialTheme.typography.labelSmall, color = if (user.role == "superadmin") GreenAccent else TextSecondary)
                Text("Ref: ${user.referralCode}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onViewProfile,
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GreenAccent),
                    border = BorderStroke(1.dp, DarkBorder),
                    modifier = Modifier
                        .height(32.dp)
                        .testTag("view_profile_btn_${user.id}")
                ) {
                    Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Profile", style = MaterialTheme.typography.labelSmall)
                }

                Spacer(modifier = Modifier.width(6.dp))

                OutlinedButton(
                    onClick = onAdjustWallet,
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GreenAccent),
                    border = BorderStroke(1.dp, GreenAccent.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .height(32.dp)
                        .testTag("adjust_wallet_btn_${user.id}")
                ) {
                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Wallet", style = MaterialTheme.typography.labelSmall)
                }

                Spacer(modifier = Modifier.width(6.dp))

                OutlinedButton(
                    onClick = onEdit,
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                    border = BorderStroke(1.dp, DarkBorder),
                    modifier = Modifier
                        .height(32.dp)
                        .testTag("edit_user_btn_${user.id}")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Edit", style = MaterialTheme.typography.labelSmall)
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Account Control Status Toggle
                val canModifyStatus = (!isTargetSuperAdmin || isSuperAdmin) && !isSelf
                if (canModifyStatus) {
                    if (user.status == "ACTIVE") {
                        OutlinedButton(
                            onClick = { onAction("DEACTIVATE") },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusPending),
                            border = BorderStroke(1.dp, StatusPending.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("deactivate_btn_${user.id}")
                        ) {
                            Text("Deactivate", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Button(
                            onClick = { onAction("SUSPEND") },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusRejected, contentColor = TextPrimary),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("suspend_btn_${user.id}")
                        ) {
                            Text("Suspend", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    } else if (user.status == "SUSPENDED" || user.status == "INACTIVE") {
                        Button(
                            onClick = { onAction("RESTORE") },
                            colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("restore_btn_${user.id}")
                        ) {
                            Text("Activate", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Detailed User Profile Modal Dialog with Wallet Reconciliation, Task History & Ledger.
 */
@Composable
private fun AdminUserProfileDialog(
    user: UserEntity,
    viewModel: TaskFreeViewModel,
    currentAdmin: UserEntity?,
    onDismiss: () -> Unit,
    onAction: (String) -> Unit,
    onEdit: () -> Unit,
    onAdjustWallet: () -> Unit
) {
    var detailsState by remember { mutableStateOf<AdminUserDetails?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var selectedProfileTab by remember { mutableIntStateOf(0) }
    var showUserAuditExport by remember { mutableStateOf(false) }

    LaunchedEffect(user.id) {
        isLoading = true
        viewModel.loadAdminUserDetails(user.id) { result ->
            result.onSuccess { details ->
                detailsState = details
                isLoading = false
            }.onFailure { err ->
                errorMessage = err.message ?: "Failed to load details"
                isLoading = false
            }
        }
    }

    val dateFormatter = remember { SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            color = DarkBackground,
            border = BorderStroke(1.dp, DarkBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Modal Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(DarkSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(user.fullName.take(2).uppercase(), color = GreenAccent, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(user.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Text("User ID: ${user.id} • Registered: ${dateFormatter.format(Date(user.createdAt))}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = GreenAccent)
                    }
                } else if (errorMessage != null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Error: $errorMessage", color = StatusRejected)
                    }
                } else {
                    val details = detailsState ?: return@Column

                    // Profile Navigation Tabs
                    TabRow(
                        selectedTabIndex = selectedProfileTab,
                        containerColor = DarkSurface,
                        contentColor = GreenAccent,
                        indicator = { tabPositions ->
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[selectedProfileTab]),
                                color = GreenAccent
                            )
                        }
                    ) {
                        Tab(
                            selected = selectedProfileTab == 0,
                            onClick = { selectedProfileTab = 0 },
                            text = { Text("Overview & Wallet") }
                        )
                        Tab(
                            selected = selectedProfileTab == 1,
                            onClick = { selectedProfileTab = 1 },
                            text = { Text("Task History (${details.submissions.size})") }
                        )
                        Tab(
                            selected = selectedProfileTab == 2,
                            onClick = { selectedProfileTab = 2 },
                            text = { Text("Ledger (${details.transactions.size})") }
                        )
                        Tab(
                            selected = selectedProfileTab == 3,
                            onClick = { selectedProfileTab = 3 },
                            text = { Text("Audit Trail (${details.auditLogs.size})") }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    when (selectedProfileTab) {
                        0 -> {
                            // Overview & Financials
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Status & Badges Card
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = NavyCard),
                                    border = BorderStroke(1.dp, DarkBorder)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text("Account Governance & Security", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Account Status:", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                                            Text(user.status, fontWeight = FontWeight.Bold, color = if (user.status == "ACTIVE") StatusSuccess else StatusRejected)
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("KYC Verification:", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                                            Text(if (user.kycVerified) "Verified" else "Unverified", color = if (user.kycVerified) GreenAccent else TextMuted)
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("System Role:", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                                            Text(user.role.uppercase(), fontWeight = FontWeight.Bold, color = TextPrimary)
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Last Login Timestamp:", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                                            Text(dateFormatter.format(Date(user.lastLoginAt)), color = TextSecondary)
                                        }
                                    }
                                }

                                // Wallet Ledger Card
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = NavyCard),
                                    border = BorderStroke(1.dp, DarkBorder)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = GreenAccent, modifier = Modifier.size(18.dp))
                                            Text("Wallet & Ledger Reconciliation", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        val wallet = details.wallet
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Available Balance:", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                                            Text(SecurityUtils.formatNaira(wallet?.availableBalance ?: 0.0), fontWeight = FontWeight.Bold, color = GreenAccent)
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Pending Review Balance:", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                                            Text(SecurityUtils.formatNaira(wallet?.pendingBalance ?: 0.0), color = StatusPending)
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Total Lifetime Earned:", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                                            Text(SecurityUtils.formatNaira(wallet?.totalEarned ?: 0.0), color = TextPrimary)
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Total Disbursed Withdrawn:", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                                            Text(SecurityUtils.formatNaira(wallet?.totalWithdrawn ?: 0.0), color = TextPrimary)
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Approved Task Rewards:", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                                            Text("${details.approvedTaskRewardsCount} (${SecurityUtils.formatNaira(details.approvedTaskRewardsSum)})", color = GreenAccent)
                                        }
                                    }
                                }

                                // Quick Administrative Actions
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                                    border = BorderStroke(1.dp, DarkBorder)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text("Administrative Controls", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = onEdit,
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Edit Profile")
                                            }

                                            OutlinedButton(
                                                onClick = onAdjustWallet,
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = GreenAccent),
                                                border = BorderStroke(1.dp, GreenAccent.copy(alpha = 0.5f)),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Adjust Wallet", color = GreenAccent)
                                            }
                                        }

                                        val canModifyAccount = !(user.role == "superadmin" && currentAdmin?.role != "superadmin") && (currentAdmin?.id != user.id)
                                        if (canModifyAccount) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                if (user.status == "ACTIVE") {
                                                    OutlinedButton(
                                                        onClick = { onAction("DEACTIVATE") },
                                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusPending),
                                                        border = BorderStroke(1.dp, StatusPending.copy(alpha = 0.6f)),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .testTag("profile_deactivate_btn_${user.id}")
                                                    ) {
                                                        Text("Deactivate")
                                                    }
                                                    Button(
                                                        onClick = { onAction("SUSPEND") },
                                                        colors = ButtonDefaults.buttonColors(containerColor = StatusRejected, contentColor = TextPrimary),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .testTag("profile_suspend_btn_${user.id}")
                                                    ) {
                                                        Text("Suspend")
                                                    }
                                                } else if (user.status == "SUSPENDED" || user.status == "INACTIVE") {
                                                    Button(
                                                        onClick = { onAction("RESTORE") },
                                                        colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("profile_restore_btn_${user.id}")
                                                    ) {
                                                        Text(if (user.status == "SUSPENDED") "Restore Account" else "Activate Account")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            // Submissions History
                            if (details.submissions.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("No task submissions recorded for this user.", color = TextSecondary)
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(details.submissions) { sub ->
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(8.dp),
                                            colors = CardDefaults.cardColors(containerColor = NavyCard),
                                            border = BorderStroke(1.dp, DarkBorder)
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(sub.taskTitle, fontWeight = FontWeight.Bold, color = TextPrimary)
                                                    Text(SecurityUtils.formatNaira(sub.rewardAmount), color = GreenAccent, fontWeight = FontWeight.Bold)
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text("Status: ${sub.status}", style = MaterialTheme.typography.labelSmall, color = when (sub.status) {
                                                        "Approved" -> StatusSuccess
                                                        "Rejected" -> StatusRejected
                                                        else -> StatusPending
                                                    })
                                                    Text(dateFormatter.format(Date(sub.startedAt)), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                                }
                                                if (sub.rejectionReason != null) {
                                                    Text("Rejection Note: ${sub.rejectionReason}", style = MaterialTheme.typography.bodySmall, color = StatusRejected)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        2 -> {
                            // Transactions History
                            if (details.transactions.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("No ledger transactions recorded for this user.", color = TextSecondary)
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(details.transactions) { txn ->
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(8.dp),
                                            colors = CardDefaults.cardColors(containerColor = NavyCard),
                                            border = BorderStroke(1.dp, DarkBorder)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(txn.description, fontWeight = FontWeight.Bold, color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                                                    Text("${txn.type} • Ref: ${txn.referenceId}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                                    Text(dateFormatter.format(Date(txn.createdAt)), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                                }
                                                Column(horizontalAlignment = Alignment.End) {
                                                    val isPositive = txn.amount >= 0
                                                    val sign = if (isPositive) "+" else "-"
                                                    Text(
                                                        text = "$sign${SecurityUtils.formatNaira(Math.abs(txn.amount))}",
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isPositive) GreenAccent else StatusRejected
                                                    )
                                                    Text(txn.status, style = MaterialTheme.typography.labelSmall, color = when (txn.status) {
                                                        "Completed" -> StatusSuccess
                                                        "Pending" -> StatusPending
                                                        else -> StatusRejected
                                                    })
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        3 -> {
                            // Immutable Audit Trail History
                            if (details.auditLogs.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Default.Security, contentDescription = null, tint = TextMuted, modifier = Modifier.size(48.dp))
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("No administrative audit entries recorded for this account.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                                        Text("All status changes, profile edits, and wallet adjustments will appear here immutably.", color = TextMuted, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            } else {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Audit Events (${details.auditLogs.size})",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary
                                        )

                                        OutlinedButton(
                                            onClick = { showUserAuditExport = true },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = GreenAccent),
                                            border = BorderStroke(1.dp, GreenAccent.copy(alpha = 0.5f)),
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier
                                                .height(28.dp)
                                                .testTag("export_user_audit_trail_btn")
                                        ) {
                                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(12.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Export Trail", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }

                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("admin_user_audit_trail_list"),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(details.auditLogs, key = { it.id }) { log ->
                                        val badgeColor = when {
                                            log.action.contains("SUSPEND") || log.action.contains("BAN") || log.action.contains("REJECT") -> StatusRejected
                                            log.action.contains("RESTORE") || log.action.contains("ACTIVATE") || log.action.contains("CREDIT") -> StatusSuccess
                                            log.action == "WALLET_ADJUSTMENT" -> GreenAccent
                                            log.action.contains("UPDATE") -> StatusMoreInfo
                                            else -> TextSecondary
                                        }

                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("audit_log_item_${log.id}"),
                                            shape = RoundedCornerShape(8.dp),
                                            colors = CardDefaults.cardColors(containerColor = NavyCard),
                                            border = BorderStroke(1.dp, DarkBorder)
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Surface(
                                                        color = badgeColor.copy(alpha = 0.15f),
                                                        shape = RoundedCornerShape(4.dp),
                                                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f))
                                                    ) {
                                                        Text(
                                                            text = log.action,
                                                            color = badgeColor,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }

                                                    Text(
                                                        text = dateFormatter.format(Date(log.timestamp)),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextMuted
                                                    )
                                                }

                                                Spacer(modifier = Modifier.height(6.dp))

                                                Text(
                                                    text = log.details.ifBlank { "Administrative action ${log.action}" },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextPrimary
                                                )

                                                if (!log.reason.isNullOrBlank()) {
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = "Reason: ${log.reason}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextSecondary
                                                    )
                                                }

                                                if (log.previousStatus != null && log.newStatus != null) {
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = "Transition: ${log.previousStatus} ➔ ${log.newStatus}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = GreenAccent
                                                    )
                                                }

                                                if (log.amount != null) {
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    val isPos = log.amount >= 0
                                                    Text(
                                                        text = "Amount: ${if (isPos) "+" else ""}${SecurityUtils.formatNaira(log.amount)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isPos) GreenAccent else StatusRejected
                                                    )
                                                }

                                                Spacer(modifier = Modifier.height(4.dp))
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = "Actor: ${log.adminName} (${log.adminUserId})",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextMuted
                                                    )
                                                    if (log.transactionReference.isNotBlank()) {
                                                        Text(
                                                            text = "Ref: ${log.transactionReference}",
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
                        }
                    }
                }
            }
        }

        val auditDetailsState = detailsState
        if (showUserAuditExport && auditDetailsState != null) {
            val auditFilterDesc = "User Audit Trail for ${user.fullName} (${user.id})"
            AdminExportDialog(
                title = "Export User Audit Trail",
                reportType = "User Audit Trail - ${user.fullName}",
                recordCount = auditDetailsState.auditLogs.size,
                filterDescription = auditFilterDesc,
                csvContentProvider = {
                    val admin = currentAdmin ?: throw SecurityException("Unauthorized: Admin session required.")
                    AdminExportManager.generateAuditLogsCsv(
                        adminUser = admin,
                        logs = auditDetailsState.auditLogs,
                        filterDescription = auditFilterDesc
                    )
                },
                xlsxFileProvider = { ctx ->
                    val admin = currentAdmin ?: throw SecurityException("Unauthorized: Admin session required.")
                    AdminExportManager.exportAuditLogsToXlsxFile(
                        context = ctx,
                        adminUser = admin,
                        logs = auditDetailsState.auditLogs,
                        filterDescription = auditFilterDesc
                    )
                },
                filePrefix = "User_${user.id}_Audit",
                viewModel = viewModel,
                adminUser = currentAdmin,
                onDismiss = { showUserAuditExport = false }
            )
        }
    }
}
}

/**
 * Confirmation Dialog for sensitive Account Controls (Activate, Deactivate, Suspend, Restore).
 */
@Composable
private fun AdminUserActionConfirmationDialog(
    targetUser: UserEntity,
    action: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var reasonInput by remember { mutableStateOf("") }
    val isDestructive = action == "SUSPEND" || action == "DEACTIVATE" || action == "BAN"

    val title = when (action) {
        "SUSPEND" -> "Suspend User Account"
        "DEACTIVATE" -> "Deactivate User Account"
        "RESTORE", "ACTIVATE" -> "Reactivate User Account"
        "BAN" -> "Permanently Ban User Account"
        else -> "Confirm Account Action"
    }

    val description = when (action) {
        "SUSPEND" -> "The user '${targetUser.fullName}' will be barred from claiming tasks, submitting proofs, or requesting withdrawals until restored by an administrator."
        "DEACTIVATE" -> "The user account will be set to INACTIVE. No automated notifications or logins will be allowed."
        "RESTORE", "ACTIVATE" -> "The user account will be restored to ACTIVE status with full task marketplace and wallet privileges."
        "BAN" -> "The user will be permanently prohibited from logging in."
        else -> "Please confirm this administrative action."
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NavyCard,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = if (isDestructive) Icons.Default.Warning else Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = if (isDestructive) StatusRejected else GreenAccent
                )
                Text(title, color = TextPrimary, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(description, color = TextSecondary, style = MaterialTheme.typography.bodySmall)

                Surface(
                    color = DarkSurface,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, DarkBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Target: ${targetUser.fullName} (${targetUser.id})", fontWeight = FontWeight.Bold, color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                        Text("Email: ${targetUser.email} • Current: ${targetUser.status}", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                    }
                }

                OutlinedTextField(
                    value = reasonInput,
                    onValueChange = { reasonInput = it },
                    label = { Text("Reason / Justification (Logged to Audit Trail)", color = TextMuted) },
                    placeholder = { Text("e.g. Terms violation, requested reactivation...", color = TextMuted) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = GreenAccent,
                        unfocusedBorderColor = DarkBorder,
                        focusedContainerColor = DarkSurface,
                        unfocusedContainerColor = DarkSurface
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reasonInput.ifBlank { "Administrative $action" }) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDestructive) StatusRejected else GreenAccent,
                    contentColor = if (isDestructive) TextPrimary else NavyPrimary
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(if (isDestructive) "Confirm $action" else "Confirm", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

/**
 * Edit User Profile Dialog for Administrator modifications.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminEditUserProfileDialog(
    targetUser: UserEntity,
    currentAdmin: UserEntity?,
    onSave: (fullName: String, phone: String, role: String, kyc: Boolean, reason: String) -> Unit,
    onDismiss: () -> Unit
) {
    val isSuperAdmin = currentAdmin?.role == "superadmin"

    var fullName by remember { mutableStateOf(targetUser.fullName) }
    var phone by remember { mutableStateOf(targetUser.phone) }
    var role by remember { mutableStateOf(targetUser.role) }
    var kycVerified by remember { mutableStateOf(targetUser.kycVerified) }
    var reason by remember { mutableStateOf("") }
    var roleDropdownExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NavyCard,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Edit, contentDescription = null, tint = GreenAccent)
                Text("Edit User Profile", color = TextPrimary, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Update verified profile attributes for ${targetUser.id}.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Full Name", color = TextMuted) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = GreenAccent,
                        unfocusedBorderColor = DarkBorder,
                        focusedContainerColor = DarkSurface,
                        unfocusedContainerColor = DarkSurface
                    )
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number", color = TextMuted) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = GreenAccent,
                        unfocusedBorderColor = DarkBorder,
                        focusedContainerColor = DarkSurface,
                        unfocusedContainerColor = DarkSurface
                    )
                )

                // Role selection (Superadmin only)
                ExposedDropdownMenuBox(
                    expanded = roleDropdownExpanded && isSuperAdmin,
                    onExpandedChange = { if (isSuperAdmin) roleDropdownExpanded = !roleDropdownExpanded }
                ) {
                    OutlinedTextField(
                        value = role.uppercase(),
                        onValueChange = {},
                        readOnly = true,
                        enabled = isSuperAdmin,
                        label = { Text("Account Role (Superadmin Only)", color = TextMuted) },
                        trailingIcon = {
                            if (isSuperAdmin) {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = roleDropdownExpanded)
                            } else {
                                Icon(Icons.Default.Lock, contentDescription = "Locked", tint = TextMuted, modifier = Modifier.size(16.dp))
                            }
                        },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = GreenAccent,
                            unfocusedBorderColor = DarkBorder,
                            focusedContainerColor = DarkSurface,
                            unfocusedContainerColor = DarkSurface
                        )
                    )

                    ExposedDropdownMenu(
                        expanded = roleDropdownExpanded && isSuperAdmin,
                        onDismissRequest = { roleDropdownExpanded = false },
                        containerColor = DarkSurface
                    ) {
                        listOf("user", "moderator", "admin", "superadmin").forEach { r ->
                            DropdownMenuItem(
                                text = { Text(r.uppercase(), color = TextPrimary) },
                                onClick = {
                                    role = r
                                    roleDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                // KYC Switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("KYC Verification Status", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text(if (kycVerified) "Account marked as Verified Earner" else "Unverified account", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                    Switch(
                        checked = kycVerified,
                        onCheckedChange = { kycVerified = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = NavyPrimary,
                            checkedTrackColor = GreenAccent,
                            uncheckedThumbColor = TextMuted,
                            uncheckedTrackColor = DarkBorder
                        )
                    )
                }

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Audit Justification (Required)", color = TextMuted) },
                    placeholder = { Text("Reason for profile modification...", color = TextMuted) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = GreenAccent,
                        unfocusedBorderColor = DarkBorder,
                        focusedContainerColor = DarkSurface,
                        unfocusedContainerColor = DarkSurface
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(fullName, phone, role, kycVerified, reason.ifBlank { "Profile updated by admin" }) },
                enabled = fullName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Save Changes", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

/**
 * Wallet Adjustment Dialog for Administrator credits/debits with immutable audit trail.
 */
@Composable
private fun AdminWalletAdjustmentDialog(
    targetUser: UserEntity,
    currentAdmin: UserEntity?,
    viewModel: TaskFreeViewModel,
    onSuccess: (TransactionEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var isCredit by remember { mutableStateOf(true) }
    var amountInput by remember { mutableStateOf("") }
    var reasonInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    var userWallet by remember { mutableStateOf<WalletEntity?>(null) }
    var isWalletLoading by remember { mutableStateOf(true) }

    LaunchedEffect(targetUser.id) {
        viewModel.loadAdminUserDetails(targetUser.id) { result ->
            result.onSuccess { details ->
                userWallet = details.wallet
                isWalletLoading = false
            }.onFailure {
                isWalletLoading = false
            }
        }
    }

    val currentAvailable = userWallet?.availableBalance ?: 0.0
    val parsedAmount = amountInput.toDoubleOrNull() ?: 0.0
    val adjustedDelta = if (isCredit) parsedAmount else -parsedAmount
    val previewNewBalance = currentAvailable + adjustedDelta
    val isDebitTooLarge = !isCredit && parsedAmount > currentAvailable
    val isFormValid = parsedAmount > 0.0 && !isDebitTooLarge && reasonInput.isNotBlank() && !isSubmitting

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        containerColor = NavyCard,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = Icons.Default.AccountBalanceWallet,
                    contentDescription = null,
                    tint = GreenAccent
                )
                Text("Adjust User Wallet", color = TextPrimary, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // User info & Current Available Balance
                Surface(
                    color = DarkSurface,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, DarkBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Target Earner: ${targetUser.fullName} (${targetUser.id})",
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Current Available:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text(
                                text = if (isWalletLoading) "Loading..." else SecurityUtils.formatNaira(currentAvailable),
                                fontWeight = FontWeight.Bold,
                                color = GreenAccent,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                // Credit vs Debit Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { isCredit = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isCredit) GreenAccent else DarkSurface,
                            contentColor = if (isCredit) NavyPrimary else TextSecondary
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("adjustment_type_credit")
                    ) {
                        Text("+ Credit (Add)", fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { isCredit = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (!isCredit) StatusRejected else DarkSurface,
                            contentColor = if (!isCredit) TextPrimary else TextSecondary
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("adjustment_type_debit")
                    ) {
                        Text("- Debit (Deduct)", fontWeight = FontWeight.Bold)
                    }
                }

                // Amount Input
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}\$"))) {
                            amountInput = input
                            errorMessage = null
                        }
                    },
                    label = { Text("Adjustment Amount (₦)", color = TextMuted) },
                    placeholder = { Text("e.g. 5000", color = TextMuted) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("adjustment_amount_input"),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = GreenAccent,
                        unfocusedBorderColor = DarkBorder,
                        focusedContainerColor = DarkSurface,
                        unfocusedContainerColor = DarkSurface
                    )
                )

                if (isDebitTooLarge) {
                    Text(
                        text = "Cannot debit more than available balance (${SecurityUtils.formatNaira(currentAvailable)}).",
                        color = StatusRejected,
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                // Balance Calculation Preview Card
                if (parsedAmount > 0.0) {
                    Surface(
                        color = DarkSurface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (isDebitTooLarge) StatusRejected else DarkBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Previous Balance:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text(SecurityUtils.formatNaira(currentAvailable), style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Adjustment:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                val sign = if (isCredit) "+" else "-"
                                Text("$sign${SecurityUtils.formatNaira(parsedAmount)}", style = MaterialTheme.typography.labelSmall, color = if (isCredit) GreenAccent else StatusRejected)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("New Balance:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                Text(SecurityUtils.formatNaira(previewNewBalance), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, color = GreenAccent)
                            }
                        }
                    }
                }

                // Mandatory Reason Field
                OutlinedTextField(
                    value = reasonInput,
                    onValueChange = {
                        reasonInput = it
                        errorMessage = null
                    },
                    label = { Text("Audit / Compliance Reason (Required)", color = TextMuted) },
                    placeholder = { Text("e.g. Manual reward credit, fee adjustment, correction...", color = TextMuted) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("adjustment_reason_input"),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = GreenAccent,
                        unfocusedBorderColor = DarkBorder,
                        focusedContainerColor = DarkSurface,
                        unfocusedContainerColor = DarkSurface
                    )
                )

                errorMessage?.let { err ->
                    Text(err, color = StatusRejected, style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isFormValid) {
                        isSubmitting = true
                        errorMessage = null
                        val amountToSend = if (isCredit) parsedAmount else -parsedAmount
                        viewModel.adminAdjustUserWallet(
                            targetUserId = targetUser.id,
                            amount = amountToSend,
                            reason = reasonInput.trim(),
                            onSuccess = { txn ->
                                isSubmitting = false
                                onSuccess(txn)
                            },
                            onError = { err ->
                                isSubmitting = false
                                errorMessage = err
                            }
                        )
                    }
                },
                enabled = isFormValid,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isCredit) GreenAccent else StatusRejected,
                    contentColor = if (isCredit) NavyPrimary else TextPrimary
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("confirm_wallet_adjustment_btn")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(color = NavyPrimary, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text(
                        text = if (isCredit) "Confirm Credit" else "Confirm Debit",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSubmitting
            ) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

