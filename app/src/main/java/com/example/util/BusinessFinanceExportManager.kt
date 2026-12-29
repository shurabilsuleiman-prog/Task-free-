package com.example.util

import android.content.Context
import com.example.data.local.entity.AdvertiserEntity
import com.example.data.local.entity.BusinessLedgerEntity
import com.example.data.local.entity.CampaignEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.WithdrawalEntity
import com.example.data.repository.BusinessAccountingSummary
import com.example.data.repository.BusinessReportType
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Generates CSV (RFC-4180) and native OpenXML Excel (.xlsx) financial reports
 * for Campaign Expenses, Advertiser Payments, Admin Investment Records,
 * Platform Revenue Reports, and the 10-Category Business P&L Statement.
 *
 * Every cell undergoes AdminExportManager.sanitizeSpreadsheetCell() to block formula injection.
 */
object BusinessFinanceExportManager {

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

    private fun currentDateTime(): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

    fun generateReportCsv(
        reportType: BusinessReportType,
        adminUser: UserEntity,
        summary: BusinessAccountingSummary,
        advertisers: List<AdvertiserEntity>,
        campaigns: List<CampaignEntity>,
        ledgerEntries: List<BusinessLedgerEntity>,
        withdrawals: List<WithdrawalEntity>
    ): String {
        if (adminUser.role != "admin" && adminUser.role != "superadmin") {
            throw SecurityException("Unauthorized: Administrator credentials required for financial exports.")
        }

        val sb = StringBuilder()
        sb.appendLine("\"TASK FREE - ${reportType.title.uppercase()}\"")
        sb.appendLine("\"Exported By\",${escapeCsv("${adminUser.fullName} (${adminUser.id})")}")
        sb.appendLine("\"Admin Role\",${escapeCsv(adminUser.role)}")
        sb.appendLine("\"Generated At\",${escapeCsv(currentDateTime())}")
        sb.appendLine()

        when (reportType) {
            BusinessReportType.CAMPAIGN_EXPENSES -> {
                sb.appendLine(
                    listOf(
                        "Campaign ID",
                        "Campaign Title",
                        "Advertiser ID",
                        "Advertiser Name",
                        "Type",
                        "Linked Task ID",
                        "Allocated Reward Pool (NGN)",
                        "Reward Pool Spent (NGN)",
                        "Reward Pool Remaining (NGN)",
                        "Completed Slots",
                        "Target Slots",
                        "Status",
                        "Funding Verified"
                    ).joinToString(",") { "\"$it\"" }
                )
                for (c in campaigns) {
                    sb.appendLine(
                        listOf(
                            escapeCsv(c.id),
                            escapeCsv(c.title),
                            escapeCsv(c.advertiserId),
                            escapeCsv(c.advertiserName),
                            escapeCsv(c.campaignType),
                            escapeCsv(c.linkedTaskId ?: "Unlinked"),
                            escapeCsv(c.rewardPoolAllocated),
                            escapeCsv(c.rewardPoolSpent),
                            escapeCsv(c.rewardPoolRemaining),
                            escapeCsv(c.completedSlots),
                            escapeCsv(c.targetSlots),
                            escapeCsv(c.status),
                            escapeCsv(if (c.fundingVerified) "VERIFIED" else "PENDING")
                        ).joinToString(",")
                    )
                }
            }

            BusinessReportType.ADVERTISER_PAYMENTS -> {
                sb.appendLine(
                    listOf(
                        "Advertiser ID",
                        "Business Name",
                        "Contact Name",
                        "Contact Email",
                        "Contact Phone",
                        "CAC / Reg No",
                        "Verification Status",
                        "Available Escrow Balance (NGN)",
                        "Total Deposited (NGN)",
                        "Total Allocated to Campaigns (NGN)",
                        "Created At"
                    ).joinToString(",") { "\"$it\"" }
                )
                for (a in advertisers) {
                    sb.appendLine(
                        listOf(
                            escapeCsv(a.id),
                            escapeCsv(a.businessName),
                            escapeCsv(a.contactName),
                            escapeCsv(a.contactEmail),
                            escapeCsv(a.contactPhone),
                            escapeCsv(a.registrationNumber.ifBlank { "N/A" }),
                            escapeCsv(a.verificationStatus),
                            escapeCsv(a.escrowBalance),
                            escapeCsv(a.totalDeposited),
                            escapeCsv(a.totalSpentOnCampaigns),
                            escapeCsv(SecurityUtils.formatDate(a.createdAt))
                        ).joinToString(",")
                    )
                }
            }

            BusinessReportType.ADMIN_INVESTMENT -> {
                val capitalEntries = ledgerEntries.filter { it.category == BusinessLedgerEntity.CAT_ADMIN_CAPITAL }
                sb.appendLine("\"Total Net Admin Capital Injected\",${escapeCsv(SecurityUtils.formatNaira(summary.adminCapitalTotal))}")
                sb.appendLine()
                sb.appendLine(
                    listOf(
                        "Ledger Entry ID",
                        "Reference ID",
                        "Direction",
                        "Amount (NGN)",
                        "Description",
                        "Recorded By Admin ID",
                        "Timestamp"
                    ).joinToString(",") { "\"$it\"" }
                )
                for (e in capitalEntries) {
                    sb.appendLine(
                        listOf(
                            escapeCsv(e.id),
                            escapeCsv(e.referenceId),
                            escapeCsv(e.direction),
                            escapeCsv(e.amount),
                            escapeCsv(e.description),
                            escapeCsv(e.recordedByAdminId),
                            escapeCsv(SecurityUtils.formatDate(e.timestamp))
                        ).joinToString(",")
                    )
                }
            }

            BusinessReportType.PLATFORM_REVENUE -> {
                sb.appendLine("\"Campaign Service Fees Collected\",${escapeCsv(SecurityUtils.formatNaira(summary.campaignServiceFeesTotal))}")
                sb.appendLine("\"Withdrawal Fees Collected\",${escapeCsv(SecurityUtils.formatNaira(summary.withdrawalFeesTotal))}")
                sb.appendLine("\"Total Platform Service Revenue\",${escapeCsv(SecurityUtils.formatNaira(summary.platformServiceRevenueTotal))}")
                sb.appendLine()
                sb.appendLine(
                    listOf(
                        "Source Type",
                        "Reference ID",
                        "Campaign / Withdrawal ID",
                        "Fee Rate",
                        "Fee Revenue (NGN)",
                        "Description",
                        "Date"
                    ).joinToString(",") { "\"$it\"" }
                )
                for (c in campaigns.filter { it.fundingVerified && it.serviceFeeAmount > 0.0 }) {
                    sb.appendLine(
                        listOf(
                            escapeCsv("Campaign Service Fee"),
                            escapeCsv(c.paymentReference.ifBlank { c.id }),
                            escapeCsv(c.id),
                            escapeCsv("${(c.serviceFeeRate * 100).toInt()}%"),
                            escapeCsv(c.serviceFeeAmount),
                            escapeCsv("Service fee on campaign: ${c.title} (${c.advertiserName})"),
                            escapeCsv(SecurityUtils.formatDate(c.createdAt))
                        ).joinToString(",")
                    )
                }
                for (w in withdrawals.filter { it.status == "Paid" && it.fee > 0.0 }) {
                    sb.appendLine(
                        listOf(
                            escapeCsv("Withdrawal Fee"),
                            escapeCsv(w.paymentReference ?: w.id),
                            escapeCsv(w.id),
                            escapeCsv("Flat"),
                            escapeCsv(w.fee),
                            escapeCsv("Payout fee from ${w.bankName}"),
                            escapeCsv(SecurityUtils.formatDate(w.processedAt ?: w.requestedAt))
                        ).joinToString(",")
                    )
                }
                for (e in ledgerEntries.filter { it.category == BusinessLedgerEntity.CAT_PLATFORM_SERVICE_REVENUE }) {
                    sb.appendLine(
                        listOf(
                            escapeCsv("Platform Revenue Entry"),
                            escapeCsv(e.referenceId),
                            escapeCsv(e.campaignId ?: e.taskId ?: "DIRECT"),
                            escapeCsv("Direct"),
                            escapeCsv(e.amount),
                            escapeCsv(e.description),
                            escapeCsv(SecurityUtils.formatDate(e.timestamp))
                        ).joinToString(",")
                    )
                }
            }

            BusinessReportType.PROFIT_AND_LOSS -> {
                sb.appendLine("\"10-CATEGORY BUSINESS FINANCIAL STATEMENT & P&L\"")
                sb.appendLine("\"Category\",\"Accounting Classification\",\"Amount (NGN)\",\"Included In Net Profit?\"")
                sb.appendLine("\"1. Admin Capital\",${escapeCsv("Owner Capital Injection (Balance Sheet)")},${escapeCsv(summary.adminCapitalTotal)},\"NO (Excluded)\"")
                sb.appendLine("\"2. Advertiser Funds\",${escapeCsv("Client Escrow Liability (Balance Sheet)")},${escapeCsv(summary.advertiserEscrowFundsTotal)},\"NO (Excluded)\"")
                sb.appendLine("\"3. Reserved User Rewards\",${escapeCsv("Pending Review Escrow Liability")},${escapeCsv(summary.reservedUserRewardsTotal)},\"NO (Excluded)\"")
                sb.appendLine("\"4. Approved User Rewards (Unpaid Liability)\",${escapeCsv("Earner Wallet Payable Liability")},${escapeCsv(summary.approvedUserRewardsUnpaidTotal)},\"NO (Excluded)\"")
                sb.appendLine("\"5. Paid User Rewards (Settled Payouts)\",${escapeCsv("Disbursed Bank Cash Outflow")},${escapeCsv(summary.paidUserRewardsTotal)},\"NO (Funded Liability Settlement)\"")
                sb.appendLine("\"6. Campaign Expenses\",${escapeCsv("Funded Reward Execution Cost")},${escapeCsv(summary.campaignExpensesTotal)},\"Deducted From Campaign Pools\"")
                sb.appendLine("\"7. Platform Service Revenue\",${escapeCsv("True Operating Revenue (Fees & Commissions)")},${escapeCsv(summary.platformServiceRevenueTotal)},\"YES (+ Revenue)\"")
                sb.appendLine("\"8. Operating Expenses\",${escapeCsv("Servers, Payment Gateway, Staff, Compliance")},${escapeCsv(summary.operatingExpensesTotal)},\"YES (- Expense)\"")
                sb.appendLine("\"9. Emergency Reserve\",${escapeCsv("Ring-Fenced Safety Buffer")},${escapeCsv(summary.emergencyReserveTotal)},\"NO (Ring-Fenced)\"")
                sb.appendLine("\"10. NET BUSINESS PROFIT / LOSS\",${escapeCsv("Revenue (Cat 7) minus Operating Expenses (Cat 8)")},${escapeCsv(summary.netBusinessProfitLoss)},\"NET P&L\"")
                sb.appendLine()
                sb.appendLine("\"BUSINESS LEDGER AUDIT ENTRIES\"")
                sb.appendLine("\"Entry ID\",\"Category\",\"Direction\",\"Amount (NGN)\",\"Reference\",\"Description\",\"Recorded By\",\"Timestamp\"")
                for (e in ledgerEntries) {
                    sb.appendLine(
                        listOf(
                            escapeCsv(e.id),
                            escapeCsv(e.category),
                            escapeCsv(e.direction),
                            escapeCsv(e.amount),
                            escapeCsv(e.referenceId),
                            escapeCsv(e.description),
                            escapeCsv(e.recordedByAdminId),
                            escapeCsv(SecurityUtils.formatDate(e.timestamp))
                        ).joinToString(",")
                    )
                }
            }
        }
        return sb.toString()
    }

    fun exportReportToCsvFile(
        context: Context,
        reportType: BusinessReportType,
        adminUser: UserEntity,
        summary: BusinessAccountingSummary,
        advertisers: List<AdvertiserEntity>,
        campaigns: List<CampaignEntity>,
        ledgerEntries: List<BusinessLedgerEntity>,
        withdrawals: List<WithdrawalEntity>
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        return exportReportToCsvFile(dir, reportType, adminUser, summary, advertisers, campaigns, ledgerEntries, withdrawals)
    }

    fun exportReportToCsvFile(
        outputDir: File,
        reportType: BusinessReportType,
        adminUser: UserEntity,
        summary: BusinessAccountingSummary,
        advertisers: List<AdvertiserEntity>,
        campaigns: List<CampaignEntity>,
        ledgerEntries: List<BusinessLedgerEntity>,
        withdrawals: List<WithdrawalEntity>
    ): File {
        outputDir.mkdirs()
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val file = File(outputDir, "TaskFree_${reportType.filePrefix}_$ts.csv")
        file.writeText(
            generateReportCsv(reportType, adminUser, summary, advertisers, campaigns, ledgerEntries, withdrawals),
            Charsets.UTF_8
        )
        return file
    }

    fun exportReportToXlsxFile(
        context: Context,
        reportType: BusinessReportType,
        adminUser: UserEntity,
        summary: BusinessAccountingSummary,
        advertisers: List<AdvertiserEntity>,
        campaigns: List<CampaignEntity>,
        ledgerEntries: List<BusinessLedgerEntity>,
        withdrawals: List<WithdrawalEntity>
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        return exportReportToXlsxFile(dir, reportType, adminUser, summary, advertisers, campaigns, ledgerEntries, withdrawals)
    }

    fun exportReportToXlsxFile(
        outputDir: File,
        reportType: BusinessReportType,
        adminUser: UserEntity,
        summary: BusinessAccountingSummary,
        advertisers: List<AdvertiserEntity>,
        campaigns: List<CampaignEntity>,
        ledgerEntries: List<BusinessLedgerEntity>,
        withdrawals: List<WithdrawalEntity>
    ): File {
        if (adminUser.role != "admin" && adminUser.role != "superadmin") {
            throw SecurityException("Unauthorized: Administrator credentials required for financial exports.")
        }
        outputDir.mkdirs()
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val file = File(outputDir, "TaskFree_${reportType.filePrefix}_$ts.xlsx")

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

            addRow(listOf("TASK FREE - ${reportType.title.uppercase()}"), isHeader = true)
            addRow(listOf("Exported By:", "${adminUser.fullName} (${adminUser.id})"))
            addRow(listOf("Admin Role:", adminUser.role))
            addRow(listOf("Generated At:", currentDateTime()))
            addRow(listOf(""))

            when (reportType) {
                BusinessReportType.CAMPAIGN_EXPENSES -> {
                    addRow(
                        listOf(
                            "Campaign ID", "Campaign Title", "Advertiser ID", "Advertiser Name", "Type",
                            "Linked Task", "Allocated Pool", "Spent", "Remaining", "Completed Slots",
                            "Target Slots", "Status", "Funding Verified"
                        ),
                        isHeader = true
                    )
                    for (c in campaigns) {
                        addRow(
                            listOf(
                                c.id, c.title, c.advertiserId, c.advertiserName, c.campaignType,
                                c.linkedTaskId ?: "Unlinked",
                                SecurityUtils.formatNaira(c.rewardPoolAllocated),
                                SecurityUtils.formatNaira(c.rewardPoolSpent),
                                SecurityUtils.formatNaira(c.rewardPoolRemaining),
                                c.completedSlots.toString(),
                                c.targetSlots.toString(),
                                c.status,
                                if (c.fundingVerified) "VERIFIED" else "PENDING"
                            )
                        )
                    }
                }

                BusinessReportType.ADVERTISER_PAYMENTS -> {
                    addRow(
                        listOf(
                            "Advertiser ID", "Business Name", "Contact Name", "Email", "Phone",
                            "CAC / Reg No", "Verification Status", "Escrow Balance", "Total Deposited",
                            "Allocated to Campaigns", "Created"
                        ),
                        isHeader = true
                    )
                    for (a in advertisers) {
                        addRow(
                            listOf(
                                a.id, a.businessName, a.contactName, a.contactEmail, a.contactPhone,
                                a.registrationNumber.ifBlank { "N/A" },
                                a.verificationStatus,
                                SecurityUtils.formatNaira(a.escrowBalance),
                                SecurityUtils.formatNaira(a.totalDeposited),
                                SecurityUtils.formatNaira(a.totalSpentOnCampaigns),
                                SecurityUtils.formatDate(a.createdAt)
                            )
                        )
                    }
                }

                BusinessReportType.ADMIN_INVESTMENT -> {
                    addRow(listOf("Total Net Admin Capital:", SecurityUtils.formatNaira(summary.adminCapitalTotal)), isHeader = true)
                    addRow(listOf(""))
                    addRow(listOf("Entry ID", "Reference", "Direction", "Amount (NGN)", "Description", "Recorded By", "Timestamp"), isHeader = true)
                    for (e in ledgerEntries.filter { it.category == BusinessLedgerEntity.CAT_ADMIN_CAPITAL }) {
                        addRow(
                            listOf(
                                e.id, e.referenceId, e.direction,
                                SecurityUtils.formatNaira(e.amount),
                                e.description, e.recordedByAdminId, SecurityUtils.formatDate(e.timestamp)
                            )
                        )
                    }
                }

                BusinessReportType.PLATFORM_REVENUE -> {
                    addRow(listOf("Campaign Service Fees:", SecurityUtils.formatNaira(summary.campaignServiceFeesTotal)))
                    addRow(listOf("Withdrawal Fees:", SecurityUtils.formatNaira(summary.withdrawalFeesTotal)))
                    addRow(listOf("Total Platform Service Revenue:", SecurityUtils.formatNaira(summary.platformServiceRevenueTotal)), isHeader = true)
                    addRow(listOf(""))
                    addRow(listOf("Source Type", "Reference ID", "Entity ID", "Rate", "Revenue (NGN)", "Description", "Date"), isHeader = true)
                    for (c in campaigns.filter { it.fundingVerified && it.serviceFeeAmount > 0.0 }) {
                        addRow(
                            listOf(
                                "Campaign Service Fee", c.paymentReference.ifBlank { c.id }, c.id,
                                "${(c.serviceFeeRate * 100).toInt()}%",
                                SecurityUtils.formatNaira(c.serviceFeeAmount),
                                "${c.title} (${c.advertiserName})",
                                SecurityUtils.formatDate(c.createdAt)
                            )
                        )
                    }
                    for (w in withdrawals.filter { it.status == "Paid" && it.fee > 0.0 }) {
                        addRow(
                            listOf(
                                "Withdrawal Fee", w.paymentReference ?: w.id, w.id, "Flat",
                                SecurityUtils.formatNaira(w.fee), "Payout fee (${w.bankName})",
                                SecurityUtils.formatDate(w.processedAt ?: w.requestedAt)
                            )
                        )
                    }
                    for (e in ledgerEntries.filter { it.category == BusinessLedgerEntity.CAT_PLATFORM_SERVICE_REVENUE }) {
                        addRow(
                            listOf(
                                "Direct Revenue", e.referenceId, e.campaignId ?: "DIRECT", "Direct",
                                SecurityUtils.formatNaira(e.amount), e.description, SecurityUtils.formatDate(e.timestamp)
                            )
                        )
                    }
                }

                BusinessReportType.PROFIT_AND_LOSS -> {
                    addRow(listOf("Category", "Classification", "Amount (NGN)", "In Net P&L?"), isHeader = true)
                    addRow(listOf("1. Admin Capital", "Owner Capital Injection", SecurityUtils.formatNaira(summary.adminCapitalTotal), "NO (Excluded)"))
                    addRow(listOf("2. Advertiser Funds", "Client Escrow Liability", SecurityUtils.formatNaira(summary.advertiserEscrowFundsTotal), "NO (Excluded)"))
                    addRow(listOf("3. Reserved User Rewards", "Pending Submission Escrow", SecurityUtils.formatNaira(summary.reservedUserRewardsTotal), "NO (Excluded)"))
                    addRow(listOf("4. Approved User Rewards (Unpaid)", "Earner Payable Balance", SecurityUtils.formatNaira(summary.approvedUserRewardsUnpaidTotal), "NO (Excluded)"))
                    addRow(listOf("5. Paid User Rewards", "Settled Bank Payouts", SecurityUtils.formatNaira(summary.paidUserRewardsTotal), "NO (Settlement)"))
                    addRow(listOf("6. Campaign Expenses", "Reward Execution Cost", SecurityUtils.formatNaira(summary.campaignExpensesTotal), "Campaign Pool"))
                    addRow(listOf("7. Platform Service Revenue", "True Operating Revenue", SecurityUtils.formatNaira(summary.platformServiceRevenueTotal), "YES (+)"))
                    addRow(listOf("8. Operating Expenses", "True Operating Expense", SecurityUtils.formatNaira(summary.operatingExpensesTotal), "YES (-)"))
                    addRow(listOf("9. Emergency Reserve", "Ring-Fenced Safety Reserve", SecurityUtils.formatNaira(summary.emergencyReserveTotal), "NO (Ring-Fenced)"))
                    addRow(listOf("10. NET BUSINESS PROFIT / LOSS", "Cat 7 Revenue - Cat 8 Operating Expenses", SecurityUtils.formatNaira(summary.netBusinessProfitLoss), "NET P&L"), isHeader = true)
                    addRow(listOf(""))
                    addRow(listOf("Entry ID", "Category", "Direction", "Amount (NGN)", "Reference", "Description", "Recorded By", "Timestamp"), isHeader = true)
                    for (e in ledgerEntries) {
                        addRow(
                            listOf(
                                e.id, e.category, e.direction,
                                SecurityUtils.formatNaira(e.amount),
                                e.referenceId, e.description, e.recordedByAdminId,
                                SecurityUtils.formatDate(e.timestamp)
                            )
                        )
                    }
                }
            }

            append("</sheetData>")
        }

        writeXlsxPackage(file, reportType.filePrefix, sheetDataXml)
        return file
    }

    private fun writeXlsxPackage(file: File, sheetName: String, sheetDataXml: String) {
        val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

        val rels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

        val workbookRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

        val workbookXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="${escapeXml(sheetName.take(31))}" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""

        val stylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><name val="Calibri"/></font></fonts>
  <fills count="2"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill></fills>
  <borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="2"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/><xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/></cellXfs>
</styleSheet>"""

        val sheetXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">$sheetDataXml</worksheet>"""

        ZipOutputStream(FileOutputStream(file)).use { zip ->
            fun addEntry(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            addEntry("[Content_Types].xml", contentTypes)
            addEntry("_rels/.rels", rels)
            addEntry("xl/_rels/workbook.xml.rels", workbookRels)
            addEntry("xl/workbook.xml", workbookXml)
            addEntry("xl/styles.xml", stylesXml)
            addEntry("xl/worksheets/sheet1.xml", sheetXml)
        }
    }
}
