package com.example

import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TaskSubmissionEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.WalletEntity
import com.example.data.local.entity.WithdrawalEntity
import com.example.data.payment.GatewayConfigProvider
import com.example.data.payment.PaymentGatewayService
import com.example.util.AdminExportManager
import com.example.util.AntiFraudEngine
import com.example.util.SecurityUtils
import com.example.util.TaskModelValidator
import com.example.util.TransactionExportManager
import org.junit.Assert.*
import org.junit.Test
import java.nio.file.Files
import java.util.zip.ZipFile

/**
 * End-to-End Final Audit & Verification Suite for TASK FREE.
 * Validates gateway isolation, XLSX/CSV exports with spreadsheet injection defense,
 * null-user fallback safety, RBAC admin gating, anti-fraud checks, and HMAC verification.
 */
class EndToEndCompletionVerificationTest {

    private fun makeAdmin(
        id: String = "USR-ADMIN-01",
        role: String = "admin",
        status: String = "ACTIVE"
    ) = UserEntity(
        id = id,
        fullName = "System Administrator",
        email = "admin@taskfree.ng",
        phone = "08012345678",
        passwordHash = "sensitive_hash_value",
        salt = "sensitive_salt_value",
        role = role,
        referralCode = "ADMIN01",
        status = status
    )

    private fun makeEarner(
        id: String = "USR-EARNER-10",
        status: String = "ACTIVE"
    ) = UserEntity(
        id = id,
        fullName = "=cmd|' /C calc'!A0",
        email = "earner10@example.com",
        phone = "08099887766",
        passwordHash = "earner_hash",
        salt = "earner_salt",
        role = "user",
        referralCode = "EARN10",
        status = status
    )

    @Test
    fun gatewayConfigProvider_defaultsToSafeNonLiveModeWhenSecretsUnconfigured() {
        val config = GatewayConfigProvider.currentConfig()
        assertEquals("Paystack / NIBSS Direct", config.providerName)
        if (!config.hasSecretKey) {
            assertFalse("Unconfigured gateway must never be live mode", config.isLiveMode)
            assertEquals("NOT CONFIGURED", config.environmentLabel)
        } else if (!config.isLiveMode) {
            assertEquals("SANDBOX", config.environmentLabel)
        }
    }

    @Test
    fun paymentGatewayService_classifiesSandboxVsLiveAndEnforcesMinimumTransfer() {
        val sandboxConfig = PaymentGatewayService.getGatewayConfig(
            secretKey = "sk_test_mock_key_value",
            publicKey = "pk_test_mock_key_value",
            webhookSecret = null
        )
        assertFalse(sandboxConfig.isLiveMode)
        assertEquals("SANDBOX", sandboxConfig.environmentLabel)
        assertTrue(sandboxConfig.hasSecretKey)
        assertFalse(sandboxConfig.hasWebhookSecret)

        val liveConfig = PaymentGatewayService.getGatewayConfig(
            secretKey = "sk_live_configured_via_secret",
            publicKey = "pk_live_configured_via_secret",
            webhookSecret = "whsec_configured"
        )
        assertTrue(liveConfig.isLiveMode)
        assertEquals("LIVE", liveConfig.environmentLabel)
        assertTrue(liveConfig.hasWebhookSecret)

        val validWithdrawal = WithdrawalEntity(
            id = "WD-90001",
            userId = "USR-EARNER-10",
            userName = "Ada Okafor",
            bankCode = "058152",
            bankName = "GTBank",
            accountNumber = "0123456789",
            accountName = "ADA OKAFOR",
            amount = 5000.0,
            fee = 50.0,
            netAmount = 4950.0,
            status = "Pending"
        )
        val transferResult = PaymentGatewayService.initiateTransfer(
            withdrawal = validWithdrawal,
            isLiveMode = false,
            minWithdrawal = 2000.0
        )
        assertTrue(transferResult.isSuccess)
        val initiation = transferResult.getOrThrow()
        assertTrue(initiation.isSandbox)
        assertTrue(initiation.transferReference.startsWith("TRF-TRF-SBX") || initiation.transferReference.contains("SBX"))

        val belowMinWithdrawal = validWithdrawal.copy(amount = 500.0, netAmount = 450.0)
        val rejectedResult = PaymentGatewayService.initiateTransfer(
            withdrawal = belowMinWithdrawal,
            isLiveMode = false,
            minWithdrawal = 2000.0
        )
        assertTrue(rejectedResult.isFailure)
    }

    @Test
    fun paymentGatewayService_resolvesTenDigitAccountAndRejectsMalformedNumbers() {
        val valid = PaymentGatewayService.resolveAccountName("090267", "0123456734", "Fallback Name")
        assertTrue(valid.isSuccess)
        assertEquals("FATIMA BELLO", valid.getOrThrow().accountName)

        val invalid = PaymentGatewayService.resolveAccountName("090267", "12345", "Fallback")
        assertTrue(invalid.isFailure)
    }

    @Test
    fun adminExportManager_exportsSubmissionsToValidOpenXmlXlsxAndSanitizesFormulas() {
        val admin = makeAdmin()
        val tempDir = Files.createTempDirectory("taskfree_sub_xlsx_test").toFile()
        try {
            val submissions = listOf(
                TaskSubmissionEntity(
                    id = "TF-SUB-1001",
                    taskId = "TSK-ALPHA01",
                    taskTitle = "+1+1 Survey Verification",
                    userId = "USR-EARNER-10",
                    userFullName = "=CMD|'/C calc'!A0",
                    userEmail = "earner@test.ng",
                    rewardAmount = 1500.0,
                    textAnswer = "  =HYPERLINK(\"http://evil.example\",\"click\")",
                    proofAttachment = "proof.png",
                    notes = "@SUM(A1:A2)",
                    status = "Approved",
                    startedAt = 1699999950000L,
                    submittedAt = 1700000000000L,
                    reviewedAt = 1700000500000L,
                    reviewedByAdminId = admin.id,
                    completionDurationSeconds = 45
                )
            )

            val xlsxFile = AdminExportManager.exportSubmissionsToXlsxFile(
                outputDir = tempDir,
                adminUser = admin,
                submissions = submissions,
                filterDescription = "View: All Submissions"
            )

            assertTrue(xlsxFile.exists())
            assertTrue(xlsxFile.length() > 0L)

            ZipFile(xlsxFile).use { zip ->
                assertNotNull(zip.getEntry("[Content_Types].xml"))
                assertNotNull(zip.getEntry("_rels/.rels"))
                assertNotNull(zip.getEntry("xl/workbook.xml"))
                val sheetEntry = zip.getEntry("xl/worksheets/sheet1.xml")
                assertNotNull(sheetEntry)

                val sheetXml = zip.getInputStream(sheetEntry).bufferedReader().use { it.readText() }
                assertTrue(sheetXml.contains("TF-SUB-1001"))
                assertTrue("Formula starting with + must be apostrophe-escaped", sheetXml.contains("&apos;+1+1 Survey Verification"))
                assertTrue("Formula starting with = must be apostrophe-escaped", sheetXml.contains("&apos;=CMD|"))
                assertTrue("Leading whitespace before = must be apostrophe-escaped", sheetXml.contains("&apos;  =HYPERLINK"))
                assertFalse("Sensitive password hashes must never appear", sheetXml.contains("sensitive_hash_value"))
                assertFalse("Sensitive salts must never appear", sheetXml.contains("sensitive_salt_value"))
            }
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun adminExportManager_auditLogXlsxAndCsvNeverExposeSecretsAndSanitizeCsv() {
        val admin = makeAdmin()
        val earner = makeEarner()
        val usersCsv = AdminExportManager.generateUsersCsv(admin, listOf(admin, earner), "All Users")
        assertFalse(usersCsv.contains("sensitive_hash_value"))
        assertFalse(usersCsv.contains("sensitive_salt_value"))
        assertFalse(usersCsv.contains("earner_hash"))
        assertTrue(usersCsv.contains("\"'=cmd|' /C calc'!A0\""))

        val logs = listOf(
            AuditLogEntity(
                id = "AUD-777",
                adminUserId = admin.id,
                adminName = admin.fullName,
                userId = earner.id,
                action = "SUBMISSION_RESUBMITTED",
                targetEntity = "TaskSubmission",
                targetId = "TF-SUB-1001",
                transactionReference = "REF-777",
                previousStatus = "More Information Required",
                newStatus = "Under Review",
                reason = "-cmd_injection",
                details = "\t=formula_in_tab",
                timestamp = 1700000000000L
            )
        )
        val logsCsv = AdminExportManager.generateAuditLogsCsv(admin, logs, "All")
        assertTrue(logsCsv.contains("\"'-cmd_injection\""))
        assertTrue(logsCsv.contains("\"'\t=formula_in_tab\""))
    }

    @Test
    fun transactionExportManager_nullUserUsesNeutralFallbackAndEscapesFormulaPrefixes() {
        val wallet = WalletEntity(
            userId = "USR-99",
            availableBalance = 4200.0,
            pendingBalance = 500.0,
            totalEarned = 8200.0,
            totalWithdrawn = 3500.0
        )
        val transactions = listOf(
            TransactionEntity(
                id = "TXN-1",
                userId = "USR-99",
                type = "TASK_REWARD",
                amount = 1200.0,
                status = "Completed",
                referenceId = "=SUM(A1:A5)",
                description = "  =IMPORTXML(\"http://example.com\")",
                createdAt = 1700000000000L
            )
        )

        val csv = TransactionExportManager.generateCsvContent(
            user = null,
            wallet = wallet,
            transactions = transactions
        )
        assertTrue(csv.contains("\"Earner Name\",\"Guest Earner\""))
        assertTrue(csv.contains("\"Email\",\"N/A\""))
        assertTrue(csv.contains("\"Phone\",\"N/A\""))
        assertFalse("Must not leak hardcoded Shurabil demo profile when user is null", csv.contains("Shurabil"))
        assertTrue(csv.contains("\"'=SUM(A1:A5)\""))
        assertTrue(csv.contains("\"'  =IMPORTXML"))
    }

    @Test
    fun taskModelValidator_enforcesStrictActiveAdminRbacAndDuplicatePrevention() {
        val activeAdmin = makeAdmin(role = "admin", status = "ACTIVE")
        val superAdmin = makeAdmin(role = "superadmin", status = "ACTIVE")
        val suspendedAdmin = makeAdmin(role = "admin", status = "SUSPENDED")
        val inactiveAdmin = makeAdmin(role = "superadmin", status = "INACTIVE")
        val regularUser = makeEarner(status = "ACTIVE")

        assertTrue(TaskModelValidator.isAuthorizedAdmin(activeAdmin))
        assertTrue(TaskModelValidator.isAuthorizedAdmin(superAdmin))
        assertFalse(TaskModelValidator.isAuthorizedAdmin(suspendedAdmin))
        assertFalse(TaskModelValidator.isAuthorizedAdmin(inactiveAdmin))
        assertFalse(TaskModelValidator.isAuthorizedAdmin(regularUser))
        assertFalse(TaskModelValidator.isAuthorizedAdmin(null))

        val task = TaskEntity(
            id = "TSK-UNIQUE-1",
            title = "App Usability Review",
            description = "Review onboarding clarity.",
            category = "Testing",
            reward = 750.0,
            estimatedMinutes = 5,
            requirements = "Submit feedback",
            instructions = "Open screen and document findings",
            proofRequirements = "Screenshot",
            deadline = System.currentTimeMillis() + 86_400_000L,
            totalSlots = 20,
            completedSlots = 0,
            taskStatus = TaskEntity.STATUS_ACTIVE,
            allowMultipleSubmissions = false
        )

        // Regular user cannot create task
        assertTrue(
            TaskModelValidator.validateTaskForPersistence(
                task = task,
                adminUser = regularUser,
                isNewTask = true
            ).isFailure
        )

        // Duplicate approved submission blocked when allowMultipleSubmissions = false
        val existingApproved = listOf(
            TaskSubmissionEntity(
                id = "TF-SUB-500",
                taskId = task.id,
                taskTitle = task.title,
                userId = regularUser.id,
                userFullName = regularUser.fullName,
                userEmail = regularUser.email,
                rewardAmount = task.reward,
                textAnswer = "Completed",
                proofAttachment = "proof.png",
                status = "Approved",
                startedAt = System.currentTimeMillis() - 60_000L,
                submittedAt = System.currentTimeMillis()
            )
        )
        val duplicateCheck = TaskModelValidator.validateTaskSubmission(
            task = task,
            user = regularUser,
            existingUserSubmissionsForTask = existingApproved,
            textAnswer = "Second try",
            proofAttachment = "proof2.png"
        )
        assertTrue(duplicateCheck.isFailure)
    }

    @Test
    fun securityUtilsAndAntiFraudEngine_validatePasswordHashesHmacAndBotSpeedLimits() {
        val salt = SecurityUtils.generateSalt()
        val hash = SecurityUtils.hashPassword("TaskFree@2026", salt)
        assertTrue(SecurityUtils.verifyPassword("TaskFree@2026", salt, hash))
        assertFalse(SecurityUtils.verifyPassword("WrongPassword", salt, hash))

        assertEquals("******6789", SecurityUtils.maskAccountNumber("0123456789"))

        val payload = "{\"event\":\"transfer.success\",\"data\":{\"reference\":\"WD-90001\"}}"
        val secret = "whsec_unit_test_secret"
        val validSig = SecurityUtils.computeHmacSha512(payload, secret)
        assertTrue(SecurityUtils.verifyHmacSignature(payload, validSig, secret))
        assertFalse(SecurityUtils.verifyHmacSignature(payload, "tampered_sig", secret))
        assertFalse(SecurityUtils.verifyHmacSignature(payload, "", secret))

        val botSubmission = AntiFraudEngine.evaluateSubmission(
            minDurationSeconds = 60,
            actualDurationSeconds = 5,
            textAnswer = "Legitimate response",
            hasAttachment = true
        )
        assertTrue(botSubmission.isSuspicious)

        val validSubmission = AntiFraudEngine.evaluateSubmission(
            minDurationSeconds = 60,
            actualDurationSeconds = 65,
            textAnswer = "Completed all steps cleanly",
            hasAttachment = true
        )
        assertFalse(validSubmission.isSuspicious)
    }
}
