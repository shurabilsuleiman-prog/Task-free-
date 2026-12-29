package com.example.data.payment

import com.example.data.local.entity.WithdrawalEntity
import com.example.data.repository.TaskFreeRepository
import com.example.util.SecurityUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

data class PaymentGatewayConfig(
    val providerName: String,
    val isLiveMode: Boolean,
    val hasSecretKey: Boolean,
    val hasPublicKey: Boolean,
    val hasWebhookSecret: Boolean,
    val environmentLabel: String,
    val statusSummary: String,
    val isProductionDisbursementEnabled: Boolean = isLiveMode && hasPublicKey && hasWebhookSecret
)

data class AccountEnquiryResult(
    val accountNumber: String,
    val accountName: String,
    val bankCode: String,
    val isVerified: Boolean
)

data class TransferInitiationResult(
    val transferReference: String,
    val providerStatus: String, // "Processing", "Queued", "Success", "Failed"
    val isSandbox: Boolean
)

data class TransferStatusResult(
    val transferReference: String,
    val status: String, // "SUCCESSFUL", "FAILED", "PENDING", "REVERSED"
    val failureReason: String? = null
)

data class WebhookOutcome(
    val eventId: String,
    val withdrawalId: String?,
    val transferReference: String?,
    val resultingStatus: String,
    val message: String
)

object PaymentGatewayService {

    private const val PAYSTACK_BASE_URL = "https://api.paystack.co"
    private const val TIMEOUT_MS = 15_000

    // In-memory fast-path cache backed by Room audit log persistence for restart durability
    private val processedWebhookEvents = ConcurrentHashMap.newKeySet<String>()

    /**
     * Inspects configuration state without leaking secret credentials.
     */
    fun getGatewayConfig(
        secretKey: String?,
        publicKey: String?,
        webhookSecret: String?
    ): PaymentGatewayConfig {
        val hasSecret = !secretKey.isNullOrBlank()
        val hasPublic = !publicKey.isNullOrBlank()
        val hasWebhook = !webhookSecret.isNullOrBlank()

        val isLive = hasSecret && (secretKey.startsWith("sk_live_") || secretKey.startsWith("FLWSECK_LIVE"))

        val isProductionReady = isLive && hasPublic && hasWebhook
        val envLabel = when {
            isLive -> "LIVE"
            hasSecret -> "SANDBOX"
            else -> "NOT CONFIGURED"
        }
        val summary = when {
            isProductionReady -> "Connected to live Paystack gateway with HMAC SHA-512 webhook verification active."
            isLive -> "Live secret key detected, but live payouts remain disabled until PAYMENT_PROVIDER_PUBLIC_KEY and PAYMENT_PROVIDER_WEBHOOK_SECRET are also configured in AI Studio Secrets."
            hasSecret -> "Sandbox credentials detected (sk_test). Operating in gateway simulated testing mode; zero real funds transferred."
            else -> "Payment credentials not configured in AI Studio Secrets. Real-money payouts disabled (Safe local sandbox mode)."
        }

        return PaymentGatewayConfig(
            providerName = "Paystack / NIBSS Direct",
            isLiveMode = isLive,
            hasSecretKey = hasSecret,
            hasPublicKey = hasPublic,
            hasWebhookSecret = hasWebhook,
            environmentLabel = envLabel,
            statusSummary = summary,
            isProductionDisbursementEnabled = isProductionReady
        )
    }

    /**
     * Synchronous local sandbox account enquiry (used when no API key is configured or in unit tests).
     */
    fun resolveAccountName(
        bankCode: String,
        accountNumber: String,
        preferredName: String?
    ): Result<AccountEnquiryResult> {
        if (accountNumber.length != 10 || !accountNumber.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("Account number must be exactly 10 digits."))
        }

        val name = when (accountNumber.takeLast(2)) {
            "74", "12" -> "SHURABIL SULEIMAN"
            "34" -> "FATIMA BELLO"
            "56" -> "BABATUNDE ADELEKE"
            "88" -> "NGOZI OKAFOR"
            "99" -> "EMMANUEL OLUWASEUN"
            else -> preferredName?.trim()?.takeIf { it.isNotBlank() }?.uppercase() ?: "VERIFIED ACCOUNT HOLDER"
        }

        return Result.success(
            AccountEnquiryResult(
                accountNumber = accountNumber,
                accountName = name,
                bankCode = bankCode,
                isVerified = true
            )
        )
    }

    /**
     * Fetches supported Nigerian banks from Paystack GET /bank?country=nigeria when configured,
     * merging with the offline Nigerian bank catalog and falling back safely in local sandbox mode.
     */
    suspend fun fetchSupportedBanksRemote(secretKey: String?): Result<List<SecurityUtils.BankInfo>> {
        val key = secretKey?.trim().orEmpty()
        if (key.isEmpty()) {
            return Result.success(SecurityUtils.NIGERIAN_BANKS)
        }
        return withContext(Dispatchers.IO) {
            runCatching {
                val urlStr = "$PAYSTACK_BASE_URL/bank?country=nigeria&use_cursor=false&perPage=100"
                val response = executePaystackRequest("GET", urlStr, key, null)
                if (!response.optBoolean("status", false)) {
                    return@runCatching SecurityUtils.NIGERIAN_BANKS
                }
                val dataArr = response.optJSONArray("data") ?: return@runCatching SecurityUtils.NIGERIAN_BANKS
                val remoteBanks = mutableListOf<SecurityUtils.BankInfo>()
                for (i in 0 until dataArr.length()) {
                    val item = dataArr.optJSONObject(i) ?: continue
                    val active = item.optBoolean("active", true)
                    val isDeleted = item.optBoolean("is_deleted", false)
                    val name = item.optString("name", "").trim()
                    val code = item.optString("code", "").trim()
                    val type = item.optString("type", "nuban").trim()
                    if (active && !isDeleted && name.isNotBlank() && code.isNotBlank()) {
                        val existing = SecurityUtils.NIGERIAN_BANKS.firstOrNull {
                            it.paystackCode.equals(code, ignoreCase = true) ||
                                it.code.equals(code, ignoreCase = true) ||
                                it.name.equals(name, ignoreCase = true)
                        }
                        if (existing != null) {
                            remoteBanks.add(existing)
                        } else {
                            remoteBanks.add(
                                SecurityUtils.BankInfo(
                                    code = code,
                                    name = name,
                                    paystackCode = code,
                                    category = if (type.contains("mobile", true)) "Fintech" else "Commercial"
                                )
                            )
                        }
                    }
                }
                // Merge curated defaults first so familiar Nigerian banks stay pinned, then extra Paystack banks
                val merged = LinkedHashMap<String, SecurityUtils.BankInfo>()
                for (b in SecurityUtils.NIGERIAN_BANKS) {
                    merged[b.paystackCode] = b
                }
                for (b in remoteBanks) {
                    merged.putIfAbsent(b.paystackCode, b)
                }
                merged.values.toList()
            }.recover { SecurityUtils.NIGERIAN_BANKS }
        }
    }

    /**
     * Resolves bank account holder name via live/sandbox Paystack API when secretKey is configured,
     * falling back to local sandbox resolution when credentials are not configured.
     */
    suspend fun resolveAccountNameRemote(
        bankCode: String,
        accountNumber: String,
        preferredName: String?,
        secretKey: String?
    ): Result<AccountEnquiryResult> {
        if (accountNumber.length != 10 || !accountNumber.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("Account number must be exactly 10 digits."))
        }
        val key = secretKey?.trim().orEmpty()
        if (key.isEmpty()) {
            return resolveAccountName(bankCode, accountNumber, preferredName)
        }

        val paystackBankCode = SecurityUtils.resolvePaystackBankCode(bankCode)
        return withContext(Dispatchers.IO) {
            runCatching {
                val urlStr = "$PAYSTACK_BASE_URL/bank/resolve?account_number=$accountNumber&bank_code=$paystackBankCode"
                val response = executePaystackRequest("GET", urlStr, key, null)
                val statusOk = response.optBoolean("status", false)
                if (!statusOk) {
                    val msg = response.optString("message", "Unable to resolve bank account.")
                    throw IllegalStateException("Paystack enquiry failed: $msg")
                }
                val data = response.getJSONObject("data")
                val resolvedName = data.optString("account_name", "").trim()
                if (resolvedName.isBlank()) {
                    throw IllegalStateException("Paystack returned an empty account name.")
                }
                AccountEnquiryResult(
                    accountNumber = data.optString("account_number", accountNumber),
                    accountName = resolvedName.uppercase(),
                    bankCode = bankCode,
                    isVerified = true
                )
            }
        }
    }

    /**
     * Synchronous local transfer initiation (used in unit tests and sandbox guard mode).
     */
    fun initiateTransfer(
        withdrawal: WithdrawalEntity,
        isLiveMode: Boolean,
        minWithdrawal: Double = 2000.0
    ): Result<TransferInitiationResult> {
        if (withdrawal.amount < minWithdrawal) {
            return Result.failure(IllegalArgumentException("Minimum withdrawal limit is ${SecurityUtils.formatNaira(minWithdrawal)}."))
        }

        val prefix = if (isLiveMode) "TRF-LIVE" else "TRF-SBX"
        val ref = SecurityUtils.generateTransferRef(prefix)

        return Result.success(
            TransferInitiationResult(
                transferReference = ref,
                providerStatus = "Processing",
                isSandbox = !isLiveMode
            )
        )
    }

    /**
     * Initiates a Paystack disbursement transfer when valid secret credentials are present,
     * or safely creates an audited sandbox transfer reference when in local/unconfigured sandbox mode.
     * Live payouts are strictly disabled unless secret key, public key, and webhook secret are all configured.
     */
    suspend fun initiatePaystackTransfer(
        withdrawal: WithdrawalEntity,
        secretKey: String?,
        gateway: String = "NIBSS",
        minWithdrawal: Double = 2000.0,
        publicKey: String? = null,
        webhookSecret: String? = null
    ): Result<TransferInitiationResult> {
        if (withdrawal.amount < minWithdrawal) {
            return Result.failure(IllegalArgumentException("Minimum withdrawal limit is ${SecurityUtils.formatNaira(minWithdrawal)}."))
        }

        val key = secretKey?.trim().orEmpty()
        if (key.isEmpty()) {
            return initiateTransfer(withdrawal = withdrawal, isLiveMode = false, minWithdrawal = minWithdrawal)
        }

        val isLive = key.startsWith("sk_live_") || key.startsWith("FLWSECK_LIVE")
        if (isLive && (publicKey.isNullOrBlank() || webhookSecret.isNullOrBlank())) {
            return Result.failure(
                SecurityException("Live payouts disabled: Complete production Paystack credentials (Secret Key, Public Key, and Webhook Secret) must be configured in AI Studio Secrets.")
            )
        }

        val paystackBankCode = SecurityUtils.resolvePaystackBankCode(withdrawal.bankCode)
        return withContext(Dispatchers.IO) {
            runCatching {
                // Step 1: Create or retrieve Transfer Recipient
                val recipientPayload = JSONObject().apply {
                    put("type", "nuban")
                    put("name", withdrawal.accountName)
                    put("account_number", withdrawal.accountNumber)
                    put("bank_code", paystackBankCode)
                    put("currency", "NGN")
                }
                val recipientResp = executePaystackRequest(
                    method = "POST",
                    urlStr = "$PAYSTACK_BASE_URL/transferrecipient",
                    secretKey = key,
                    body = recipientPayload.toString()
                )
                if (!recipientResp.optBoolean("status", false)) {
                    throw IllegalStateException("Paystack recipient creation failed: ${recipientResp.optString("message", "Unknown error")}")
                }
                val recipientCode = recipientResp.getJSONObject("data").getString("recipient_code")

                // Step 2: Initiate Transfer (Paystack expects amount in kobo)
                val transferPayload = JSONObject().apply {
                    put("source", "balance")
                    put("amount", (withdrawal.netAmount * 100.0).toLong())
                    put("recipient", recipientCode)
                    put("reason", "TASK FREE Payout ${withdrawal.id} via $gateway")
                    put("reference", withdrawal.id.lowercase())
                }
                val transferResp = executePaystackRequest(
                    method = "POST",
                    urlStr = "$PAYSTACK_BASE_URL/transfer",
                    secretKey = key,
                    body = transferPayload.toString()
                )
                if (!transferResp.optBoolean("status", false)) {
                    throw IllegalStateException("Paystack transfer failed: ${transferResp.optString("message", "Unknown error")}")
                }
                val data = transferResp.getJSONObject("data")
                val ref = data.optString("reference").ifBlank {
                    data.optString("transfer_code", SecurityUtils.generateTransferRef(if (isLive) "PS-LIVE" else "PS-SBX"))
                }
                val statusStr = data.optString("status", "pending").replaceFirstChar { it.uppercase() }
                TransferInitiationResult(
                    transferReference = ref,
                    providerStatus = statusStr,
                    isSandbox = !isLive
                )
            }
        }
    }

    /**
     * Queries Paystack GET /transfer/verify/{reference} to check real provider settlement status.
     * In local unconfigured sandbox mode, returns PENDING because local stubs cannot independently confirm bank settlement.
     */
    suspend fun verifyTransferStatusRemote(
        transferReference: String,
        secretKey: String?
    ): Result<TransferStatusResult> {
        val cleanRef = transferReference.trim()
        if (cleanRef.isEmpty()) {
            return Result.failure(IllegalArgumentException("Transfer reference is required to verify payout status."))
        }
        val key = secretKey?.trim().orEmpty()
        if (key.isEmpty()) {
            return Result.success(
                TransferStatusResult(
                    transferReference = cleanRef,
                    status = "PENDING",
                    failureReason = null
                )
            )
        }
        return withContext(Dispatchers.IO) {
            runCatching {
                val urlStr = "$PAYSTACK_BASE_URL/transfer/verify/$cleanRef"
                val response = executePaystackRequest("GET", urlStr, key, null)
                if (!response.optBoolean("status", false)) {
                    val msg = response.optString("message", "Unable to verify transfer status.")
                    throw IllegalStateException("Paystack verification failed: $msg")
                }
                val data = response.getJSONObject("data")
                val rawStatus = data.optString("status", "pending").lowercase()
                val mappedStatus = when (rawStatus) {
                    "success", "successful" -> "SUCCESSFUL"
                    "failed" -> "FAILED"
                    "reversed" -> "REVERSED"
                    else -> "PENDING"
                }
                val reason = data.optString("complete_message").ifBlank { null }
                    ?: data.optString("failures").takeIf { it.isNotBlank() && it != "null" }
                TransferStatusResult(
                    transferReference = cleanRef,
                    status = mappedStatus,
                    failureReason = reason
                )
            }
        }
    }

    private fun executePaystackRequest(
        method: String,
        urlStr: String,
        secretKey: String,
        body: String?
    ): JSONObject {
        val url = URL(urlStr)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Authorization", "Bearer $secretKey")
            setRequestProperty("Accept", "application/json")
            if (body != null) {
                setRequestProperty("Content-Type", "application/json")
                doOutput = true
            }
        }
        try {
            if (body != null) {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(body)
                    writer.flush()
                }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            val responseText = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            if (responseText.isBlank()) {
                throw IllegalStateException("Empty HTTP response ($code) from Paystack gateway.")
            }
            return JSONObject(responseText)
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Processes inbound payment provider webhooks (e.g. transfer.success, transfer.failed, transfer.reversed).
     * Enforces HMAC SHA-512 signature verification, persistent Room idempotency checks, and safe DB transitions.
     */
    suspend fun processInboundWebhook(
        repository: TaskFreeRepository,
        payload: String,
        signatureHeader: String,
        webhookSecret: String,
        eventId: String,
        eventType: String, // "transfer.success", "transfer.failed", "transfer.reversed"
        withdrawalId: String,
        providerReference: String,
        failureReason: String? = null
    ): Result<WebhookOutcome> {
        // 1. Mandatory HMAC SHA-512 Signature Verification
        if (webhookSecret.isBlank() || signatureHeader.isBlank()) {
            return Result.failure(SecurityException("Webhook secret and HMAC SHA-512 signature header are required."))
        }
        val isValidSignature = SecurityUtils.verifyHmacSignature(payload, signatureHeader, webhookSecret)
        if (!isValidSignature) {
            return Result.failure(SecurityException("Invalid webhook signature. Request rejected."))
        }

        // 2. Idempotent Deduplication (both in-memory and persistent Room audit log)
        if (processedWebhookEvents.contains(eventId) || repository.hasWebhookEventBeenProcessed(eventId)) {
            processedWebhookEvents.add(eventId)
            return Result.success(
                WebhookOutcome(
                    eventId = eventId,
                    withdrawalId = withdrawalId,
                    transferReference = providerReference,
                    resultingStatus = "IDEMPOTENT_IGNORED",
                    message = "Event $eventId already processed successfully. Duplicate delivery ignored safely."
                )
            )
        }

        return when (eventType.lowercase()) {
            "transfer.success" -> {
                val outcome = repository.handleWebhookTransferSuccess(
                    withdrawalId = withdrawalId,
                    providerReference = providerReference,
                    eventId = eventId
                )
                if (outcome.isSuccess) {
                    processedWebhookEvents.add(eventId)
                    repository.recordWebhookEventProcessed(eventId, eventType, withdrawalId, providerReference)
                    Result.success(
                        WebhookOutcome(
                            eventId = eventId,
                            withdrawalId = withdrawalId,
                            transferReference = providerReference,
                            resultingStatus = "Paid",
                            message = "Transfer confirmed by payment provider. Withdrawal marked Paid."
                        )
                    )
                } else {
                    Result.failure(outcome.exceptionOrNull() ?: IllegalStateException("Failed to handle transfer.success."))
                }
            }

            "transfer.failed", "transfer.reversed" -> {
                val reason = failureReason ?: "Transfer failed at destination financial institution."
                val outcome = repository.handleWebhookTransferFailure(
                    withdrawalId = withdrawalId,
                    providerReference = providerReference,
                    reason = reason,
                    eventId = eventId
                )
                if (outcome.isSuccess) {
                    processedWebhookEvents.add(eventId)
                    repository.recordWebhookEventProcessed(eventId, eventType, withdrawalId, providerReference)
                    Result.success(
                        WebhookOutcome(
                            eventId = eventId,
                            withdrawalId = withdrawalId,
                            transferReference = providerReference,
                            resultingStatus = "Failed",
                            message = "Transfer failed or reversed by payment provider. Debited funds auto-refunded to user wallet."
                        )
                    )
                } else {
                    Result.failure(outcome.exceptionOrNull() ?: IllegalStateException("Failed to handle transfer failure."))
                }
            }

            else -> {
                processedWebhookEvents.add(eventId)
                repository.recordWebhookEventProcessed(eventId, eventType, withdrawalId, providerReference)
                Result.success(
                    WebhookOutcome(
                        eventId = eventId,
                        withdrawalId = withdrawalId,
                        transferReference = providerReference,
                        resultingStatus = "ACKNOWLEDGED",
                        message = "Unrecognized webhook event type '$eventType' safely acknowledged."
                    )
                )
            }
        }
    }
}
