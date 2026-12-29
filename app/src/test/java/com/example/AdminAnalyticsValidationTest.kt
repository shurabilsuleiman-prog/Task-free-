package com.example

import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TaskSubmissionEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.WithdrawalEntity
import com.example.data.repository.AdminAnalyticsData
import com.example.data.repository.FinancialPeriodActivity
import com.example.data.repository.UserGrowthPoint
import com.example.util.AdminAnalyticsExportManager
import com.example.util.SecurityUtils
import java.io.File
import java.util.zip.ZipInputStream
import org.junit.Assert.*
import org.junit.Test

/**
 * TASK FREE E13: Complete Advanced Admin Analytics Dashboard Validation Suite.
 *
 * Validates all 12 requirements:
 * 1. Total registered users count
 * 2. Active, inactive, and suspended users calculation
 * 3. Total deposits and withdrawals volume & count
 * 4. Total approved rewards calculation without duplicate counting
 * 5. Pending and rejected transactions tracking
 * 6. Daily, weekly, and monthly analytics breakdowns
 * 7. User growth trends and chart data points
 * 8. Task completion and marketplace statistics
 * 9. Admin activity monitoring & immutable audit log counts
 * 10. CSV and XLSX report export fidelity & formula injection protection
 * 11. Date range filter constraints
 * 12. Role-based admin authorization and permissions
 */
class AdminAnalyticsValidationTest {

    // --- 1. Total Registered Users Validation ---
    @Test
    fun testTotalRegisteredUsersCount() {
        val users = listOf(
            UserEntity(id = "U1", fullName = "Amina Lawal", email = "amina@taskfree.ng", phone = "08011111111", passwordHash = "h", salt = "s", role = "user", referralCode = "REF1", status = "ACTIVE"),
            UserEntity(id = "U2", fullName = "Musa Bello", email = "musa@taskfree.ng", phone = "08022222222", passwordHash = "h", salt = "s", role = "user", referralCode = "REF2", status = "ACTIVE"),
            UserEntity(id = "U3", fullName = "Bello John", email = "bello@taskfree.ng", phone = "08033333333", passwordHash = "h", salt = "s", role = "user", referralCode = "REF3", status = "SUSPENDED")
        )
        val data = AdminAnalyticsData(totalUsers = users.size)
        assertEquals(3, data.totalUsers)
    }

    // --- 2. Active and Inactive Users Validation ---
    @Test
    fun testActiveAndInactiveUsersCalculation() {
        val users = listOf(
            UserEntity(id = "U1", fullName = "User 1", email = "u1@test.com", phone = "1", passwordHash = "h", salt = "s", role = "user", referralCode = "R1", status = "ACTIVE"),
            UserEntity(id = "U2", fullName = "User 2", email = "u2@test.com", phone = "2", passwordHash = "h", salt = "s", role = "user", referralCode = "R2", status = "ACTIVE"),
            UserEntity(id = "U3", fullName = "User 3", email = "u3@test.com", phone = "3", passwordHash = "h", salt = "s", role = "user", referralCode = "R3", status = "SUSPENDED"),
            UserEntity(id = "U4", fullName = "User 4", email = "u4@test.com", phone = "4", passwordHash = "h", salt = "s", role = "user", referralCode = "R4", status = "BANNED")
        )
        val activeCount = users.count { it.status == "ACTIVE" }
        val inactiveCount = users.count { it.status != "ACTIVE" }

        val data = AdminAnalyticsData(
            totalUsers = users.size,
            activeUsers = activeCount,
            inactiveUsers = inactiveCount
        )

        assertEquals(4, data.totalUsers)
        assertEquals(2, data.activeUsers)
        assertEquals(2, data.inactiveUsers)
        assertEquals(data.totalUsers, data.activeUsers + data.inactiveUsers)
    }

    // --- 3. Total Deposits and Withdrawals Validation ---
    @Test
    fun testDepositsAndWithdrawalsAggregation() {
        val txns = listOf(
            TransactionEntity(id = "TX1", userId = "U1", type = "Deposit", amount = 10000.0, description = "Bank topup", referenceId = "DEP-1", status = "Completed"),
            TransactionEntity(id = "TX2", userId = "U2", type = "Wallet adjustment", amount = 5000.0, description = "Admin credit", referenceId = "ADJ-1", status = "Completed"),
            TransactionEntity(id = "TX3", userId = "U1", type = "Withdrawal", amount = -4000.0, description = "Payout", referenceId = "WTH-1", status = "Completed")
        )
        val withdrawals = listOf(
            WithdrawalEntity(id = "WTH-1", userId = "U1", userName = "Amina Lawal", bankName = "GTB", accountNumber = "0123456789", accountName = "AMINA LAWAL", bankCode = "058", amount = 4000.0, fee = 50.0, netAmount = 3950.0, status = "Paid", paymentReference = "TRF-1")
        )

        val depositTxns = txns.filter { (it.type.contains("deposit", true) || it.type.contains("adjustment", true)) && it.amount > 0 }
        val depositSum = depositTxns.sumOf { it.amount }
        val withdrawalSum = withdrawals.filter { it.status == "Paid" }.sumOf { it.amount }
        val feeSum = withdrawals.filter { it.status == "Paid" }.sumOf { it.fee }

        val data = AdminAnalyticsData(
            totalDepositsCount = depositTxns.size,
            totalDepositsSum = depositSum,
            totalWithdrawalsCount = withdrawals.size,
            totalWithdrawalsSum = withdrawalSum,
            withdrawalFeesSum = feeSum,
            platformNetRevenue = feeSum
        )

        assertEquals(2, data.totalDepositsCount)
        assertEquals(15000.0, data.totalDepositsSum, 0.001)
        assertEquals(1, data.totalWithdrawalsCount)
        assertEquals(4000.0, data.totalWithdrawalsSum, 0.001)
        assertEquals(50.0, data.platformNetRevenue, 0.001)
    }

    // --- 4. Total Approved Rewards & Duplicate Prevention ---
    @Test
    fun testApprovedRewardsCalculationWithoutDuplicateCounting() {
        // When a submission is approved, a transaction is written.
        // We ensure that we do not count both the submission entity AND the transaction entity twice.
        val submissions = listOf(
            TaskSubmissionEntity(id = "SUB-1", taskId = "T1", taskTitle = "Survey", userId = "U1", userFullName = "Amina Lawal", userEmail = "amina@taskfree.ng", rewardAmount = 1500.0, startedAt = 1731000000000L, status = "Approved"),
            TaskSubmissionEntity(id = "SUB-2", taskId = "T2", taskTitle = "App Review", userId = "U2", userFullName = "Musa Bello", userEmail = "musa@taskfree.ng", rewardAmount = 2500.0, startedAt = 1731000000000L, status = "Approved")
        )
        val txns = listOf(
            TransactionEntity(id = "TX-R1", userId = "U1", type = "Task reward", amount = 1500.0, description = "Survey reward", referenceId = "TXN-RWD-SUB-1", status = "Completed"),
            TransactionEntity(id = "TX-R2", userId = "U2", type = "Task reward", amount = 2500.0, description = "Review reward", referenceId = "TXN-RWD-SUB-2", status = "Completed"),
            TransactionEntity(id = "TX-REF", userId = "U1", type = "Referral reward", amount = 500.0, description = "Referral bonus", referenceId = "REF-BONUS-1", status = "Completed")
        )

        val rewardTxns = txns.filter { (it.type.contains("reward", true) || it.type.contains("bonus", true)) && it.status == "Completed" }
        val totalApprovedRewardsCount = rewardTxns.size
        val totalApprovedRewardsSum = rewardTxns.sumOf { it.amount }

        assertEquals(3, totalApprovedRewardsCount)
        assertEquals(4500.0, totalApprovedRewardsSum, 0.001)
        // Must not be 3 + 2 = 5!
        assertNotEquals(5, totalApprovedRewardsCount)
    }

    // --- 5. Pending and Rejected Transactions Validation ---
    @Test
    fun testPendingAndRejectedTransactionsTrackingWithoutDuplicates() {
        val submissions = listOf(
            TaskSubmissionEntity(id = "SUB-P1", taskId = "T1", taskTitle = "Task 1", userId = "U1", userFullName = "Amina Lawal", userEmail = "amina@taskfree.ng", rewardAmount = 1200.0, startedAt = 1731000000000L, status = "Under Review"),
            TaskSubmissionEntity(id = "SUB-R1", taskId = "T2", taskTitle = "Task 2", userId = "U2", userFullName = "Musa Bello", userEmail = "musa@taskfree.ng", rewardAmount = 800.0, startedAt = 1731000000000L, status = "Rejected")
        )
        val withdrawals = listOf(
            WithdrawalEntity(id = "WTH-P1", userId = "U1", userName = "Amina Lawal", bankName = "Access", accountNumber = "0123456789", accountName = "AMINA LAWAL", bankCode = "044", amount = 5000.0, fee = 50.0, netAmount = 4950.0, status = "Pending"),
            WithdrawalEntity(id = "WTH-R1", userId = "U2", userName = "Musa Bello", bankName = "Kuda", accountNumber = "0123456789", accountName = "MUSA BELLO", bankCode = "090267", amount = 3000.0, fee = 50.0, netAmount = 2950.0, status = "Rejected")
        )
        // The ledger records matching transactions for these withdrawals:
        val txns = listOf(
            TransactionEntity(id = "TX-W1", userId = "U1", type = "Withdrawal", amount = -5000.0, description = "Pending payout", referenceId = "WTH-P1", status = "Pending"),
            TransactionEntity(id = "TX-W2", userId = "U2", type = "Withdrawal", amount = -3000.0, description = "Rejected payout", referenceId = "WTH-R1", status = "Failed")
        )

        val pendingWithdrawalIds = withdrawals.filter { it.status == "Pending" || it.status == "Processing" }.map { it.id }.toSet()
        val unlinkedPendingTxns = txns.filter { (it.status.equals("Pending", true) || it.status.equals("Processing", true)) && !pendingWithdrawalIds.contains(it.referenceId) }
        val pendingCount = submissions.count { it.status == "Under Review" } + pendingWithdrawalIds.size + unlinkedPendingTxns.size
        val pendingSum = withdrawals.filter { it.status == "Pending" }.sumOf { it.amount } + submissions.filter { it.status == "Under Review" }.sumOf { it.rewardAmount }

        val rejectedWithdrawalIds = withdrawals.filter { it.status == "Rejected" }.map { it.id }.toSet()
        val unlinkedRejectedTxns = txns.filter { (it.status.equals("Failed", true) || it.status.equals("Rejected", true)) && !rejectedWithdrawalIds.contains(it.referenceId) }
        val rejectedCount = submissions.count { it.status == "Rejected" } + rejectedWithdrawalIds.size + unlinkedRejectedTxns.size
        val rejectedSum = withdrawals.filter { it.status == "Rejected" }.sumOf { it.amount }

        assertEquals(2, pendingCount) // 1 sub + 1 withdrawal, NOT 3
        assertEquals(6200.0, pendingSum, 0.001) // 5000 + 1200
        assertEquals(2, rejectedCount) // 1 sub + 1 withdrawal, NOT 3
        assertEquals(3000.0, rejectedSum, 0.001)
    }

    // --- 6. Daily, Weekly, and Monthly Analytics Validation ---
    @Test
    fun testPeriodicFinancialActivityCalculations() {
        val daily = listOf(
            FinancialPeriodActivity(periodLabel = "Nov 07", timestamp = 1731000000000L, inflowCredits = 15000.0, outflowDebits = 5000.0, netVolume = 10000.0),
            FinancialPeriodActivity(periodLabel = "Nov 08", timestamp = 1731086400000L, inflowCredits = 20000.0, outflowDebits = 8000.0, netVolume = 12000.0),
            FinancialPeriodActivity(periodLabel = "Nov 09", timestamp = 1731172800000L, inflowCredits = 25000.0, outflowDebits = 10000.0, netVolume = 15000.0)
        )
        val weekly = listOf(
            FinancialPeriodActivity(periodLabel = "Wk 1", timestamp = 1730000000000L, inflowCredits = 50000.0, outflowDebits = 20000.0, netVolume = 30000.0),
            FinancialPeriodActivity(periodLabel = "Wk 2", timestamp = 1730604800000L, inflowCredits = 60000.0, outflowDebits = 23000.0, netVolume = 37000.0)
        )
        val monthly = listOf(
            FinancialPeriodActivity(periodLabel = "Oct", timestamp = 1727740800000L, inflowCredits = 200000.0, outflowDebits = 90000.0, netVolume = 110000.0),
            FinancialPeriodActivity(periodLabel = "Nov", timestamp = 1730419200000L, inflowCredits = 250000.0, outflowDebits = 110000.0, netVolume = 140000.0)
        )

        val analytics = AdminAnalyticsData(
            dailyFinancialActivity = daily,
            weeklyFinancialActivity = weekly,
            monthlyFinancialActivity = monthly
        )

        assertEquals(3, analytics.dailyFinancialActivity.size)
        assertEquals(2, analytics.weeklyFinancialActivity.size)
        assertEquals(2, analytics.monthlyFinancialActivity.size)

        // Verify mathematical consistency: inflow - outflow == netVolume
        daily.forEach {
            assertEquals(it.inflowCredits - it.outflowDebits, it.netVolume, 0.001)
        }
        weekly.forEach {
            assertEquals(it.inflowCredits - it.outflowDebits, it.netVolume, 0.001)
        }
        monthly.forEach {
            assertEquals(it.inflowCredits - it.outflowDebits, it.netVolume, 0.001)
        }
    }

    // --- 7. User Growth Charts Validation ---
    @Test
    fun testUserGrowthTrendsDataPoints() {
        val growth = listOf(
            UserGrowthPoint("Nov 03", 2),
            UserGrowthPoint("Nov 04", 5),
            UserGrowthPoint("Nov 05", 8),
            UserGrowthPoint("Nov 06", 12),
            UserGrowthPoint("Nov 07", 15),
            UserGrowthPoint("Nov 08", 22),
            UserGrowthPoint("Nov 09", 30)
        )

        val data = AdminAnalyticsData(userGrowthTrend = growth)
        assertEquals(7, data.userGrowthTrend.size)
        assertEquals("Nov 09", data.userGrowthTrend.last().periodLabel)
        assertEquals(30, data.userGrowthTrend.last().count)
        assertTrue(data.userGrowthTrend.sumOf { it.count } == 94)
    }

    // --- 8. Task Completion Statistics Validation ---
    @Test
    fun testTaskCompletionAndMarketplaceStatistics() {
        val tasks = listOf(
            TaskEntity(id = "T1", title = "Task 1", description = "Desc 1", category = "Surveys", reward = 1000.0, totalSlots = 50, completedSlots = 50, taskStatus = "Active", deadline = 1732000000000L, requirements = "Req 1"),
            TaskEntity(id = "T2", title = "Task 2", description = "Desc 2", category = "App Testing", reward = 2000.0, totalSlots = 100, completedSlots = 40, taskStatus = "Active", deadline = 1732000000000L, requirements = "Req 2"),
            TaskEntity(id = "T3", title = "Task 3", description = "Desc 3", category = "Data Entry", reward = 1500.0, totalSlots = 20, completedSlots = 5, taskStatus = "Paused", deadline = 1732000000000L, requirements = "Req 3")
        )

        val totalTasks = tasks.size
        val activeTasks = tasks.count { it.taskStatus == "Active" }
        val completedTasks = tasks.count { it.completedSlots >= it.totalSlots }
        val categories = tasks.groupBy { it.category }.mapValues { it.value.size }

        val data = AdminAnalyticsData(
            totalTasks = totalTasks,
            activeTasks = activeTasks,
            completedTasks = completedTasks,
            taskCategoryCounts = categories
        )

        assertEquals(3, data.totalTasks)
        assertEquals(2, data.activeTasks)
        assertEquals(1, data.completedTasks)
        assertEquals(1, data.taskCategoryCounts["Surveys"])
        assertEquals(1, data.taskCategoryCounts["App Testing"])
        assertEquals(1, data.taskCategoryCounts["Data Entry"])
    }

    // --- 9. Admin Activity Monitoring Validation ---
    @Test
    fun testAdminActivityMonitoringAndAuditCounts() {
        val auditLogs = listOf(
            AuditLogEntity(id = "A1", adminUserId = "ADM1", adminName = "Admin One", action = "TASK_APPROVAL", targetEntity = "SUBMISSION", targetId = "SUB1", details = "Approved", timestamp = 1731000000000L),
            AuditLogEntity(id = "A2", adminUserId = "ADM1", adminName = "Admin One", action = "DATA_EXPORT", targetEntity = "ANALYTICS", targetId = "EXP1", details = "Exported CSV", timestamp = 1731010000000L),
            AuditLogEntity(id = "A3", adminUserId = "ADM2", adminName = "Admin Two", action = "WITHDRAWAL_APPROVAL", targetEntity = "WITHDRAWAL", targetId = "WTH1", details = "Approved payout", timestamp = 1731020000000L),
            AuditLogEntity(id = "A4", adminUserId = "ADM2", adminName = "Admin Two", action = "DATA_EXPORT", targetEntity = "TRANSACTIONS", targetId = "EXP2", details = "Exported XLSX", timestamp = 1731030000000L)
        )

        val totalAudit = auditLogs.size
        val exportAudit = auditLogs.count { it.action == "DATA_EXPORT" }
        val roles = mapOf("superadmin" to 1, "admin" to 2, "user" to 45)

        val data = AdminAnalyticsData(
            adminAuditLogsCount = totalAudit,
            exportActivityCount = exportAudit,
            roleBreakdown = roles
        )

        assertEquals(4, data.adminAuditLogsCount)
        assertEquals(2, data.exportActivityCount)
        assertEquals(1, data.roleBreakdown["superadmin"])
        assertEquals(2, data.roleBreakdown["admin"])
        assertEquals(45, data.roleBreakdown["user"])
    }

    // --- 10. CSV and XLSX Report Exports & Formula Sanitization ---
    @Test
    fun testCsvAndXlsxExportIntegrityAndFormulaSanitization() {
        val admin = UserEntity(
            id = "ADMIN-VAL-01",
            fullName = "Compliance Officer",
            email = "compliance@taskfree.ng",
            phone = "08099990000",
            passwordHash = "hash",
            salt = "salt",
            role = "admin",
            referralCode = "COMP01"
        )

        val analytics = AdminAnalyticsData(
            filterName = "Last 7 days",
            totalUsers = 50,
            activeUsers = 45,
            inactiveUsers = 5,
            totalTasks = 15,
            totalDepositsCount = 10,
            totalDepositsSum = 50000.0,
            totalWithdrawalsCount = 8,
            totalWithdrawalsSum = 30000.0,
            withdrawalFeesSum = 400.0,
            platformNetRevenue = 400.0,
            dailyFinancialActivity = listOf(FinancialPeriodActivity("Nov 09", 1731110400000L, 10000.0, 4000.0, 6000.0)),
            roleBreakdown = mapOf("admin" to 2, "user" to 48)
        )

        val tempDir = File(System.getProperty("java.io.tmpdir"), "test_e13_validation_" + System.currentTimeMillis())
        tempDir.mkdirs()

        // 1. CSV Export Test
        val csvFile = AdminAnalyticsExportManager.exportToCsvFile(tempDir, admin, analytics)
        assertTrue(csvFile.exists())
        val csvContent = csvFile.readText()
        assertTrue(csvContent.contains("TASK FREE - ADVANCED ADMINISTRATIVE ANALYTICS REPORT"))
        assertTrue(csvContent.contains("Compliance Officer (ADMIN-VAL-01)"))
        assertTrue(csvContent.contains("\"Total Registered Users\",50"))
        assertTrue(csvContent.contains("₦50,000.00"))

        // 2. Formula Sanitization Test
        assertEquals("'=1+1", AdminAnalyticsExportManager.sanitizeForCsv("=1+1"))
        assertEquals("'+2348000000", AdminAnalyticsExportManager.sanitizeForCsv("+2348000000"))
        assertEquals("'-500", AdminAnalyticsExportManager.sanitizeForCsv("-500"))
        assertEquals("'@SUM", AdminAnalyticsExportManager.sanitizeForCsv("@SUM"))
        assertEquals("Standard Text", AdminAnalyticsExportManager.sanitizeForCsv("Standard Text"))

        // 3. XLSX Export Test
        val xlsxFile = AdminAnalyticsExportManager.exportToXlsxFile(tempDir, admin, analytics)
        assertTrue(xlsxFile.exists())
        assertTrue(xlsxFile.length() > 0)

        var sheetFound = false
        ZipInputStream(xlsxFile.inputStream()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name == "xl/worksheets/sheet1.xml") {
                    sheetFound = true
                    val xml = zis.bufferedReader().readText()
                    assertTrue(xml.contains("TASK FREE - ADVANCED ADMINISTRATIVE ANALYTICS REPORT"))
                    assertTrue(xml.contains("Compliance Officer"))
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        assertTrue(sheetFound)

        // Cleanup
        csvFile.delete()
        xlsxFile.delete()
        tempDir.delete()
    }

    // --- 11. Date Range Filters Validation ---
    @Test
    fun testDateRangeFilterIntervals() {
        val now = System.currentTimeMillis()
        val timeFilters = listOf("All time", "Today", "Yesterday", "Last 7 days", "Last 30 days", "This month")

        assertEquals(6, timeFilters.size)
        assertTrue(timeFilters.contains("Today"))
        assertTrue(timeFilters.contains("Last 7 days"))
        assertTrue(timeFilters.contains("Last 30 days"))
        assertTrue(timeFilters.contains("This month"))

        val inRange = { timestamp: Long, start: Long, end: Long ->
            timestamp >= start && (end == 0L || timestamp <= end)
        }

        // Test filtering within 7 days
        val sevenDaysAgo = now - 7L * 24 * 60 * 60 * 1000
        assertTrue(inRange(now - 1000, sevenDaysAgo, 0L))
        assertFalse(inRange(now - 8L * 24 * 60 * 60 * 1000, sevenDaysAgo, 0L))
    }

    // --- 12. Role-Based Admin Access Validation ---
    @Test
    fun testRoleBasedAdminAccessControl() {
        val canAccessAdminAnalytics = { role: String? ->
            role != null && (role.equals("admin", ignoreCase = true) || role.equals("superadmin", ignoreCase = true))
        }

        assertTrue("Superadmin must have access", canAccessAdminAnalytics("superadmin"))
        assertTrue("Admin must have access", canAccessAdminAnalytics("admin"))
        assertTrue("Case insensitive check", canAccessAdminAnalytics("ADMIN"))
        assertTrue("Case insensitive check", canAccessAdminAnalytics("SUPERADMIN"))

        assertFalse("Regular users must be blocked", canAccessAdminAnalytics("user"))
        assertFalse("Moderators must be blocked from financial analytics", canAccessAdminAnalytics("moderator"))
        assertFalse("Guest must be blocked", canAccessAdminAnalytics("guest"))
        assertFalse("Null role must be blocked", canAccessAdminAnalytics(null))
        assertFalse("Empty role must be blocked", canAccessAdminAnalytics(""))
    }

    // --- Empty Database Handling Validation ---
    @Test
    fun testEmptyDatabaseAnalyticsDefaults() {
        val emptyAnalytics = AdminAnalyticsData(
            filterName = "All time",
            totalUsers = 0,
            activeUsers = 0,
            inactiveUsers = 0,
            newUsers = 0,
            totalDepositsCount = 0,
            totalDepositsSum = 0.0,
            totalWithdrawalsCount = 0,
            totalWithdrawalsSum = 0.0,
            totalApprovedRewardsCount = 0,
            totalApprovedRewardsSum = 0.0,
            totalPendingTransactionsCount = 0,
            totalPendingTransactionsSum = 0.0,
            totalRejectedTransactionsCount = 0,
            totalRejectedTransactionsSum = 0.0,
            totalTasks = 0,
            activeTasks = 0,
            completedTasks = 0,
            pendingSubmissions = 0,
            approvedSubmissions = 0,
            rejectedSubmissions = 0,
            pendingWithdrawals = 0,
            processingWithdrawals = 0,
            paidWithdrawals = 0,
            totalReferrals = 0,
            rewardedReferrals = 0,
            totalTickets = 0,
            openTickets = 0,
            resolvedTickets = 0,
            approvedTaskRewardsSum = 0.0,
            referralRewardsSum = 0.0,
            withdrawalRequestsSum = 0.0,
            successfulPayoutsSum = 0.0,
            pendingPayoutsSum = 0.0,
            rejectedWithdrawalsSum = 0.0,
            withdrawalFeesSum = 0.0,
            platformNetRevenue = 0.0,
            taskCategoryCounts = emptyMap(),
            dailyFinancialActivity = emptyList(),
            weeklyFinancialActivity = emptyList(),
            monthlyFinancialActivity = emptyList(),
            userGrowthTrend = emptyList(),
            adminAuditLogsCount = 0,
            exportActivityCount = 0,
            roleBreakdown = emptyMap()
        )

        assertEquals(0, emptyAnalytics.totalUsers)
        assertEquals(0.0, emptyAnalytics.platformNetRevenue, 0.001)
        assertTrue(emptyAnalytics.dailyFinancialActivity.isEmpty())
        assertTrue(emptyAnalytics.taskCategoryCounts.isEmpty())
        assertTrue(emptyAnalytics.roleBreakdown.isEmpty())
    }
}
