package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.example.util.AdminTransactionExportManager
import com.example.util.AdminTransactionExportManager.TransactionExportRecord
import com.example.util.SecurityUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * TASK FREE E12: Professional Transaction Export Dialog.
 *
 * Supports:
 * - Native OpenXML Microsoft Excel (.xlsx) download and sharing
 * - Universal RFC-4180 CSV download and clipboard copy
 * - Executive Financial Summary breakdown
 * - Formula injection sanitization
 * - Role-based administrator authorization
 * - Immutable admin audit logging
 */
@Composable
fun AdminTransactionExportDialog(
    records: List<TransactionExportRecord>,
    filterDescription: String,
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

    val summary = remember(records) {
        AdminTransactionExportManager.calculateSummary(records)
    }

    val activeAdmin = adminUser

    fun executeExport(asShare: Boolean, format: String) {
        if (records.isEmpty()) {
            Toast.makeText(context, "No matching transactions to export.", Toast.LENGTH_SHORT).show()
            return
        }
        if (activeAdmin == null || !com.example.util.TaskModelValidator.isAuthorizedAdmin(activeAdmin)) {
            Toast.makeText(context, "Security Denial: Authenticated administrator session required.", Toast.LENGTH_LONG).show()
            return
        }

        isExporting = true
        exportStatusMessage = if (format == "XLSX") "Generating OpenXML Excel Spreadsheet..." else "Compiling Sanitized CSV Ledger..."

        scope.launch {
            try {
                if (format == "XLSX") {
                    val file = withContext(Dispatchers.IO) {
                        AdminTransactionExportManager.exportToXlsxFile(
                            context = context,
                            adminUser = activeAdmin,
                            records = records,
                            filterDescription = filterDescription
                        )
                    }
                    withContext(Dispatchers.Main) {
                        AdminTransactionExportManager.shareExportedFile(
                            context = context,
                            file = file,
                            mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                            title = "TASK FREE - Excel Transaction Ledger"
                        )
                    }
                } else {
                    if (asShare) {
                        val file = withContext(Dispatchers.IO) {
                            AdminTransactionExportManager.exportToCsvFile(
                                context = context,
                                adminUser = activeAdmin,
                                records = records,
                                filterDescription = filterDescription
                            )
                        }
                        withContext(Dispatchers.Main) {
                            AdminTransactionExportManager.shareExportedFile(
                                context = context,
                                file = file,
                                mimeType = "text/csv",
                                title = "TASK FREE - CSV Transaction Ledger"
                            )
                        }
                    } else {
                        val csv = withContext(Dispatchers.Default) {
                            AdminTransactionExportManager.generateCsvContent(
                                adminUser = activeAdmin,
                                records = records,
                                filterDescription = filterDescription
                            )
                        }
                        withContext(Dispatchers.Main) {
                            clipboardManager.setText(AnnotatedString(csv))
                        }
                    }
                }

                // Log immutable audit entry on the backend repository
                viewModel.recordAdminExportAudit(
                    exportType = if (format == "XLSX") "TRANSACTIONS_EXCEL_XLSX" else "TRANSACTIONS_CSV",
                    recordCount = records.size,
                    filterDescription = filterDescription,
                    onSuccess = {
                        isExporting = false
                        isSuccess = true
                        exportStatusMessage = when {
                            format == "XLSX" -> "Excel XLSX report generated and dispatched."
                            asShare -> "CSV report generated and dispatched."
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
                    Icon(Icons.Default.Download, contentDescription = null, tint = GreenAccent)
                    Text(
                        "Transaction Ledger Export",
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
                        text = "E12 AUDIT",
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
                // Format Selector (Excel XLSX vs CSV)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DarkSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Select Export Format",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = selectedFormat == "XLSX",
                                onClick = { selectedFormat = "XLSX" },
                                modifier = Modifier.testTag("format_xlsx_chip"),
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
                                modifier = Modifier.testTag("format_csv_chip"),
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

                // Executive Financial Summary Card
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
                            text = "EXECUTIVE SUMMARY PREVIEW",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = GreenAccent
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Matched Records:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text("${summary.totalCount}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Approved / Completed:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text("${summary.approvedCount}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = StatusSuccess)
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Pending / Processing:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text("${summary.pendingCount}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = StatusPending)
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Failed / Rejected:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text("${summary.rejectedCount}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = StatusRejected)
                        }

                        androidx.compose.material3.HorizontalDivider(color = DarkBorder, modifier = Modifier.padding(vertical = 2.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Credits Inflow:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(SecurityUtils.formatNaira(summary.totalCredits), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = GreenAccent)
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Debits Outflow:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(SecurityUtils.formatNaira(summary.totalDebits), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = StatusRejected)
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Net Ledger Volume:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                SecurityUtils.formatNaira(summary.netTotal),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (summary.netTotal >= 0) GreenAccent else StatusRejected
                            )
                        }
                    }
                }

                // Active Filters Information
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NavySecondary.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Active Criteria:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = TextSecondary)
                        Text(filterDescription, style = MaterialTheme.typography.labelSmall, color = GreenAccent)
                    }
                }

                // Security Notice & Formula Injection protection notice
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
                            text = "Security Hardened: Data sanitized against spreadsheet formula injection (=, +, -, @). Passwords, tokens & private credentials excluded. Running balances calculated from immutable ledger.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                // Empty records warning
                if (records.isEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = StatusRejected, modifier = Modifier.size(16.dp))
                        Text("No transactions match the selected criteria.", style = MaterialTheme.typography.bodySmall, color = StatusRejected)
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
                        Text(exportStatusMessage ?: "Exporting data...", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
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
                        enabled = !isExporting && records.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                        modifier = Modifier.testTag("download_xlsx_button")
                    ) {
                        Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Download XLSX", fontWeight = FontWeight.Bold)
                    }
                } else {
                    OutlinedButton(
                        onClick = { executeExport(asShare = false, format = "CSV") },
                        enabled = !isExporting && records.isNotEmpty(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GreenAccent),
                        modifier = Modifier.testTag("copy_csv_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy CSV")
                    }

                    Button(
                        onClick = { executeExport(asShare = true, format = "CSV") },
                        enabled = !isExporting && records.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                        modifier = Modifier.testTag("download_csv_button")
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
