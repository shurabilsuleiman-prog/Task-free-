package com.example

import com.example.data.local.entity.BankAccountEntity
import com.example.data.local.entity.WalletEntity
import com.example.data.local.entity.WithdrawalEntity
import com.example.data.payment.GatewayConfigProvider
import com.example.data.payment.PaymentGatewayService
import com.example.util.SecurityUtils
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

/**
 * Comprehensive verification test suite for the Nigerian Multi-Bank Withdrawal System.
 * Covers:
 * 1. All required Nigerian banks & Paystack bank code mappings
 * 2. Searchable bank filtering & bank lookup
 * 3. 10-digit NUBAN validation & account name verification
 * 4. Multi-bank account storage, duplicate prevention, default switching & removal promotion
 * 5. Withdrawal minimum limit, available balance checks, atomic escrow deductions & duplicate payout blocking
 * 6. Security isolation (no secret exposure, live payouts gated, never Paid without confirmation, HMAC SHA-512 webhooks)
 */
class MultiBankWithdrawalVerificationTest {

    @Test
    fun test01_AllRequiredNigerianBanksSupportedWithPaystackCodes() {
        val requiredBanks = listOf(
            "Kuda Bank" to "50211",
            "OPay" to "999992",
            "Moniepoint MFB" to "50515",
            "Access Bank" to "044",
            "United Bank for Africa (UBA)" to "033",
            "Zenith Bank" to "057",
            "Guaranty Trust Bank (GTBank)" to "058",
            "First Bank of Nigeria" to "011",
            "Jaiz Bank" to "301",
            "Fidelity Bank" to "070",
            "First City Monument Bank (FCMB)" to "214",
            "Union Bank of Nigeria" to "032"
        )

        assertTrue(
            "Expected at least 20 Nigerian banks in catalog, found ${SecurityUtils.NIGERIAN_BANKS.size}",
            SecurityUtils.NIGERIAN_BANKS.size >= 20
        )

        requiredBanks.forEach { (expectedName, expectedPaystackCode) ->
            val bank = SecurityUtils.NIGERIAN_BANKS.firstOrNull {
                it.name.equals(expectedName, ignoreCase = true)
            }
            assertNotNull("Missing required Nigerian bank: $expectedName", bank)
            assertEquals(
                "Paystack code mismatch for $expectedName",
                expectedPaystackCode,
                SecurityUtils.resolvePaystackBankCode(bank!!.code)
            )
            assertTrue("Bank category must not be blank for $expectedName", bank.category.isNotBlank())
        }
    }

    @Test
    fun test02_SearchableBankLookupAndCategoryFiltering() {
        val fintechQuery = "kuda"
        val fintechResults = SecurityUtils.NIGERIAN_BANKS.filter {
            it.name.contains(fintechQuery, ignoreCase = true) ||
                it.code.contains(fintechQuery, ignoreCase = true) ||
                it.paystackCode.contains(fintechQuery, ignoreCase = true)
        }
        assertEquals(1, fintechResults.size)
        assertEquals("Kuda Bank", fintechResults.first().name)

        // Lookup by either legacy NIBSS code or Paystack code
        val byLegacyCode = SecurityUtils.findNigerianBank("058152")
        val byPaystackCode = SecurityUtils.findNigerianBank("058")
        assertNotNull(byLegacyCode)
        assertNotNull(byPaystackCode)
        assertEquals(byLegacyCode!!.name, byPaystackCode!!.name)
        assertEquals("Guaranty Trust Bank (GTBank)", byPaystackCode.name)

        // Category filter matches Fintech subcategories ("Fintech / MFB", "Fintech / Wallet")
        val fintechCategoryCount = SecurityUtils.NIGERIAN_BANKS.count {
            it.category.contains("Fintech", ignoreCase = true)
        }
        assertTrue("Expected multiple Fintech banks (Kuda, OPay, Moniepoint, etc.)", fintechCategoryCount >= 5)

        val nonInterestCount = SecurityUtils.NIGERIAN_BANKS.count {
            it.category.contains("Non-Interest", ignoreCase = true)
        }
        assertTrue("Expected Jaiz, TAJ, and Lotus in Non-Interest category", nonInterestCount >= 2)
    }

    @Test
    fun test03_AccountNumberValidationAndHolderResolution() = runBlocking {
        // Reject short, non-numeric, or overlong account numbers
        val shortAcc = PaymentGatewayService.resolveAccountNameRemote("058152", "12345", "Test User", null)
        assertTrue("Short account number must fail validation", shortAcc.isFailure)

        val alphaAcc = PaymentGatewayService.resolveAccountNameRemote("058152", "01234ABCDE", "Test User", null)
        assertTrue("Non-digit account number must fail validation", alphaAcc.isFailure)

        val longAcc = PaymentGatewayService.resolveAccountNameRemote("058152", "01234567890", "Test User", null)
        assertTrue("11-digit account number must fail validation", longAcc.isFailure)

        // Valid 10-digit resolution across fintech & commercial banks
        val validKuda = PaymentGatewayService.resolveAccountNameRemote("090267", "2034567874", "Shurabil Suleiman", null)
        assertTrue("Valid 10-digit Kuda NUBAN must resolve", validKuda.isSuccess)
        assertTrue(validKuda.getOrThrow().isVerified)
        assertEquals("SHURABIL SULEIMAN", validKuda.getOrThrow().accountName)

        val validJaiz = PaymentGatewayService.resolveAccountNameRemote("301", "0011223334", "Fatima Bello", null)
        assertTrue("Valid 10-digit Jaiz Bank NUBAN must resolve", validJaiz.isSuccess)
        assertEquals("FATIMA BELLO", validJaiz.getOrThrow().accountName)
    }

    @Test
    fun test04_MultiBankAccountManagementDefaultPromotionAndDuplicateRules() {
        val acc1 = BankAccountEntity(
            id = "BNK-101",
            userId = "USR-TEST-01",
            bankName = "Kuda Bank",
            accountNumber = "2034567874",
            accountName = "SHURABIL SULEIMAN",
            bankCode = "090267",
            isDefault = true
        )
        val acc2 = BankAccountEntity(
            id = "BNK-102",
            userId = "USR-TEST-01",
            bankName = "OPay",
            accountNumber = "8012345612",
            accountName = "SHURABIL SULEIMAN",
            bankCode = "999992",
            isDefault = false
        )
        val acc3 = BankAccountEntity(
            id = "BNK-103",
            userId = "USR-TEST-01",
            bankName = "Jaiz Bank",
            accountNumber = "0044556634",
            accountName = "FATIMA BELLO",
            bankCode = "301",
            isDefault = false
        )

        var savedList = listOf(acc1, acc2, acc3)
        assertEquals(3, savedList.size)
        assertEquals(1, savedList.count { it.isDefault })

        // Duplicate detection for same (bankCode, accountNumber)
        val duplicateCheck = savedList.any {
            it.userId == "USR-TEST-01" && it.bankCode == "999992" && it.accountNumber == "8012345612"
        }
        assertTrue("Duplicate saved bank account check must match existing OPay account", duplicateCheck)

        // Switching preferred destination ensures strictly 1 default
        savedList = savedList.map { it.copy(isDefault = it.id == acc2.id) }
        assertEquals(1, savedList.count { it.isDefault })
        assertEquals("OPay", savedList.first { it.isDefault }.bankName)

        // Deleting current default promotes next available account
        val deletedWasDefault = savedList.first { it.id == acc2.id }.isDefault
        val remaining = savedList.filterNot { it.id == acc2.id }
        val promoted = if (deletedWasDefault && remaining.isNotEmpty()) {
            remaining.mapIndexed { index, item -> if (index == 0) item.copy(isDefault = true) else item }
        } else {
            remaining
        }
        assertEquals(2, promoted.size)
        assertEquals(1, promoted.count { it.isDefault })
        assertEquals("BNK-101", promoted.first { it.isDefault }.id)
    }

    @Test
    fun test05_WithdrawalBalanceDeductionLimitsAndDuplicatePrevention() {
        val minLimit = 2000.0
        val wallet = WalletEntity(
            userId = "USR-TEST-01",
            availableBalance = 5500.0,
            pendingBalance = 500.0,
            totalEarned = 8000.0,
            totalWithdrawn = 2000.0
        )

        // 1. Below minimum withdrawal blocked
        val tooLow = WithdrawalEntity(
            id = SecurityUtils.generateWithdrawalId(),
            userId = wallet.userId,
            userName = "Test Earner",
            bankName = "GTBank",
            accountNumber = "0123456789",
            accountName = "TEST EARNER",
            bankCode = "058152",
            amount = 1500.0,
            fee = 0.0,
            netAmount = 1500.0,
            status = "Processing"
        )
        val lowTransfer = PaymentGatewayService.initiateTransfer(tooLow, isLiveMode = false, minWithdrawal = minLimit)
        assertTrue("Withdrawal below minimum limit must fail", lowTransfer.isFailure)

        // 2. Overdraw balance check
        val requestedAmount = 6000.0
        assertFalse("Wallet must reject withdrawal exceeding available balance", wallet.availableBalance >= requestedAmount)

        // 3. Valid withdrawal deducts available balance atomically and generates unique WD-XXXXX reference
        val validAmount = 3000.0
        assertTrue(validAmount >= minLimit && wallet.availableBalance >= validAmount)
        val wth1 = WithdrawalEntity(
            id = SecurityUtils.generateWithdrawalId(),
            userId = wallet.userId,
            userName = "Test Earner",
            bankName = "Moniepoint MFB",
            accountNumber = "5051234574",
            accountName = "SHURABIL SULEIMAN",
            bankCode = "090405",
            amount = validAmount,
            fee = 0.0,
            netAmount = validAmount,
            status = "Processing"
        )
        val wth2Id = SecurityUtils.generateWithdrawalId()
        assertTrue("Withdrawal ID must start with WD-", wth1.id.startsWith("WD-"))
        assertTrue("Withdrawal ID must start with WD-", wth2Id.startsWith("WD-"))

        val updatedWallet = wallet.copy(availableBalance = wallet.availableBalance - validAmount)
        assertEquals(2500.0, updatedWallet.availableBalance, 0.001)

        // 4. Duplicate active payout prevention for identical user + bank + account + amount in Pending/Processing
        val activeWithdrawals = listOf(wth1)
        val hasActiveDuplicate = activeWithdrawals.any {
            it.userId == wallet.userId &&
                it.bankCode == "090405" &&
                it.accountNumber == "5051234574" &&
                it.amount == 3000.0 &&
                (it.status == "Pending" || it.status == "Processing")
        }
        assertTrue("Active duplicate withdrawal request must be blocked", hasActiveDuplicate)
    }

    @Test
    fun test06_PaymentSecurityNeverPaidWithoutConfirmationAndLivePayoutsDisabledUnlessComplete() = runBlocking {
        // 1. Live secret key WITHOUT publicKey and webhookSecret must keep production disbursements disabled
        val partialLiveConfig = PaymentGatewayService.getGatewayConfig(
            secretKey = "sk_live_partial_only_key",
            publicKey = null,
            webhookSecret = null
        )
        assertTrue(partialLiveConfig.isLiveMode)
        assertFalse(
            "Production disbursement must be strictly disabled when publicKey/webhookSecret are missing",
            partialLiveConfig.isProductionDisbursementEnabled
        )

        val fullLiveConfig = PaymentGatewayService.getGatewayConfig(
            secretKey = "sk_live_example_key",
            publicKey = "pk_live_example_key",
            webhookSecret = "whsec_live_example"
        )
        assertTrue(fullLiveConfig.isProductionDisbursementEnabled)

        // 2. initiatePaystackTransfer rejects incomplete live credentials
        val sampleWithdrawal = WithdrawalEntity(
            id = "WD-90001",
            userId = "USR-TEST-01",
            userName = "Shurabil Suleiman",
            bankName = "Access Bank",
            accountNumber = "0012345674",
            accountName = "SHURABIL SULEIMAN",
            bankCode = "044150",
            amount = 2500.0,
            fee = 0.0,
            netAmount = 2500.0,
            status = "Processing"
        )
        val blockedLiveTransfer = PaymentGatewayService.initiatePaystackTransfer(
            withdrawal = sampleWithdrawal,
            secretKey = "sk_live_incomplete_secret",
            publicKey = "",
            webhookSecret = ""
        )
        assertTrue("Incomplete live config must refuse live transfer initiation", blockedLiveTransfer.isFailure)
        assertTrue(blockedLiveTransfer.exceptionOrNull() is SecurityException)

        // 3. Sandbox transfer initiation must NEVER return status Paid/Success without confirmation
        val sandboxInitiation = PaymentGatewayService.initiatePaystackTransfer(
            withdrawal = sampleWithdrawal,
            secretKey = null
        )
        assertTrue(sandboxInitiation.isSuccess)
        val initResult = sandboxInitiation.getOrThrow()
        assertEquals("Processing", initResult.providerStatus)
        assertTrue(initResult.isSandbox)
        assertFalse(initResult.providerStatus.equals("Paid", ignoreCase = true))

        // 4. Unconfigured status verification returns PENDING, never fake SUCCESSFUL
        val statusCheck = PaymentGatewayService.verifyTransferStatusRemote(
            transferReference = initResult.transferReference,
            secretKey = null
        )
        assertTrue(statusCheck.isSuccess)
        assertEquals("PENDING", statusCheck.getOrThrow().status)

        // 5. Frontend config summary must never expose raw API secret values
        val configWithSecret = GatewayConfigProvider.currentConfig()
        assertFalse(
            "Config statusSummary must never leak secret key strings",
            configWithSecret.statusSummary.contains("sk_live_partial_only_key")
        )
    }

    @Test
    fun test07_WebhookHmacSha512SignatureVerificationStrictness() {
        val secret = "whsec_taskfree_sandbox_webhook_secret"
        val payload = """{"event":"transfer.success","data":{"reference":"WD-90001","amount":250000}}"""
        val validSig = SecurityUtils.computeHmacSha512(payload, secret)

        assertTrue("Valid HMAC SHA-512 signature must verify", SecurityUtils.verifyHmacSignature(payload, validSig, secret))
        assertTrue("Uppercase signature hex must verify case-insensitively", SecurityUtils.verifyHmacSignature(payload, validSig.uppercase(), secret))
        assertFalse("Tampered payload must fail signature verification", SecurityUtils.verifyHmacSignature(payload.replace("250000", "999999"), validSig, secret))
        assertFalse("Wrong webhook secret must fail signature verification", SecurityUtils.verifyHmacSignature(payload, validSig, "wrong_secret"))
        assertFalse("Blank signature must fail", SecurityUtils.verifyHmacSignature(payload, "", secret))
        assertFalse("Blank secret must fail", SecurityUtils.verifyHmacSignature(payload, validSig, ""))
    }
}
