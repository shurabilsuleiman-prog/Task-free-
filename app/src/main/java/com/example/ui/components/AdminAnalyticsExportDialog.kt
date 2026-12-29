package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.UserEntity
import com.example.data.repository.AdminAnalyticsData
import com.example.ui.TaskFreeViewModel
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySecondary
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusRejected
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.AdminAnalyticsExportManager
import com.example.util.SecurityUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * TASK FREE E13: Professional Admin Analytics Export Dialog.
 *
 * Provides:
 * - Dual format download: Native Excel XLSX and RFC-4180 CSV
 * - Executive metrics preview
 * - Formula injection neutralization notice
 * - Role-based authorization guard
 * - Immutable backend audit trail logging
 */
@Composable
fun AdminAnalyticsExportDialog(
    data: AdminAnalyticsData,
    viewModel: TaskFreeViewModel,
    adminUser: UserEntity?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var selectedFormat by remember { mutableStateOf("XLSX") } // "XLSX" or "CSV"
    var isExporting by remember { mutableStateOf(false) }
    var exportStatusMessage by remember { mutableStateOf<String?>(null) }
    var isSuccess by remember { mutableStateOf(false) }

    val activeAdmin = adminUser

    fun executeExport(asShare: Boolean, format: String) {
        if (activeAdmin == null || !com.example.util.TaskModelValidator.isAuthorizedAdmin(activeAdmin)) {
            Toast.makeText(context, "Unauthorized: Authenticated administrator session required.", Toast.LENGTH_LONG).show()
            return
        }

        isExporting = true
        exportStatusMessage = if (format == "XLSX") "Building OpenXML Excel Report..." else "Generating Sanitized CSV..."

        scope.launch {
            try {
                if (format == "XLSX") {
                    val file = withContext(Dispatchers.IO) {
                        AdminAnalyticsExportManager.exportToXlsxFile(
                            context = context,
                            adminUser = activeAdmin,
                            data = data
                        )
                    }
                    withContext(Dispatchers.Main) {
                        AdminAnalyticsExportManager.shareExportedFile(
                            context = context,
                            file = file,
                            mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                            title = "TASK FREE - Admin Analytics Report (${data.filterName})"
                        )
                    }
                } else {
                    if (asShare) {
                        val file = withContext(Dispatchers.IO) {
                            AdminAnalyticsExportManager.exportToCsvFile(
                                context = context,
                                adminUser = activeAdmin,
                                data = data
                            )
                        }
                        withContext(Dispatchers.Main) {
                            AdminAnalyticsExportManager.shareExportedFile(
                                context = context,
                                file = file,
                                mimeType = "text/csv",
                                title = "TASK FREE - Admin Analytics Report (${data.filterName})"
                            )
                        }
                    } else {
                        val csv = withContext(Dispatchers.Default) {
                            AdminAnalyticsExportManager.generateCsvContent(
                                adminUser = activeAdmin,
                                data = data
                            )
                        }
                        withContext(Dispatchers.Main) {
                            clipboardManager.setText(AnnotatedString(csv))
                        }
                    }
                }

                // Record immutable audit entry
                viewModel.recordAdminExportAudit(
                    exportType = if (format == "XLSX") "ANALYTICS_EXCEL_XLSX" else "ANALYTICS_CSV",
                    recordCount = data.totalUsers + data.totalTasks,
                    filterDescription = "Analytics Report Window: ${data.filterName}",
                    onSuccess = {
                        isExporting = false
                        isSuccess = true
                        exportStatusMessage = when {
                            format == "XLSX" -> "Excel XLSX analytics report exported successfully."
                            asShare -> "CSV analytics report exported successfully."
                            else -> "Sanitized CSV copied to clipboard."
                        }
                    },
                    onError = { err ->
                        isExporting = false
                        isSuccess = true
                        exportStatusMessage = "Report generated (Audit note: $err)"
                    }
                )
            } catch (e: Exception) {
                isExporting = false
                isSuccess = false
                exportStatusMessage = "Export failed: ${e.message}"
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NavyCard,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Analytics, contentDescription = null, tint = GreenAccent)
                    Text(
                        "Analytics Report Export",
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = NavySecondary
                ) {
                    Text(
                        text = "E13 REPORT",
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
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Format Selector
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DarkSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Select Document Format",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = selectedFormat == "XLSX",
                                onClick = { selectedFormat = "XLSX" },
                                modifier = Modifier.testTag("analytics_format_xlsx_chip"),
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.TableChart,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = if (selectedFormat == "XLSX") NavyPrimary else GreenAccent
                                    )
                                },
                                label = { Text("Excel (.xlsx)", fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GreenAccent,
                                    selectedLabelColor = NavyPrimary,
                                    containerColor = NavySecondary,
                                    labelColor = TextPrimary
                                )
                            )
                            FilterChip(
                                selected = selectedFormat == "CSV",
                                onClick = { selectedFormat = "CSV" },
                                modifier = Modifier.testTag("analytics_format_csv_chip"),
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Description,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = if (selectedFormat == "CSV") NavyPrimary else TextSecondary
                                    )
                                },
                                label = { Text("CSV (.csv)", fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GreenAccent,
                                    selectedLabelColor = NavyPrimary,
                                    containerColor = NavySecondary,
                                    labelColor = TextPrimary
                                )
                            )
                        }
                    }
                }

                // Executive Preview Box
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DarkSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "REPORT PREVIEW (${data.filterName.uppercase()})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = GreenAccent
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Registered Users:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text("${data.totalUsers} (${data.activeUsers} Active)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Available Tasks:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text("${data.totalTasks} (${data.completedTasks} Completed)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Verified Submissions:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text("${data.approvedSubmissions} Approved • ${data.pendingSubmissions} Pending", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = StatusSuccess)
                        }

                        HorizontalDivider(color = DarkBorder, modifier = Modifier.padding(vertical = 2.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Approved Rewards Distributed:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(SecurityUtils.formatNaira(data.approvedTaskRewardsSum), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = GreenAccent)
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Settled Payouts:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(SecurityUtils.formatNaira(data.successfulPayoutsSum), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = StatusRejected)
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Platform Revenue (Fee Collected):", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(SecurityUtils.formatNaira(data.platformNetRevenue), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = GreenAccent)
                        }
                    }
                }

                // Security & Privacy Note
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = DarkSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = GreenAccent, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Confidential Report: Spreadsheet formula injection protection active. Sensitive user credentials excluded.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                // Status message
                if (isExporting) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        CircularProgressIndicator(color = GreenAccent, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(exportStatusMessage ?: "Generating report...", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                } else if (exportStatusMessage != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Icon(
                            if (isSuccess) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = null,
                            tint = if (isSuccess) GreenAccent else StatusRejected,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = exportStatusMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isSuccess) GreenAccent else StatusRejected
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (selectedFormat == "XLSX") {
                    Button(
                        onClick = { executeExport(asShare = true, format = "XLSX") },
                        enabled = !isExporting,
                        colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                        modifier = Modifier.testTag("download_analytics_xlsx_button")
                    ) {
                        Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Download XLSX", fontWeight = FontWeight.Bold)
                    }
                } else {
                    OutlinedButton(
                        onClick = { executeExport(asShare = false, format = "CSV") },
                        enabled = !isExporting,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GreenAccent),
                        modifier = Modifier.testTag("copy_analytics_csv_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy CSV")
                    }

                    Button(
                        onClick = { executeExport(asShare = true, format = "CSV") },
                        enabled = !isExporting,
                        colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                        modifier = Modifier.testTag("download_analytics_csv_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Download CSV", fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = TextSecondary)
            }
        }
    )
}
