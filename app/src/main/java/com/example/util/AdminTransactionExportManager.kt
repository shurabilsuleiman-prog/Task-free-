package com.example.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.UserEntity
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * TASK FREE E12: Professional Transaction Export System
 *
 * Implements:
 * 1. Excel XLSX Export (Native OpenXML generator without third-party bloat)
 * 2. CSV Export
 * 3. Previous Balance & New Balance ledger tracking
 * 4. Executive Summary metrics (Approved, Pending, Rejected, Credits, Debits, Net Volume)
 * 5. Sanitization & Formula Injection prevention
 * 6. Multi-dimensional filtering (Date range, User ID, Txn ID, Type, Status, Amount bounds)
 */
object AdminTransactionExportManager {

    data class TransactionExportRecord(
        val id: String,
        val userId: String,
        val userName: String,
        val type: String,
        val amount: Double,
        val previousBalance: Double,
        val newBalance: Double,
        val status: String,
        val createdAt: Long,
        val referenceId: String,
        val description: String
    )

    data class TransactionExportSummary(
        val totalCount: Int,
        val approvedCount: Int,
        val pendingCount: Int,
        val rejectedCount: Int,
        val totalCredits: Double,
        val totalDebits: Double,
        val netTotal: Double
    )

    data class TransactionFilterCriteria(
        val query: String = "",
        val userId: String = "",
        val transactionId: String = "",
        val type: String = "ALL",
        val status: String = "ALL",
        val startDate: Long? = null,
        val endDate: Long? = null,
        val minAmount: Double? = null,
        val maxAmount: Double? = null
    )

    private fun escapeCsv(value: Any?): String {
        if (value == null) return "\"\""
        val sanitized = AdminExportManager.sanitizeSpreadsheetCell(value.toString())
        val escaped = sanitized.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    private fun escapeXml(value: String): String {
        return value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }

    private fun currentDateTimeString(): String {
        return SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
    }

    /**
     * Parses user date string input (yyyy-MM-dd or dd/MM/yyyy) to start or end of day epoch milliseconds.
     */
    fun parseDateInput(dateStr: String, isEndOfDay: Boolean): Long? {
        if (dateStr.isBlank()) return null
        val formats = listOf("yyyy-MM-dd", "dd/MM/yyyy", "MM/dd/yyyy", "yyyy/MM/dd")
        for (fmt in formats) {
            try {
                val sdf = SimpleDateFormat(fmt, Locale.getDefault()).apply { isLenient = false }
                val parsed = sdf.parse(dateStr.trim()) ?: continue
                val cal = java.util.Calendar.getInstance().apply { time = parsed }
                if (isEndOfDay) {
                    cal.set(java.util.Calendar.HOUR_OF_DAY, 23)
                    cal.set(java.util.Calendar.MINUTE, 59)
                    cal.set(java.util.Calendar.SECOND, 59)
                    cal.set(java.util.Calendar.MILLISECOND, 999)
                } else {
                    cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
                    cal.set(java.util.Calendar.MINUTE, 0)
                    cal.set(java.util.Calendar.SECOND, 0)
                    cal.set(java.util.Calendar.MILLISECOND, 0)
                }
                return cal.timeInMillis
            } catch (_: Exception) {}
        }
        return null
    }

    /**
     * Reconstructs running balances per earner account and returns enriched records.
     */
    fun enrichTransactionsWithLedgerBalances(
        allTransactions: List<TransactionEntity>,
        userMap: Map<String, String>
    ): List<TransactionExportRecord> {
        val enrichedList = mutableListOf<TransactionExportRecord>()

        // Group by user and process chronologically to track balance changes accurately
        val groupedByUser = allTransactions.groupBy { it.userId }

        for ((userId, userTxns) in groupedByUser) {
            val userName = userMap[userId] ?: "Earner $userId"
            val sortedTxns = userTxns.sortedBy { it.createdAt }

            var runningBalance = 0.0
            for (t in sortedTxns) {
                val prev = runningBalance
                val isCompleted = t.status.equals("Completed", true) || t.status.equals("Approved", true) || t.status.equals("SUCCESS", true)
                val next = if (isCompleted) runningBalance + t.amount else runningBalance

                if (isCompleted) {
                    runningBalance = next
                }

                enrichedList.add(
                    TransactionExportRecord(
                        id = t.id,
                        userId = t.userId,
                        userName = userName,
                        type = t.type,
                        amount = t.amount,
                        previousBalance = prev,
                        newBalance = next,
                        status = t.status,
                        createdAt = t.createdAt,
                        referenceId = t.referenceId,
                        description = t.description
                    )
                )
            }
        }

        // Return sorted descending (most recent first)
        return enrichedList.sortedByDescending { it.createdAt }
    }

    /**
     * Applies advanced filters across all criteria.
     */
    fun filterRecords(
        records: List<TransactionExportRecord>,
        criteria: TransactionFilterCriteria
    ): List<TransactionExportRecord> {
        return records.filter { r ->
            // 1. General search query (reference, ID, description, user)
            val matchesQuery = criteria.query.isBlank() ||
                r.id.contains(criteria.query, ignoreCase = true) ||
                r.referenceId.contains(criteria.query, ignoreCase = true) ||
                r.userId.contains(criteria.query, ignoreCase = true) ||
                r.userName.contains(criteria.query, ignoreCase = true) ||
                r.description.contains(criteria.query, ignoreCase = true)

            // 2. Specific User ID filter
            val matchesUser = criteria.userId.isBlank() || r.userId.contains(criteria.userId, ignoreCase = true)

            // 3. Specific Transaction ID filter
            val matchesTxnId = criteria.transactionId.isBlank() ||
                r.id.contains(criteria.transactionId, ignoreCase = true) ||
                r.referenceId.contains(criteria.transactionId, ignoreCase = true)

            // 4. Type filter
            val matchesType = when (criteria.type) {
                "ALL" -> true
                "REWARDS" -> r.type.contains("reward", ignoreCase = true)
                "WITHDRAWALS" -> r.type.contains("withdrawal", ignoreCase = true)
                "REFERRALS" -> r.type.contains("referral", ignoreCase = true)
                "ADJUSTMENTS" -> r.type.contains("adjustment", ignoreCase = true)
                "REFUNDS" -> r.type.contains("refund", ignoreCase = true)
                else -> r.type.equals(criteria.type, ignoreCase = true)
            }

            // 5. Status filter
            val matchesStatus = when (criteria.status) {
                "ALL" -> true
                "COMPLETED", "APPROVED" -> r.status.equals("Completed", ignoreCase = true) || r.status.equals("Approved", ignoreCase = true)
                "PENDING" -> r.status.equals("Pending", ignoreCase = true) || r.status.equals("Under Review", ignoreCase = true) || r.status.equals("Processing", ignoreCase = true)
                "FAILED", "REJECTED" -> r.status.equals("Failed", ignoreCase = true) || r.status.equals("Rejected", ignoreCase = true)
                else -> r.status.equals(criteria.status, ignoreCase = true)
            }

            // 6. Date Range filter
            val matchesStartDate = criteria.startDate == null || r.createdAt >= criteria.startDate
            val matchesEndDate = criteria.endDate == null || r.createdAt <= criteria.endDate

            // 7. Amount range
            val absAmount = Math.abs(r.amount)
            val matchesMinAmount = criteria.minAmount == null || absAmount >= criteria.minAmount
            val matchesMaxAmount = criteria.maxAmount == null || absAmount <= criteria.maxAmount

            matchesQuery && matchesUser && matchesTxnId && matchesType && matchesStatus &&
                matchesStartDate && matchesEndDate && matchesMinAmount && matchesMaxAmount
        }
    }

    /**
     * Calculates executive summary metrics from filtered records.
     */
    fun calculateSummary(records: List<TransactionExportRecord>): TransactionExportSummary {
        val totalCount = records.size
        val approved = records.filter { it.status.equals("Completed", true) || it.status.equals("Approved", true) }
        val pending = records.filter { it.status.equals("Pending", true) || it.status.equals("Under Review", true) || it.status.equals("Processing", true) }
        val rejected = records.filter { it.status.equals("Failed", true) || it.status.equals("Rejected", true) }

        val totalCredits = approved.filter { it.amount > 0 }.sumOf { it.amount }
        val totalDebits = approved.filter { it.amount < 0 }.sumOf { Math.abs(it.amount) }
        val netTotal = totalCredits - totalDebits

        return TransactionExportSummary(
            totalCount = totalCount,
            approvedCount = approved.size,
            pendingCount = pending.size,
            rejectedCount = rejected.size,
            totalCredits = totalCredits,
            totalDebits = totalDebits,
            netTotal = netTotal
        )
    }

    /**
     * Generates CSV report with executive summary and complete transaction columns.
     */
    fun generateCsvContent(
        adminUser: UserEntity,
        records: List<TransactionExportRecord>,
        filterDescription: String
    ): String {
        val summary = calculateSummary(records)
        val sb = StringBuilder()

        // 1. Executive Summary Header Block
        sb.appendLine("\"TASK FREE - OFFICIAL TRANSACTION AUDIT & FINANCIAL STATEMENT\"")
        sb.appendLine("\"Generated By\",${escapeCsv("${adminUser.fullName} (${adminUser.id})")}")
        sb.appendLine("\"Admin Role\",${escapeCsv(adminUser.role)}")
        sb.appendLine("\"Generated At\",${escapeCsv(currentDateTimeString())}")
        sb.appendLine("\"Applied Filters\",${escapeCsv(filterDescription)}")
        sb.appendLine()
        sb.appendLine("\"EXECUTIVE FINANCIAL SUMMARY\"")
        sb.appendLine("\"Total Records Count\",${summary.totalCount}")
        sb.appendLine("\"Total Approved / Completed\",${summary.approvedCount}")
        sb.appendLine("\"Total Pending / Processing\",${summary.pendingCount}")
        sb.appendLine("\"Total Failed / Rejected\",${summary.rejectedCount}")
        sb.appendLine("\"Total Credits Inflow\",${escapeCsv(SecurityUtils.formatNaira(summary.totalCredits))}")
        sb.appendLine("\"Total Debits Outflow\",${escapeCsv(SecurityUtils.formatNaira(summary.totalDebits))}")
        sb.appendLine("\"Net Volume\",${escapeCsv(SecurityUtils.formatNaira(summary.netTotal))}")
        sb.appendLine()

        // 2. Data Table Column Headers
        sb.appendLine(
            listOf(
                "Transaction ID",
                "Reference Number",
                "User ID",
                "User Name",
                "Transaction Type",
                "Amount (NGN)",
                "Formatted Amount",
                "Previous Balance (NGN)",
                "New Balance (NGN)",
                "Transaction Status",
                "Date & Time",
                "Description"
            ).joinToString(",") { "\"$it\"" }
        )

        // 3. Rows
        for (r in records) {
            val formattedAmt = (if (r.amount >= 0) "+" else "") + SecurityUtils.formatNaira(r.amount)
            val dateStr = SecurityUtils.formatDate(r.createdAt)

            sb.appendLine(
                listOf(
                    escapeCsv(r.id),
                    escapeCsv(r.referenceId),
                    escapeCsv(r.userId),
                    escapeCsv(r.userName),
                    escapeCsv(r.type),
                    escapeCsv(r.amount),
                    escapeCsv(formattedAmt),
                    escapeCsv(SecurityUtils.formatNaira(r.previousBalance)),
                    escapeCsv(SecurityUtils.formatNaira(r.newBalance)),
                    escapeCsv(r.status),
                    escapeCsv(dateStr),
                    escapeCsv(r.description)
                ).joinToString(",")
            )
        }

        return sb.toString()
    }

    /**
     * Generates native OpenXML Microsoft Excel (.xlsx) file.
     */
    fun exportToXlsxFile(
        context: Context,
        adminUser: UserEntity,
        records: List<TransactionExportRecord>,
        filterDescription: String
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        return exportToXlsxFile(exportDir, adminUser, records, filterDescription)
    }

    /**
     * Generates native OpenXML Microsoft Excel (.xlsx) file into specified output directory.
     */
    fun exportToXlsxFile(
        outputDir: File,
        adminUser: UserEntity,
        records: List<TransactionExportRecord>,
        filterDescription: String
    ): File {
        outputDir.mkdirs()
        val summary = calculateSummary(records)
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val file = File(outputDir, "TaskFree_Transactions_$timeStamp.xlsx")

        val sheetDataXml = buildString {
            append("<sheetData>")

            var rowIndex = 1

            fun addRow(values: List<String>, isHeader: Boolean = false) {
                append("<row r=\"$rowIndex\">")
                for ((colIdx, value) in values.withIndex()) {
                    val colLetter = AdminExportManager.columnIndexToName(colIdx)
                    val cellRef = "$colLetter$rowIndex"
                    val sanitized = AdminExportManager.sanitizeSpreadsheetCell(value)
                    val styleAttr = if (isHeader) " s=\"1\"" else ""
                    append("<c r=\"$cellRef\" t=\"inlineStr\"$styleAttr><is><t>${escapeXml(sanitized)}</t></is></c>")
                }
                append("</row>")
                rowIndex++
            }

            // Title block
            addRow(listOf("TASK FREE - OFFICIAL TRANSACTION AUDIT REPORT"), isHeader = true)
            addRow(listOf("Generated By:", "${adminUser.fullName} (${adminUser.id})"))
            addRow(listOf("Admin Role:", adminUser.role))
            addRow(listOf("Generated At:", currentDateTimeString()))
            addRow(listOf("Applied Filters:", filterDescription))
            addRow(listOf(""))

            // Summary block
            addRow(listOf("EXECUTIVE SUMMARY"), isHeader = true)
            addRow(listOf("Total Transactions:", summary.totalCount.toString()))
            addRow(listOf("Total Approved / Completed:", summary.approvedCount.toString()))
            addRow(listOf("Total Pending / Processing:", summary.pendingCount.toString()))
            addRow(listOf("Total Failed / Rejected:", summary.rejectedCount.toString()))
            addRow(listOf("Total Inflow (Credits):", SecurityUtils.formatNaira(summary.totalCredits)))
            addRow(listOf("Total Outflow (Debits):", SecurityUtils.formatNaira(summary.totalDebits)))
            addRow(listOf("Net Ledger Volume:", SecurityUtils.formatNaira(summary.netTotal)))
            addRow(listOf(""))

            // Table headers
            addRow(
                listOf(
                    "Transaction ID",
                    "Reference Number",
                    "User ID",
                    "User Name",
                    "Transaction Type",
                    "Amount (NGN)",
                    "Previous Balance",
                    "New Balance",
                    "Status",
                    "Date & Time",
                    "Description"
                ),
                isHeader = true
            )

            // Table rows
            for (r in records) {
                addRow(
                    listOf(
                        r.id,
                        r.referenceId,
                        r.userId,
                        r.userName,
                        r.type,
                        (if (r.amount >= 0) "+" else "") + SecurityUtils.formatNaira(r.amount),
                        SecurityUtils.formatNaira(r.previousBalance),
                        SecurityUtils.formatNaira(r.newBalance),
                        r.status,
                        SecurityUtils.formatDate(r.createdAt),
                        r.description
                    )
                )
            }

            append("</sheetData>")
        }

        val contentTypesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

        val rootRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

        val workbookXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Transactions Ledger" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""

        val workbookRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

        val stylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><name val="Calibri"/><sz val="11"/></font>
    <font><b/><name val="Calibri"/><sz val="11"/></font>
  </fonts>
  <fills count="2">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
  </fills>
  <borders count="1">
    <border><left/><right/><top/><bottom/><diagonal/></border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="2">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>
  </cellXfs>
</styleSheet>"""

        val worksheet1Xml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
$sheetDataXml
</worksheet>"""

        FileOutputStream(file).use { fos ->
            ZipOutputStream(fos).use { zos ->
                fun writeZipEntry(path: String, content: String) {
                    zos.putNextEntry(ZipEntry(path))
                    zos.write(content.toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }

                writeZipEntry("[Content_Types].xml", contentTypesXml)
                writeZipEntry("_rels/.rels", rootRelsXml)
                writeZipEntry("xl/workbook.xml", workbookXml)
                writeZipEntry("xl/_rels/workbook.xml.rels", workbookRelsXml)
                writeZipEntry("xl/styles.xml", stylesXml)
                writeZipEntry("xl/worksheets/sheet1.xml", worksheet1Xml)
            }
        }

        return file
    }

    /**
     * Writes CSV file to cache directory.
     */
    fun exportToCsvFile(
        context: Context,
        adminUser: UserEntity,
        records: List<TransactionExportRecord>,
        filterDescription: String
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        return exportToCsvFile(exportDir, adminUser, records, filterDescription)
    }

    /**
     * Writes CSV file to specified output directory.
     */
    fun exportToCsvFile(
        outputDir: File,
        adminUser: UserEntity,
        records: List<TransactionExportRecord>,
        filterDescription: String
    ): File {
        outputDir.mkdirs()
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val file = File(outputDir, "TaskFree_Transactions_$timeStamp.csv")

        val csv = generateCsvContent(adminUser, records, filterDescription)
        file.writeText(csv, Charsets.UTF_8)
        return file
    }

    /**
     * Launches standard Android share sheet for exported file.
     */
    fun shareExportedFile(
        context: Context,
        file: File,
        mimeType: String,
        title: String = "Export TASK FREE Transactions"
    ) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, "Attached is the official TASK FREE Transaction Export report.")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }.onFailure {
            android.widget.Toast.makeText(context, "No app available to share this report.", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
}
