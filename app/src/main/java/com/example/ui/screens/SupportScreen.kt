package com.example.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.local.entity.SupportTicketEntity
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
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.SecurityUtils

@Composable
fun SupportScreen(
    viewModel: TaskFreeViewModel,
    onBack: () -> Unit
) {
    val tickets by viewModel.userTickets.collectAsState()
    val context = LocalContext.current

    var showCreateModal by remember { mutableStateOf(false) }
    var selectedTicketForThread by remember { mutableStateOf<SupportTicketEntity?>(null) }

    var subject by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Task Verification") }
    var description by remember { mutableStateOf("") }

    val categories = listOf("Task Verification", "Wallet & Payouts", "Referrals", "Account & Security", "General")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("Support Desk", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text("Direct communication with our verification officers", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }

            Button(
                onClick = { showCreateModal = true },
                colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
            ) {
                Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("New Ticket", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (tickets.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.SupportAgent, null, tint = TextMuted, modifier = Modifier.size(54.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("No support tickets open.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Need help with a task or withdrawal? Tap 'New Ticket' above.", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(tickets, key = { it.id }) { tck ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedTicketForThread = tck },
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
                                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.ChatBubbleOutline, null, tint = GreenAccent, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "#${tck.id} • ${tck.subject}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        maxLines = 1
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = when (tck.status) {
                                        "RESOLVED", "CLOSED" -> StatusSuccess.copy(alpha = 0.2f)
                                        "IN PROGRESS" -> StatusMoreInfo.copy(alpha = 0.2f)
                                        else -> StatusPending.copy(alpha = 0.2f)
                                    }
                                ) {
                                    Text(
                                        text = tck.status,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = when (tck.status) {
                                            "RESOLVED", "CLOSED" -> StatusSuccess
                                            "IN PROGRESS" -> StatusMoreInfo
                                            else -> StatusPending
                                        },
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(tck.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2)

                            if (!tck.adminResponse.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = DarkSurface,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("Admin Response (${tck.assignedTo ?: "Officer"}):", fontWeight = FontWeight.Bold, color = GreenAccent, style = MaterialTheme.typography.labelSmall)
                                        Text(tck.adminResponse, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Category: ${tck.category}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(SecurityUtils.formatDate(tck.createdAt), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                        }
                    }
                }
            }
        }
    }

    // New Ticket Modal
    if (showCreateModal) {
        AlertDialog(
            onDismissRequest = { showCreateModal = false },
            containerColor = NavyCard,
            title = { Text("Submit Support Ticket", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("Subject", color = TextSecondary) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )

                    Column {
                        Text("Category", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            categories.take(3).forEach { cat ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (category == cat) GreenAccent else DarkSurface,
                                    modifier = Modifier.clickable { category = cat }
                                ) {
                                    Text(
                                        text = cat,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (category == cat) DarkBackground else TextSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Describe your issue / question", color = TextSecondary) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.createSupportTicket(subject, category, description, onSuccess = {
                            showCreateModal = false
                            subject = ""
                            description = ""
                            Toast.makeText(context, "Support ticket opened successfully.", Toast.LENGTH_SHORT).show()
                        }, onError = { err ->
                            Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                        })
                    },
                    enabled = subject.isNotBlank() && description.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                ) {
                    Text("Submit Ticket", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateModal = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    // Ticket Conversation Thread Dialog
    selectedTicketForThread?.let { ticket ->
        var replyInput by remember { mutableStateOf("") }
        var isReplying by remember { mutableStateOf(false) }

        val messages = remember(ticket) {
            viewModel.repository.parseTicketMessages(
                ticket.messagesJson,
                ticket.description,
                ticket.createdAt,
                ticket.userName
            )
        }

        Dialog(onDismissRequest = { selectedTicketForThread = null }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(540.dp),
                shape = RoundedCornerShape(16.dp),
                color = NavyCard,
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "#${ticket.id}",
                                style = MaterialTheme.typography.labelSmall,
                                color = GreenAccent,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = ticket.subject,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1
                            )
                        }
                        IconButton(onClick = { selectedTicketForThread = null }) {
                            Icon(Icons.Default.Close, null, tint = TextSecondary)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Conversation Thread List
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .background(DarkBackground, RoundedCornerShape(8.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(messages) { msg ->
                            val isUser = msg.sender.equals("USER", ignoreCase = true)
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
                            ) {
                                Text(
                                    text = if (isUser) "You" else "Verification Officer (${msg.senderName})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isUser) GreenAccent else StatusBlue,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Surface(
                                    shape = RoundedCornerShape(
                                        topStart = 10.dp,
                                        topEnd = 10.dp,
                                        bottomStart = if (isUser) 10.dp else 2.dp,
                                        bottomEnd = if (isUser) 2.dp else 10.dp
                                    ),
                                    color = if (isUser) NavySecondary else DarkSurface,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, if (isUser) GreenAccent.copy(alpha = 0.3f) else DarkBorder)
                                ) {
                                    Text(
                                        text = msg.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = SecurityUtils.formatDate(msg.timestamp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Reply Input Box
                    if (ticket.status != "CLOSED") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = replyInput,
                                onValueChange = { replyInput = it },
                                placeholder = { Text("Type your response...", color = TextMuted, style = MaterialTheme.typography.bodySmall) },
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    focusedContainerColor = DarkSurface,
                                    unfocusedContainerColor = DarkSurface
                                ),
                                shape = RoundedCornerShape(10.dp),
                                maxLines = 3
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            IconButton(
                                onClick = {
                                    if (replyInput.isNotBlank()) {
                                        isReplying = true
                                        val text = replyInput
                                        replyInput = ""
                                        viewModel.replyToTicketAsUser(ticket.id, text, onSuccess = {
                                            isReplying = false
                                            Toast.makeText(context, "Reply sent!", Toast.LENGTH_SHORT).show()
                                            selectedTicketForThread = null
                                        }, onError = { err ->
                                            isReplying = false
                                            Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                        })
                                    }
                                },
                                enabled = replyInput.isNotBlank() && !isReplying,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(if (replyInput.isNotBlank()) GreenAccent else DarkBorder)
                            ) {
                                Icon(Icons.Default.Send, null, tint = NavyPrimary, modifier = Modifier.size(20.dp))
                            }
                        }
                    } else {
                        Text(
                            text = "This ticket has been resolved and closed.",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusSuccess,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                }
            }
        }
    }
}
