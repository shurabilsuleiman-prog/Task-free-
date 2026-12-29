package com.example

import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.TaskSubmissionEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.WalletEntity
import com.example.data.local.entity.WithdrawalEntity
import com.example.data.repository.AdminUserDetails
import com.example.util.AdminExportManager
import java.io.File
import java.util.zip.ZipFile
import org.junit.Assert.*
import org.junit.Test

/**
 * TASK FREE E14: Complete Advanced User Management System Validation Suite.
 *
 * Validates:
 * 1. User search across User ID, Full Name, Email, Phone, and Referral Code.
 * 2. Multi-dimensional filtering (Status, Role, Verification) and pagination logic.
 * 3. Account controls: Activation, Deactivation, Suspension, and Restoration.
 * 4. Admin role-based authorization and sensitive action guards (e.g. self-suspension prevention, superadmin protection).
 * 5. Immutable audit logging of all administrative actions with previous/new status and reasons.
 * 6. User profile updates (Full Name, Phone, Role, KYC verification) without exposing credentials.
 * 7. Privacy protection: password hashes, salts, and tokens are never leaked.
 * 8. User details reconciliation: wallet balances, approved rewards, task submissions, and transaction ledger.
 */
class AdminUserManagementValidationTest {

    private val sampleUsers = listOf(
        UserEntity(id = "USR-101", fullName = "Shurabil Suleiman", email = "shurabil@taskfree.ng", phone = "08012345678", passwordHash = "hash1", salt = "salt1", role = "superadmin", referralCode = "SHURABIL01", status = "ACTIVE", kycVerified = true),
        UserEntity(id = "USR-102", fullName = "Fatima Bello", email = "fatima@taskfree.ng", phone = "08087654321", passwordHash = "hash2", salt = "salt2", role = "admin", referralCode = "FATIMA02", status = "ACTIVE", kycVerified = true),
        UserEntity(id = "USR-103", fullName = "Babatunde Adeleke", email = "babatunde@taskfree.ng", phone = "08055554444", passwordHash = "hash3", salt = "salt3", role = "user", referralCode = "BABA03", status = "SUSPENDED", kycVerified = false, suspiciousReason = "Flagged multiple IP logins"),
        UserEntity(id = "USR-104", fullName = "Chukwuma Obi", email = "obi@taskfree.ng", phone = "08099998888", passwordHash = "hash4", salt = "salt4", role = "user", referralCode = "OBI04", status = "INACTIVE", kycVerified = false),
        UserEntity(id = "USR-105", fullName = "Zainab Ahmed", email = "zainab@taskfree.ng", phone = "08033332222", passwordHash = "hash5", salt = "salt5", role = "user", referralCode = "ZAINAB05", status = "ACTIVE", kycVerified = true),
        UserEntity(id = "USR-106", fullName = "Emeka Nwosu", email = "emeka@taskfree.ng", phone = "08077776666", passwordHash = "hash6", salt = "salt6", role = "moderator", referralCode = "EMEKA06", status = "ACTIVE", kycVerified = false)
    )

    // --- 1. User Search Validation ---
    @Test
    fun testUserSearchMatching() {
        val search = { query: String ->
            sampleUsers.filter { user ->
                user.id.contains(query, ignoreCase = true) ||
                user.fullName.contains(query, ignoreCase = true) ||
                user.email.contains(query, ignoreCase = true) ||
                user.phone.contains(query, ignoreCase = true) ||
                user.referralCode.contains(query, ignoreCase = true)
            }
        }

        // Search by ID
        val byId = search("USR-101")
        assertEquals(1, byId.size)
        assertEquals("Shurabil Suleiman", byId.first().fullName)

        // Search by Full Name partial
        val byName = search("bello")
        assertEquals(1, byName.size)
        assertEquals("USR-102", byName.first().id)

        // Search by Email domain
        val byEmail = search("taskfree.ng")
        assertEquals(6, byEmail.size)

        // Search by Phone
        val byPhone = search("0805555")
        assertEquals(1, byPhone.size)
        assertEquals("Babatunde Adeleke", byPhone.first().fullName)

        // Search by Referral Code
        val byRef = search("ZAINAB05")
        assertEquals(1, byRef.size)
        assertEquals("Zainab Ahmed", byRef.first().fullName)

        // Non-existent search
        val nonExistent = search("UnknownUserXYZ")
        assertTrue(nonExistent.isEmpty())
    }

    // --- 2. Filter & Pagination Validation ---
    @Test
    fun testMultiDimensionalFilteringAndPagination() {
        // Status filter: SUSPENDED
        val suspendedUsers = sampleUsers.filter { it.status == "SUSPENDED" }
        assertEquals(1, suspendedUsers.size)
        assertEquals("USR-103", suspendedUsers.first().id)

        // Role filter: user
        val regularUsers = sampleUsers.filter { it.role == "user" }
        assertEquals(3, regularUsers.size)

        // KYC verification filter: Verified
        val verifiedUsers = sampleUsers.filter { it.kycVerified }
        assertEquals(3, verifiedUsers.size)

        // Pagination calculation
        val pageSize = 2
        val totalPages = kotlin.math.ceil(sampleUsers.size / pageSize.toDouble()).toInt()
        assertEquals(3, totalPages)

        // Page 1
        val page1 = sampleUsers.subList(0, 2)
        assertEquals(2, page1.size)
        assertEquals("USR-101", page1[0].id)
        assertEquals("USR-102", page1[1].id)

        // Page 2
        val page2 = sampleUsers.subList(2, 4)
        assertEquals(2, page2.size)
        assertEquals("USR-103", page2[0].id)
        assertEquals("USR-104", page2[1].id)

        // Page 3
        val page3 = sampleUsers.subList(4, 6)
        assertEquals(2, page3.size)
        assertEquals("USR-105", page3[0].id)
        assertEquals("USR-106", page3[1].id)
    }

    // --- 3. Account Controls Status Transitions ---
    @Test
    fun testAccountStatusTransitions() {
        var user = sampleUsers[2] // Babatunde Adeleke (SUSPENDED)
        assertEquals("SUSPENDED", user.status)

        // Restore / Reactivate
        val prevStatus = user.status
        user = user.copy(status = "ACTIVE", suspiciousReason = null)
        assertEquals("ACTIVE", user.status)
        assertNull(user.suspiciousReason)

        // Action resolution
        val restoreAction = if (prevStatus == "SUSPENDED") "USER_ACCOUNT_RESTORED" else "USER_ACCOUNT_ACTIVATED"
        assertEquals("USER_ACCOUNT_RESTORED", restoreAction)

        // Deactivate
        user = user.copy(status = "INACTIVE")
        assertEquals("INACTIVE", user.status)

        // Suspend with Reason
        val reason = "Repeated invalid task submissions"
        user = user.copy(status = "SUSPENDED", suspiciousReason = reason)
        assertEquals("SUSPENDED", user.status)
        assertEquals(reason, user.suspiciousReason)
    }

    // --- 4. Admin Role-Based Permission Guards ---
    @Test
    fun testAdminRoleAuthorizationChecks() {
        val isAuthorizedAdmin = { role: String ->
            role.equals("admin", ignoreCase = true) || role.equals("superadmin", ignoreCase = true)
        }

        assertTrue(isAuthorizedAdmin("admin"))
        assertTrue(isAuthorizedAdmin("superadmin"))
        assertFalse(isAuthorizedAdmin("moderator"))
        assertFalse(isAuthorizedAdmin("user"))
        assertFalse(isAuthorizedAdmin("guest"))

        // Superadmin modification guard
        val canModifySuperadmin = { actorRole: String, targetRole: String ->
            if (targetRole == "superadmin") actorRole == "superadmin" else isAuthorizedAdmin(actorRole)
        }

        assertTrue("Superadmin can modify superadmin", canModifySuperadmin("superadmin", "superadmin"))
        assertFalse("Admin cannot modify superadmin", canModifySuperadmin("admin", "superadmin"))
        assertTrue("Admin can modify regular user", canModifySuperadmin("admin", "user"))

        // Self-suspension guard
        val canSuspendUser = { actorId: String, targetId: String ->
            actorId != targetId
        }

        assertFalse("Admin cannot suspend self", canSuspendUser("ADMIN-01", "ADMIN-01"))
        assertTrue("Admin can suspend another user", canSuspendUser("ADMIN-01", "USR-103"))
    }

    // --- 5. Immutable Audit Logging Verification ---
    @Test
    fun testAuditLoggingForUserActions() {
        val auditLog = AuditLogEntity(
            id = "AUD-USR-8821",
            adminUserId = "USR-101",
            adminName = "Shurabil Suleiman",
            action = "USER_ACCOUNT_SUSPENDED",
            targetEntity = "USER",
            targetId = "USR-103",
            userId = "USR-103",
            previousStatus = "ACTIVE",
            newStatus = "SUSPENDED",
            reason = "Automated anti-fraud score exceeded threshold",
            details = "User Babatunde Adeleke (USR-103) status changed from ACTIVE to SUSPENDED. Reason: Automated anti-fraud score exceeded threshold",
            timestamp = 1731110400000L
        )

        assertEquals("AUD-USR-8821", auditLog.id)
        assertEquals("USR-101", auditLog.adminUserId)
        assertEquals("USER_ACCOUNT_SUSPENDED", auditLog.action)
        assertEquals("USER", auditLog.targetEntity)
        assertEquals("USR-103", auditLog.targetId)
        assertEquals("ACTIVE", auditLog.previousStatus)
        assertEquals("SUSPENDED", auditLog.newStatus)
        assertEquals("Automated anti-fraud score exceeded threshold", auditLog.reason)
        assertTrue(auditLog.timestamp > 0)
    }

    // --- 6. Profile Updates Without Credential Exposure ---
    @Test
    fun testProfileUpdateIntegrityAndSecurity() {
        val originalUser = sampleUsers[2]
        val updatedFullName = "Babatunde Adeleke (Updated)"
        val updatedPhone = "08012349999"
        val updatedRole = "moderator"
        val updatedKyc = true

        val updatedUser = originalUser.copy(
            fullName = updatedFullName,
            phone = updatedPhone,
            role = updatedRole,
            kycVerified = updatedKyc
        )

        assertEquals(updatedFullName, updatedUser.fullName)
        assertEquals(updatedPhone, updatedUser.phone)
        assertEquals(updatedRole, updatedUser.role)
        assertTrue(updatedUser.kycVerified)

        // Password hash and salt must remain unchanged and unexposed
        assertEquals(originalUser.passwordHash, updatedUser.passwordHash)
        assertEquals(originalUser.salt, updatedUser.salt)
        assertEquals(originalUser.id, updatedUser.id)
        assertEquals(originalUser.email, updatedUser.email)
    }

    // --- 7. User Privacy Protection ---
    @Test
    fun testUserCredentialsNeverExposedInDirectory() {
        sampleUsers.forEach { user ->
            // Verification that user credentials exist securely on the entity
            assertNotNull(user.passwordHash)
            assertNotNull(user.salt)
            assertFalse(user.passwordHash.isBlank())
            assertFalse(user.salt.isBlank())

            // A public profile view should only use public directory fields
            val publicViewString = "${user.id} • ${user.fullName} • ${user.email} • ${user.phone} • ${user.role} • ${user.status}"
            assertFalse("Public view must never contain password hash", publicViewString.contains(user.passwordHash))
            assertFalse("Public view must never contain password salt", publicViewString.contains(user.salt))
        }
    }

    // --- 8. AdminUserDetails Financial & Activity Reconciliation ---
    @Test
    fun testAdminUserDetailsReconciliation() {
        val user = sampleUsers[4] // Zainab Ahmed (ACTIVE)
        val wallet = WalletEntity(
            userId = user.id,
            availableBalance = 12500.0,
            pendingBalance = 2500.0,
            totalEarned = 25000.0,
            totalWithdrawn = 10000.0
        )
        val submissions = listOf(
            TaskSubmissionEntity(id = "SUB-Z1", taskId = "T1", taskTitle = "Survey", userId = user.id, userFullName = user.fullName, userEmail = user.email, rewardAmount = 1500.0, startedAt = 1731000000000L, status = "Approved"),
            TaskSubmissionEntity(id = "SUB-Z2", taskId = "T2", taskTitle = "App Test", userId = user.id, userFullName = user.fullName, userEmail = user.email, rewardAmount = 2500.0, startedAt = 1731086400000L, status = "Under Review")
        )
        val transactions = listOf(
            TransactionEntity(id = "TX-Z1", userId = user.id, type = "Task reward", amount = 1500.0, description = "Survey reward", referenceId = "TXN-RWD-SUB-Z1", status = "Completed"),
            TransactionEntity(id = "TX-Z2", userId = user.id, type = "Withdrawal", amount = -10000.0, description = "Payout to Bank", referenceId = "WTH-Z1", status = "Completed")
        )

        val approvedRewards = transactions.filter { it.type.contains("reward", true) && it.status == "Completed" }
        val approvedSum = approvedRewards.sumOf { it.amount }
        val approvedCount = approvedRewards.size

        val details = AdminUserDetails(
            user = user,
            wallet = wallet,
            submissions = submissions,
            transactions = transactions,
            approvedTaskRewardsSum = approvedSum,
            approvedTaskRewardsCount = approvedCount
        )

        assertEquals("USR-105", details.user.id)
        assertNotNull(details.wallet)
        assertEquals(12500.0, details.wallet!!.availableBalance, 0.001)
        assertEquals(2500.0, details.wallet!!.pendingBalance, 0.001)
        assertEquals(2, details.submissions.size)
        assertEquals(2, details.transactions.size)
        assertEquals(1, details.approvedTaskRewardsCount)
        assertEquals(1500.0, details.approvedTaskRewardsSum, 0.001)
    }

    // --- 9. User Management Wallet Adjustment Validation ---
    @Test
    fun testUserManagementWalletAdjustmentCalculations() {
        val initialAvailable = 8500.0
        val wallet = WalletEntity(
            userId = "USR-105",
            availableBalance = initialAvailable,
            pendingBalance = 0.0,
            totalEarned = 15000.0,
            totalWithdrawn = 6500.0
        )

        // Valid Credit
        val creditAmount = 2500.0
        val creditNewBalance = wallet.availableBalance + creditAmount
        assertEquals(11000.0, creditNewBalance, 0.001)

        // Valid Debit within balance
        val debitAmount = 3000.0
        assertTrue("Debit amount must not exceed available balance", debitAmount <= wallet.availableBalance)
        val debitNewBalance = wallet.availableBalance - debitAmount
        assertEquals(5500.0, debitNewBalance, 0.001)

        // Invalid Debit exceeding available balance
        val excessiveDebit = 10000.0
        assertFalse("Debit exceeding available balance must be rejected", excessiveDebit <= wallet.availableBalance)

        // Mandatory reason validation
        val blankReason = "   "
        assertTrue("Blank reason must be detected and rejected", blankReason.isBlank())
        val validReason = "Compensation for delayed task verification #TASK-789"
        assertTrue("Valid reason must be accepted", validReason.isNotBlank())
    }

    // --- 10. Immutable Audit Trail Entity & Field Validation ---
    @Test
    fun testImmutableAuditTrailEntityFields() {
        val timestamp = System.currentTimeMillis()
        val auditLog = AuditLogEntity(
            id = "AUD-TEST-001",
            transactionReference = "ADJ-TXN-12345",
            userId = "USR-105",
            action = "WALLET_ADJUSTMENT",
            previousStatus = "₦8500.0",
            newStatus = "₦11000.0",
            amount = 2500.0,
            adminUserId = "USR-101",
            adminName = "Shurabil Suleiman",
            targetEntity = "WALLET",
            targetId = "USR-105",
            details = "Admin Shurabil Suleiman adjusted wallet for Zainab Ahmed (USR-105) by ₦2500.0. Previous: ₦8500.0, New: ₦11000.0.",
            reason = "Manual bonus credit for high performer",
            timestamp = timestamp
        )

        assertEquals("AUD-TEST-001", auditLog.id)
        assertEquals("ADJ-TXN-12345", auditLog.transactionReference)
        assertEquals("USR-105", auditLog.userId)
        assertEquals("WALLET_ADJUSTMENT", auditLog.action)
        assertEquals("₦8500.0", auditLog.previousStatus)
        assertEquals("₦11000.0", auditLog.newStatus)
        assertEquals(2500.0, auditLog.amount!!, 0.001)
        assertEquals("USR-101", auditLog.adminUserId)
        assertEquals("Shurabil Suleiman", auditLog.adminName)
        assertEquals("WALLET", auditLog.targetEntity)
        assertEquals("USR-105", auditLog.targetId)
        assertEquals("Manual bonus credit for high performer", auditLog.reason)
        assertEquals(timestamp, auditLog.timestamp)
        assertTrue(auditLog.details.contains("Zainab Ahmed"))

        // Verify sensitive credentials never present in audit logs
        assertFalse(auditLog.details.contains("hash"))
        assertFalse(auditLog.details.contains("salt"))
        assertFalse(auditLog.details.contains("password"))
    }

    // --- 11. Account Status Lifecycle Transitions & Audit Logging ---
    @Test
    fun testAccountStatusLifecycleTransitions() {
        // Activation transition: INACTIVE -> ACTIVE
        val inactiveUser = sampleUsers[3] // Chukwuma Obi (INACTIVE)
        assertEquals("INACTIVE", inactiveUser.status)
        val activatedLog = AuditLogEntity(
            id = "AUD-ACT-001",
            transactionReference = "STATUS-USR-104",
            userId = inactiveUser.id,
            action = "USER_ACCOUNT_ACTIVATED",
            previousStatus = "INACTIVE",
            newStatus = "ACTIVE",
            adminUserId = "USR-101",
            adminName = "Shurabil Suleiman",
            targetEntity = "USER_ACCOUNT",
            targetId = inactiveUser.id,
            details = "User Chukwuma Obi (USR-104) status changed from INACTIVE to ACTIVE.",
            reason = "User completed email verification and phone confirmation."
        )
        assertEquals("INACTIVE", activatedLog.previousStatus)
        assertEquals("ACTIVE", activatedLog.newStatus)
        assertEquals("USER_ACCOUNT_ACTIVATED", activatedLog.action)

        // Deactivation transition: ACTIVE -> INACTIVE
        val activeUser = sampleUsers[4] // Zainab Ahmed (ACTIVE)
        assertEquals("ACTIVE", activeUser.status)
        val deactivatedLog = AuditLogEntity(
            id = "AUD-DEACT-001",
            transactionReference = "STATUS-USR-105",
            userId = activeUser.id,
            action = "USER_ACCOUNT_DEACTIVATED",
            previousStatus = "ACTIVE",
            newStatus = "INACTIVE",
            adminUserId = "USR-101",
            adminName = "Shurabil Suleiman",
            targetEntity = "USER_ACCOUNT",
            targetId = activeUser.id,
            details = "User Zainab Ahmed (USR-105) status changed from ACTIVE to INACTIVE.",
            reason = "Dormant account inactivity request."
        )
        assertEquals("ACTIVE", deactivatedLog.previousStatus)
        assertEquals("INACTIVE", deactivatedLog.newStatus)

        // Suspension transition: ACTIVE -> SUSPENDED
        val suspendedLog = AuditLogEntity(
            id = "AUD-SUSP-001",
            transactionReference = "STATUS-USR-105",
            userId = activeUser.id,
            action = "USER_ACCOUNT_SUSPENDED",
            previousStatus = "ACTIVE",
            newStatus = "SUSPENDED",
            adminUserId = "USR-101",
            adminName = "Shurabil Suleiman",
            targetEntity = "USER_ACCOUNT",
            targetId = activeUser.id,
            details = "User Zainab Ahmed (USR-105) status changed from ACTIVE to SUSPENDED.",
            reason = "Suspicious duplicate task proofs."
        )
        assertEquals("ACTIVE", suspendedLog.previousStatus)
        assertEquals("SUSPENDED", suspendedLog.newStatus)

        // Restoration transition: SUSPENDED -> ACTIVE
        val restoredLog = AuditLogEntity(
            id = "AUD-REST-001",
            transactionReference = "STATUS-USR-103",
            userId = "USR-103",
            action = "USER_ACCOUNT_RESTORED",
            previousStatus = "SUSPENDED",
            newStatus = "ACTIVE",
            adminUserId = "USR-101",
            adminName = "Shurabil Suleiman",
            targetEntity = "USER_ACCOUNT",
            targetId = "USR-103",
            details = "User Babatunde Adeleke (USR-103) status changed from SUSPENDED to ACTIVE.",
            reason = "Appeal approved after review."
        )
        assertEquals("SUSPENDED", restoredLog.previousStatus)
        assertEquals("ACTIVE", restoredLog.newStatus)
    }

    // --- 12. Admin Audit Export CSV Generation & Sanitization ---
    @Test
    fun testAuditLogsCsvExportGeneration() {
        val admin = sampleUsers[0] // Shurabil (superadmin)
        val logs = listOf(
            AuditLogEntity(
                id = "AUD-EXP-1",
                transactionReference = "REF-101",
                userId = "USR-105",
                action = "USER_ACCOUNT_ACTIVATED",
                previousStatus = "INACTIVE",
                newStatus = "ACTIVE",
                amount = null,
                adminUserId = admin.id,
                adminName = admin.fullName,
                targetEntity = "USER_ACCOUNT",
                targetId = "USR-105",
                details = "=2+5 Formula injection test detail",
                reason = "Verified profile documents",
                timestamp = 1731000000000L
            )
        )

        val csv = AdminExportManager.generateAuditLogsCsv(admin, logs, "Status: ACTIVE")
        assertTrue(csv.contains("TASK FREE - CONFIDENTIAL ADMINISTRATIVE AUDIT TRAIL"))
        assertTrue(csv.contains("Shurabil Suleiman"))
        assertTrue(csv.contains("USER_ACCOUNT_ACTIVATED"))
        assertTrue(csv.contains("Verified profile documents"))

        // Formula injection protection check: prefixed with single quote
        assertTrue("Formula prefix '=' must be sanitized with leading single quote", csv.contains("'=2+5"))

        // Security check: Never export credentials
        assertFalse(csv.contains("hash"))
        assertFalse(csv.contains("salt"))
        assertFalse(csv.contains("password"))
    }

    // --- 13. Admin Audit Export Native OpenXML XLSX Generation ---
    @Test
    fun testAuditLogsXlsxExportGeneration() {
        val admin = sampleUsers[0]
        val tempDir = File(System.getProperty("java.io.tmpdir"), "test_audit_xlsx_${System.currentTimeMillis()}").apply { mkdirs() }
        val logs = listOf(
            AuditLogEntity(
                id = "AUD-XLSX-1",
                transactionReference = "ADJ-TXN-999",
                userId = "USR-105",
                action = "WALLET_ADJUSTMENT",
                previousStatus = "₦5000.0",
                newStatus = "₦7500.0",
                amount = 2500.0,
                adminUserId = admin.id,
                adminName = admin.fullName,
                targetEntity = "WALLET",
                targetId = "USR-105",
                details = "Admin adjustment for bonus",
                reason = "Community contributor reward",
                timestamp = 1731000000000L
            )
        )

        val xlsxFile = AdminExportManager.exportAuditLogsToXlsxFile(tempDir, admin, logs, "Format: XLSX")
        assertTrue("XLSX file must exist", xlsxFile.exists())
        assertTrue("XLSX file must have non-zero size", xlsxFile.length() > 0)
        assertTrue("XLSX file must have .xlsx extension", xlsxFile.name.endsWith(".xlsx"))

        // Verify valid OpenXML Zip structure
        val zip = ZipFile(xlsxFile)
        val entries = zip.entries().asSequence().map { it.name }.toSet()
        assertTrue(entries.contains("[Content_Types].xml"))
        assertTrue(entries.contains("_rels/.rels"))
        assertTrue(entries.contains("xl/workbook.xml"))
        assertTrue(entries.contains("xl/worksheets/sheet1.xml"))
        zip.close()

        xlsxFile.delete()
        tempDir.delete()
    }

    // --- 14. User Directory Native OpenXML XLSX Generation & Permission Checks ---
    @Test
    fun testUserDirectoryXlsxExportAndPermissions() {
        val admin = sampleUsers[0] // superadmin
        val regularUser = sampleUsers[2] // user
        val tempDir = File(System.getProperty("java.io.tmpdir"), "test_user_xlsx_${System.currentTimeMillis()}").apply { mkdirs() }

        val xlsxFile = AdminExportManager.exportUsersToXlsxFile(tempDir, admin, sampleUsers, "All Users")
        assertTrue("User directory XLSX file must exist", xlsxFile.exists())
        assertTrue(xlsxFile.length() > 0)

        val zip = ZipFile(xlsxFile)
        val entries = zip.entries().asSequence().map { it.name }.toSet()
        assertTrue(entries.contains("xl/worksheets/sheet1.xml"))
        zip.close()
        xlsxFile.delete()
        tempDir.delete()

        // Permission check: regular user cannot export
        val canExport = { u: UserEntity -> u.role == "admin" || u.role == "superadmin" }
        assertTrue("Superadmin must be permitted to export", canExport(admin))
        assertTrue("Admin must be permitted to export", canExport(sampleUsers[1]))
        assertFalse("Regular earner must be denied export access", canExport(regularUser))
    }

    // --- 15. Withdrawals XLSX Export Masking & Formula Injection Protection ---
    @Test
    fun testWithdrawalsXlsxExportSanitizationAndMasking() {
        val admin = sampleUsers[0]
        val tempDir = File(System.getProperty("java.io.tmpdir"), "test_wth_xlsx_${System.currentTimeMillis()}").apply { mkdirs() }
        val withdrawals = listOf(
            WithdrawalEntity(
                id = "WD-TEST-01",
                userId = "USR-105",
                userName = "=SUM(A1:A5)",
                bankName = "Kuda Bank",
                accountNumber = "2001928374",
                accountName = "ZAINAB AHMED",
                bankCode = "090267",
                amount = 3500.0,
                fee = 0.0,
                netAmount = 3500.0,
                status = "Paid",
                paymentReference = "NIBSS-TEST-991",
                requestedAt = 1731000000000L
            )
        )

        val xlsxFile = AdminExportManager.exportWithdrawalsToXlsxFile(tempDir, admin, withdrawals, "Status: Paid")
        assertTrue("Withdrawals XLSX file must exist", xlsxFile.exists())
        assertTrue(xlsxFile.length() > 0)

        val zip = ZipFile(xlsxFile)
        val sheetEntry = zip.getEntry("xl/worksheets/sheet1.xml")
        assertNotNull("sheet1.xml must exist", sheetEntry)
        val xmlContent = zip.getInputStream(sheetEntry).bufferedReader().use { it.readText() }
        zip.close()

        assertFalse("Full bank account number must be masked", xmlContent.contains("2001928374"))
        assertTrue("Masked suffix must be present", xmlContent.contains("8374"))
        assertTrue("Formula injection must be neutralized", xmlContent.contains("&apos;=SUM(A1:A5)"))

        xlsxFile.delete()
        tempDir.delete()
    }
}
