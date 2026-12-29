package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.WalletEntity
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySecondary
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusRejected
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.SecurityUtils
import com.example.util.TransactionExportManager

@Composable
fun TransactionReceiptDialog(
    transaction: TransactionEntity,
    user: UserEntity?,
    wallet: WalletEntity?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isPositive = transaction.amount >= 0.0
    val absAmount = kotlin.math.abs(transaction.amount)
    val sign = if (isPositive) "+" else "-"

    val isCompleted = transaction.status.equals("Completed", ignoreCase = true) ||
        transaction.status.equals("SUCCESS", ignoreCase = true) ||
        transaction.status.equals("Approved", ignoreCase = true)
    val isPending = transaction.status.equals("Pending", ignoreCase = true) ||
        transaction.status.equals("Under Review", ignoreCase = true) ||
        transaction.status.equals("Processing", ignoreCase = true)

    val badgeText = when {
        isCompleted -> "COMPLETED"
        isPending -> "PENDING"
        else -> "FAILED / REJECTED"
    }

    val badgeColor = when {
        isCompleted -> GreenAccent
        isPending -> StatusPending
        else -> StatusRejected
    }

    fun copyRef() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("Reference ID", transaction.referenceId)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, "Reference copied to clipboard", Toast.LENGTH_SHORT).show()
    }

    fun downloadReceiptPdf() {
        try {
            val file = TransactionExportManager.exportSingleTransactionReceiptPdf(
                context = context,
                user = user,
                wallet = wallet,
                transaction = transaction
            )
            Toast.makeText(context, "Receipt PDF generated successfully!", Toast.LENGTH_SHORT).show()
            TransactionExportManager.shareExportedFile(
                context = context,
                file = file,
                mimeType = "application/pdf",
                title = "TASK FREE Receipt - ${transaction.referenceId}"
            )
        } catch (e: Exception) {
            Toast.makeText(context, "Failed to generate receipt: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Transaction Receipt",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = TextMuted)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Hero Amount Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NavyCard, RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$sign${SecurityUtils.formatNaira(absAmount)}",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isPositive) GreenAccent else StatusRejected
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = badgeColor.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = badgeColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // Metadata Rows
                DetailRow(label = "Description", value = transaction.description)
                DetailRow(label = "Category", value = transaction.type)
                DetailRow(label = "Timestamp", value = SecurityUtils.formatDate(transaction.createdAt))

                // Copyable Reference Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkSurface, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Reference ID", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text(
                            text = transaction.referenceId,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                    IconButton(
                        onClick = { copyRef() },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy Reference",
                            tint = GreenAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Download PDF Receipt Button
                Button(
                    onClick = { downloadReceiptPdf() },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Download PDF Receipt", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                // Audit Seal Info
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NavySecondary, RoundedCornerShape(8.dp))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = GreenAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Verified entry in SQLite Room double-entry ledger",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = TextMuted, fontWeight = FontWeight.Medium)
            }
        },
        containerColor = NavyCard
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier
                .weight(1f, fill = false)
                .padding(start = 12.dp)
        )
    }
}
