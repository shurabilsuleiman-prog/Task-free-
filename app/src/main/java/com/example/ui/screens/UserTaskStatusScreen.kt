package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.TaskSubmissionEntity
import com.example.ui.TaskFreeViewModel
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
import com.example.util.SecurityUtils

@Composable
fun UserTaskStatusScreen(
    viewModel: TaskFreeViewModel,
    onBack: () -> Unit
) {
    val submissions by viewModel.filteredUserSubmissions.collectAsState()
    val filter by viewModel.myTasksFilter.collectAsState()

    var selectedSubForDetail by remember { mutableStateOf<TaskSubmissionEntity?>(null) }
    var subForMoreInfoModal by remember { mutableStateOf<TaskSubmissionEntity?>(null) }
    var successToast by remember { mutableStateOf<String?>(null) }
    var errorToast by remember { mutableStateOf<String?>(null) }

    val filterOptions = listOf("All", "Under Review", "More Information Required", "Approved", "Rejected")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = TextPrimary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "My Tasks & Submissions",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "Track your verification status and reward credits",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Status Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filterOptions.forEach { option ->
                val isSelected = filter == option
                FilterChip(
                    selected = isSelected,
                    onClick = { viewModel.setMyTasksFilter(option) },
                    label = {
                        Text(
                            text = option,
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

        Spacer(modifier = Modifier.height(14.dp))

        // Submissions List
        if (submissions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.AssignmentTurnedIn,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No submissions in this status category.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(submissions) { sub ->
                    UserSubmissionCard(
                        submission = sub,
                        onClick = { selectedSubForDetail = sub },
                        onProvideMoreInfo = { subForMoreInfoModal = sub }
                    )
                }
            }
        }
    }

    // Detail Modal Dialog: My Tasks -> Task Details -> Submission Status
    selectedSubForDetail?.let { sub ->
        SubmissionDetailStatusDialog(
            submission = sub,
            onDismiss = { selectedSubForDetail = null },
            onProvideMoreInfo = {
                selectedSubForDetail = null
                subForMoreInfoModal = sub
            }
        )
    }

    // Resubmit / More Information Dialog
    subForMoreInfoModal?.let { sub ->
        ResubmitMoreInfoDialog(
            submission = sub,
            onDismiss = { subForMoreInfoModal = null },
            onSubmit = { addAnswer, addProof ->
                viewModel.resubmitMoreInfo(
                    submissionId = sub.id,
                    additionalAnswer = addAnswer,
                    additionalProof = addProof,
                    onSuccess = { updated ->
                        subForMoreInfoModal = null
                        successToast = "Additional information submitted successfully! Status is now Under Review."
                    },
                    onError = { err ->
                        errorToast = err
                    }
                )
            }
        )
    }

    // Success / Error Alerts
    successToast?.let { msg ->
        AlertDialog(
            onDismissRequest = { successToast = null },
            containerColor = NavyCard,
            icon = { Icon(Icons.Default.CheckCircle, null, tint = GreenAccent) },
            title = { Text("Success", color = TextPrimary) },
            text = { Text(msg, color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = { successToast = null },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                ) {
                    Text("OK")
                }
            }
        )
    }

    errorToast?.let { msg ->
        AlertDialog(
            onDismissRequest = { errorToast = null },
            containerColor = NavyCard,
            icon = { Icon(Icons.Default.Error, null, tint = StatusRejected) },
            title = { Text("Error", color = StatusRejected) },
            text = { Text(msg, color = TextPrimary) },
            confirmButton = {
                Button(
                    onClick = { errorToast = null },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                ) {
                    Text("OK")
                }
            }
        )
    }
}

@Composable
fun UserSubmissionCard(
    submission: TaskSubmissionEntity,
    onClick: () -> Unit,
    onProvideMoreInfo: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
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
                    text = "ID: ${submission.id}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                SubmissionStatusBadge(status = submission.status)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = submission.taskTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(6.dp))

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

                Text(
                    text = submission.submittedAt?.let { SecurityUtils.formatDateShort(it) } ?: "Pending",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            // If Rejected, highlight reason directly
            if (submission.status == "Rejected" && !submission.rejectionReason.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = StatusRejected.copy(alpha = 0.15f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = StatusRejected,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Reason: ${submission.rejectionReason}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusRejected,
                            maxLines = 2
                        )
                    }
                }
            }

            // If More Information Required, show action button
            if (submission.status == "More Information Required") {
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onProvideMoreInfo,
                    colors = ButtonDefaults.buttonColors(containerColor = StatusMoreInfo, contentColor = NavyPrimary),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Provide Requested Information", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun SubmissionStatusBadge(status: String) {
    val (bgColor, textColor, icon) = when (status) {
        "Approved" -> Triple(StatusSuccess.copy(alpha = 0.2f), StatusSuccess, Icons.Default.CheckCircle)
        "Rejected" -> Triple(StatusRejected.copy(alpha = 0.2f), StatusRejected, Icons.Default.Error)
        "More Information Required" -> Triple(StatusMoreInfo.copy(alpha = 0.2f), StatusMoreInfo, Icons.Default.Warning)
        else -> Triple(StatusPending.copy(alpha = 0.2f), StatusPending, Icons.Default.HourglassTop)
    }

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bgColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = status,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        }
    }
}

@Composable
fun SubmissionDetailStatusDialog(
    submission: TaskSubmissionEntity,
    onDismiss: () -> Unit,
    onProvideMoreInfo: () -> Unit
) {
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
                        text = "Submission Status",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    SubmissionStatusBadge(status = submission.status)
                }
                Text(
                    text = "ID: ${submission.id}",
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
                item {
                    Text(
                        text = submission.taskTitle,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Reward: ${SecurityUtils.formatNaira(submission.rewardAmount)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = GreenAccent
                    )
                }

                // Status specifics per prompt requirement
                when (submission.status) {
                    "Approved" -> {
                        item {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = StatusSuccess.copy(alpha = 0.15f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.CheckCircle, null, tint = StatusSuccess, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Reward Credited to Wallet", fontWeight = FontWeight.Bold, color = StatusSuccess)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Transaction Ref: TXN-RWD-${submission.id}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Approved Date: ${submission.reviewedAt?.let { SecurityUtils.formatDate(it) } ?: "Verified"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                    "Rejected" -> {
                        item {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = StatusRejected.copy(alpha = 0.15f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Error, null, tint = StatusRejected, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Rejection Reason", fontWeight = FontWeight.Bold, color = StatusRejected)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = submission.rejectionReason ?: "Submission did not satisfy task verification requirements.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Rejected on: ${submission.reviewedAt?.let { SecurityUtils.formatDate(it) } ?: "Recent"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                            }
                        }
                    }
                    "More Information Required" -> {
                        item {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = StatusMoreInfo.copy(alpha = 0.15f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Warning, null, tint = StatusMoreInfo, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Admin Request", fontWeight = FontWeight.Bold, color = StatusMoreInfo)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = submission.notes.ifBlank { "Please provide clearer proof or additional completion details." },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        item {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = StatusPending.copy(alpha = 0.15f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.HourglassTop, null, tint = StatusPending, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Your submission is currently in the verification queue. Wallet credit will occur upon admin approval.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StatusPending
                                    )
                                }
                            }
                        }
                    }
                }

                // Submitted Details
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Submitted Answers:", fontWeight = FontWeight.Bold, color = TextPrimary, style = MaterialTheme.typography.labelMedium)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = DarkSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = submission.textAnswer,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                item {
                    Text("Proof Attachment:", fontWeight = FontWeight.Bold, color = TextPrimary, style = MaterialTheme.typography.labelMedium)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = DarkSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.AttachFile, null, tint = GreenAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = submission.proofAttachment,
                                style = MaterialTheme.typography.bodySmall,
                                color = GreenAccent
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (submission.status == "More Information Required") {
                Button(
                    onClick = onProvideMoreInfo,
                    colors = ButtonDefaults.buttonColors(containerColor = StatusMoreInfo, contentColor = NavyPrimary)
                ) {
                    Text("Provide Information", fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                ) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            if (submission.status == "More Information Required") {
                TextButton(onClick = onDismiss) {
                    Text("Later", color = TextSecondary)
                }
            }
        }
    )
}

@Composable
fun ResubmitMoreInfoDialog(
    submission: TaskSubmissionEntity,
    onDismiss: () -> Unit,
    onSubmit: (additionalAnswer: String, additionalProof: String) -> Unit
) {
    var additionalAnswer by remember { mutableStateOf("") }
    var additionalProof by remember { mutableStateOf("updated_proof.png") }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val fileName = uri.lastPathSegment?.substringAfterLast('/')?.take(24)
                ?: "${System.currentTimeMillis() % 10000}"
            additionalProof = "device_photo_${fileName}.jpg"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NavyCard,
        title = {
            Text(
                text = "Provide Additional Information",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        },
        text = {
            Column {
                Text(
                    text = "Admin Instructions:",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = StatusMoreInfo
                )
                Text(
                    text = submission.notes.ifBlank { "Please update your submission with the requested clarifications." },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = additionalAnswer,
                    onValueChange = { additionalAnswer = it },
                    label = { Text("Clarifications & Answer Details", color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = DarkSurface,
                        unfocusedContainerColor = DarkSurface,
                        focusedBorderColor = GreenAccent,
                        unfocusedBorderColor = DarkBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NavySecondary,
                    border = BorderStroke(1.dp, GreenAccent.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddPhotoAlternate,
                            contentDescription = "Select Proof Image",
                            tint = GreenAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Select Proof Image from Gallery / Files",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = GreenAccent
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = additionalProof,
                    onValueChange = { additionalProof = it },
                    label = { Text("Updated Proof Attachment", color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = DarkSurface,
                        unfocusedContainerColor = DarkSurface,
                        focusedBorderColor = GreenAccent,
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
                    if (additionalAnswer.isNotBlank() || additionalProof.isNotBlank()) {
                        onSubmit(additionalAnswer, additionalProof)
                    }
                },
                enabled = additionalAnswer.isNotBlank() || additionalProof.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
            ) {
                Text("Submit for Review", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
