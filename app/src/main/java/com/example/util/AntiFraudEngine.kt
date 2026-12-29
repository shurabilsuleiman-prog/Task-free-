package com.example.util

data class FraudCheckResult(
    val isSuspicious: Boolean,
    val reason: String? = null
)

object AntiFraudEngine {

    fun evaluateSubmission(
        minDurationSeconds: Int,
        actualDurationSeconds: Long,
        textAnswer: String?,
        hasAttachment: Boolean
    ): FraudCheckResult {
        // 1. Abnormally fast completion check
        if (actualDurationSeconds > 0 && actualDurationSeconds < (minDurationSeconds / 2).coerceAtLeast(10)) {
            return FraudCheckResult(
                isSuspicious = true,
                reason = "Abnormally fast task completion (${actualDurationSeconds}s vs required minimum ${minDurationSeconds}s). Possible automated or bot submission."
            )
        }

        // 2. Extremely short text check when required
        if (textAnswer != null && textAnswer.trim().length < 5 && !hasAttachment) {
            return FraudCheckResult(
                isSuspicious = true,
                reason = "Incomplete submission: text answer is too short and missing required supporting proof."
            )
        }

        // 3. Repeated spam check
        if (textAnswer != null) {
            val words = textAnswer.trim().split(Regex("\\s+"))
            if (words.size > 4 && words.distinct().size == 1) {
                return FraudCheckResult(
                    isSuspicious = true,
                    reason = "Repetitive spam text detected in submission answer."
                )
            }
        }

        return FraudCheckResult(isSuspicious = false)
    }

    fun evaluateWithdrawal(
        amount: Double,
        availableBalance: Double,
        minWithdrawal: Double,
        recentWithdrawalsCount: Int
    ): FraudCheckResult {
        if (amount > availableBalance) {
            return FraudCheckResult(
                isSuspicious = true,
                reason = "Requested withdrawal amount exceeds verified ledger balance."
            )
        }

        if (amount < minWithdrawal) {
            return FraudCheckResult(
                isSuspicious = true,
                reason = "Requested amount is below minimum withdrawal threshold of ₦$minWithdrawal."
            )
        }

        if (recentWithdrawalsCount >= 5) {
            return FraudCheckResult(
                isSuspicious = true,
                reason = "Multiple rapid withdrawal attempts detected. Account queued for admin verification."
            )
        }

        return FraudCheckResult(isSuspicious = false)
    }
}
