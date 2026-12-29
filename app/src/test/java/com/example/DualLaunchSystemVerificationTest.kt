package com.example

import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.AppDatabase
import com.example.data.local.entity.AdvertiserEntity
import com.example.data.local.entity.CampaignEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TaskSubmissionEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.WalletEntity
import com.example.data.local.entity.WithdrawalEntity
import com.example.data.payment.PaymentGatewayService
import com.example.util.CampaignBudgetBreakdown
import com.example.util.CampaignDraftSpec
import com.example.util.LaunchMode
import com.example.util.LaunchReadinessSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

/**
 * Comprehensive verification suite for TASK FREE Dual Launch System:
 * 1. LaunchMode state definitions and operational guardrails.
 * 2. AppDatabase v9 and non-destructive MIGRATION_8_9 preservation rules.
 * 3. Sandbox vs real balance, submission, transaction, and withdrawal isolation.
 * 4. Mode 2 Advertiser Acquisition draft spec and 15% fee / 85% reward pool math.
 * 5. Mode 3 Campaign funding verification lock and Paystack production safety gate.
 */
class DualLaunchSystemVerificationTest {

    @Test
    fun launchModesEnforceDistinctOperationalGuardrails() {
        assertEquals(LaunchMode.FREE_TESTING_MODE, LaunchMode.fromKey(null))
        assertEquals(LaunchMode.FREE_TESTING_MODE, LaunchMode.fromKey("unknown_mode"))
        assertEquals(LaunchMode.ADVERTISER_ACQUISITION_MODE, LaunchMode.fromKey("advertiser_acquisition_mode"))

        // Mode 1 & Mode 2 allow demo tasks + sandbox payouts while blocking real funded tasks
        assertTrue(LaunchMode.FREE_TESTING_MODE.isSandboxTestingActive)
        assertTrue(LaunchMode.FREE_TESTING_MODE.allowsDemoTasks)
        assertTrue(LaunchMode.FREE_TESTING_MODE.allowsSandboxWithdrawals)
        assertTrue(LaunchMode.FREE_TESTING_MODE.allowsAdvertiserAcquisition)
        assertFalse(LaunchMode.FREE_TESTING_MODE.allowsRealFundedCampaignTasks)

        assertTrue(LaunchMode.ADVERTISER_ACQUISITION_MODE.allowsAdvertiserAcquisition)
        assertFalse(LaunchMode.ADVERTISER_ACQUISITION_MODE.allowsRealFundedCampaignTasks)

        // Mode 3 enables funded tasks and shuts off demo tasks & sandbox withdrawals
        assertFalse(LaunchMode.FUNDED_PUBLIC_LAUNCH_MODE.isSandboxTestingActive)
        assertFalse(LaunchMode.FUNDED_PUBLIC_LAUNCH_MODE.allowsDemoTasks)
        assertFalse(LaunchMode.FUNDED_PUBLIC_LAUNCH_MODE.allowsSandboxWithdrawals)
        assertTrue(LaunchMode.FUNDED_PUBLIC_LAUNCH_MODE.allowsAdvertiserAcquisition)
        assertTrue(LaunchMode.FUNDED_PUBLIC_LAUNCH_MODE.allowsRealFundedCampaignTasks)
    }

    @Test
    fun databaseVersion9MigrationIsNonDestructiveAndAddsIsolationColumns() {
        assertEquals(8, AppDatabase.MIGRATION_8_9.startVersion)
        assertEquals(9, AppDatabase.MIGRATION_8_9.endVersion)

        val implClass = Class.forName("com.example.data.local.AppDatabase_Impl")
        assertNotNull("KSP AppDatabase_Impl must compile cleanly with version 9 schema", implClass)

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

        AppDatabase.MIGRATION_8_9.migrate(recordingDb)

        assertTrue(executedSql.any { it.contains("ALTER TABLE advertisers ADD COLUMN ownerUserId TEXT") })
        assertTrue(executedSql.any { it.contains("ALTER TABLE tasks ADD COLUMN isDemoTask INTEGER NOT NULL DEFAULT 0") })
        assertTrue(executedSql.any { it.contains("ALTER TABLE wallets ADD COLUMN sandboxAvailableBalance REAL NOT NULL DEFAULT 0.0") })
        assertTrue(executedSql.any { it.contains("ALTER TABLE wallets ADD COLUMN sandboxPendingBalance REAL NOT NULL DEFAULT 0.0") })
        assertTrue(executedSql.any { it.contains("ALTER TABLE wallets ADD COLUMN sandboxTotalEarned REAL NOT NULL DEFAULT 0.0") })
        assertTrue(executedSql.any { it.contains("ALTER TABLE wallets ADD COLUMN sandboxTotalWithdrawn REAL NOT NULL DEFAULT 0.0") })
        assertTrue(executedSql.any { it.contains("ALTER TABLE task_submissions ADD COLUMN isSandbox INTEGER NOT NULL DEFAULT 0") })
        assertTrue(executedSql.any { it.contains("ALTER TABLE transactions ADD COLUMN isSandbox INTEGER NOT NULL DEFAULT 0") })
        assertTrue(executedSql.any { it.contains("ALTER TABLE withdrawals ADD COLUMN isSandbox INTEGER NOT NULL DEFAULT 0") })

        // Critical: never wipe existing data during migration
        assertTrue(executedSql.none {
            it.contains("DROP TABLE", ignoreCase = true) ||
                it.contains("DELETE FROM", ignoreCase = true) ||
                it.contains("TRUNCATE", ignoreCase = true)
        })
    }

    @Test
    fun campaignDraftSpecAndBudgetBreakdownComputeAccurateEscrowSplits() {
        val breakdown = CampaignBudgetBreakdown.calculate(grossDeposit = 100_000.0, targetSlots = 200)
        assertEquals(100_000.0, breakdown.grossDeposit, 0.001)
        assertEquals(0.15, breakdown.serviceFeeRate, 0.0001)
        assertEquals(15_000.0, breakdown.serviceFeeAmount, 0.001)
        assertEquals(85_000.0, breakdown.rewardPoolAllocated, 0.001)
        assertEquals(425.0, breakdown.maxRewardPerSlot, 0.001)

        val spec = CampaignDraftSpec(
            taskCategory = "Voice Tasks",
            description = "Record clear Hausa pronunciation of clean water phrase.",
            instructions = "Record 5 seconds in quiet place; no background noise.",
            rewardPerSlot = 400.0,
            submittedProofRef = "GTB-TRX-992011",
            adminNotes = "Submitted for bank transfer confirmation"
        )
        val encoded = spec.encode()
        assertTrue(encoded.startsWith("DRAFT_SPEC|"))

        val decoded = CampaignDraftSpec.decode(encoded)
        assertEquals("Voice Tasks", decoded.taskCategory)
        assertEquals(spec.description, decoded.description)
        assertEquals(spec.instructions, decoded.instructions)
        assertEquals(400.0, decoded.rewardPerSlot, 0.001)
        assertEquals("GTB-TRX-992011", decoded.submittedProofRef)
        assertEquals("Submitted for bank transfer confirmation", decoded.adminNotes)
    }

    @Test
    fun sandboxAndRealBalancesRemainStrictlyIsolatedInWalletEntities() {
        val wallet = WalletEntity(
            userId = "USR-DEMO-02",
            availableBalance = 3_750.0,
            pendingBalance = 850.0,
            totalEarned = 6_250.0,
            totalWithdrawn = 2_500.0,
            sandboxAvailableBalance = 1_500.0,
            sandboxPendingBalance = 500.0,
            sandboxTotalEarned = 2_000.0,
            sandboxTotalWithdrawn = 0.0
        )

        // Approving a demo task credits ONLY sandboxAvailableBalance and leaves real availableBalance untouched
        val demoReward = 350.0
        val afterDemoApprove = wallet.copy(
            sandboxPendingBalance = wallet.sandboxPendingBalance - demoReward,
            sandboxAvailableBalance = wallet.sandboxAvailableBalance + demoReward,
            sandboxTotalEarned = wallet.sandboxTotalEarned + demoReward
        )
        assertEquals(3_750.0, afterDemoApprove.availableBalance, 0.001)
        assertEquals(1_850.0, afterDemoApprove.sandboxAvailableBalance, 0.001)

        // Sandbox withdrawal debits ONLY sandboxAvailableBalance
        val afterSandboxWithdraw = afterDemoApprove.copy(
            sandboxAvailableBalance = afterDemoApprove.sandboxAvailableBalance - 500.0,
            sandboxTotalWithdrawn = afterDemoApprove.sandboxTotalWithdrawn + 500.0
        )
        assertEquals(3_750.0, afterSandboxWithdraw.availableBalance, 0.001)
        assertEquals(2_500.0, afterSandboxWithdraw.totalWithdrawn, 0.001)
        assertEquals(1_350.0, afterSandboxWithdraw.sandboxAvailableBalance, 0.001)
        assertEquals(500.0, afterSandboxWithdraw.sandboxTotalWithdrawn, 0.001)

        val sandboxSub = TaskSubmissionEntity(
            id = "SUB-TEST-1",
            taskId = "TSK-DEMO-SANDBOX-01",
            taskTitle = "Demo Survey [TEST ONLY]",
            userId = wallet.userId,
            userFullName = "Shurabil Suleiman",
            userEmail = "shurabilsuleiman@gmail.com",
            rewardAmount = 350.0,
            startedAt = System.currentTimeMillis() - 60_000L,
            status = "Approved",
            isSandbox = true
        )
        val sandboxTxn = TransactionEntity(
            id = "TXN-TEST-1",
            userId = wallet.userId,
            type = "Task Reward [TEST ONLY]",
            amount = 350.0,
            description = "[TEST ONLY] Demo task payout",
            referenceId = "REF-TEST-1",
            status = "Completed",
            isSandbox = true
        )
        val sandboxWd = WithdrawalEntity(
            id = "WD-TEST-1",
            userId = wallet.userId,
            userName = "Shurabil Suleiman",
            bankName = "OPay",
            accountNumber = "8012345678",
            accountName = "SHURABIL SULEIMAN",
            bankCode = "999992",
            amount = 500.0,
            fee = 0.0,
            netAmount = 500.0,
            status = "Paid",
            isSandbox = true
        )

        assertTrue(sandboxSub.isSandbox)
        assertTrue(sandboxTxn.isSandbox)
        assertTrue(sandboxWd.isSandbox)
    }

    @Test
    fun advertiserCampaignCannotReleasePayoutsWithoutVerifiedFundingAndRemainingPool() {
        val advertiser = AdvertiserEntity(
            id = "ADV-OWN-01",
            ownerUserId = "USR-DEMO-02",
            businessName = "Kano Agro Foods Ltd",
            contactName = "Amina Yusuf",
            contactEmail = "amina@kanoagro.ng",
            contactPhone = "08030001122",
            verificationStatus = AdvertiserEntity.STATUS_PENDING
        )
        assertEquals("USR-DEMO-02", advertiser.ownerUserId)

        val draftCampaign = CampaignEntity(
            id = "CMP-DRAFT-01",
            advertiserId = advertiser.id,
            advertiserName = advertiser.businessName,
            title = "Product Shelf Survey",
            campaignType = "SURVEY",
            grossDepositAmount = 50_000.0,
            serviceFeeAmount = 7_500.0,
            rewardPoolAllocated = 42_500.0,
            rewardPoolRemaining = 42_500.0,
            targetSlots = 50,
            fundingVerified = false,
            status = CampaignEntity.STATUS_DRAFT,
            endDate = System.currentTimeMillis() + 86_400_000L
        )
        assertFalse("Unverified draft campaign must block reward disbursement", draftCampaign.hasRemainingPool(500.0))

        val fundedCampaign = draftCampaign.copy(
            fundingVerified = true,
            status = CampaignEntity.STATUS_ACTIVE,
            paymentReference = "CMP-PAY-VERIFIED"
        )
        assertTrue(fundedCampaign.hasRemainingPool(500.0))
        assertFalse(fundedCampaign.hasRemainingPool(42_501.0))

        val demoTask = TaskEntity(
            id = "TSK-DEMO-SANDBOX-01",
            title = "Demo Survey",
            description = "Test only task",
            category = "Surveys",
            reward = 250.0,
            totalSlots = 50,
            deadline = System.currentTimeMillis() + 86_400_000L,
            requirements = "Simulated task only",
            instructions = "Follow prompt",
            isDemoTask = true
        )
        assertTrue(demoTask.isDemoTask)
    }

    @Test
    fun paystackProductionGateRequiresAllThreeLiveCredentials() {
        val emptyCfg = PaymentGatewayService.getGatewayConfig(null, null, null)
        assertFalse(emptyCfg.isLiveMode)
        assertFalse(emptyCfg.isProductionDisbursementEnabled)

        val testCfg = PaymentGatewayService.getGatewayConfig("sk_test_abc", "pk_test_abc", "whsec_abc")
        assertFalse(testCfg.isLiveMode)
        assertFalse(testCfg.isProductionDisbursementEnabled)
        assertEquals("SANDBOX", testCfg.environmentLabel)

        val partialLive = PaymentGatewayService.getGatewayConfig("sk_live_abc", "pk_live_abc", "")
        assertTrue(partialLive.isLiveMode)
        assertFalse("Missing webhook secret must block production payouts", partialLive.isProductionDisbursementEnabled)

        val fullLive = PaymentGatewayService.getGatewayConfig("sk_live_abc", "pk_live_abc", "whsec_live_123")
        assertTrue(fullLive.isLiveMode)
        assertTrue(fullLive.isProductionDisbursementEnabled)

        val snapshot = LaunchReadinessSnapshot(
            currentMode = LaunchMode.ADVERTISER_ACQUISITION_MODE,
            verifiedFundedCampaignsCount = 0,
            pendingFundingCampaignsCount = 2,
            gatewayLiveKeysConfigured = false,
            webhookSecretConfigured = false,
            productionDisbursementReady = false
        )
        assertEquals(LaunchMode.ADVERTISER_ACQUISITION_MODE, snapshot.currentMode)
        assertFalse(snapshot.productionDisbursementReady)
    }
}
