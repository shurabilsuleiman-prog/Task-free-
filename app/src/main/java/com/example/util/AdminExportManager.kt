package com.example.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.TaskSubmissionEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.WithdrawalEntity
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * E13: Professional Admin Data Export Manager
 *
 * Provides cryptographically safe, sanitised CSV generation for:
 * 1. Admin Audit Logs
 * 2. Financial Transactions
 * 3. Withdrawal Disbursements
 * 4. Task Submissions & Verifications
 * 5. User Reports
 *
 * Security Guarantees:
 * - Passwords, salts, PINs, and secret keys are STRICTLY OMITTED.
 * - Bank account numbers are masked via SecurityUtils.maskAccountNumber.
 * - CSV injection escaping on all text values.
 * - Respects active filter sets and timestamps.
 */
object AdminExportManager {

    fun sanitizeSpreadsheetCell(value: String): String {
        val trimmedStart = value.trimStart()
        val needsPrefix = value.startsWith("=") ||
            value.startsWith("+") ||
            value.startsWith("-") ||
            value.startsWith("@") ||
            value.startsWith("\t") ||
            value.startsWith("\r") ||
            trimmedStart.startsWith("=") ||
            trimmedStart.startsWith("+") ||
            trimmedStart.startsWith("-") ||
            trimmedStart.startsWith("@")
        return if (needsPrefix) "'$value" else value
    }

    fun columnIndexToName(colIdx: Int): String {
        var idx = colIdx
        val sb = StringBuilder()
        while (idx >= 0) {
            sb.append(('A'.code + (idx % 26)).toChar())
            idx = (idx / 26) - 1
        }
        return sb.reverse().toString()
    }

    private fun escapeCsv(value: Any?): String {
        if (value == null) return "\"\""
        val str = value.toString()
        // Neutralize formula injection (=, +, -, @, tab, CR) then escape CSV quotes
        val sanitized = sanitizeSpreadsheetCell(str)
        val escaped = sanitized.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    private fun currentDateTimeString(): String {
        return SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
    }

    // 1. Admin Audit Logs CSV
    fun generateAuditLogsCsv(
        adminUser: UserEntity,
        logs: List<AuditLogEntity>,
        filterDescription: String
    ): String {
        val sb = StringBuilder()
        sb.appendLine("\"TASK FREE - CONFIDENTIAL ADMINISTRATIVE AUDIT TRAIL\"")
        sb.appendLine("\"Exported By\",${escapeCsv("${adminUser.fullName} (${adminUser.id})")}")
        sb.appendLine("\"Admin Role\",${escapeCsv(adminUser.role)}")
        sb.appendLine("\"Generated At\",${escapeCsv(currentDateTimeString())}")
        sb.appendLine("\"Applied Filters\",${escapeCsv(filterDescription)}")
        sb.appendLine("\"Total Exported Records\",${escapeCsv(logs.size)}")
        sb.appendLine()

        // Column Headings
        sb.appendLine(
            listOf(
                "Audit ID",
                "Timestamp",
                "Formatted Date & Time",
                "Actor Name",
                "Actor User ID",
                "Earner User ID",
                "Action Type",
                "Action Result",
                "Reference / Txn ID",
                "Target Entity",
                "Target ID",
                "Amount (NGN)",
                "Previous Status",
                "New Status",
                "Compliance Reason",
                "Event Description"
            ).joinToString(",") { "\"$it\"" }
        )

        for (log in logs) {
            val actionResult = when {
                log.action.contains("FAIL", true) || log.newStatus?.equals("Failed", true) == true -> "Failed"
                log.action.contains("REJECT", true) || log.newStatus?.equals("Rejected", true) == true -> "Rejected"
                log.newStatus?.equals("Processing", true) == true || log.newStatus?.equals("Pending", true) == true -> "Processing"
                else -> "Success"
            }
            val amountStr = if (log.amount != null) SecurityUtils.formatNaira(log.amount) else "N/A"

            sb.appendLine(
                listOf(
                    escapeCsv(log.id),
                    escapeCsv(log.timestamp),
                    escapeCsv(SecurityUtils.formatDate(log.timestamp)),
                    escapeCsv(log.adminName),
                    escapeCsv(log.adminUserId),
                    escapeCsv(log.userId ?: "N/A"),
                    escapeCsv(log.action),
                    escapeCsv(actionResult),
                    escapeCsv(if (log.transactionReference.isNotBlank()) log.transactionReference else log.targetId),
                    escapeCsv(log.targetEntity),
                    escapeCsv(log.targetId),
                    escapeCsv(amountStr),
                    escapeCsv(log.previousStatus ?: "None"),
                    escapeCsv(log.newStatus ?: "Updated"),
                    escapeCsv(log.reason ?: "N/A"),
                    escapeCsv(log.details)
                ).joinToString(",")
            )
        }

        return sb.toString()
    }

    // 2. Transactions CSV
    fun generateTransactionsCsv(
        adminUser: UserEntity,
        transactions: List<TransactionEntity>,
        filterDescription: String
    ): String {
        val sb = StringBuilder()
        sb.appendLine("\"TASK FREE - GLOBAL TRANSACTION LEDGER REPORT\"")
        sb.appendLine("\"Exported By\",${escapeCsv("${adminUser.fullName} (${adminUser.id})")}")
        sb.appendLine("\"Admin Role\",${escapeCsv(adminUser.role)}")
        sb.appendLine("\"Generated At\",${escapeCsv(currentDateTimeString())}")
        sb.appendLine("\"Applied Filters\",${escapeCsv(filterDescription)}")
        sb.appendLine("\"Total Exported Records\",${escapeCsv(transactions.size)}")
        sb.appendLine()

        sb.appendLine(
            listOf(
                "Transaction ID",
                "Reference ID",
                "Earner User ID",
                "Date & Time",
                "Transaction Type",
                "Raw Amount (NGN)",
                "Formatted Amount",
                "Status",
                "Description"
            ).joinToString(",") { "\"$it\"" }
        )

        for (txn in transactions) {
            val formattedAmt = (if (txn.amount >= 0) "+" else "") + SecurityUtils.formatNaira(txn.amount)
            sb.appendLine(
                listOf(
                    escapeCsv(txn.id),
                    escapeCsv(txn.referenceId),
                    escapeCsv(txn.userId),
                    escapeCsv(SecurityUtils.formatDate(txn.createdAt)),
                    escapeCsv(txn.type),
                    escapeCsv(txn.amount),
                    escapeCsv(formattedAmt),
                    escapeCsv(txn.status),
                    escapeCsv(txn.description)
                ).joinToString(",")
            )
        }

        return sb.toString()
    }

    // 3. Withdrawals CSV
    fun generateWithdrawalsCsv(
        adminUser: UserEntity,
        withdrawals: List<WithdrawalEntity>,
        filterDescription: String
    ): String {
        val sb = StringBuilder()
        sb.appendLine("\"TASK FREE - WITHDRAWAL DISBURSEMENTS & PAYOUT REPORT\"")
        sb.appendLine("\"Exported By\",${escapeCsv("${adminUser.fullName} (${adminUser.id})")}")
        sb.appendLine("\"Admin Role\",${escapeCsv(adminUser.role)}")
        sb.appendLine("\"Generated At\",${escapeCsv(currentDateTimeString())}")
        sb.appendLine("\"Applied Filters\",${escapeCsv(filterDescription)}")
        sb.appendLine("\"Total Exported Records\",${escapeCsv(withdrawals.size)}")
        sb.appendLine()

        sb.appendLine(
            listOf(
                "Withdrawal ID",
                "Earner User ID",
                "Earner Name",
                "Bank Name",
                "Bank Code",
                "Masked Account Number",
                "Account Holder Name",
                "Gross Amount (NGN)",
                "Fee (NGN)",
                "Net Payout (NGN)",
                "Formatted Payout",
                "Status",
                "Payment Reference",
                "Rejection Reason",
                "Created Date & Time",
                "Updated Date & Time"
            ).joinToString(",") { "\"$it\"" }
        )

        for (w in withdrawals) {
            val maskedAccount = SecurityUtils.maskAccountNumber(w.accountNumber)
            val formattedNet = SecurityUtils.formatNaira(w.netAmount)
            sb.appendLine(
                listOf(
                    escapeCsv(w.id),
                    escapeCsv(w.userId),
                    escapeCsv(w.userName),
                    escapeCsv(w.bankName),
                    escapeCsv(w.bankCode),
                    escapeCsv(maskedAccount),
                    escapeCsv(w.accountName),
                    escapeCsv(w.amount),
                    escapeCsv(w.fee),
                    escapeCsv(w.netAmount),
                    escapeCsv(formattedNet),
                    escapeCsv(w.status),
                    escapeCsv(w.paymentReference ?: "Pending Settlement"),
                    escapeCsv(w.rejectionReason ?: "N/A"),
                    escapeCsv(SecurityUtils.formatDate(w.requestedAt)),
                    escapeCsv(w.processedAt?.let { SecurityUtils.formatDate(it) } ?: "Pending")
                ).joinToString(",")
            )
        }

        return sb.toString()
    }

    // 4. Task Submissions CSV
    fun generateSubmissionsCsv(
        adminUser: UserEntity,
        submissions: List<TaskSubmissionEntity>,
        filterDescription: String
    ): String {
        val sb = StringBuilder()
        sb.appendLine("\"TASK FREE - TASK SUBMISSIONS & VERIFICATION REPORT\"")
        sb.appendLine("\"Exported By\",${escapeCsv("${adminUser.fullName} (${adminUser.id})")}")
        sb.appendLine("\"Admin Role\",${escapeCsv(adminUser.role)}")
        sb.appendLine("\"Generated At\",${escapeCsv(currentDateTimeString())}")
        sb.appendLine("\"Applied Filters\",${escapeCsv(filterDescription)}")
        sb.appendLine("\"Total Exported Records\",${escapeCsv(submissions.size)}")
        sb.appendLine()

        sb.appendLine(
            listOf(
                "Submission ID",
                "Task ID",
                "Task Title",
                "Earner User ID",
                "Earner Name",
                "Earner Email",
                "Reward (NGN)",
                "Formatted Reward",
                "Status",
                "Submitted Date & Time",
                "Reviewed Date & Time",
                "Reviewer Admin ID",
                "Completion Duration (Seconds)",
                "Answer / Proof Summary",
                "Rejection Reason"
            ).joinToString(",") { "\"$it\"" }
        )

        for (sub in submissions) {
            val formattedReward = SecurityUtils.formatNaira(sub.rewardAmount)
            val submittedTime = sub.submittedAt?.let { SecurityUtils.formatDate(it) } ?: "Draft / In Progress"
            val reviewedTime = if (sub.reviewedAt != null && sub.reviewedAt > 0) SecurityUtils.formatDate(sub.reviewedAt) else "Pending Review"

            sb.appendLine(
                listOf(
                    escapeCsv(sub.id),
                    escapeCsv(sub.taskId),
                    escapeCsv(sub.taskTitle),
                    escapeCsv(sub.userId),
                    escapeCsv(sub.userFullName),
                    escapeCsv(sub.userEmail),
                    escapeCsv(sub.rewardAmount),
                    escapeCsv(formattedReward),
                    escapeCsv(sub.status),
                    escapeCsv(submittedTime),
                    escapeCsv(reviewedTime),
                    escapeCsv(sub.reviewedByAdminId ?: "Unassigned"),
                    escapeCsv(sub.completionDurationSeconds),
                    escapeCsv(sub.textAnswer.take(150)),
                    escapeCsv(sub.rejectionReason ?: "N/A")
                ).joinToString(",")
            )
        }

        return sb.toString()
    }

    // 5. User Reports CSV
    fun generateUsersCsv(
        adminUser: UserEntity,
        users: List<UserEntity>,
        filterDescription: String
    ): String {
        val sb = StringBuilder()
        sb.appendLine("\"TASK FREE - REGISTERED USERS & ACCOUNTS DIRECTORY\"")
        sb.appendLine("\"Exported By\",${escapeCsv("${adminUser.fullName} (${adminUser.id})")}")
        sb.appendLine("\"Admin Role\",${escapeCsv(adminUser.role)}")
        sb.appendLine("\"Generated At\",${escapeCsv(currentDateTimeString())}")
        sb.appendLine("\"Applied Filters\",${escapeCsv(filterDescription)}")
        sb.appendLine("\"Total Exported Records\",${escapeCsv(users.size)}")
        sb.appendLine()

        sb.appendLine(
            listOf(
                "User ID",
                "Full Name",
                "Email",
                "Phone",
                "System Role",
                "Account Status",
                "Referral Code",
                "Referred By Code",
                "Verified Earner",
                "Created Date & Time"
            ).joinToString(",") { "\"$it\"" }
        )

        for (u in users) {
            sb.appendLine(
                listOf(
                    escapeCsv(u.id),
                    escapeCsv(u.fullName),
                    escapeCsv(u.email),
                    escapeCsv(u.phone),
                    escapeCsv(u.role),
                    escapeCsv(u.status),
                    escapeCsv(u.referralCode),
                    escapeCsv(u.referredBy ?: "None"),
                    escapeCsv(if (u.kycVerified) "YES" else "NO"),
                    escapeCsv(SecurityUtils.formatDate(u.createdAt))
                ).joinToString(",")
            )
        }

        return sb.toString()
    }

    private fun escapeXml(str: String): String {
        return str.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }

    // Native OpenXML Microsoft Excel (.xlsx) Export for Audit Logs
    fun exportAuditLogsToXlsxFile(
        context: Context,
        adminUser: UserEntity,
        logs: List<AuditLogEntity>,
        filterDescription: String
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        return exportAuditLogsToXlsxFile(exportDir, adminUser, logs, filterDescription)
    }

    fun exportAuditLogsToXlsxFile(
        outputDir: File,
        adminUser: UserEntity,
        logs: List<AuditLogEntity>,
        filterDescription: String
    ): File {
        outputDir.mkdirs()
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val file = File(outputDir, "TaskFree_AuditLogs_$timeStamp.xlsx")

        val sheetDataXml = buildString {
            append("<sheetData>")
            var rowIndex = 1

            fun addRow(values: List<String>, isHeader: Boolean = false) {
                append("<row r=\"$rowIndex\">")
                for ((colIdx, value) in values.withIndex()) {
                    val colLetter = columnIndexToName(colIdx)
                    val cellRef = "$colLetter$rowIndex"
                    val sanitized = sanitizeSpreadsheetCell(value)
                    val styleAttr = if (isHeader) " s=\"1\"" else ""
                    append("<c r=\"$cellRef\" t=\"inlineStr\"$styleAttr><is><t>${escapeXml(sanitized)}</t></is></c>")
                }
                append("</row>")
                rowIndex++
            }

            // Title block
            addRow(listOf("TASK FREE - CONFIDENTIAL ADMINISTRATIVE AUDIT TRAIL"), isHeader = true)
            addRow(listOf("Exported By:", "${adminUser.fullName} (${adminUser.id})"))
            addRow(listOf("Admin Role:", adminUser.role))
            addRow(listOf("Generated At:", currentDateTimeString()))
            addRow(listOf("Applied Filters:", filterDescription))
            addRow(listOf("Total Records:", logs.size.toString()))
            addRow(listOf(""))

            // Summary KPIs
            val successfulCount = logs.count { !it.action.contains("FAIL", true) && !it.action.contains("REJECT", true) && it.newStatus?.contains("Failed", true) != true }
            val rejectedCount = logs.count { it.action.contains("REJECT", true) || it.newStatus?.contains("Rejected", true) == true }
            val walletAdjustmentsCount = logs.count { it.action == "WALLET_ADJUSTMENT" }
            addRow(listOf("AUDIT TRAIL SUMMARY"), isHeader = true)
            addRow(listOf("Total Audit Events:", logs.size.toString()))
            addRow(listOf("Successful Operations:", successfulCount.toString()))
            addRow(listOf("Rejected / Failed Operations:", rejectedCount.toString()))
            addRow(listOf("Wallet Balance Adjustments:", walletAdjustmentsCount.toString()))
            addRow(listOf(""))

            // Table headers
            addRow(
                listOf(
                    "Audit ID",
                    "Timestamp",
                    "Formatted Date & Time",
                    "Actor Name",
                    "Actor Admin ID",
                    "Earner User ID",
                    "Action Type",
                    "Action Result",
                    "Reference ID",
                    "Target Entity",
                    "Target ID",
                    "Amount (NGN)",
                    "Previous Status",
                    "New Status",
                    "Compliance Reason",
                    "Details"
                ),
                isHeader = true
            )

            // Table rows
            for (log in logs) {
                val actionResult = when {
                    log.action.contains("FAIL", true) || log.newStatus?.equals("Failed", true) == true -> "Failed"
                    log.action.contains("REJECT", true) || log.newStatus?.equals("Rejected", true) == true -> "Rejected"
                    log.newStatus?.equals("Processing", true) == true || log.newStatus?.equals("Pending", true) == true -> "Processing"
                    else -> "Success"
                }
                val amountStr = if (log.amount != null) SecurityUtils.formatNaira(log.amount) else "N/A"

                addRow(
                    listOf(
                        log.id,
                        log.timestamp.toString(),
                        SecurityUtils.formatDate(log.timestamp),
                        log.adminName,
                        log.adminUserId,
                        log.userId ?: "N/A",
                        log.action,
                        actionResult,
                        if (log.transactionReference.isNotBlank()) log.transactionReference else log.targetId,
                        log.targetEntity,
                        log.targetId,
                        amountStr,
                        log.previousStatus ?: "None",
                        log.newStatus ?: "Updated",
                        log.reason ?: "N/A",
                        log.details
                    )
                )
            }

            append("</sheetData>")
        }

        writeXlsxPackage(file, "Audit Logs", sheetDataXml)
        return file
    }

    // Native OpenXML Microsoft Excel (.xlsx) Export for Users
    fun exportUsersToXlsxFile(
        context: Context,
        adminUser: UserEntity,
        users: List<UserEntity>,
        filterDescription: String
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        return exportUsersToXlsxFile(exportDir, adminUser, users, filterDescription)
    }

    fun exportUsersToXlsxFile(
        outputDir: File,
        adminUser: UserEntity,
        users: List<UserEntity>,
        filterDescription: String
    ): File {
        outputDir.mkdirs()
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val file = File(outputDir, "TaskFree_Users_$timeStamp.xlsx")

        val sheetDataXml = buildString {
            append("<sheetData>")
            var rowIndex = 1

            fun addRow(values: List<String>, isHeader: Boolean = false) {
                append("<row r=\"$rowIndex\">")
                for ((colIdx, value) in values.withIndex()) {
                    val colLetter = columnIndexToName(colIdx)
                    val cellRef = "$colLetter$rowIndex"
                    val sanitized = sanitizeSpreadsheetCell(value)
                    val styleAttr = if (isHeader) " s=\"1\"" else ""
                    append("<c r=\"$cellRef\" t=\"inlineStr\"$styleAttr><is><t>${escapeXml(sanitized)}</t></is></c>")
                }
                append("</row>")
                rowIndex++
            }

            addRow(listOf("TASK FREE - REGISTERED USERS DIRECTORY"), isHeader = true)
            addRow(listOf("Exported By:", "${adminUser.fullName} (${adminUser.id})"))
            addRow(listOf("Admin Role:", adminUser.role))
            addRow(listOf("Generated At:", currentDateTimeString()))
            addRow(listOf("Applied Filters:", filterDescription))
            addRow(listOf("Total Records:", users.size.toString()))
            addRow(listOf(""))

            addRow(
                listOf(
                    "User ID",
                    "Full Name",
                    "Email",
                    "Phone",
                    "System Role",
                    "Account Status",
                    "Referral Code",
                    "Referred By Code",
                    "Verified Earner",
                    "Created Date & Time"
                ),
                isHeader = true
            )

            for (u in users) {
                addRow(
                    listOf(
                        u.id,
                        u.fullName,
                        u.email,
                        u.phone,
                        u.role,
                        u.status,
                        u.referralCode,
                        u.referredBy ?: "None",
                        if (u.kycVerified) "YES" else "NO",
                        SecurityUtils.formatDate(u.createdAt)
                    )
                )
            }

            append("</sheetData>")
        }

        writeXlsxPackage(file, "Registered Users", sheetDataXml)
        return file
    }

    // Native OpenXML Microsoft Excel (.xlsx) Export for Withdrawals
    fun exportWithdrawalsToXlsxFile(
        context: Context,
        adminUser: UserEntity,
        withdrawals: List<WithdrawalEntity>,
        filterDescription: String
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        return exportWithdrawalsToXlsxFile(exportDir, adminUser, withdrawals, filterDescription)
    }

    fun exportWithdrawalsToXlsxFile(
        outputDir: File,
        adminUser: UserEntity,
        withdrawals: List<WithdrawalEntity>,
        filterDescription: String
    ): File {
        outputDir.mkdirs()
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val file = File(outputDir, "TaskFree_Withdrawals_$timeStamp.xlsx")

        val sheetDataXml = buildString {
            append("<sheetData>")
            var rowIndex = 1

            fun addRow(values: List<String>, isHeader: Boolean = false) {
                append("<row r=\"$rowIndex\">")
                for ((colIdx, value) in values.withIndex()) {
                    val colLetter = columnIndexToName(colIdx)
                    val cellRef = "$colLetter$rowIndex"
                    val sanitized = sanitizeSpreadsheetCell(value)
                    val styleAttr = if (isHeader) " s=\"1\"" else ""
                    append("<c r=\"$cellRef\" t=\"inlineStr\"$styleAttr><is><t>${escapeXml(sanitized)}</t></is></c>")
                }
                append("</row>")
                rowIndex++
            }

            addRow(listOf("TASK FREE - WITHDRAWAL DISBURSEMENTS & PAYOUT REPORT"), isHeader = true)
            addRow(listOf("Exported By:", "${adminUser.fullName} (${adminUser.id})"))
            addRow(listOf("Admin Role:", adminUser.role))
            addRow(listOf("Generated At:", currentDateTimeString()))
            addRow(listOf("Applied Filters:", filterDescription))
            addRow(listOf("Total Records:", withdrawals.size.toString()))
            addRow(listOf(""))

            addRow(
                listOf(
                    "Withdrawal ID",
                    "Earner User ID",
                    "Earner Name",
                    "Bank Name",
                    "Bank Code",
                    "Masked Account Number",
                    "Account Holder Name",
                    "Gross Amount (NGN)",
                    "Fee (NGN)",
                    "Net Payout (NGN)",
                    "Status",
                    "Payment Reference",
                    "Rejection Reason",
                    "Requested Date & Time",
                    "Processed Date & Time"
                ),
                isHeader = true
            )

            for (w in withdrawals) {
                addRow(
                    listOf(
                        w.id,
                        w.userId,
                        w.userName,
                        w.bankName,
                        w.bankCode,
                        SecurityUtils.maskAccountNumber(w.accountNumber),
                        w.accountName,
                        w.amount.toString(),
                        w.fee.toString(),
                        w.netAmount.toString(),
                        w.status,
                        w.paymentReference ?: "Pending Settlement",
                        w.rejectionReason ?: "N/A",
                        SecurityUtils.formatDate(w.requestedAt),
                        w.processedAt?.let { SecurityUtils.formatDate(it) } ?: "Pending"
                    )
                )
            }

            append("</sheetData>")
        }

        writeXlsxPackage(file, "Withdrawals", sheetDataXml)
        return file
    }

    // Native OpenXML Microsoft Excel (.xlsx) Export for Task Submissions
    fun exportSubmissionsToXlsxFile(
        context: Context,
        adminUser: UserEntity,
        submissions: List<TaskSubmissionEntity>,
        filterDescription: String
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        return exportSubmissionsToXlsxFile(exportDir, adminUser, submissions, filterDescription)
    }

    fun exportSubmissionsToXlsxFile(
        outputDir: File,
        adminUser: UserEntity,
        submissions: List<TaskSubmissionEntity>,
        filterDescription: String
    ): File {
        outputDir.mkdirs()
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val file = File(outputDir, "TaskFree_Submissions_$timeStamp.xlsx")

        val sheetDataXml = buildString {
            append("<sheetData>")
            var rowIndex = 1

            fun addRow(values: List<String>, isHeader: Boolean = false) {
                append("<row r=\"$rowIndex\">")
                for ((colIdx, value) in values.withIndex()) {
                    val colLetter = columnIndexToName(colIdx)
                    val cellRef = "$colLetter$rowIndex"
                    val sanitized = sanitizeSpreadsheetCell(value)
                    val styleAttr = if (isHeader) " s=\"1\"" else ""
                    append("<c r=\"$cellRef\" t=\"inlineStr\"$styleAttr><is><t>${escapeXml(sanitized)}</t></is></c>")
                }
                append("</row>")
                rowIndex++
            }

            addRow(listOf("TASK FREE - TASK SUBMISSIONS & VERIFICATION REPORT"), isHeader = true)
            addRow(listOf("Exported By:", "${adminUser.fullName} (${adminUser.id})"))
            addRow(listOf("Admin Role:", adminUser.role))
            addRow(listOf("Generated At:", currentDateTimeString()))
            addRow(listOf("Applied Filters:", filterDescription))
            addRow(listOf("Total Records:", submissions.size.toString()))
            addRow(listOf(""))

            addRow(
                listOf(
                    "Submission ID",
                    "Task ID",
                    "Task Title",
                    "Earner User ID",
                    "Earner Name",
                    "Earner Email",
                    "Reward (NGN)",
                    "Formatted Reward",
                    "Status",
                    "Submitted Date & Time",
                    "Reviewed Date & Time",
                    "Reviewer Admin ID",
                    "Completion Duration (Seconds)",
                    "Answer / Proof Summary",
                    "Rejection Reason"
                ),
                isHeader = true
            )

            for (sub in submissions) {
                val formattedReward = SecurityUtils.formatNaira(sub.rewardAmount)
                val submittedTime = sub.submittedAt?.let { SecurityUtils.formatDate(it) } ?: "Draft / In Progress"
                val reviewedTime = if (sub.reviewedAt != null && sub.reviewedAt > 0) SecurityUtils.formatDate(sub.reviewedAt) else "Pending Review"
                addRow(
                    listOf(
                        sub.id,
                        sub.taskId,
                        sub.taskTitle,
                        sub.userId,
                        sub.userFullName,
                        sub.userEmail,
                        sub.rewardAmount.toString(),
                        formattedReward,
                        sub.status,
                        submittedTime,
                        reviewedTime,
                        sub.reviewedByAdminId ?: "Unassigned",
                        sub.completionDurationSeconds.toString(),
                        sub.textAnswer.take(150),
                        sub.rejectionReason ?: "N/A"
                    )
                )
            }

            append("</sheetData>")
        }

        writeXlsxPackage(file, "Submissions", sheetDataXml)
        return file
    }

    private fun writeXlsxPackage(file: File, sheetName: String, sheetDataXml: String) {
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
    <sheet name="${escapeXml(sheetName)}" sheetId="1" r:id="rId1"/>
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
    }

    // File writing & sharing
    fun exportToCsvFile(
        context: Context,
        prefix: String,
        csvContent: String
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val file = File(exportDir, "TaskFree_${prefix}_$timeStamp.csv")
        file.writeText(csvContent, Charsets.UTF_8)
        return file
    }

    fun shareExportedFile(
        context: Context,
        file: File,
        title: String = "Export TASK FREE Data",
        mimeType: String = if (file.name.endsWith(".xlsx")) "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" else "text/csv"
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
            putExtra(Intent.EXTRA_TEXT, "Attached is the official TASK FREE data report.")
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
