package com.example.ui.components

import android.content.Context
import android.widget.Toast
import java.io.File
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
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
import com.example.ui.theme.StatusRejected
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.AdminExportManager
import com.example.util.TaskModelValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Reusable modal dialog for Admin CSV exports.
 * Respects active filters, handles empty lists, logs audit entries, and provides FileProvider share + clipboard copy.
 */
@Composable
fun AdminExportDialog(
    title: String,
    reportType: String,
    recordCount: Int,
    filterDescription: String,
    csvContentProvider: () -> String,
    xlsxFileProvider: ((Context) -> File)? = null,
    filePrefix: String,
    viewModel: TaskFreeViewModel,
    adminUser: UserEntity?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var selectedFormat by remember { mutableStateOf(if (xlsxFileProvider != null) "XLSX" else "CSV") }
    var isExporting by remember { mutableStateOf(false) }
    var exportStatusMessage by remember { mutableStateOf<String?>(null) }
    var isSuccess by remember { mutableStateOf(false) }

    fun executeExport(asShare: Boolean) {
        if (recordCount <= 0) {
            Toast.makeText(context, "No records match current filters to export.", Toast.LENGTH_SHORT).show()
            return
        }
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            Toast.makeText(context, "Unauthorized: Active administrator permissions required.", Toast.LENGTH_LONG).show()
            return
        }

        isExporting = true
        exportStatusMessage = if (selectedFormat == "XLSX") "Generating OpenXML Excel Spreadsheet..." else "Compiling and formatting CSV..."

        scope.launch {
            try {
                if (selectedFormat == "XLSX" && xlsxFileProvider != null) {
                    val file = withContext(Dispatchers.IO) {
                        xlsxFileProvider(context)
                    }
                    withContext(Dispatchers.Main) {
                        AdminExportManager.shareExportedFile(context, file, "TASK FREE $reportType Export")
                    }
                } else {
                    val csv = withContext(Dispatchers.Default) {
                        csvContentProvider()
                    }

                    if (asShare) {
                        val file = withContext(Dispatchers.IO) {
                            AdminExportManager.exportToCsvFile(context, filePrefix, csv)
                        }
                        withContext(Dispatchers.Main) {
                            AdminExportManager.shareExportedFile(context, file, "TASK FREE $reportType Export")
                        }
                    } else {
                        withContext(Dispatchers.Main) {
                            clipboardManager.setText(AnnotatedString(csv))
                        }
                    }
                }

                // Record immutable audit entry
                val auditExportType = if (selectedFormat == "XLSX") "$reportType (Excel XLSX)" else "$reportType (CSV)"
                viewModel.recordAdminExportAudit(
                    exportType = auditExportType,
                    recordCount = recordCount,
                    filterDescription = "$filterDescription | Format: $selectedFormat",
                    onSuccess = {
                        isExporting = false
                        isSuccess = true
                        exportStatusMessage = if (selectedFormat == "XLSX") {
                            "Excel XLSX report exported and shared successfully."
                        } else if (asShare) {
                            "CSV report exported and shared successfully."
                        } else {
                            "CSV report copied to clipboard."
                        }
                    },
                    onError = { err ->
                        isExporting = false
                        isSuccess = true // File was still generated
                        exportStatusMessage = "Export complete (Note: $err)"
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Download, contentDescription = null, tint = GreenAccent)
                    Text(title, fontWeight = FontWeight.Bold, color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                }
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = NavySecondary
                ) {
                    Text(
                        text = "SECURE EXPORT",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = GreenAccent,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Format Selector (CSV vs Excel XLSX)
                if (xlsxFileProvider != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Format:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        FilterChip(
                            selected = selectedFormat == "XLSX",
                            onClick = { selectedFormat = "XLSX" },
                            label = { Text("Excel (.xlsx)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GreenAccent,
                                selectedLabelColor = NavyPrimary,
                                containerColor = DarkSurface,
                                labelColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("export_format_xlsx_chip")
                        )
                        FilterChip(
                            selected = selectedFormat == "CSV",
                            onClick = { selectedFormat = "CSV" },
                            label = { Text("CSV (.csv)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GreenAccent,
                                selectedLabelColor = NavyPrimary,
                                containerColor = DarkSurface,
                                labelColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("export_format_csv_chip")
                        )
                    }
                }

                // Summary Card
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DarkSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Dataset:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(reportType, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Matched Records:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                "$recordCount records",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (recordCount > 0) GreenAccent else StatusRejected
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Export Format:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = if (selectedFormat == "XLSX") "Microsoft Excel (.xlsx)" else "CSV (RFC 4180, UTF-8)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = GreenAccent
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Active Filters:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(filterDescription, style = MaterialTheme.typography.labelSmall, color = GreenAccent)
                        }
                    }
                }

                // Security & Privacy Notice
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = NavySecondary.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = GreenAccent, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Confidential Administrative Report: Sensitive credentials (passwords, PINs, tokens) are strictly excluded. Bank account numbers are masked.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                // Empty warning if applicable
                if (recordCount == 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = StatusRejected, modifier = Modifier.size(16.dp))
                        Text("No matching records found to export under current filters.", style = MaterialTheme.typography.bodySmall, color = StatusRejected)
                    }
                }

                // Status & Progress Feedback
                if (isExporting) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        CircularProgressIndicator(color = GreenAccent, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(exportStatusMessage ?: "Exporting data...", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                } else exportStatusMessage?.let { statusMsg ->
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
                            statusMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isSuccess) GreenAccent else StatusRejected
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (selectedFormat == "CSV") {
                    OutlinedButton(
                        onClick = { executeExport(asShare = false) },
                        enabled = recordCount > 0 && !isExporting,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GreenAccent)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy CSV", style = MaterialTheme.typography.labelSmall)
                    }
                }

                Button(
                    onClick = { executeExport(asShare = true) },
                    enabled = recordCount > 0 && !isExporting,
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                    modifier = Modifier.testTag(if (selectedFormat == "XLSX") "download_xlsx_button" else "download_csv_button")
                ) {
                    Icon(
                        imageVector = if (selectedFormat == "XLSX") Icons.Default.Download else Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (selectedFormat == "XLSX") "Download XLSX" else "Download / Share",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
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
