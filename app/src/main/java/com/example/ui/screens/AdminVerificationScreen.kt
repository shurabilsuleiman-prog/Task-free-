package com.example.ui.screens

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.HelpOutline
import com.example.ui.components.AdminExportDialog
import com.example.util.AdminExportManager
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TaskSubmissionEntity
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
import com.example.ui.theme.StatusRejected
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.SecurityUtils

@Composable
fun AdminVerificationScreen(
    viewModel: TaskFreeViewModel,
    onBack: () -> Unit
) {
    val pendingSubs by viewModel.adminPendingSubmissions.collectAsState()
    val allSubs by viewModel.adminSubmissions.collectAsState()
    val currentAdmin by viewModel.currentAdmin.collectAsState()

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var activeSubmissionForReview by remember { mutableStateOf<TaskSubmissionEntity?>(null) }
    var actionDialogType by remember { mutableStateOf<String?>(null) } // "APPROVE", "REJECT", "REQUEST_INFO"
    var rejectionReason by remember { mutableStateOf("") }
    var requestInfoText by remember { mutableStateOf("") }
    var toastMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }

    val displayedSubmissions = if (selectedTabIndex == 0) pendingSubs else allSubs

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f, fill = false)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Task Verification System",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Review proofs, verify requirements, and authorize wallet credits",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showExportDialog = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GreenAccent),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Export Data", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = GreenAccent.copy(alpha = 0.15f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Shield, null, tint = GreenAccent, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = currentAdmin?.role?.uppercase() ?: "ADMIN",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = GreenAccent
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Tabs
        TabRow(
            selectedTabIndex = selectedTabIndex,
            containerColor = DarkSurface,
            contentColor = GreenAccent,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTabIndex]),
                    color = GreenAccent
                )
            }
        ) {
            Tab(
                selected = selectedTabIndex == 0,
                onClick = { selectedTabIndex = 0 },
                text = {
                    Text(
                        text = "Pending Verification (${pendingSubs.size})",
                        fontWeight = if (selectedTabIndex == 0) FontWeight.Bold else FontWeight.Normal,
                        color = if (selectedTabIndex == 0) GreenAccent else TextSecondary
                    )
                }
            )
            Tab(
                selected = selectedTabIndex == 1,
                onClick = { selectedTabIndex = 1 },
                text = {
                    Text(
                        text = "All Submissions (${allSubs.size})",
                        fontWeight = if (selectedTabIndex == 1) FontWeight.Bold else FontWeight.Normal,
                        color = if (selectedTabIndex == 1) GreenAccent else TextSecondary
                    )
                }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Submissions List
        if (displayedSubmissions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.AssignmentTurnedIn,
                        contentDescription = null,
                        tint = GreenAccent,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No pending task submissions to verify!",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "All user proofs have been processed and balances credited.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(displayedSubmissions) { sub ->
                    AdminVerificationCard(
                        submission = sub,
                        onReview = { activeSubmissionForReview = sub }
                    )
                }
            }
        }
    }

    // Detail Verification Dialog with Checklist (Section 2, 7)
    activeSubmissionForReview?.let { sub ->
        AdminVerificationDetailDialog(
            submission = sub,
            viewModel = viewModel,
            onDismiss = { activeSubmissionForReview = null },
            onApprove = {
                actionDialogType = "APPROVE"
            },
            onReject = {
                rejectionReason = ""
                actionDialogType = "REJECT"
            },
            onRequestMoreInfo = {
                requestInfoText = ""
                actionDialogType = "REQUEST_INFO"
            }
        )
    }

    // Approve Confirmation Dialog (Section 3, 6)
    val approveSubmission = activeSubmissionForReview
    if (actionDialogType == "APPROVE" && approveSubmission != null) {
        val sub = approveSubmission
        AlertDialog(
            onDismissRequest = { actionDialogType = null },
            containerColor = NavyCard,
            icon = { Icon(Icons.Default.CheckCircle, null, tint = GreenAccent, modifier = Modifier.size(44.dp)) },
            title = { Text("Authorize Task Approval & Wallet Credit", fontWeight = FontWeight.Bold, color = TextPrimary) },
            text = {
                Column {
                    Text(
                        text = "Are you sure you want to approve this submission? This will perform an atomic database transaction:",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(shape = RoundedCornerShape(8.dp), color = NavySecondary, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("• User: ${sub.userFullName} (${sub.userId})", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            Text("• Reward: ${SecurityUtils.formatNaira(sub.rewardAmount)} (Credited to Available Balance)", style = MaterialTheme.typography.labelSmall, color = GreenAccent)
                            Text("• Status: Updated to 'Approved'", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            Text("• Generates unique reward reference ID", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            Text("• Creates audit log & sends push notification", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        actionDialogType = null
                        val subId = sub.id
                        activeSubmissionForReview = null
                        viewModel.adminApproveSubmission(
                            submissionId = subId,
                            onSuccess = {
                                toastMessage = "Submission $subId successfully approved! ₦${sub.rewardAmount} credited to earner's wallet."
                            },
                            onError = { err -> errorMessage = err }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                ) {
                    Text("Confirm & Credit Wallet", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { actionDialogType = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    // Reject Dialog with Required Reason (Section 4)
    val rejectSubmission = activeSubmissionForReview
    if (actionDialogType == "REJECT" && rejectSubmission != null) {
        val sub = rejectSubmission
        AlertDialog(
            onDismissRequest = { actionDialogType = null },
            containerColor = NavyCard,
            icon = { Icon(Icons.Default.Warning, null, tint = StatusRejected, modifier = Modifier.size(44.dp)) },
            title = { Text("Reject Task Submission", fontWeight = FontWeight.Bold, color = TextPrimary) },
            text = {
                Column {
                    Text(
                        text = "A rejection reason is mandatory. The earner will be notified with this explanation and no wallet balance will be credited.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = rejectionReason,
                        onValueChange = { rejectionReason = it },
                        label = { Text("Rejection Reason (Required)", color = TextSecondary) },
                        placeholder = { Text("e.g. Incomplete answers or invalid proof screenshot", color = TextMuted) },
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
                        if (rejectionReason.isNotBlank()) {
                            actionDialogType = null
                            val subId = sub.id
                            activeSubmissionForReview = null
                            viewModel.adminRejectSubmission(
                                submissionId = subId,
                                reason = rejectionReason,
                                onSuccess = {
                                    toastMessage = "Submission $subId rejected. Rejection reason recorded and earner notified."
                                },
                                onError = { err -> errorMessage = err }
                            )
                        }
                    },
                    enabled = rejectionReason.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRejected, contentColor = TextPrimary)
                ) {
                    Text("Confirm Rejection", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { actionDialogType = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    // Request More Information Dialog (Section 5)
    val infoSubmission = activeSubmissionForReview
    if (actionDialogType == "REQUEST_INFO" && infoSubmission != null) {
        val sub = infoSubmission
        AlertDialog(
            onDismissRequest = { actionDialogType = null },
            containerColor = NavyCard,
            icon = { Icon(Icons.Default.HelpOutline, null, tint = StatusMoreInfo, modifier = Modifier.size(44.dp)) },
            title = { Text("Request More Information", fontWeight = FontWeight.Bold, color = TextPrimary) },
            text = {
                Column {
                    Text(
                        text = "Specify what additional details or uploaded proof the user needs to provide. Status will become 'More Information Required'.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = requestInfoText,
                        onValueChange = { requestInfoText = it },
                        label = { Text("Instructions for User", color = TextSecondary) },
                        placeholder = { Text("e.g. Please upload an uncropped screenshot showing the final confirmation ID.", color = TextMuted) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = DarkSurface,
                            unfocusedContainerColor = DarkSurface,
                            focusedBorderColor = StatusMoreInfo,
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
                        if (requestInfoText.isNotBlank()) {
                            actionDialogType = null
                            val subId = sub.id
                            activeSubmissionForReview = null
                            viewModel.adminRequestMoreInfo(
                                submissionId = subId,
                                instructions = requestInfoText,
                                onSuccess = {
                                    toastMessage = "Request sent to earner. Status set to 'More Information Required'."
                                },
                                onError = { err -> errorMessage = err }
                            )
                        }
                    },
                    enabled = requestInfoText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusMoreInfo, contentColor = NavyPrimary)
                ) {
                    Text("Send Request", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { actionDialogType = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    // Alerts
    toastMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { toastMessage = null },
            containerColor = NavyCard,
            icon = { Icon(Icons.Default.CheckCircle, null, tint = GreenAccent) },
            title = { Text("Verification Action Completed", color = TextPrimary) },
            text = { Text(msg, color = TextSecondary) },
            confirmButton = {
                Button(onClick = { toastMessage = null }, colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)) {
                    Text("OK")
                }
            }
        )
    }

    errorMessage?.let { err ->
        AlertDialog(
            onDismissRequest = { errorMessage = null },
            containerColor = NavyCard,
            icon = { Icon(Icons.Default.Close, null, tint = StatusRejected) },
            title = { Text("Verification Action Failed", color = StatusRejected) },
            text = { Text(err, color = TextPrimary) },
            confirmButton = {
                Button(onClick = { errorMessage = null }, colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)) {
                    Text("OK")
                }
            }
        )
    }

    if (showExportDialog) {
        val tabName = if (selectedTabIndex == 0) "Pending Verification" else "All Submissions"
        val filterDesc = "View: $tabName (${displayedSubmissions.size} items)"
        AdminExportDialog(
            title = "Export Task Submissions",
            reportType = "Task Submissions & Verifications",
            recordCount = displayedSubmissions.size,
            filterDescription = filterDesc,
            csvContentProvider = {
                val admin = currentAdmin ?: throw SecurityException("Unauthorized: Admin session required.")
                AdminExportManager.generateSubmissionsCsv(
                    adminUser = admin,
                    submissions = displayedSubmissions,
                    filterDescription = filterDesc
                )
            },
            xlsxFileProvider = { ctx ->
                val admin = currentAdmin ?: throw SecurityException("Unauthorized: Admin session required.")
                AdminExportManager.exportSubmissionsToXlsxFile(
                    context = ctx,
                    adminUser = admin,
                    submissions = displayedSubmissions,
                    filterDescription = filterDesc
                )
            },
            filePrefix = if (selectedTabIndex == 0) "Submissions_Pending" else "Submissions_All",
            viewModel = viewModel,
            adminUser = currentAdmin,
            onDismiss = { showExportDialog = false }
        )
    }
}

@Composable
fun AdminVerificationCard(
    submission: TaskSubmissionEntity,
    onReview: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onReview() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = NavyCard),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SUB ID: ${submission.id}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = GreenAccent
                )
                SubmissionStatusBadge(status = submission.status)
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = submission.taskTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Earner: ${submission.userFullName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Text(text = " • ", color = TextMuted)
                Text(
                    text = submission.userEmail,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Reward: ${SecurityUtils.formatNaira(submission.rewardAmount)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = GreenAccent
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = if (submission.fraudFlagged) StatusPending else TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${submission.completionDurationSeconds}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (submission.fraudFlagged) StatusPending else TextMuted
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = GreenAccent.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "Review Proof →",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = GreenAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AdminVerificationDetailDialog(
    submission: TaskSubmissionEntity,
    viewModel: TaskFreeViewModel,
    onDismiss: () -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onRequestMoreInfo: () -> Unit
) {
    val allTasks by viewModel.allAdminTasks.collectAsState()
    val referencedTask = remember(allTasks, submission.taskId) {
        allTasks.find { it.id == submission.taskId }
    }

    var checkFieldsCompleted by remember { mutableStateOf(submission.textAnswer.isNotBlank()) }
    var checkProofUploaded by remember { mutableStateOf(submission.proofAttachment.isNotBlank()) }
    var checkMatchesRequirements by remember { mutableStateOf(true) }
    var checkWithinDeadline by remember { mutableStateOf(true) }
    var checkNoDuplicateReward by remember { mutableStateOf(true) }

    val allChecked = checkFieldsCompleted && checkProofUploaded && checkMatchesRequirements && checkWithinDeadline && checkNoDuplicateReward

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NavyCard,
        title = {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Task Verification Review",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    SubmissionStatusBadge(status = submission.status)
                }
                Text(
                    text = "ID: ${submission.id} • Earner: ${submission.userFullName} (${submission.userId})",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Task Overview + Funded Budget Context
                item {
                    Text(submission.taskTitle, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text("Reward Amount: ${SecurityUtils.formatNaira(submission.rewardAmount)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = GreenAccent)
                    Text("Submitted Date: ${submission.submittedAt?.let { SecurityUtils.formatDate(it) } ?: "Pending"}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    referencedTask?.let { task ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(shape = RoundedCornerShape(8.dp), color = NavySecondary, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Mode: ${task.taskMode}${task.easyTaskType?.let { " ($it)" } ?: ""} • Sponsor: ${task.sponsorName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusBlue,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Funded Budget Remaining: ${SecurityUtils.formatNaira(task.rewardBudgetRemaining)} / ${SecurityUtils.formatNaira(task.rewardBudgetTotal)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (task.rewardBudgetTotal <= 0.0 || task.rewardBudgetRemaining >= submission.rewardAmount) GreenAccent else StatusRejected
                                )
                            }
                        }
                    }
                }

                // Submitted Answers
                item {
                    Text("Earner's Submitted Answers:", fontWeight = FontWeight.Bold, color = TextPrimary, style = MaterialTheme.typography.labelMedium)
                    Surface(shape = RoundedCornerShape(8.dp), color = DarkSurface, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = submission.textAnswer.ifBlank { "No text answers provided." },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Proof Attachment
                item {
                    Text("Uploaded Proof Attachment:", fontWeight = FontWeight.Bold, color = TextPrimary, style = MaterialTheme.typography.labelMedium)
                    Surface(shape = RoundedCornerShape(8.dp), color = DarkSurface, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.AttachFile, null, tint = GreenAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = submission.proofAttachment.ifBlank { "No attachment found." },
                                style = MaterialTheme.typography.bodySmall,
                                color = GreenAccent
                            )
                        }
                    }
                }

                // 7. TASK REQUIREMENT CHECKLIST
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = NavySecondary,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Verification Checklist (Mandatory for Approval)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = GreenAccent
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            ChecklistRow(
                                title = "Required fields completed",
                                checked = checkFieldsCompleted,
                                onCheckedChange = { checkFieldsCompleted = it }
                            )
                            ChecklistRow(
                                title = "Required proof uploaded",
                                checked = checkProofUploaded,
                                onCheckedChange = { checkProofUploaded = it }
                            )
                            ChecklistRow(
                                title = "Submission matches task requirements",
                                checked = checkMatchesRequirements,
                                onCheckedChange = { checkMatchesRequirements = it }
                            )
                            ChecklistRow(
                                title = "Submission is within deadline",
                                checked = checkWithinDeadline,
                                onCheckedChange = { checkWithinDeadline = it }
                            )
                            ChecklistRow(
                                title = "User has not already received reward for this task",
                                checked = checkNoDuplicateReward,
                                onCheckedChange = { checkNoDuplicateReward = it }
                            )
                        }
                    }
                }

                // Action buttons
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onApprove,
                            enabled = allChecked && submission.status != "Approved",
                            colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Approve", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = onReject,
                            enabled = submission.status != "Approved",
                            colors = ButtonDefaults.buttonColors(containerColor = StatusRejected, contentColor = TextPrimary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Close, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reject", fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = onRequestMoreInfo,
                        enabled = submission.status != "Approved",
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusMoreInfo),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.HelpOutline, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Request More Information", fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = TextSecondary)
            }
        }
    )
}

@Composable
fun ChecklistRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = GreenAccent,
                checkmarkColor = NavyPrimary,
                uncheckedColor = TextMuted
            ),
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            color = if (checked) TextPrimary else TextSecondary
        )
    }
}
