package com.example.data.cloud

import android.content.Context
import com.example.R
import com.example.data.local.entity.BankAccountEntity
import com.example.data.local.entity.TaskSubmissionEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.WalletEntity
import com.example.data.local.entity.WithdrawalEntity
import com.example.util.SecurityUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class TaskFreeCloudRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) {
            "User must be signed in with Google before accessing cloud sync."
        }
        if (expectedUserId != null) {
            check(uid == expectedUserId) {
                "Signed-in user changed; refusing cross-user Firestore operation."
            }
        }
        return uid
    }

    fun observeProfile(userId: String): Flow<UserCloudProfile?> = flow {
        val uid = requireUserId(userId)
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserCloudProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreCause(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeWalletSnapshot(userId: String): Flow<CloudWalletSnapshot?> = flow {
        val uid = requireUserId(userId)
        val docRef = db.collection("users").document(uid)
            .collection("walletSnapshot").document("summary")
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        CloudWalletSnapshot::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreCause(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeBankAccounts(userId: String): Flow<List<CloudBankAccount>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/bankAccounts"
        emitAll(
            db.collection("users").document(uid).collection("bankAccounts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudBankAccount::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreCause(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSubmissions(userId: String): Flow<List<CloudTaskSubmission>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/submissions"
        emitAll(
            db.collection("users").document(uid).collection("submissions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudTaskSubmission::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreCause(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeWithdrawals(userId: String): Flow<List<CloudWithdrawalRecord>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/withdrawals"
        emitAll(
            db.collection("users").document(uid).collection("withdrawals")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudWithdrawalRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreCause(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertUserProfile(
        userId: String,
        localUser: UserEntity,
        languageCode: String,
        lowDataMode: Boolean
    ): Result<Unit> {
        var docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            val fullName = localUser.fullName.trim().ifBlank { "TASK FREE User" }.take(120)
            val appUserId = localUser.id.trim().ifBlank { "LOCAL_USER" }.take(64)
            val safeLang = normalizeAllowedLanguage(languageCode)

            if (existing.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "appUserId" to appUserId,
                    "fullName" to fullName,
                    "preferredLanguage" to safeLang,
                    "lowDataMode" to lowDataMode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                localUser.email.trim().take(160).takeIf { it.isNotBlank() }?.let { updates["email"] = it }
                localUser.phone.trim().take(32).takeIf { it.isNotBlank() }?.let { updates["phone"] = it }
                localUser.referralCode.trim().take(40).takeIf { it.isNotBlank() }?.let { updates["referralCode"] = it }
                docRef.update(updates).await()
            } else {
                val payload = mapOf<String, Any?>(
                    "ownerId" to uid,
                    "appUserId" to appUserId,
                    "fullName" to fullName,
                    "email" to localUser.email.trim().take(160).ifBlank { null },
                    "phone" to localUser.phone.trim().take(32).ifBlank { null },
                    "referralCode" to localUser.referralCode.trim().take(40).ifBlank { null },
                    "preferredLanguage" to safeLang,
                    "lowDataMode" to lowDataMode,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertWalletSnapshot(userId: String, wallet: WalletEntity): Result<Unit> {
        var docPath = "users/$userId/walletSnapshot/summary"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
                .collection("walletSnapshot").document("summary")
            docPath = docRef.path
            val existing = docRef.get().await()

            val clampedAvailable = wallet.availableBalance.coerceIn(0.0, 100_000_000.0)
            val clampedPending = wallet.pendingBalance.coerceIn(0.0, 100_000_000.0)
            val clampedEarned = wallet.totalEarned.coerceIn(0.0, 100_000_000.0)
            val clampedWithdrawn = wallet.totalWithdrawn.coerceIn(0.0, 100_000_000.0)
            val clampedSbxAvailable = wallet.sandboxAvailableBalance.coerceIn(0.0, 100_000_000.0)
            val clampedSbxPending = wallet.sandboxPendingBalance.coerceIn(0.0, 100_000_000.0)
            val clampedSbxEarned = wallet.sandboxTotalEarned.coerceIn(0.0, 100_000_000.0)
            val clampedSbxWithdrawn = wallet.sandboxTotalWithdrawn.coerceIn(0.0, 100_000_000.0)

            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "availableBalance" to clampedAvailable,
                        "pendingBalance" to clampedPending,
                        "totalEarned" to clampedEarned,
                        "totalWithdrawn" to clampedWithdrawn,
                        "sandboxAvailableBalance" to clampedSbxAvailable,
                        "sandboxPendingBalance" to clampedSbxPending,
                        "sandboxTotalEarned" to clampedSbxEarned,
                        "sandboxTotalWithdrawn" to clampedSbxWithdrawn,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "ownerId" to uid,
                        "availableBalance" to clampedAvailable,
                        "pendingBalance" to clampedPending,
                        "totalEarned" to clampedEarned,
                        "totalWithdrawn" to clampedWithdrawn,
                        "sandboxAvailableBalance" to clampedSbxAvailable,
                        "sandboxPendingBalance" to clampedSbxPending,
                        "sandboxTotalEarned" to clampedSbxEarned,
                        "sandboxTotalWithdrawn" to clampedSbxWithdrawn,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncBankAccount(userId: String, account: BankAccountEntity): Result<Unit> {
        val docId = sanitizeFirestoreId(account.id, "BNK")
        var docPath = "users/$userId/bankAccounts/$docId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
                .collection("bankAccounts").document(docId)
            docPath = docRef.path
            val existing = docRef.get().await()

            val bankName = account.bankName.trim().ifBlank { "Bank" }.take(100)
            val bankCode = account.bankCode.trim().ifBlank { "000" }.take(20)
            val masked = SecurityUtils.maskAccountNumber(account.accountNumber)
                .ifBlank { "******0000" }.take(24)
            val accountName = account.accountName.trim().ifBlank { "Verified Account" }.take(120)
            val verified = account.accountName.isNotBlank()

            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "bankName" to bankName,
                        "bankCode" to bankCode,
                        "accountNumberMasked" to masked,
                        "accountName" to accountName,
                        "preferred" to account.isDefault,
                        "verified" to verified,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "ownerId" to uid,
                        "bankName" to bankName,
                        "bankCode" to bankCode,
                        "accountNumberMasked" to masked,
                        "accountName" to accountName,
                        "preferred" to account.isDefault,
                        "verified" to verified,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncSubmission(userId: String, submission: TaskSubmissionEntity): Result<Boolean> {
        val docId = sanitizeFirestoreId(submission.id, "SUB")
        var docPath = "users/$userId/submissions/$docId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
                .collection("submissions").document(docId)
            docPath = docRef.path
            val normalizedStatus = normalizeSubmissionStatus(submission.status)

            // Zero-trust parity with firestore.rules: non-admin clients never write self-approved real rewards
            if (!submission.isSandbox && normalizedStatus in listOf("Approved", "Rejected")) {
                return Result.success(false)
            }

            val existing = docRef.get().await()
            val existingStatus = existing.getString("status")
            if (existing.exists() && existingStatus in listOf("Approved", "Rejected")) {
                return Result.success(false)
            }

            val safeTitle = submission.taskTitle.trim().ifBlank { "Task" }.take(160)
            val safeTaskId = submission.taskId.trim().ifBlank { "TASK" }.take(80)
            val safeRef = submission.submissionReference.trim().ifBlank { docId }.take(80)
            val safeReward = submission.rewardAmount.coerceIn(0.0, 1_000_000.0)
            val safeAnswer = submission.textAnswer.trim().take(2000).ifBlank { null }
            val safeNotes = submission.notes.trim().take(1000).ifBlank { null }

            if (existing.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "taskTitle" to safeTitle,
                    "status" to normalizedStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                safeAnswer?.let { updates["textAnswer"] = it }
                safeNotes?.let { updates["notes"] = it }
                docRef.update(updates).await()
            } else {
                val payload = mapOf<String, Any?>(
                    "ownerId" to uid,
                    "taskId" to safeTaskId,
                    "taskTitle" to safeTitle,
                    "rewardAmount" to safeReward,
                    "status" to normalizedStatus,
                    "sandbox" to submission.isSandbox,
                    "submissionReference" to safeRef,
                    "textAnswer" to safeAnswer,
                    "notes" to safeNotes,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            }
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncWithdrawal(userId: String, withdrawal: WithdrawalEntity): Result<Boolean> {
        val docId = sanitizeFirestoreId(withdrawal.id, "WD")
        var docPath = "users/$userId/withdrawals/$docId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
                .collection("withdrawals").document(docId)
            docPath = docRef.path
            val normalizedStatus = normalizeWithdrawalStatus(withdrawal.status)

            // Zero-trust parity: client never writes non-Pending real withdrawals
            if (!withdrawal.isSandbox && normalizedStatus != "Pending") {
                return Result.success(false)
            }

            val existing = docRef.get().await()
            if (existing.exists()) {
                val existingStatus = existing.getString("status")
                if (!withdrawal.isSandbox || existingStatus in listOf("Paid", "Rejected")) {
                    return Result.success(false)
                }
                docRef.update(
                    mapOf(
                        "status" to normalizedStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val safeAmount = withdrawal.amount.coerceIn(0.01, 5_000_000.0)
                val safeFee = withdrawal.fee.coerceIn(0.0, safeAmount.coerceAtMost(100_000.0))
                val safeNet = withdrawal.netAmount.coerceIn(0.0, safeAmount)
                docRef.set(
                    mapOf(
                        "ownerId" to uid,
                        "bankName" to withdrawal.bankName.trim().ifBlank { "Bank" }.take(100),
                        "bankCode" to withdrawal.bankCode.trim().ifBlank { "000" }.take(20),
                        "accountNumberMasked" to SecurityUtils.maskAccountNumber(withdrawal.accountNumber)
                            .ifBlank { "******0000" }.take(24),
                        "accountName" to withdrawal.accountName.trim().ifBlank { "Account" }.take(120),
                        "amount" to safeAmount,
                        "fee" to safeFee,
                        "netAmount" to safeNet,
                        "status" to normalizedStatus,
                        "sandbox" to withdrawal.isSandbox,
                        "reference" to (withdrawal.paymentReference ?: withdrawal.id)
                            .trim().ifBlank { docId }.take(80),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncLocalSnapshotToCloud(
        userId: String,
        localUser: UserEntity?,
        languageCode: String,
        lowDataMode: Boolean,
        wallet: WalletEntity?,
        bankAccounts: List<BankAccountEntity>,
        submissions: List<TaskSubmissionEntity>,
        withdrawals: List<WithdrawalEntity>
    ): Result<CloudSyncResult> = try {
        val uid = requireUserId(userId)
        var profileSynced = false
        var walletSynced = false
        var banksSynced = 0
        var subsSynced = 0
        var wdsSynced = 0
        var skippedLocked = 0

        if (localUser != null) {
            upsertUserProfile(uid, localUser, languageCode, lowDataMode).getOrThrow()
            profileSynced = true
        }
        if (wallet != null) {
            upsertWalletSnapshot(uid, wallet).getOrThrow()
            walletSynced = true
        }
        bankAccounts.forEach { acc ->
            syncBankAccount(uid, acc).getOrThrow()
            banksSynced++
        }
        submissions.forEach { sub ->
            if (syncSubmission(uid, sub).getOrThrow()) subsSynced++ else skippedLocked++
        }
        withdrawals.forEach { wd ->
            if (syncWithdrawal(uid, wd).getOrThrow()) wdsSynced++ else skippedLocked++
        }
        Result.success(
            CloudSyncResult(
                syncedProfile = profileSynced,
                syncedWallet = walletSynced,
                syncedBankAccounts = banksSynced,
                syncedSubmissions = subsSynced,
                syncedWithdrawals = wdsSynced,
                skippedNonSandboxLocked = skippedLocked
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
