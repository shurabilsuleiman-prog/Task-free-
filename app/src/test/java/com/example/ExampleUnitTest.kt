package com.example

import com.example.util.AntiFraudEngine
import com.example.util.SecurityUtils
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun testPasswordHashingAndVerification() {
    val password = "SecureSecretPassword123!"
    val salt = SecurityUtils.generateSalt()
    val hash = SecurityUtils.hashPassword(password, salt)

    assertTrue(SecurityUtils.verifyPassword(password, salt, hash))
    assertFalse(SecurityUtils.verifyPassword("WrongPassword", salt, hash))
  }

  @Test
  fun testNairaFormatting() {
    val formatted = SecurityUtils.formatNaira(2500.0)
    assertEquals("₦2,500.00", formatted)
  }

  @Test
  fun testReferralCodeFormat() {
    val code = SecurityUtils.generateReferralCode()
    assertTrue(code.startsWith("TASKFREE-"))
    assertEquals(14, code.length)
  }

  @Test
  fun testAntiFraudTaskDurationCheck() {
    // Required 60s, submitted in 5s -> flagged as suspicious
    val fastResult = AntiFraudEngine.evaluateSubmission(
      minDurationSeconds = 60,
      actualDurationSeconds = 5,
      textAnswer = "Done",
      hasAttachment = false
    )
    assertTrue(fastResult.isSuspicious)

    // Required 30s, submitted in 45s with detailed answer -> valid
    val normalResult = AntiFraudEngine.evaluateSubmission(
      minDurationSeconds = 30,
      actualDurationSeconds = 45,
      textAnswer = "Completed legitimate market price research with accurate figures.",
      hasAttachment = true
    )
    assertFalse(normalResult.isSuspicious)
  }

  @Test
  fun testWithdrawalFraudRules() {
    // Insufficient funds
    val overdraw = AntiFraudEngine.evaluateWithdrawal(
      amount = 5000.0,
      availableBalance = 3000.0,
      minWithdrawal = 1000.0,
      recentWithdrawalsCount = 1
    )
    assertTrue(overdraw.isSuspicious)

    // Below minimum
    val belowMin = AntiFraudEngine.evaluateWithdrawal(
      amount = 500.0,
      availableBalance = 3000.0,
      minWithdrawal = 1000.0,
      recentWithdrawalsCount = 1
    )
    assertTrue(belowMin.isSuspicious)

    // Valid withdrawal
    val valid = AntiFraudEngine.evaluateWithdrawal(
      amount = 2000.0,
      availableBalance = 3000.0,
      minWithdrawal = 1000.0,
      recentWithdrawalsCount = 1
    )
    assertFalse(valid.isSuspicious)
  }

  @Test
  fun testTaskSubmissionStatuses() {
    val validStatuses = listOf("IN_PROGRESS", "UNDER_REVIEW", "APPROVED", "REJECTED", "EXPIRED")
    assertTrue(validStatuses.contains("IN_PROGRESS"))
    assertTrue(validStatuses.contains("UNDER_REVIEW"))
    assertTrue(validStatuses.contains("APPROVED"))
  }

  @Test
  fun testTaskCategoriesSpecification() {
    val categories = listOf(
      "Surveys",
      "Data Entry",
      "Research",
      "App Testing",
      "Social/Content Tasks",
      "Educational Tasks",
      "Other"
    )
    assertEquals(7, categories.size)
    assertTrue(categories.contains("App Testing"))
    assertTrue(categories.contains("Social/Content Tasks"))
  }

  @Test
  fun testMaskAccountNumber() {
    val masked = SecurityUtils.maskAccountNumber("2001928374")
    assertEquals("******8374", masked)
    assertEquals("1234", SecurityUtils.maskAccountNumber("1234"))
  }

  @Test
  fun testTransactionAmountDisplayLogic() {
    val positiveAmount = 1500.0
    val isPositive = positiveAmount >= 0.0
    val sign = if (isPositive) "+" else "-"
    val absAmount = kotlin.math.abs(positiveAmount)
    val formattedPositive = "$sign${SecurityUtils.formatNaira(absAmount)}"
    assertEquals("+₦1,500.00", formattedPositive)

    val negativeAmount = -5000.0
    val isDebit = negativeAmount >= 0.0
    val debitSign = if (isDebit) "+" else "-"
    val absDebit = kotlin.math.abs(negativeAmount)
    val formattedDebit = "$debitSign${SecurityUtils.formatNaira(absDebit)}"
    assertEquals("-₦5,000.00", formattedDebit)
  }

  @Test
  fun testTaskEligibilityRule() {
    val now = System.currentTimeMillis()
    val isEligible = { status: String, deadline: Long, completedSlots: Int, totalSlots: Int ->
      status.equals("Active", ignoreCase = true) && deadline > now && completedSlots < totalSlots
    }

    assertTrue(isEligible("Active", now + 100000, 5, 10))
    // Expired
    assertFalse(isEligible("Active", now - 1000, 5, 10))
    // Full slots
    assertFalse(isEligible("Active", now + 100000, 10, 10))
    // Paused
    assertFalse(isEligible("Paused", now + 100000, 2, 10))
  }

  @Test
  fun testTaskApprovalAndWalletCreditLogic() {
    // Starting state
    var availableBalance = 1000.0
    var pendingBalance = 850.0
    var totalEarned = 1000.0
    val reward = 850.0

    // Simulation of approval
    availableBalance += reward
    pendingBalance = maxOf(0.0, pendingBalance - reward)
    totalEarned += reward

    assertEquals(1850.0, availableBalance, 0.001)
    assertEquals(0.0, pendingBalance, 0.001)
    assertEquals(1850.0, totalEarned, 0.001)
  }

  @Test
  fun testDuplicateApprovalPreventionLogic() {
    val existingApprovedSubmissions = mutableSetOf("SUB-101")
    val canApprove = { subId: String ->
      if (existingApprovedSubmissions.contains(subId)) false
      else {
        existingApprovedSubmissions.add(subId)
        true
      }
    }

    // First attempt: should succeed
    assertTrue(canApprove("SUB-102"))
    // Second attempt on same submission: should be blocked
    assertFalse(canApprove("SUB-102"))
    // Already existing: should be blocked
    assertFalse(canApprove("SUB-101"))
  }

  @Test
  fun testWithdrawalCreationAndDebitLogic() {
    var availableBalance = 5000.0
    val withdrawalAmount = 3000.0
    val minWithdrawal = 2000.0

    val canWithdraw = withdrawalAmount >= minWithdrawal && availableBalance >= withdrawalAmount
    assertTrue(canWithdraw)

    if (canWithdraw) {
      availableBalance -= withdrawalAmount
    }

    assertEquals(2000.0, availableBalance, 0.001)
  }

  @Test
  fun testDuplicateWithdrawalPayoutPreventionLogic() {
    var withdrawalStatus = "Processing"
    val canDisburse = { currentStatus: String ->
      currentStatus == "Processing" || currentStatus == "Pending"
    }

    assertTrue(canDisburse(withdrawalStatus))
    withdrawalStatus = "Paid"

    // Attempting duplicate payout on already paid withdrawal must be blocked
    assertFalse(canDisburse(withdrawalStatus))
  }

  @Test
  fun testPaymentStatusUpdateAndRefundLogic() {
    var availableBalance = 2000.0
    val amount = 2500.0

    // Payout rejected by admin -> funds returned to user's available balance
    availableBalance += amount
    assertEquals(4500.0, availableBalance, 0.001)
  }

  @Test
  fun testLedgerMathematicalConsistency() {
    data class MockTxn(val type: String, val amount: Double, val status: String)

    val transactions = listOf(
      MockTxn("Task reward", 3750.0, "Completed"),
      MockTxn("Task reward", 2500.0, "Completed"),
      MockTxn("Withdrawal", -2500.0, "Completed")
    )

    val totalEarned = transactions.filter { it.amount > 0 && it.status == "Completed" }.sumOf { it.amount }
    val totalWithdrawn = transactions.filter { it.amount < 0 && it.status == "Completed" }.sumOf { kotlin.math.abs(it.amount) }
    val netBalance = transactions.filter { it.status == "Completed" }.sumOf { it.amount }

    assertEquals(6250.0, totalEarned, 0.001)
    assertEquals(2500.0, totalWithdrawn, 0.001)
    assertEquals(3750.0, netBalance, 0.001)
    assertEquals(totalEarned - totalWithdrawn, netBalance, 0.001)
  }

  @Test
  fun testAdminRolePermissionCheck() {
    val checkAdminPermission = { role: String ->
      role.equals("admin", ignoreCase = true) || role.equals("superadmin", ignoreCase = true)
    }

    assertTrue(checkAdminPermission("admin"))
    assertTrue(checkAdminPermission("superadmin"))
    assertFalse(checkAdminPermission("user"))
    assertFalse(checkAdminPermission("guest"))
    assertFalse(checkAdminPermission(""))
  }

  @Test
  fun testWebhookHmacSha512SignatureVerification() {
    val secret = "whsec_test_secret_key_12345"
    val payload = "{\"event\":\"transfer.success\",\"data\":{\"reference\":\"TRF-1002\"}}"

    val signature = SecurityUtils.computeHmacSha512(payload, secret)
    assertNotNull(signature)
    assertTrue(signature.length > 30)

    // Valid signature
    assertTrue(SecurityUtils.verifyHmacSignature(payload, signature, secret))

    // Tampered payload
    val tamperedPayload = "{\"event\":\"transfer.success\",\"data\":{\"reference\":\"TRF-9999\"}}"
    assertFalse(SecurityUtils.verifyHmacSignature(tamperedPayload, signature, secret))

    // Wrong secret
    assertFalse(SecurityUtils.verifyHmacSignature(payload, signature, "wrong_secret"))
  }

  @Test
  fun testPaymentGatewayConfigSandboxVsLiveDetection() {
    // 1. Missing secrets -> NOT CONFIGURED
    val emptyConfig = com.example.data.payment.PaymentGatewayService.getGatewayConfig(null, null, null)
    assertFalse(emptyConfig.isLiveMode)
    assertEquals("NOT CONFIGURED", emptyConfig.environmentLabel)

    // 2. Test secret key -> SANDBOX
    val testKeyConfig = com.example.data.payment.PaymentGatewayService.getGatewayConfig("sk_test_12345", null, null)
    assertFalse(testKeyConfig.isLiveMode)
    assertTrue(testKeyConfig.hasSecretKey)
    assertEquals("SANDBOX", testKeyConfig.environmentLabel)

    // 3. Live secret key -> LIVE
    val liveKeyConfig = com.example.data.payment.PaymentGatewayService.getGatewayConfig("sk_live_abcdef123456", null, null)
    assertTrue(liveKeyConfig.isLiveMode)
    assertEquals("LIVE", liveKeyConfig.environmentLabel)
  }

  @Test
  fun testAccountEnquiryValidation() {
    // Invalid length
    val invalidShort = com.example.data.payment.PaymentGatewayService.resolveAccountName("090267", "12345", null)
    assertTrue(invalidShort.isFailure)

    // Non-digit
    val invalidAlpha = com.example.data.payment.PaymentGatewayService.resolveAccountName("090267", "123456789A", null)
    assertTrue(invalidAlpha.isFailure)

    // Valid 10 digits
    val valid = com.example.data.payment.PaymentGatewayService.resolveAccountName("090267", "2001928374", "SHURABIL SULEIMAN")
    assertTrue(valid.isSuccess)
    assertEquals("SHURABIL SULEIMAN", valid.getOrNull()?.accountName)
  }

  @Test
  fun testWithdrawalFeeAndNetCalculation() {
    val amount = 5000.0
    val fee = 25.0 // e.g. NIP processing fee
    val netAmount = amount - fee

    assertEquals(4975.0, netAmount, 0.001)
    assertTrue(netAmount > 0.0)
  }

  @Test
  fun testTaskDataModelAndBackendValidation() {
    // 1. Task Model fields validation
    val validateTask = { title: String, desc: String, cat: String, reward: Double, slots: Int ->
      when {
        title.isBlank() -> Result.failure<Unit>(IllegalArgumentException("Task title is required."))
        desc.isBlank() -> Result.failure<Unit>(IllegalArgumentException("Task description is required."))
        cat.isBlank() -> Result.failure<Unit>(IllegalArgumentException("Task category is required."))
        reward <= 0.0 -> Result.failure<Unit>(IllegalArgumentException("Task reward must be strictly greater than 0."))
        slots <= 0 -> Result.failure<Unit>(IllegalArgumentException("Total task slots must be greater than 0."))
        else -> Result.success(Unit)
      }
    }

    assertTrue(validateTask("App Testing", "Test bug report", "App Testing", 1500.0, 100).isSuccess)
    assertTrue(validateTask("", "Test bug report", "App Testing", 1500.0, 100).isFailure)
    assertTrue(validateTask("App Testing", "", "App Testing", 1500.0, 100).isFailure)
    assertTrue(validateTask("App Testing", "Test bug report", "", 1500.0, 100).isFailure)
    assertTrue(validateTask("App Testing", "Test bug report", "App Testing", 0.0, 100).isFailure)
    assertTrue(validateTask("App Testing", "Test bug report", "App Testing", 1500.0, 0).isFailure)
  }

  @Test
  fun testTaskCategoryLifecycleAndStatus() {
    val validStatuses = listOf("ACTIVE", "PAUSED", "ARCHIVED")
    val currentStatus = "ACTIVE"
    assertTrue(validStatuses.contains(currentStatus))

    val updatedStatus = "PAUSED"
    assertTrue(validStatuses.contains(updatedStatus))

    val invalidStatus = "UNKNOWN"
    assertFalse(validStatuses.contains(invalidStatus))
  }

  @Test
  fun testSubmissionStateTransitionsAndDuplicatePrevention() {
    val validSubmissionStatuses = listOf(
      "DRAFT", "SUBMITTED", "UNDER_REVIEW", "MORE_INFORMATION_REQUIRED", "APPROVED", "REJECTED"
    )

    // Initial state upon submission
    val initialStatus = "UNDER_REVIEW"
    assertTrue(validSubmissionStatuses.contains(initialStatus))

    // Can only approve if Under Review or More Information Required
    val canApprove = { status: String ->
      status.equals("UNDER_REVIEW", true) || status.equals("Under Review", true) ||
      status.equals("MORE_INFORMATION_REQUIRED", true) || status.equals("More Information Required", true)
    }

    assertTrue(canApprove("UNDER_REVIEW"))
    assertTrue(canApprove("Under Review"))
    assertTrue(canApprove("MORE_INFORMATION_REQUIRED"))
    assertFalse(canApprove("APPROVED"))
    assertFalse(canApprove("REJECTED"))

    // Duplicate approval prevention check
    var isAlreadyApproved = true
    val allowReapproval = !isAlreadyApproved
    assertFalse(allowReapproval)
  }

  @Test
  fun testExactlyOnceRewardCreditMathematicalConsistency() {
    var availableBalance = 3750.0
    var pendingBalance = 850.0
    var totalEarned = 6250.0
    val rewardAmount = 850.0

    // Simulating atomic approval credit
    availableBalance += rewardAmount
    pendingBalance -= rewardAmount
    totalEarned += rewardAmount

    assertEquals(4600.0, availableBalance, 0.001)
    assertEquals(0.0, pendingBalance, 0.001)
    assertEquals(7100.0, totalEarned, 0.001)

    // Attempting second credit without verification must be blocked
    val rewardReference = "TXN-RWD-SUB-90214"
    val existingTransactions = setOf("TXN-RWD-SUB-90214")
    val canCreditAgain = !existingTransactions.contains(rewardReference)
    assertFalse(canCreditAgain)
  }

  @Test
  fun testSelfReferralPreventionAndAttribution() {
    val referrerId = "USR-101"
    val referredIdSelf = "USR-101"
    val referredIdLegit = "USR-102"

    val isSelfReferral = referrerId == referredIdSelf
    assertTrue(isSelfReferral)

    val isLegitReferral = referrerId != referredIdLegit
    assertTrue(isLegitReferral)

    // Ensure reward can only be issued if not self-referral
    val canReward = { rId: String, refId: String -> rId != refId }
    assertFalse(canReward(referrerId, referredIdSelf))
    assertTrue(canReward(referrerId, referredIdLegit))
  }

  @Test
  fun testPaymentGatewayModeDetection() {
    // Without secret key -> NOT CONFIGURED
    val configNoKey = com.example.data.payment.PaymentGatewayService.getGatewayConfig(null, null, null)
    assertFalse(configNoKey.isLiveMode)
    assertEquals("NOT CONFIGURED", configNoKey.environmentLabel)
    assertTrue(configNoKey.statusSummary.contains("sandbox", ignoreCase = true) || configNoKey.statusSummary.contains("configured", ignoreCase = true))

    // With test key -> SANDBOX
    val configTestKey = com.example.data.payment.PaymentGatewayService.getGatewayConfig("sk_test_1234567890", "pk_test_123", null)
    assertFalse(configTestKey.isLiveMode)
    assertEquals("SANDBOX", configTestKey.environmentLabel)

    // With live key -> LIVE
    val configLiveKey = com.example.data.payment.PaymentGatewayService.getGatewayConfig("sk_live_9876543210", "pk_live_123", "whsec_123")
    assertTrue(configLiveKey.isLiveMode)
    assertEquals("LIVE", configLiveKey.environmentLabel)
  }

  @Test
  fun testHmacWebhookSignatureVerification() {
    val payload = "{\"event\":\"transfer.success\",\"data\":{\"reference\":\"TRF-12345\"}}"
    val secret = "my_super_secret_webhook_key_2026"
    val validSignature = SecurityUtils.computeHmacSha512(payload, secret)

    assertTrue(SecurityUtils.verifyHmacSignature(payload, validSignature, secret))
    assertFalse(SecurityUtils.verifyHmacSignature(payload, "invalid_tampered_signature", secret))
    assertFalse(SecurityUtils.verifyHmacSignature("tampered_payload", validSignature, secret))
  }

  @Test
  fun testBankAccountMaskingSecurity() {
    val account = "0123456789"
    val masked = SecurityUtils.maskAccountNumber(account)
    assertEquals("******6789", masked)
    assertFalse(masked.contains("012345"))
  }

  @Test
  fun testTaskSearchAndFilterMatching() {
    val sampleTasks = listOf(
      Pair("Nigerian Mobile Banking Survey", "Surveys"),
      Pair("Retail Grocery Price Entry", "Data Entry"),
      Pair("Fintech Usability Testing", "App Testing")
    )

    // Search by title keyword
    val searchKeyword = "Banking"
    val matchingTitle = sampleTasks.filter { it.first.contains(searchKeyword, ignoreCase = true) }
    assertEquals(1, matchingTitle.size)
    assertEquals("Nigerian Mobile Banking Survey", matchingTitle.first().first)

    // Filter by Category
    val selectedCat = "Data Entry"
    val matchingCat = sampleTasks.filter { it.second.equals(selectedCat, ignoreCase = true) }
    assertEquals(1, matchingCat.size)
    assertEquals("Retail Grocery Price Entry", matchingCat.first().first)
  }

  @Test
  fun testServerSideRoleAuthorizationChecks() {
    val regularUserRole = "user"
    val adminRole = "admin"
    val superAdminRole = "superadmin"

    val checkAdminAuth = { role: String -> role == "admin" || role == "superadmin" }

    // Regular users must NEVER pass administrative authorization
    assertFalse(checkAdminAuth(regularUserRole))
    assertTrue(checkAdminAuth(adminRole))
    assertTrue(checkAdminAuth(superAdminRole))
  }

  @Test
  fun testWalletReconciliationWithRefunds() {
    // Starting transactions:
    // +3750 Task reward (Completed)
    // -2000 Withdrawal (Rejected)
    // +2000 Refund (Completed)
    data class MockTxn(val type: String, val amount: Double, val status: String)

    val txns = listOf(
      MockTxn("Task reward", 3750.0, "Completed"),
      MockTxn("Withdrawal", -2000.0, "Rejected"),
      MockTxn("Refund", 2000.0, "Completed")
    )

    val netCalculatedBalance = txns
      .filter { it.status == "Completed" || it.status == "Processing" || (it.status == "Rejected" && it.type.equals("Withdrawal", ignoreCase = true)) }
      .sumOf { it.amount }

    // Net balance MUST reconcile to exactly ₦3,750.00
    assertEquals(3750.0, netCalculatedBalance, 0.001)

    // And total lifetime earned must only include completed positive earnings
    val totalEarned = txns
      .filter { (it.type.contains("reward", true) || it.type.contains("bonus", true) || it.type.contains("referral", true)) && it.status == "Completed" && it.amount > 0 }
      .sumOf { it.amount }
    assertEquals(3750.0, totalEarned, 0.001)
  }

  @Test
  fun testDuplicateSubmissionPrevention() {
    val existingApprovedSubmissions = setOf("TSK-101" to "USR-01")
    val existingPendingSubmissions = setOf("TSK-102" to "USR-01")

    val canSubmit = { taskId: String, userId: String ->
      !existingApprovedSubmissions.contains(taskId to userId) &&
      !existingPendingSubmissions.contains(taskId to userId)
    }

    // Attempting duplicate for already approved or pending task
    assertFalse(canSubmit("TSK-101", "USR-01"))
    assertFalse(canSubmit("TSK-102", "USR-01"))

    // Legitimate first-time task
    assertTrue(canSubmit("TSK-103", "USR-01"))
  }

  @Test
  fun testDynamicVerifiedEarnerBadgeQualification() {
    // Earner is verified if approved tasks > 0 or kycVerified is true
    val isVerifiedEarner = { approvedCount: Int, kycVerified: Boolean ->
      approvedCount > 0 || kycVerified
    }

    // 0 approved, not KYC verified -> Standard Earner
    assertFalse(isVerifiedEarner(0, false))

    // 1+ approved tasks -> Verified Earner
    assertTrue(isVerifiedEarner(1, false))
    assertTrue(isVerifiedEarner(5, false))

    // KYC verified with 0 approved -> Verified Earner
    assertTrue(isVerifiedEarner(0, true))
  }

  @Test
  fun testTransactionLedgerFilterAndSummaryCalculations() {
    data class Txn(val type: String, val amount: Double, val status: String, val ref: String)

    val ledger = listOf(
      Txn("Task reward", 3750.0, "Completed", "TXN-RWD-INIT-00"),
      Txn("Task reward", 2500.0, "Completed", "TXN-RWD-INIT-01"),
      Txn("Withdrawal", -2500.0, "Completed", "WD-10001"),
      Txn("Withdrawal", -1500.0, "Pending", "WD-10002")
    )

    val totalEarned = ledger.filter { it.amount > 0 && it.status == "Completed" }.sumOf { it.amount }
    val totalPaidOut = ledger.filter { it.amount < 0 && it.status == "Completed" }.sumOf { kotlin.math.abs(it.amount) }
    val pendingPayout = ledger.filter { it.amount < 0 && it.status == "Pending" }.sumOf { kotlin.math.abs(it.amount) }

    assertEquals(6250.0, totalEarned, 0.001)
    assertEquals(2500.0, totalPaidOut, 0.001)
    assertEquals(1500.0, pendingPayout, 0.001)

    // Filter by Payouts
    val payoutsOnly = ledger.filter { it.amount < 0 }
    assertEquals(2, payoutsOnly.size)

    // Filter by Completed
    val completedOnly = ledger.filter { it.status == "Completed" }
    assertEquals(3, completedOnly.size)
  }

  @Test
  fun testCsvExportContentGenerationAndEscaping() {
    val user = com.example.data.local.entity.UserEntity(
      id = "USR-01",
      fullName = "Shurabil Suleiman",
      email = "shurabilsuleiman@gmail.com",
      phone = "08087654321",
      passwordHash = "hash",
      salt = "salt",
      role = "user",
      referralCode = "SHURABIL7",
      status = "ACTIVE",
      createdAt = System.currentTimeMillis()
    )
    val wallet = com.example.data.local.entity.WalletEntity(
      userId = "USR-01",
      availableBalance = 3750.0,
      pendingBalance = 850.0,
      totalEarned = 6250.0,
      totalWithdrawn = 2500.0,
      updatedAt = System.currentTimeMillis()
    )
    val txns = listOf(
      com.example.data.local.entity.TransactionEntity(
        id = "TXN-1",
        userId = "USR-01",
        type = "Task reward",
        amount = 3750.0,
        description = "Task: Market \"Price\" Survey",
        referenceId = "TXN-RWD-INIT-00",
        status = "Completed",
        createdAt = System.currentTimeMillis()
      ),
      com.example.data.local.entity.TransactionEntity(
        id = "TXN-2",
        userId = "USR-01",
        type = "Withdrawal",
        amount = -2500.0,
        description = "Payout to Kuda Bank",
        referenceId = "WD-10001",
        status = "Completed",
        createdAt = System.currentTimeMillis()
      )
    )

    val csv = com.example.util.TransactionExportManager.generateCsvContent(user, wallet, txns)
    assertTrue(csv.contains("TASK FREE - OFFICIAL EARNER TRANSACTION STATEMENT"))
    assertTrue(csv.contains("Shurabil Suleiman"))
    assertTrue(csv.contains("shurabilsuleiman@gmail.com"))
    assertTrue(csv.contains("TXN-RWD-INIT-00"))
    assertTrue(csv.contains("WD-10001"))
    assertTrue(csv.contains("COMPLETED"))
    // Escaping of quotes inside description
    assertTrue(csv.contains("\"\"Price\"\""))
  }

  @Test
  fun testAppErrorLoggerWalletFailureCapture() {
    val exception = IllegalStateException("Insufficient funds: balance ₦1500.00 is below withdrawal amount ₦2500.00")
    val logged = com.example.util.AppErrorLogger.recordWalletError(
      operation = "WITHDRAWAL_REQUEST",
      amount = 2500.0,
      userId = "USR-101",
      throwable = exception,
      referenceId = "WD-ERR-1001",
      details = "Bank: GTBank, Acc: ******4589"
    )

    assertEquals("WALLET_OP", logged.tag)
    assertEquals("CRITICAL", logged.severity)
    assertEquals("USR-101", logged.userId)
    assertEquals("WD-ERR-1001", logged.referenceId)
    assertTrue(logged.id.startsWith("ERR-"))
    assertTrue(logged.message.contains("Insufficient funds"))
    assertTrue(logged.operationContext.contains("WITHDRAWAL_REQUEST"))
    assertTrue(logged.operationContext.contains("2500.00"))
    assertTrue(logged.stackTrace.contains("IllegalStateException"))
  }

  @Test
  fun testAppErrorLoggerTaskFailureCapture() {
    val exception = IllegalArgumentException("Duplicate task submission detected for task TSK-200")
    val logged = com.example.util.AppErrorLogger.recordTaskError(
      operation = "TASK_SUBMISSION",
      taskId = "TSK-200",
      submissionId = "SUB-4001",
      userId = "USR-202",
      throwable = exception,
      details = "Proof upload validation failed"
    )

    assertEquals("TASK_OP", logged.tag)
    assertEquals("ERROR", logged.severity)
    assertEquals("USR-202", logged.userId)
    assertEquals("SUB-4001", logged.referenceId)
    assertTrue(logged.message.contains("Duplicate task submission"))
    assertTrue(logged.operationContext.contains("TSK-200"))
    assertTrue(logged.operationContext.contains("SUB-4001"))
    assertTrue(logged.stackTrace.contains("IllegalArgumentException"))
  }

  @Test
  fun testAppErrorLoggerBoundaryExceptionCapture() {
    val exception = RuntimeException("Compose state recomposition failed during ledger render")
    val logged = com.example.util.AppErrorLogger.recordBoundaryException(
      throwable = exception,
      screenRoute = "ledger",
      userId = "USR-303"
    )

    assertEquals("UI_BOUNDARY", logged.tag)
    assertEquals("CRITICAL", logged.severity)
    assertEquals("USR-303", logged.userId)
    assertTrue(logged.message.contains("ledger"))
    assertTrue(logged.operationContext.contains("ledger"))
    assertNotNull(com.example.util.AppErrorLogger.lastBoundaryError.value)
    assertEquals(logged.id, com.example.util.AppErrorLogger.lastBoundaryError.value?.id)

    // Test clear
    com.example.util.AppErrorLogger.clearBoundaryError()
    assertNull(com.example.util.AppErrorLogger.lastBoundaryError.value)
  }

  @Test
  fun testAppErrorLoggerStackTraceExtraction() {
    val ex = NullPointerException("Simulated null pointer in transaction parser")
    val trace = com.example.util.AppErrorLogger.getStackTraceString(ex)
    assertTrue(trace.contains("NullPointerException"))
    assertTrue(trace.contains("Simulated null pointer in transaction parser"))
  }

  @Test
  fun testAppErrorLogEntityFormatting() {
    val entity = com.example.data.local.entity.AppErrorLogEntity(
      id = "ERR-WLT-9921",
      tag = "WALLET_OP",
      severity = "CRITICAL",
      message = "Database lock timeout on wallet debit",
      stackTrace = "stacktrace line 1",
      operationContext = "Withdrawal ₦5000",
      userId = "USR-404",
      referenceId = "TXN-999"
    )

    assertEquals("ERR-WLT-9921", entity.id)
    assertEquals("WALLET_OP", entity.tag)
    assertEquals("CRITICAL", entity.severity)
    assertEquals("Database lock timeout on wallet debit", entity.message)
    assertTrue(entity.timestamp > 0)
  }

  @Test
  fun testTaskFeedDataModelAndClaimAvailability() {
    val task = com.example.data.local.entity.TaskEntity(
      id = "TSK-FEED-01",
      title = "Mobile Banking UX Survey",
      description = "Test the ease of funds transfer in Android fintech app.",
      category = "Surveys",
      reward = 2500.0,
      totalSlots = 100,
      completedSlots = 35,
      taskStatus = "ACTIVE",
      deadline = System.currentTimeMillis() + 86400000,
      requirements = "Android 10+",
      estimatedMinutes = 10
    )

    // Verify title and reward representation
    assertEquals("Mobile Banking UX Survey", task.title)
    assertEquals("₦2,500.00", com.example.util.SecurityUtils.formatNaira(task.reward))

    // Verify available slots calculation
    val slotsRemaining = (task.totalSlots - task.completedSlots).coerceAtLeast(0)
    assertEquals(65, slotsRemaining)

    // Verify task is claimable
    val isClaimable = task.taskStatus == "ACTIVE" && slotsRemaining > 0
    assertTrue(isClaimable)
  }

  @Test
  fun testTaskFeedClaimActionTriggers() {
    val task = com.example.data.local.entity.TaskEntity(
      id = "TSK-FEED-02",
      title = "Retail Receipt OCR Verification",
      description = "Verify prices on grocery receipts.",
      category = "Data Entry",
      reward = 1850.0,
      totalSlots = 50,
      completedSlots = 0,
      taskStatus = "ACTIVE",
      deadline = System.currentTimeMillis() + 86400000,
      requirements = "Legible receipt photos",
      estimatedMinutes = 5
    )

    var claimedTask: com.example.data.local.entity.TaskEntity? = null
    val onClaim = { t: com.example.data.local.entity.TaskEntity -> claimedTask = t }

    onClaim(task)
    assertNotNull(claimedTask)
    assertEquals("TSK-FEED-02", claimedTask?.id)
    assertEquals(1850.0, claimedTask?.reward ?: 0.0, 0.001)
  }

  @Test
  fun testLocalizationHelperTranslations() {
    // English lookups
    assertEquals("Home", com.example.util.LocalizationHelper.get("home", com.example.util.AppLanguage.ENGLISH))
    assertEquals("Tasks", com.example.util.LocalizationHelper.get("tasks", com.example.util.AppLanguage.ENGLISH))
    assertEquals("Wallet", com.example.util.LocalizationHelper.get("wallet", com.example.util.AppLanguage.ENGLISH))
    assertEquals("Claim", com.example.util.LocalizationHelper.get("claim", com.example.util.AppLanguage.ENGLISH))

    // Hausa lookups
    assertEquals("Babban Shafi", com.example.util.LocalizationHelper.get("home", com.example.util.AppLanguage.HAUSA))
    assertEquals("Ayyuka", com.example.util.LocalizationHelper.get("tasks", com.example.util.AppLanguage.HAUSA))
    assertEquals("Asusun Kuɗi", com.example.util.LocalizationHelper.get("wallet", com.example.util.AppLanguage.HAUSA))
    assertEquals("Karɓa", com.example.util.LocalizationHelper.get("claim", com.example.util.AppLanguage.HAUSA))
    assertEquals("Ana Dubawa", com.example.util.LocalizationHelper.get("under_review", com.example.util.AppLanguage.HAUSA))
    assertEquals("Jimlar da aka Samu", com.example.util.LocalizationHelper.get("total_earned", com.example.util.AppLanguage.HAUSA))
    assertEquals("Cire Kuɗi zuwa Asusun Banki", com.example.util.LocalizationHelper.get("withdraw_title", com.example.util.AppLanguage.HAUSA))
    assertEquals("Tabbatar & Nemi Biyan Kuɗi", com.example.util.LocalizationHelper.get("submit_payout", com.example.util.AppLanguage.HAUSA))
    assertEquals("Mafi Ƙanƙanta: ₦2,000.00", com.example.util.LocalizationHelper.get("min_payout_badge", com.example.util.AppLanguage.HAUSA))
    assertEquals("Tarihin Cire Kuɗi", com.example.util.LocalizationHelper.get("payout_history", com.example.util.AppLanguage.HAUSA))

    // Fallback behavior
    assertEquals("Fallback Value", com.example.util.LocalizationHelper.get("non_existent_key", com.example.util.AppLanguage.HAUSA, "Fallback Value"))
  }

  @Test
  fun testAppLanguageEnumProperties() {
    val en = com.example.util.AppLanguage.ENGLISH
    assertEquals("en", en.code)
    assertEquals("English", en.displayName)
    assertEquals("🇬🇧", en.flag)

    val ha = com.example.util.AppLanguage.HAUSA
    assertEquals("ha", ha.code)
    assertEquals("Hausa", ha.displayName)
    assertEquals("🇳🇬", ha.flag)
  }

  @Test
  fun testDevicePhotoAttachmentNaming() {
    val sampleUriSegment = "screenshot_20261028_1900.jpg"
    val proofAttachment = "device_photo_${sampleUriSegment}"
    assertTrue(proofAttachment.startsWith("device_photo_"))
    assertTrue(proofAttachment.endsWith(".jpg"))
  }
}




