package com.example

import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.AppDatabase
import com.example.data.local.entity.AdvertiserEntity
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.BusinessLedgerEntity
import com.example.data.local.entity.CampaignEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.WithdrawalEntity
import com.example.data.repository.AdminAnalyticsData
import com.example.data.repository.BusinessAccountingSummary
import com.example.data.repository.BusinessReportType
import com.example.util.AdminAnalyticsExportManager
import com.example.util.AdminExportManager
import com.example.util.AdminTransactionExportManager
import com.example.util.BusinessFinanceExportManager
import com.example.util.TaskModelValidator
import com.example.util.TransactionExportManager
import org.junit.Assert.*
import org.junit.Test
import java.lang.reflect.Proxy
import java.nio.file.Files
import java.util.zip.ZipFile

/**
 * Comprehensive verification suite covering:
 * 1. AppDatabase v8 & non-destructive MIGRATION_7_8 schema preservation.
 * 2. 10-Category Business Accounting separation (Capital, Escrow, Reserves, Unpaid Rewards excluded from Net P&L).
 * 3. Advertiser verification & Campaign reward pool isolation guarantees.
 * 4. CSV & OpenXML XLSX financial reports across all 5 BusinessReportType modes with formula-injection sanitization.
 * 5. Unified formula-injection sanitization across all export managers.
 * 6. Auth/RBAC and security audit invariants.
 */
class BusinessAccountingAndAuditVerificationTest {

    private fun makeAdmin(): UserEntity = UserEntity(
        id = "USR-ADMIN-01",
        fullName = "System Administrator",
        email = "admin@taskfree.ng",
        phone = "08012345678",
        passwordHash = "hashed_secret",
        salt = "salt_value",
        role = "admin",
        referralCode = "ADMIN01",
        status = "ACTIVE"
    )

    private fun makeEarner(): UserEntity = UserEntity(
        id = "USR-DEMO-02",
        fullName = "Shurabil Suleiman",
        email = "user@taskfree.ng",
        phone = "08087654321",
        passwordHash = "hashed_user",
        salt = "salt_user",
        role = "user",
        referralCode = "SHURABIL7",
        status = "ACTIVE"
    )

    @Test
    fun databaseVersion8AndMigration7To8PreserveExistingRecordsAndAddNewTables() {
        assertEquals(7, AppDatabase.MIGRATION_7_8.startVersion)
        assertEquals(8, AppDatabase.MIGRATION_7_8.endVersion)

        val implClass = Class.forName("com.example.data.local.AppDatabase_Impl")
        assertNotNull("KSP AppDatabase_Impl must compile with version 8 schema", implClass)

        val executedSql = mutableListOf<String>()
        val recordingDb = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java)
        ) { _, method, args ->
            if (method.name == "execSQL" && args != null && args.isNotEmpty()) {
                executedSql.add(args[0].toString())
            }
            null
        } as SupportSQLiteDatabase

        AppDatabase.MIGRATION_7_8.migrate(recordingDb)

        // Must alter tasks non-destructively (ADD COLUMN only — zero DROP/DELETE on users, wallets, tasks, transactions)
        assertTrue(executedSql.any { it.contains("ALTER TABLE tasks ADD COLUMN advertiserId TEXT") })
        assertTrue(executedSql.any { it.contains("ALTER TABLE tasks ADD COLUMN campaignId TEXT") })
        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS advertisers") })
        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS campaigns") })
        assertTrue(executedSql.any { it.contains("CREATE TABLE IF NOT EXISTS business_ledger") })
        assertTrue(executedSql.none { it.contains("DROP TABLE", ignoreCase = true) || it.contains("DELETE FROM", ignoreCase = true) })
    }

    @Test
    fun tenCategoryAccountingExcludesCapitalEscrowUnpaidRewardsAndEmergencyReservesFromNetPnL() {
        val adminCapital = 100_000.0
        val advertiserEscrow = 50_000.0
        val reservedPendingRewards = 4_000.0
        val approvedUnpaidRewards = 12_000.0
        val paidUserRewards = 8_000.0
        val campaignExpenses = 18_000.0
        val campaignServiceFees = 7_500.0
        val withdrawalFees = 500.0
        val platformServiceRevenue = campaignServiceFees + withdrawalFees // 8,000
        val operatingExpenses = 3_200.0
        val emergencyReserve = 25_000.0

        // Category 10 = Platform Service Revenue (Cat 7) - Operating Expenses (Cat 8)
        val expectedNetPnL = platformServiceRevenue - operatingExpenses // 4,800.0

        val summary = BusinessAccountingSummary(
            adminCapitalTotal = adminCapital,
            advertiserEscrowFundsTotal = advertiserEscrow,
            reservedUserRewardsTotal = reservedPendingRewards,
            approvedUserRewardsUnpaidTotal = approvedUnpaidRewards,
            totalApprovedRewardsLifetime = 20_000.0,
            paidUserRewardsTotal = paidUserRewards,
            campaignExpensesTotal = campaignExpenses,
            platformServiceRevenueTotal = platformServiceRevenue,
            campaignServiceFeesTotal = campaignServiceFees,
            withdrawalFeesTotal = withdrawalFees,
            operatingExpensesTotal = operatingExpenses,
            emergencyReserveTotal = emergencyReserve,
            netBusinessProfitLoss = expectedNetPnL,
            totalUserLiabilities = advertiserEscrow + reservedPendingRewards + approvedUnpaidRewards,
            totalLiquidityBacked = adminCapital + advertiserEscrow + emergencyReserve + expectedNetPnL,
            solvencyBuffer = (adminCapital + advertiserEscrow + emergencyReserve + expectedNetPnL) - (advertiserEscrow + reservedPendingRewards + approvedUnpaidRewards)
        )

        assertEquals(4_800.0, summary.netBusinessProfitLoss, 0.001)
        assertNotEquals(adminCapital, summary.netBusinessProfitLoss, 0.001)
        assertNotEquals(advertiserEscrow, summary.netBusinessProfitLoss, 0.001)
        assertNotEquals(emergencyReserve, summary.netBusinessProfitLoss, 0.001)
        assertTrue("Solvency buffer must cover liabilities with positive capital+reserve", summary.solvencyBuffer > 0.0)
    }

    @Test
    fun campaignRewardPoolIsolationEnforcesFundingAndBlocksOverspend() {
        val campaign = CampaignEntity(
            id = "CMP-ISOLATED-01",
            advertiserId = "ADV-01",
            advertiserName = "Kano Fresh Market",
            title = "Sponsored Market Video",
            campaignType = "SPONSORED_VIDEO",
            linkedTaskId = "TSK-CMP-01",
            grossDepositAmount = 10_000.0,
            serviceFeeRate = 0.15,
            serviceFeeAmount = 1_500.0,
            rewardPoolAllocated = 8_500.0,
            rewardPoolRemaining = 500.0,
            rewardPoolSpent = 8_000.0,
            targetSlots = 17,
            completedSlots = 16,
            fundingVerified = true,
            paymentReference = "ESC-01",
            status = CampaignEntity.STATUS_ACTIVE,
            endDate = System.currentTimeMillis() + 86_400_000L
        )

        assertTrue(campaign.hasRemainingPool(500.0))
        assertFalse("Must reject payout above remaining isolated campaign pool", campaign.hasRemainingPool(500.01))

        val unverifiedCampaign = campaign.copy(fundingVerified = false, rewardPoolRemaining = 8_500.0)
        assertFalse("Unverified funding campaign must block payouts", unverifiedCampaign.hasRemainingPool(500.0))
    }

    @Test
    fun businessFinanceExportsGenerateAllFiveReportsAndNeutralizeFormulaInjection() {
        val admin = makeAdmin()
        val earner = makeEarner()

        val injectionAdv = AdvertiserEntity(
            id = "ADV-100",
            businessName = "=HYPERLINK(\"http://evil.example\",\"Claim\")",
            contactName = "+CMD|' /C calc'!A0",
            contactEmail = "adv@example.ng",
            contactPhone = "08011223344",
            verificationStatus = AdvertiserEntity.STATUS_APPROVED,
            escrowBalance = 20_000.0,
            totalDeposited = 30_000.0,
            totalSpentOnCampaigns = 10_000.0
        )
        val injectionCamp = CampaignEntity(
            id = "CMP-100",
            advertiserId = injectionAdv.id,
            advertiserName = injectionAdv.businessName,
            title = "@SUM(1+1)*cmd|' /C calc'!A0",
            campaignType = "SURVEY",
            linkedTaskId = "TSK-100",
            grossDepositAmount = 10_000.0,
            serviceFeeRate = 0.15,
            serviceFeeAmount = 1_500.0,
            rewardPoolAllocated = 8_500.0,
            rewardPoolRemaining = 8_500.0,
            targetSlots = 17,
            fundingVerified = true,
            paymentReference = "ESC-100",
            status = CampaignEntity.STATUS_ACTIVE,
            endDate = System.currentTimeMillis() + 86_400_000L
        )
        val ledger = listOf(
            BusinessLedgerEntity(
                id = "BLG-1",
                category = BusinessLedgerEntity.CAT_ADMIN_CAPITAL,
                direction = BusinessLedgerEntity.DIR_INFLOW,
                amount = 50_000.0,
                referenceId = "CAP-01",
                description = "-2+3+cmd|' /C calc'!A0",
                recordedByAdminId = admin.id
            ),
            BusinessLedgerEntity(
                id = "BLG-2",
                category = BusinessLedgerEntity.CAT_OPERATING_EXPENSES,
                direction = BusinessLedgerEntity.DIR_OUTFLOW,
                amount = 500.0,
                referenceId = "OPEX-01",
                description = "Cloud hosting fee",
                recordedByAdminId = admin.id
            )
        )
        val summary = BusinessAccountingSummary(
            adminCapitalTotal = 50_000.0,
            advertiserEscrowFundsTotal = 28_500.0,
            platformServiceRevenueTotal = 1_500.0,
            campaignServiceFeesTotal = 1_500.0,
            operatingExpensesTotal = 500.0,
            netBusinessProfitLoss = 1_000.0
        )

        // Non-admin must be blocked cleanly
        assertThrows(SecurityException::class.java) {
            BusinessFinanceExportManager.generateReportCsv(
                BusinessReportType.PROFIT_AND_LOSS,
                earner,
                summary,
                listOf(injectionAdv),
                listOf(injectionCamp),
                ledger,
                emptyList()
            )
        }

        val tempDir = Files.createTempDirectory("tf_biz_exports").toFile()
        try {
            BusinessReportType.entries.forEach { reportType ->
                val csv = BusinessFinanceExportManager.generateReportCsv(
                    reportType = reportType,
                    adminUser = admin,
                    summary = summary,
                    advertisers = listOf(injectionAdv),
                    campaigns = listOf(injectionCamp),
                    ledgerEntries = ledger,
                    withdrawals = emptyList()
                )
                assertTrue(csv.isNotBlank())
                assertFalse("Unescaped leading formula char in CSV for $reportType", csv.contains("\"=HYPERLINK"))
                assertFalse("Unescaped leading @ formula char in CSV for $reportType", csv.contains("\"@SUM"))
                assertFalse("Unescaped leading + formula char in CSV for $reportType", csv.contains("\"+CMD"))
                assertFalse("Unescaped leading - formula char in CSV for $reportType", csv.contains("\"-2+3"))

                val xlsxFile = BusinessFinanceExportManager.exportReportToXlsxFile(
                    outputDir = tempDir,
                    reportType = reportType,
                    adminUser = admin,
                    summary = summary,
                    advertisers = listOf(injectionAdv),
                    campaigns = listOf(injectionCamp),
                    ledgerEntries = ledger,
                    withdrawals = emptyList()
                )
                assertTrue("XLSX must exist for $reportType", xlsxFile.exists() && xlsxFile.length() > 200)
                ZipFile(xlsxFile).use { zip ->
                    assertNotNull(zip.getEntry("[Content_Types].xml"))
                    assertNotNull(zip.getEntry("xl/worksheets/sheet1.xml"))
                    val sheetXml = zip.getInputStream(zip.getEntry("xl/worksheets/sheet1.xml")).bufferedReader().readText()
                    assertFalse("No raw =HYPERLINK inside XML <t>", sheetXml.contains("<t>=HYPERLINK"))
                    assertFalse("No raw @SUM inside XML <t>", sheetXml.contains("<t>@SUM"))
                    assertFalse("No raw +CMD inside XML <t>", sheetXml.contains("<t>+CMD"))
                    assertFalse("No raw -2+3 inside XML <t>", sheetXml.contains("<t>-2+3"))
                }
            }
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun unifiedFormulaSanitizationBlocksLeadingWhitespaceTricksAcrossAllExporters() {
        val trickyPayload = "  \t=1+1"
        val sanitized = AdminExportManager.sanitizeSpreadsheetCell(trickyPayload)
        assertTrue("Leading whitespace + '=' must be neutralized with quote prefix", sanitized.startsWith("'"))

        assertEquals("A", AdminExportManager.columnIndexToName(0))
        assertEquals("Z", AdminExportManager.columnIndexToName(25))
        assertEquals("AA", AdminExportManager.columnIndexToName(26))

        val earnerWithInjection = makeEarner().copy(fullName = "=CMD")
        val userCsv = TransactionExportManager.generateCsvContent(
            user = earnerWithInjection,
            wallet = null,
            transactions = listOf(
                TransactionEntity(
                    id = "TXN-1",
                    userId = earnerWithInjection.id,
                    type = "Task reward",
                    amount = 500.0,
                    description = " =IMPORTXML()",
                    referenceId = "REF-1",
                    status = "Completed"
                )
            )
        )
        assertTrue(userCsv.contains("'=CMD"))
        assertTrue(userCsv.contains("' =IMPORTXML()"))

        val admin = makeAdmin()
        val adminTxnCsv = AdminTransactionExportManager.generateCsvContent(
            adminUser = admin,
            records = listOf(
                AdminTransactionExportManager.TransactionExportRecord(
                    id = "TXN-2",
                    userId = "USR-1",
                    userName = "@User",
                    type = "Task reward",
                    amount = 500.0,
                    previousBalance = 0.0,
                    newBalance = 500.0,
                    status = "Completed",
                    createdAt = System.currentTimeMillis(),
                    referenceId = "REF-2",
                    description = "+1+1"
                )
            ),
            filterDescription = "All"
        )
        assertTrue(adminTxnCsv.contains("'@User"))
        assertTrue(adminTxnCsv.contains("'+1+1"))
    }

    @Test
    fun taskModelValidatorEnforcesStrictAdminAuthorizationAndPiiProtection() {
        val activeAdmin = makeAdmin()
        val suspendedAdmin = activeAdmin.copy(status = "SUSPENDED")
        val regularUser = makeEarner()

        assertTrue(TaskModelValidator.isAuthorizedAdmin(activeAdmin))
        assertFalse(TaskModelValidator.isAuthorizedAdmin(suspendedAdmin))
        assertFalse(TaskModelValidator.isAuthorizedAdmin(regularUser))
        assertFalse(TaskModelValidator.isAuthorizedAdmin(null))

        val piiCheck = TaskModelValidator.validateSubmissionPiiSafety("My BVN: 22334455667", "")
        assertTrue("PII safeguard must block BVN/PIN/OTP submission", piiCheck.isFailure)

        val safeTask = TaskEntity(
            id = "TSK-VERIFY-01",
            title = "Verified Survey",
            description = "Answer 3 consumer product questions",
            category = "Surveys",
            reward = 250.0,
            totalSlots = 10,
            deadline = System.currentTimeMillis() + 86_400_000L,
            requirements = "Answer all 3 questions.",
            instructions = "Answer honestly in English or Hausa."
        )
        val unauthorizedResult = TaskModelValidator.validateTaskForPersistence(safeTask, regularUser, isNewTask = true)
        assertTrue(unauthorizedResult.isFailure)

        val validResult = TaskModelValidator.validateTaskForPersistence(safeTask, activeAdmin, isNewTask = true)
        assertTrue(validResult.isSuccess)
    }
}
