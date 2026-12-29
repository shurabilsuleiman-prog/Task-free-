package com.example.data.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserCloudProfile(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val appUserId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val referralCode: String = "",
    val preferredLanguage: String = "en",
    val lowDataMode: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudBankAccount(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val bankName: String = "",
    val bankCode: String = "",
    val accountNumberMasked: String = "",
    val accountName: String = "",
    val preferred: Boolean = false,
    val verified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudTaskSubmission(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val taskId: String = "",
    val taskTitle: String = "",
    val rewardAmount: Double = 0.0,
    val status: String = "Under Review",
    val sandbox: Boolean = false,
    val submissionReference: String = "",
    val textAnswer: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudWithdrawalRecord(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val bankName: String = "",
    val bankCode: String = "",
    val accountNumberMasked: String = "",
    val accountName: String = "",
    val amount: Double = 0.0,
    val fee: Double = 0.0,
    val netAmount: Double = 0.0,
    val status: String = "Pending",
    val sandbox: Boolean = false,
    val reference: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudWalletSnapshot(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val availableBalance: Double = 0.0,
    val pendingBalance: Double = 0.0,
    val totalEarned: Double = 0.0,
    val totalWithdrawn: Double = 0.0,
    val sandboxAvailableBalance: Double = 0.0,
    val sandboxPendingBalance: Double = 0.0,
    val sandboxTotalEarned: Double = 0.0,
    val sandboxTotalWithdrawn: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface CloudUiState<out T> {
    data object Loading : CloudUiState<Nothing>
    data class Success<T>(val data: T) : CloudUiState<T>
    data class Error(val message: String) : CloudUiState<Nothing>
}

data class CloudSyncCounts(
    val bankAccountsCount: Int = 0,
    val submissionsCount: Int = 0,
    val withdrawalsCount: Int = 0,
    val hasProfile: Boolean = false,
    val hasWalletSnapshot: Boolean = false,
    val lastSyncedAtMillis: Long? = null
)

data class CloudSyncResult(
    val syncedProfile: Boolean = false,
    val syncedWallet: Boolean = false,
    val syncedBankAccounts: Int = 0,
    val syncedSubmissions: Int = 0,
    val syncedWithdrawals: Int = 0,
    val skippedNonSandboxLocked: Int = 0
)

fun sanitizeFirestoreId(raw: String, fallbackPrefix: String): String {
    val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
    return if (cleaned.isNotBlank()) cleaned else "${fallbackPrefix}_default"
}

fun normalizeAllowedLanguage(raw: String?): String =
    if (raw.equals("ha", ignoreCase = true)) "ha" else "en"

fun normalizeSubmissionStatus(raw: String?): String =
    when (raw) {
        "Draft", "Under Review", "More Information Required", "Approved", "Rejected" -> raw
        else -> "Under Review"
    }

fun normalizeWithdrawalStatus(raw: String?): String =
    when (raw) {
        "Pending", "Processing", "Paid", "Rejected" -> raw
        else -> "Pending"
    }
