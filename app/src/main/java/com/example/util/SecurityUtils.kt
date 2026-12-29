package com.example.util

import java.security.MessageDigest
import java.security.SecureRandom
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

object SecurityUtils {

    fun generateSalt(): String {
        val random = SecureRandom()
        val salt = ByteArray(16)
        random.nextBytes(salt)
        return salt.joinToString("") { "%02x".format(it) }
    }

    fun hashPassword(password: String, salt: String): String {
        val combined = password + salt
        val md = MessageDigest.getInstance("SHA-256")
        val bytes = md.digest(combined.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun verifyPassword(password: String, salt: String, expectedHash: String): Boolean {
        return hashPassword(password, salt) == expectedHash
    }

    fun generateId(prefix: String): String {
        val randomPart = UUID.randomUUID().toString().replace("-", "").take(8).uppercase(Locale.ROOT)
        return "$prefix-$randomPart"
    }

    fun generateTaskId(): String {
        val randomPart = UUID.randomUUID().toString().replace("-", "").take(8).uppercase(Locale.ROOT)
        return "TSK-$randomPart"
    }

    fun generateSubmissionId(): String {
        val num = (100000..999999).random()
        return "TF-SUB-$num"
    }

    fun generateWithdrawalId(): String {
        val num = (10000..99999).random()
        return "WD-$num"
    }

    fun generateTicketId(): String {
        val num = (10000..99999).random()
        return "TCK-$num"
    }

    fun generateTransferRef(gateway: String = "NIBSS"): String {
        val randomPart = UUID.randomUUID().toString().replace("-", "").take(10).uppercase(Locale.ROOT)
        return "TRF-$gateway-$randomPart"
    }

    data class BankInfo(
        val code: String,
        val name: String,
        val paystackCode: String = code,
        val category: String = "Commercial"
    )

    val NIGERIAN_BANKS = listOf(
        BankInfo("090267", "Kuda Bank", paystackCode = "50211", category = "Fintech / MFB"),
        BankInfo("999992", "OPay", paystackCode = "999992", category = "Fintech / Wallet"),
        BankInfo("090405", "Moniepoint MFB", paystackCode = "50515", category = "Fintech / MFB"),
        BankInfo("044150", "Access Bank", paystackCode = "044", category = "Commercial"),
        BankInfo("033153", "United Bank for Africa (UBA)", paystackCode = "033", category = "Commercial"),
        BankInfo("057150", "Zenith Bank", paystackCode = "057", category = "Commercial"),
        BankInfo("058152", "Guaranty Trust Bank (GTBank)", paystackCode = "058", category = "Commercial"),
        BankInfo("011151", "First Bank of Nigeria", paystackCode = "011", category = "Commercial"),
        BankInfo("301", "Jaiz Bank", paystackCode = "301", category = "Non-Interest"),
        BankInfo("070150", "Fidelity Bank", paystackCode = "070", category = "Commercial"),
        BankInfo("214150", "First City Monument Bank (FCMB)", paystackCode = "214", category = "Commercial"),
        BankInfo("032", "Union Bank of Nigeria", paystackCode = "032", category = "Commercial"),
        BankInfo("032080", "Wema Bank (ALAT)", paystackCode = "035", category = "Commercial"),
        BankInfo("999991", "PalmPay", paystackCode = "999991", category = "Fintech / Wallet"),
        BankInfo("232", "Sterling Bank", paystackCode = "232", category = "Commercial"),
        BankInfo("221", "Stanbic IBTC Bank", paystackCode = "221", category = "Commercial"),
        BankInfo("050", "Ecobank Nigeria", paystackCode = "050", category = "Commercial"),
        BankInfo("076", "Polaris Bank", paystackCode = "076", category = "Commercial"),
        BankInfo("215", "Unity Bank", paystackCode = "215", category = "Commercial"),
        BankInfo("082", "Keystone Bank", paystackCode = "082", category = "Commercial"),
        BankInfo("101", "Providus Bank", paystackCode = "101", category = "Commercial"),
        BankInfo("068", "Standard Chartered Bank", paystackCode = "068", category = "Commercial"),
        BankInfo("302", "TAJ Bank", paystackCode = "302", category = "Non-Interest"),
        BankInfo("303", "Lotus Bank", paystackCode = "303", category = "Non-Interest"),
        BankInfo("102", "Titan Trust Bank", paystackCode = "102", category = "Commercial"),
        BankInfo("104", "Parallex Bank", paystackCode = "104", category = "Commercial"),
        BankInfo("103", "Globus Bank", paystackCode = "00103", category = "Commercial"),
        BankInfo("50746", "VFD Microfinance Bank", paystackCode = "566", category = "Fintech / MFB"),
        BankInfo("51310", "FairMoney Microfinance Bank", paystackCode = "51318", category = "Fintech / MFB"),
        BankInfo("565", "Carbon", paystackCode = "565", category = "Fintech / MFB")
    )

    fun resolvePaystackBankCode(bankCode: String): String {
        val clean = bankCode.trim()
        val match = NIGERIAN_BANKS.firstOrNull {
            it.code.equals(clean, ignoreCase = true) || it.paystackCode.equals(clean, ignoreCase = true)
        }
        return match?.paystackCode ?: clean
    }

    fun findNigerianBank(query: String, catalog: List<BankInfo> = NIGERIAN_BANKS): BankInfo? {
        val clean = query.trim()
        return catalog.firstOrNull {
            it.code.equals(clean, ignoreCase = true) ||
                it.paystackCode.equals(clean, ignoreCase = true) ||
                it.name.equals(clean, ignoreCase = true)
        }
    }

    fun generateReferralCode(): String {
        val allowedChars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val part = (1..5).map { allowedChars.random() }.joinToString("")
        return "TASKFREE-$part"
    }

    fun maskAccountNumber(accountNumber: String): String {
        if (accountNumber.length <= 4) return accountNumber
        val last4 = accountNumber.takeLast(4)
        val masked = "*".repeat(accountNumber.length - 4)
        return "$masked$last4"
    }

    fun formatNaira(amount: Double): String {
        val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        return "₦${formatter.format(amount)}"
    }

    fun formatDate(timestamp: Long): String {
        val sdf = SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    fun formatDateShort(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    fun computeHmacSha512(data: String, secretKey: String): String {
        val algorithm = "HmacSHA512"
        val keySpec = javax.crypto.spec.SecretKeySpec(secretKey.toByteArray(Charsets.UTF_8), algorithm)
        val mac = javax.crypto.Mac.getInstance(algorithm)
        mac.init(keySpec)
        val bytes = mac.doFinal(data.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun verifyHmacSignature(payload: String, signature: String, secretKey: String): Boolean {
        if (signature.isBlank() || secretKey.isBlank()) return false
        val computed = computeHmacSha512(payload, secretKey)
        return computed.equals(signature, ignoreCase = true)
    }
}
