package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.entity.AdvertiserEntity
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.BankAccountEntity
import com.example.data.local.entity.BusinessLedgerEntity
import com.example.data.local.entity.CampaignEntity
import com.example.data.local.entity.NotificationEntity
import com.example.data.local.entity.ReferralEntity
import com.example.data.local.entity.SupportTicketEntity
import com.example.data.local.entity.SystemSettingEntity
import com.example.data.local.entity.TaskCategoryEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TaskSubmissionEntity
import com.example.data.local.entity.TaskWithSubmissions
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.WalletEntity
import com.example.data.local.entity.WithdrawalEntity
import com.example.data.payment.GatewayConfigProvider
import com.example.data.payment.PaymentGatewayService
import com.example.data.payment.WebhookOutcome
import com.example.util.AntiFraudEngine
import com.example.util.CampaignBudgetBreakdown
import com.example.util.CampaignDraftSpec
import com.example.util.LaunchMode
import com.example.util.LaunchReadinessSnapshot
import com.example.util.SecurityUtils
import com.example.util.TaskModelValidator
import kotlin.math.roundToLong
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

data class PasswordResetChallenge(
    val maskedDestination: String,
    val localVerificationCode: String,
    val expiresAt: Long
)

data class TicketMessage(
    val sender: String, // "USER" or "SUPPORT"
    val senderName: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class FinancialPeriodActivity(
    val periodLabel: String,
    val timestamp: Long,
    val inflowCredits: Double,
    val outflowDebits: Double,
    val netVolume: Double
)

data class UserGrowthPoint(
    val periodLabel: String,
    val count: Int
)

data class AdminUserDetails(
    val user: UserEntity,
    val wallet: WalletEntity?,
    val submissions: List<TaskSubmissionEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val auditLogs: List<AuditLogEntity> = emptyList(),
    val approvedTaskRewardsSum: Double = 0.0,
    val approvedTaskRewardsCount: Int = 0
)

data class AdminAnalyticsData(
    val filterName: String = "All time",
    // 1. Dashboard Overview
    val totalUsers: Int = 0,
    val activeUsers: Int = 0,
    val inactiveUsers: Int = 0,
    val newUsers: Int = 0,
    val totalDepositsCount: Int = 0,
    val totalDepositsSum: Double = 0.0,
    val totalWithdrawalsCount: Int = 0,
    val totalWithdrawalsSum: Double = 0.0,
    val totalApprovedRewardsCount: Int = 0,
    val totalApprovedRewardsSum: Double = 0.0,
    val totalPendingTransactionsCount: Int = 0,
    val totalPendingTransactionsSum: Double = 0.0,
    val totalRejectedTransactionsCount: Int = 0,
    val totalRejectedTransactionsSum: Double = 0.0,

    // Task Analytics
    val totalTasks: Int = 0,
    val activeTasks: Int = 0,
    val completedTasks: Int = 0,
    val pendingSubmissions: Int = 0,
    val approvedSubmissions: Int = 0,
    val rejectedSubmissions: Int = 0,

    // Withdrawals Detail
    val pendingWithdrawals: Int = 0,
    val processingWithdrawals: Int = 0,
    val paidWithdrawals: Int = 0,

    // Referrals & Support
    val totalReferrals: Int = 0,
    val rewardedReferrals: Int = 0,
    val totalTickets: Int = 0,
    val openTickets: Int = 0,
    val resolvedTickets: Int = 0,

    // Financial (strictly separated)
    val approvedTaskRewardsSum: Double = 0.0,
    val referralRewardsSum: Double = 0.0,
    val withdrawalRequestsSum: Double = 0.0,
    val successfulPayoutsSum: Double = 0.0,
    val pendingPayoutsSum: Double = 0.0,
    val rejectedWithdrawalsSum: Double = 0.0,
    val withdrawalFeesSum: Double = 0.0,
    val platformNetRevenue: Double = 0.0,

    // Category Breakdown
    val taskCategoryCounts: Map<String, Int> = emptyMap(),

    // 2. Financial Analytics (Daily, Weekly, Monthly activity)
    val dailyFinancialActivity: List<FinancialPeriodActivity> = emptyList(),
    val weeklyFinancialActivity: List<FinancialPeriodActivity> = emptyList(),
    val monthlyFinancialActivity: List<FinancialPeriodActivity> = emptyList(),

    // 4. User Analytics Trends
    val userGrowthTrend: List<UserGrowthPoint> = emptyList(),

    // 5. Admin Monitoring
    val adminAuditLogsCount: Int = 0,
    val exportActivityCount: Int = 0,
    val roleBreakdown: Map<String, Int> = emptyMap()
)

class TaskFreeRepository(private val db: AppDatabase) {

    // --- Authentication & User Operations ---
    suspend fun getUserByEmail(email: String): UserEntity? = db.userDao().getUserByEmail(email)
    suspend fun getUserById(userId: String): UserEntity? = db.userDao().getUserById(userId)
    fun observeUserById(userId: String): Flow<UserEntity?> = db.userDao().observeUserById(userId)
    fun getAllUsers(): Flow<List<UserEntity>> = db.userDao().getAllUsers()
    fun getTotalUsersCount(): Flow<Int> = db.userDao().getTotalUsersCount()
    fun getActiveUsersCount(): Flow<Int> = db.userDao().getActiveUsersCount()
    suspend fun updateUser(user: UserEntity) = db.userDao().updateUser(user)
    suspend fun updateUserAssociatedRecords(userId: String, newName: String) {
        db.bankAccountDao().updateAccountNameByUserId(userId, newName)
        db.submissionDao().updateUserFullNameByUserId(userId, newName)
        db.withdrawalDao().updateUserNameByUserId(userId, newName)
    }

    suspend fun registerUser(
        fullName: String,
        email: String,
        phone: String,
        password: String,
        referralCodeInput: String? = null,
        birthYear: Int? = null,
        parentalGuardianName: String? = null,
        preferredLanguage: String = "en"
    ): Result<UserEntity> {
        val cleanName = fullName.trim()
        val cleanEmail = email.trim()
        val cleanPhone = phone.trim()
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Full name must be at least 2 characters."))
        }
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }
        val normalizedPhone = normalizePhoneDigits(cleanPhone)
        if (normalizedPhone.length < 10) {
            return Result.failure(IllegalArgumentException("Please enter a valid 10 or 11-digit Nigerian phone number."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters long."))
        }

        val existing = db.userDao().getUserByEmail(cleanEmail)
        if (existing != null) {
            return Result.failure(IllegalArgumentException("An account with this email already exists."))
        }
        val phoneDuplicate = db.userDao().getAllUsersSnapshot().any {
            normalizePhoneDigits(it.phone) == normalizedPhone
        }
        if (phoneDuplicate) {
            return Result.failure(IllegalArgumentException("An account with this phone number already exists."))
        }

        val currentYear = Calendar.getInstance().get(Calendar.YEAR).coerceAtLeast(2026)
        val computedAge = birthYear?.let { currentYear - it }
        if (computedAge != null && computedAge < 13) {
            return Result.failure(IllegalArgumentException("Minimum registration age on TASK FREE is 13 years."))
        }
        val isMinor = computedAge != null && computedAge < 18
        val cleanGuardian = parentalGuardianName?.trim()?.takeIf { it.isNotBlank() }
        if (isMinor && cleanGuardian == null) {
            return Result.failure(IllegalArgumentException("Parent or guardian name is required for users aged 13–17."))
        }

        val salt = SecurityUtils.generateSalt()
        val passwordHash = SecurityUtils.hashPassword(password, salt)
        val newUserId = SecurityUtils.generateId("USR")

        var myReferralCode = SecurityUtils.generateReferralCode()
        while (db.userDao().getUserByReferralCode(myReferralCode) != null) {
            myReferralCode = SecurityUtils.generateReferralCode()
        }

        var validReferrer: UserEntity? = null
        if (!referralCodeInput.isNullOrBlank()) {
            val referrer = db.userDao().getUserByReferralCode(referralCodeInput.trim().uppercase())
            if (referrer != null &&
                !referrer.email.equals(email.trim(), ignoreCase = true) &&
                referrer.phone != phone.trim()
            ) {
                validReferrer = referrer
            }
        }

        val now = System.currentTimeMillis()
        val user = UserEntity(
            id = newUserId,
            fullName = fullName.trim(),
            email = email.trim(),
            phone = phone.trim(),
            passwordHash = passwordHash,
            salt = salt,
            role = "user",
            referralCode = myReferralCode,
            referredBy = validReferrer?.id,
            status = "ACTIVE",
            preferredLanguage = if (preferredLanguage.equals("ha", ignoreCase = true)) "ha" else "en",
            birthYear = birthYear,
            isMinor = isMinor,
            parentalConsentApproved = isMinor && cleanGuardian != null,
            parentalGuardianName = cleanGuardian,
            createdAt = now
        )

        db.withTransaction {
            db.userDao().insertUser(user)
            db.walletDao().insertWallet(
                WalletEntity(
                    userId = user.id,
                    availableBalance = 0.0,
                    pendingBalance = 0.0,
                    totalEarned = 0.0,
                    totalWithdrawn = 0.0,
                    updatedAt = now
                )
            )

            if (validReferrer != null) {
                val rewardAmt = (db.systemSettingDao().getSettingValue("referral_reward_amount") ?: "500.0").toDoubleOrNull() ?: 500.0
                val refEntity = ReferralEntity(
                    id = SecurityUtils.generateId("REF"),
                    referrerUserId = validReferrer.id,
                    referrerName = validReferrer.fullName,
                    referredUserId = user.id,
                    referredName = user.fullName,
                    referralCode = referralCodeInput?.trim()?.uppercase() ?: validReferrer.referralCode,
                    bonusAmount = rewardAmt,
                    rewardAmount = rewardAmt,
                    status = "Pending",
                    qualificationStatus = "Pending",
                    rewardStatus = "Pending",
                    createdAt = now
                )
                db.referralDao().insertReferral(refEntity)
            }

            db.notificationDao().insertNotification(
                NotificationEntity(
                    id = SecurityUtils.generateId("NOTIF"),
                    userId = user.id,
                    title = "Welcome to TASK FREE!",
                    message = "Your account has been created. Start earning by completing micro-tasks!",
                    type = "SYSTEM",
                    createdAt = now
                )
            )
        }

        if (validReferrer != null) {
            checkAndProcessReferralQualification(user.id, "ACCOUNT_CREATED")
        }

        return Result.success(user)
    }

    suspend fun loginUser(email: String, password: String): Result<UserEntity> {
        val user = db.userDao().getUserByEmail(email.trim())
            ?: return Result.failure(IllegalArgumentException("Invalid email or password."))

        if (!user.status.equals("ACTIVE", ignoreCase = true)) {
            val detail = when (user.status.uppercase()) {
                "SUSPENDED" -> "Account suspended: ${user.suspiciousReason ?: "Contact support."}"
                "INACTIVE" -> "Account deactivated. Please contact support to reactivate."
                "BANNED" -> "Account permanently restricted: ${user.suspiciousReason ?: "Policy violation."}"
                else -> "Account is currently ${user.status}. Please contact support."
            }
            return Result.failure(IllegalStateException(detail))
        }

        if (!SecurityUtils.verifyPassword(password, user.salt, user.passwordHash)) {
            return Result.failure(IllegalArgumentException("Invalid email or password."))
        }

        val now = System.currentTimeMillis()
        val updated = user.copy(lastLoginAt = now)
        db.userDao().updateUser(updated)
        return Result.success(updated)
    }

    private fun normalizePhoneDigits(phone: String): String {
        val digits = phone.filter { it.isDigit() }
        return if (digits.length >= 10) digits.takeLast(10) else digits
    }

    suspend fun requestPasswordResetChallenge(email: String, phone: String): Result<PasswordResetChallenge> {
        val cleanEmail = email.trim()
        val cleanPhone = phone.trim()
        if (cleanEmail.isBlank() || cleanPhone.isBlank()) {
            return Result.failure(IllegalArgumentException("Both account email and registered phone number are required."))
        }
        val user = db.userDao().getUserByEmail(cleanEmail)
            ?: return Result.failure(IllegalArgumentException("No matching active account found for the provided credentials."))
        if (!user.status.equals("ACTIVE", ignoreCase = true)) {
            return Result.failure(IllegalStateException("Account is ${user.status}. Password reset is unavailable."))
        }
        if (normalizePhoneDigits(user.phone) != normalizePhoneDigits(cleanPhone)) {
            return Result.failure(IllegalArgumentException("Phone number does not match our registered record for this email."))
        }

        val otpInt = 100000 + SecureRandom().nextInt(900000)
        val code = otpInt.toString()
        val now = System.currentTimeMillis()
        val expiresAt = now + 10L * 60L * 1000L // 10 minutes
        val codeHash = SecurityUtils.hashPassword(code, user.salt)

        db.systemSettingDao().insertOrUpdateSetting(
            SystemSettingEntity(
                key = "pwd_reset_${user.id}",
                value = "$codeHash|$expiresAt",
                description = "Scoped password reset OTP challenge for ${user.id}"
            )
        )

        db.auditLogDao().insertAuditLog(
            AuditLogEntity(
                id = SecurityUtils.generateId("AUD"),
                userId = user.id,
                adminUserId = user.id,
                adminName = user.fullName,
                action = "PASSWORD_RESET_CHALLENGE_ISSUED",
                targetEntity = "USER",
                targetId = user.id,
                details = "Issued 10-minute password reset verification challenge for ${user.email}",
                timestamp = now
            )
        )

        val maskedPhone = SecurityUtils.maskAccountNumber(user.phone)
        return Result.success(
            PasswordResetChallenge(
                maskedDestination = maskedPhone,
                localVerificationCode = code,
                expiresAt = expiresAt
            )
        )
    }

    suspend fun verifyAndResetPassword(
        email: String,
        phone: String,
        code: String,
        newPass: String
    ): Result<Unit> {
        val user = db.userDao().getUserByEmail(email.trim())
            ?: return Result.failure(IllegalArgumentException("No account found with this email address."))
        if (!user.status.equals("ACTIVE", ignoreCase = true)) {
            return Result.failure(IllegalStateException("Suspended or inactive accounts cannot reset passwords."))
        }
        if (normalizePhoneDigits(user.phone) != normalizePhoneDigits(phone)) {
            return Result.failure(IllegalArgumentException("Registered phone verification mismatch."))
        }
        val stored = db.systemSettingDao().getSettingValue("pwd_reset_${user.id}")
            ?: return Result.failure(IllegalStateException("No active reset challenge found. Please request a new code."))
        val parts = stored.split("|")
        if (parts.size != 2) {
            return Result.failure(IllegalStateException("Invalid reset challenge state. Request a new code."))
        }
        val expectedHash = parts[0]
        val expiresAt = parts[1].toLongOrNull() ?: 0L
        val now = System.currentTimeMillis()
        if (now > expiresAt) {
            return Result.failure(IllegalStateException("Verification code expired. Please request a new code."))
        }
        if (!SecurityUtils.verifyPassword(code.trim(), user.salt, expectedHash)) {
            return Result.failure(IllegalArgumentException("Invalid verification code."))
        }
        if (newPass.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters long."))
        }

        val salt = SecurityUtils.generateSalt()
        val hash = SecurityUtils.hashPassword(newPass, salt)
        db.withTransaction {
            db.userDao().updatePassword(user.id, hash, salt)
            db.systemSettingDao().insertOrUpdateSetting(
                SystemSettingEntity("pwd_reset_${user.id}", "", "Consumed password reset challenge")
            )
            db.auditLogDao().insertAuditLog(
                AuditLogEntity(
                    id = SecurityUtils.generateId("AUD"),
                    userId = user.id,
                    adminUserId = user.id,
                    adminName = user.fullName,
                    action = "PASSWORD_RESET_COMPLETED",
                    targetEntity = "USER",
                    targetId = user.id,
                    details = "Password reset completed after OTP & registered phone verification",
                    timestamp = now
                )
            )
            db.notificationDao().insertNotification(
                NotificationEntity(
                    id = SecurityUtils.generateId("NOTIF"),
                    userId = user.id,
                    title = "Password Reset Successful",
                    message = "Your account password was successfully reset. If you did not initiate this change, contact support immediately.",
                    category = "Security",
                    createdAt = now
                )
            )
        }
        return Result.success(Unit)
    }

    suspend fun changePassword(userId: String, oldPass: String, newPass: String): Result<Unit> {
        val user = db.userDao().getUserById(userId)
            ?: return Result.failure(IllegalArgumentException("User account not found."))
        if (!user.status.equals("ACTIVE", ignoreCase = true)) {
            return Result.failure(IllegalStateException("Suspended or inactive accounts cannot modify credentials."))
        }
        if (!SecurityUtils.verifyPassword(oldPass, user.salt, user.passwordHash)) {
            return Result.failure(IllegalArgumentException("Current password is incorrect."))
        }
        if (newPass.length < 6) {
            return Result.failure(IllegalArgumentException("New password must be at least 6 characters long."))
        }
        val salt = SecurityUtils.generateSalt()
        val hash = SecurityUtils.hashPassword(newPass, salt)
        db.userDao().updatePassword(userId, hash, salt)
        db.notificationDao().insertNotification(
            NotificationEntity(
                id = SecurityUtils.generateId("NOTIF"),
                userId = userId,
                title = "Password Changed",
                message = "Your password has been updated securely.",
                category = "Security",
                createdAt = System.currentTimeMillis()
            )
        )
        return Result.success(Unit)
    }

    suspend fun isWithdrawalReAuthEnabled(userId: String): Boolean {
        return db.systemSettingDao().getSettingValue("reauth_withdrawal_$userId")?.toBooleanStrictOrNull() ?: true
    }

    suspend fun setWithdrawalReAuthEnabled(userId: String, enabled: Boolean): Result<Unit> {
        val user = db.userDao().getUserById(userId)
            ?: return Result.failure(IllegalArgumentException("User not found."))
        if (!user.status.equals("ACTIVE", ignoreCase = true)) {
            return Result.failure(IllegalStateException("Account is not active."))
        }
        db.systemSettingDao().insertOrUpdateSetting(
            SystemSettingEntity(
                key = "reauth_withdrawal_$userId",
                value = enabled.toString(),
                description = "Require password re-authentication before withdrawal submission for $userId"
            )
        )
        return Result.success(Unit)
    }

    suspend fun verifyUserPassword(userId: String, password: String): Result<Unit> {
        val user = db.userDao().getUserById(userId)
            ?: return Result.failure(IllegalArgumentException("User account not found."))
        if (!user.status.equals("ACTIVE", ignoreCase = true)) {
            return Result.failure(IllegalStateException("Account is currently ${user.status}."))
        }
        if (!SecurityUtils.verifyPassword(password, user.salt, user.passwordHash)) {
            return Result.failure(IllegalArgumentException("Incorrect password. Re-authentication failed."))
        }
        return Result.success(Unit)
    }

    suspend fun updateUserProfile(userId: String, newFullName: String, newPhone: String): Result<UserEntity> {
        val user = db.userDao().getUserById(userId)
            ?: return Result.failure(IllegalArgumentException("User not found."))
        if (!user.status.equals("ACTIVE", ignoreCase = true)) {
            return Result.failure(IllegalStateException("Suspended or inactive accounts cannot update profile details."))
        }
        if (newFullName.isBlank()) {
            return Result.failure(IllegalArgumentException("Full name cannot be blank."))
        }
        val updated = user.copy(fullName = newFullName.trim(), phone = newPhone.trim())
        db.userDao().updateUser(updated)
        updateUserAssociatedRecords(userId, newFullName.trim())
        return Result.success(updated)
    }

    suspend fun saveBankAccount(
        userId: String,
        bankName: String,
        accountNumber: String,
        accountName: String,
        bankCode: String,
        setAsDefault: Boolean = true,
        existingAccountId: String? = null
    ): Result<BankAccountEntity> {
        val user = db.userDao().getUserById(userId)
            ?: return Result.failure(IllegalArgumentException("User not found."))
        if (!user.status.equals("ACTIVE", ignoreCase = true)) {
            return Result.failure(IllegalStateException("Suspended or inactive accounts cannot link bank accounts."))
        }
        val cleanBankName = bankName.trim()
        val cleanAccNumber = accountNumber.trim()
        val cleanAccName = accountName.trim()
        val cleanBankCode = bankCode.trim()
        if (cleanBankName.isBlank() || cleanBankCode.isBlank()) {
            return Result.failure(IllegalArgumentException("Please select a valid Nigerian bank."))
        }
        if (cleanAccNumber.length != 10 || !cleanAccNumber.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("Account number must be exactly 10 digits."))
        }
        if (cleanAccName.isBlank()) {
            return Result.failure(IllegalArgumentException("Account holder verification is required before saving."))
        }

        val now = System.currentTimeMillis()
        var savedAccount: BankAccountEntity? = null

        val txResult = runCatching {
            db.withTransaction {
                val existingAccounts = db.bankAccountDao().getBankAccountsByUserSnapshot(userId)
                val shouldBeDefault = setAsDefault || existingAccounts.isEmpty()

                if (!existingAccountId.isNullOrBlank()) {
                    val current = db.bankAccountDao().getBankAccountById(existingAccountId)
                        ?: throw IllegalArgumentException("Saved bank account not found.")
                    if (current.userId != userId) {
                        throw SecurityException("Unauthorized: You can only modify your own saved bank accounts.")
                    }
                    if (shouldBeDefault) {
                        db.bankAccountDao().clearDefaultForUser(userId)
                    }
                    val updated = current.copy(
                        bankName = cleanBankName,
                        accountNumber = cleanAccNumber,
                        accountName = cleanAccName,
                        bankCode = cleanBankCode,
                        isDefault = shouldBeDefault
                    )
                    db.bankAccountDao().updateBankAccount(updated)
                    db.auditLogDao().insertAuditLog(
                        AuditLogEntity(
                            id = SecurityUtils.generateId("AUD"),
                            userId = userId,
                            adminUserId = userId,
                            adminName = user.fullName,
                            action = "BANK_ACCOUNT_UPDATED",
                            targetEntity = "BANK_ACCOUNT",
                            targetId = updated.id,
                            details = "Updated bank account to $cleanBankName (${SecurityUtils.maskAccountNumber(cleanAccNumber)}) - $cleanAccName. Default: $shouldBeDefault",
                            timestamp = now
                        )
                    )
                    savedAccount = updated
                } else {
                    val duplicate = db.bankAccountDao().findDuplicateBankAccount(userId, cleanBankCode, cleanAccNumber)
                    if (duplicate != null) {
                        if (shouldBeDefault) {
                            db.bankAccountDao().clearDefaultForUser(userId)
                        }
                        val updatedDup = duplicate.copy(
                            bankName = cleanBankName,
                            accountName = cleanAccName,
                            isDefault = shouldBeDefault || duplicate.isDefault
                        )
                        db.bankAccountDao().updateBankAccount(updatedDup)
                        savedAccount = updatedDup
                    } else {
                        if (shouldBeDefault) {
                            db.bankAccountDao().clearDefaultForUser(userId)
                        }
                        val newAccount = BankAccountEntity(
                            id = SecurityUtils.generateId("BNK"),
                            userId = userId,
                            bankName = cleanBankName,
                            accountNumber = cleanAccNumber,
                            accountName = cleanAccName,
                            bankCode = cleanBankCode,
                            isDefault = shouldBeDefault,
                            createdAt = now
                        )
                        db.bankAccountDao().insertBankAccount(newAccount)
                        db.auditLogDao().insertAuditLog(
                            AuditLogEntity(
                                id = SecurityUtils.generateId("AUD"),
                                userId = userId,
                                adminUserId = userId,
                                adminName = user.fullName,
                                action = "BANK_ACCOUNT_ADDED",
                                targetEntity = "BANK_ACCOUNT",
                                targetId = newAccount.id,
                                details = "Saved $cleanBankName (${SecurityUtils.maskAccountNumber(cleanAccNumber)}) - $cleanAccName. Default: $shouldBeDefault",
                                timestamp = now
                            )
                        )
                        savedAccount = newAccount
                    }
                }
            }
        }

        val finalAccount = savedAccount
        return if (txResult.isSuccess && finalAccount != null) {
            Result.success(finalAccount)
        } else {
            Result.failure(txResult.exceptionOrNull() ?: IllegalStateException("Failed to save bank account."))
        }
    }

    suspend fun setDefaultBankAccount(userId: String, accountId: String): Result<Unit> {
        val user = db.userDao().getUserById(userId)
            ?: return Result.failure(IllegalArgumentException("User not found."))
        if (!user.status.equals("ACTIVE", ignoreCase = true)) {
            return Result.failure(IllegalStateException("Suspended or inactive accounts cannot modify bank preferences."))
        }
        val target = db.bankAccountDao().getBankAccountById(accountId)
            ?: return Result.failure(IllegalArgumentException("Bank account not found."))
        if (target.userId != userId) {
            return Result.failure(SecurityException("Unauthorized access to bank account."))
        }

        val now = System.currentTimeMillis()
        db.withTransaction {
            db.bankAccountDao().clearDefaultForUser(userId)
            db.bankAccountDao().markAsDefault(accountId, userId)
            db.auditLogDao().insertAuditLog(
                AuditLogEntity(
                    id = SecurityUtils.generateId("AUD"),
                    userId = userId,
                    adminUserId = userId,
                    adminName = user.fullName,
                    action = "BANK_DEFAULT_CHANGED",
                    targetEntity = "BANK_ACCOUNT",
                    targetId = accountId,
                    details = "Set preferred withdrawal destination to ${target.bankName} (${SecurityUtils.maskAccountNumber(target.accountNumber)})",
                    timestamp = now
                )
            )
        }
        return Result.success(Unit)
    }

    suspend fun deleteBankAccount(userId: String, accountId: String): Result<Unit> {
        val user = db.userDao().getUserById(userId)
            ?: return Result.failure(IllegalArgumentException("User not found."))
        if (!user.status.equals("ACTIVE", ignoreCase = true)) {
            return Result.failure(IllegalStateException("Suspended or inactive accounts cannot remove bank accounts."))
        }
        val target = db.bankAccountDao().getBankAccountById(accountId)
            ?: return Result.failure(IllegalArgumentException("Bank account not found."))
        if (target.userId != userId) {
            return Result.failure(SecurityException("Unauthorized access to bank account."))
        }

        val now = System.currentTimeMillis()
        db.withTransaction {
            db.bankAccountDao().deleteBankAccount(accountId, userId)
            if (target.isDefault) {
                val remaining = db.bankAccountDao().getBankAccountsByUserSnapshot(userId)
                val nextDefault = remaining.firstOrNull()
                if (nextDefault != null) {
                    db.bankAccountDao().markAsDefault(nextDefault.id, userId)
                }
            }
            db.auditLogDao().insertAuditLog(
                AuditLogEntity(
                    id = SecurityUtils.generateId("AUD"),
                    userId = userId,
                    adminUserId = userId,
                    adminName = user.fullName,
                    action = "BANK_ACCOUNT_REMOVED",
                    targetEntity = "BANK_ACCOUNT",
                    targetId = accountId,
                    details = "Removed saved bank ${target.bankName} (${SecurityUtils.maskAccountNumber(target.accountNumber)})",
                    timestamp = now
                )
            )
        }
        return Result.success(Unit)
    }

    suspend fun fetchSupportedNigerianBanks(): Result<List<SecurityUtils.BankInfo>> {
        return PaymentGatewayService.fetchSupportedBanksRemote(GatewayConfigProvider.secretKeyOrNull())
    }

    // --- Task Category Operations (E12) ---
    fun getActiveCategories(): Flow<List<TaskCategoryEntity>> = db.taskCategoryDao().getActiveCategories()
    fun getAllCategories(): Flow<List<TaskCategoryEntity>> = db.taskCategoryDao().getAllCategories()

    suspend fun createOrUpdateCategory(category: TaskCategoryEntity, adminUser: UserEntity): Result<Unit> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Admin credentials required."))
        }
        if (category.name.isBlank()) {
            return Result.failure(IllegalArgumentException("Category name cannot be blank."))
        }
        val validatedCategory = category.copy(
            name = category.name.trim(),
            updatedAt = System.currentTimeMillis()
        )
        db.taskCategoryDao().insertCategory(validatedCategory)
        db.auditLogDao().insertAuditLog(
            AuditLogEntity(
                id = SecurityUtils.generateId("AUD"),
                adminUserId = adminUser.id,
                adminName = adminUser.fullName,
                action = "CATEGORY_SAVED",
                targetEntity = "CATEGORY",
                targetId = validatedCategory.id,
                details = "Category: ${validatedCategory.name}, Status: ${validatedCategory.status}"
            )
        )
        return Result.success(Unit)
    }

    suspend fun setCategoryStatus(categoryId: String, status: String, adminUser: UserEntity): Result<Unit> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Admin credentials required."))
        }
        val validStatus = status.uppercase().trim()
        db.taskCategoryDao().setCategoryStatus(categoryId, validStatus, System.currentTimeMillis())
        db.auditLogDao().insertAuditLog(
            AuditLogEntity(
                id = SecurityUtils.generateId("AUD"),
                adminUserId = adminUser.id,
                adminName = adminUser.fullName,
                action = "CATEGORY_STATUS_CHANGED",
                targetEntity = "CATEGORY",
                targetId = categoryId,
                details = "Status changed to $validStatus"
            )
        )
        return Result.success(Unit)
    }

    // --- Task Operations (Task Data Model) ---
    fun getActiveTasks(): Flow<List<TaskEntity>> = db.taskDao().getActiveTasks()
    fun getAllTasks(): Flow<List<TaskEntity>> = db.taskDao().getAllTasks()
    suspend fun getTaskById(taskId: String): TaskEntity? = db.taskDao().getTaskById(taskId)
    fun observeTaskById(taskId: String): Flow<TaskEntity?> = db.taskDao().observeTaskById(taskId)
    fun getTotalTasksCount(): Flow<Int> = db.taskDao().getTotalTasksCount()
    fun getActiveTasksCount(): Flow<Int> = db.taskDao().getActiveTasksCount()
    suspend fun getTaskWithSubmissions(taskId: String): TaskWithSubmissions? = db.taskDao().getTaskWithSubmissions(taskId)
    fun observeTaskWithSubmissions(taskId: String): Flow<TaskWithSubmissions?> = db.taskDao().observeTaskWithSubmissions(taskId)
    fun observeAllTasksWithSubmissions(): Flow<List<TaskWithSubmissions>> = db.taskDao().observeAllTasksWithSubmissions()
    fun getSubmissionsByTask(taskId: String): Flow<List<TaskSubmissionEntity>> = db.submissionDao().getSubmissionsByTask(taskId)

    suspend fun createTask(
        adminUser: UserEntity,
        title: String,
        description: String,
        instructions: String,
        reward: Double,
        category: String,
        deadline: Long,
        totalSlots: Int,
        estimatedMinutes: Int = 5,
        minCompletionSeconds: Int = 30,
        requiredProofType: String = "TEXT",
        proofRequirements: String = "",
        taskStatus: String = TaskEntity.STATUS_ACTIVE,
        allowMultipleSubmissions: Boolean = false,
        maxSubmissionsPerUser: Int = 1
    ): Result<TaskEntity> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Admin credentials required."))
        }
        val now = System.currentTimeMillis()
        var uniqueId = SecurityUtils.generateTaskId()
        while (db.taskDao().taskExists(uniqueId)) {
            uniqueId = SecurityUtils.generateTaskId()
        }
        val candidate = TaskEntity(
            id = uniqueId,
            title = title,
            description = description,
            category = category,
            reward = reward,
            totalSlots = totalSlots,
            completedSlots = 0,
            taskStatus = taskStatus,
            deadline = deadline,
            requirements = instructions,
            estimatedMinutes = estimatedMinutes,
            minCompletionSeconds = minCompletionSeconds,
            requiredProofType = requiredProofType,
            instructions = instructions,
            proofRequirements = proofRequirements,
            createdByAdminId = adminUser.id,
            createdAt = now,
            updatedAt = now,
            expiresAt = deadline,
            allowMultipleSubmissions = allowMultipleSubmissions,
            maxSubmissionsPerUser = maxSubmissionsPerUser
        )
        val validation = TaskModelValidator.validateTaskForPersistence(
            task = candidate,
            adminUser = adminUser,
            isNewTask = true,
            now = now
        )
        val validatedTask = validation.getOrElse { return Result.failure(it) }

        db.withTransaction {
            db.taskDao().insertNewTask(validatedTask)
            db.auditLogDao().insertAuditLog(
                AuditLogEntity(
                    id = SecurityUtils.generateId("AUD"),
                    adminUserId = adminUser.id,
                    adminName = adminUser.fullName,
                    action = "TASK_CREATED",
                    targetEntity = "TASK",
                    targetId = validatedTask.id,
                    newStatus = validatedTask.taskStatus,
                    amount = validatedTask.reward,
                    details = "Created Task ${validatedTask.id}: ${validatedTask.title}, Reward: ₦${validatedTask.reward}, Slots: ${validatedTask.totalSlots}"
                )
            )
        }
        return Result.success(validatedTask)
    }

    suspend fun createOrUpdateTask(task: TaskEntity, adminUser: UserEntity): Result<Unit> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Admin credentials required."))
        }
        val now = System.currentTimeMillis()
        val existingTask = if (task.id.isNotBlank()) db.taskDao().getTaskById(task.id.trim()) else null
        val isNewTask = existingTask == null

        val taskWithId = if (isNewTask && task.id.isBlank()) {
            var generatedId = SecurityUtils.generateTaskId()
            while (db.taskDao().taskExists(generatedId)) {
                generatedId = SecurityUtils.generateTaskId()
            }
            task.copy(id = generatedId)
        } else if (existingTask != null) {
            // Preserve immutable creation metadata on updates
            task.copy(
                id = existingTask.id,
                createdAt = existingTask.createdAt,
                createdByAdminId = existingTask.createdByAdminId ?: adminUser.id,
                completedSlots = existingTask.completedSlots
            )
        } else {
            task
        }

        val validation = TaskModelValidator.validateTaskForPersistence(
            task = taskWithId,
            adminUser = adminUser,
            isNewTask = isNewTask,
            now = now
        )
        val validatedTask = validation.getOrElse { return Result.failure(it) }

        db.withTransaction {
            if (isNewTask) {
                db.taskDao().insertNewTask(validatedTask)
            } else {
                db.taskDao().updateTask(validatedTask)
            }
            db.auditLogDao().insertAuditLog(
                AuditLogEntity(
                    id = SecurityUtils.generateId("AUD"),
                    adminUserId = adminUser.id,
                    adminName = adminUser.fullName,
                    action = if (isNewTask) "TASK_CREATED" else "TASK_UPDATED",
                    previousStatus = existingTask?.taskStatus,
                    newStatus = validatedTask.taskStatus,
                    amount = validatedTask.reward,
                    targetEntity = "TASK",
                    targetId = validatedTask.id,
                    details = "Title: ${validatedTask.title}, Reward: ₦${validatedTask.reward}, Status: ${validatedTask.taskStatus}"
                )
            )
        }
        return Result.success(Unit)
    }

    suspend fun setTaskStatus(taskId: String, status: String, adminUser: UserEntity): Result<Unit> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Admin credentials required."))
        }
        val existingTask = db.taskDao().getTaskById(taskId)
            ?: return Result.failure(IllegalArgumentException("Task not found: $taskId"))
        val normalizedStatus = TaskEntity.normalizeStatus(status)
            ?: return Result.failure(IllegalArgumentException("Invalid task status: $status"))
        val now = System.currentTimeMillis()
        db.withTransaction {
            db.taskDao().setTaskStatus(taskId, normalizedStatus, now)
            db.auditLogDao().insertAuditLog(
                AuditLogEntity(
                    id = SecurityUtils.generateId("AUD"),
                    adminUserId = adminUser.id,
                    adminName = adminUser.fullName,
                    action = "TASK_STATUS_CHANGED",
                    previousStatus = existingTask.taskStatus,
                    newStatus = normalizedStatus,
                    targetEntity = "TASK",
                    targetId = taskId,
                    details = "Status changed from ${existingTask.taskStatus} to $normalizedStatus"
                )
            )
        }
        return Result.success(Unit)
    }

    suspend fun deleteTask(taskId: String, adminUser: UserEntity): Result<Unit> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Admin credentials required."))
        }
        val existingTask = db.taskDao().getTaskById(taskId)
            ?: return Result.failure(IllegalArgumentException("Task not found: $taskId"))
        val submissionCount = db.submissionDao().countSubmissionsForTask(taskId)
        val now = System.currentTimeMillis()
        db.withTransaction {
            if (submissionCount > 0) {
                // Preserve relational ForeignKey integrity & audit history by archiving instead of hard delete
                db.taskDao().setTaskStatus(taskId, TaskEntity.STATUS_ARCHIVED, now)
                db.auditLogDao().insertAuditLog(
                    AuditLogEntity(
                        id = SecurityUtils.generateId("AUD"),
                        adminUserId = adminUser.id,
                        adminName = adminUser.fullName,
                        action = "TASK_ARCHIVED",
                        previousStatus = existingTask.taskStatus,
                        newStatus = TaskEntity.STATUS_ARCHIVED,
                        targetEntity = "TASK",
                        targetId = taskId,
                        details = "Task archived instead of deleted to preserve $submissionCount linked user submission(s)"
                    )
                )
            } else {
                db.taskDao().deleteTask(taskId)
                db.auditLogDao().insertAuditLog(
                    AuditLogEntity(
                        id = SecurityUtils.generateId("AUD"),
                        adminUserId = adminUser.id,
                        adminName = adminUser.fullName,
                        action = "TASK_DELETED",
                        previousStatus = existingTask.taskStatus,
                        targetEntity = "TASK",
                        targetId = taskId,
                        details = "Task permanently removed from marketplace (no linked submissions)"
                    )
                )
            }
        }
        return Result.success(Unit)
    }

    suspend fun adminTopUpTaskBudget(
        adminUser: UserEntity,
        taskId: String,
        addedBudget: Double
    ): Result<Unit> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Admin credentials required."))
        }
        if (!addedBudget.isFinite() || addedBudget <= 0.0) {
            return Result.failure(IllegalArgumentException("Added budget must be greater than ₦0.00."))
        }
        val existing = db.taskDao().getTaskById(taskId)
            ?: return Result.failure(IllegalArgumentException("Task not found: $taskId"))
        val now = System.currentTimeMillis()
        db.withTransaction {
            db.taskDao().topUpTaskBudget(taskId, addedBudget, now)
            db.auditLogDao().insertAuditLog(
                AuditLogEntity(
                    id = SecurityUtils.generateId("AUD"),
                    adminUserId = adminUser.id,
                    adminName = adminUser.fullName,
                    action = "TASK_BUDGET_FUNDED",
                    targetEntity = "TASK",
                    targetId = taskId,
                    amount = addedBudget,
                    details = "Funded ₦$addedBudget to ${existing.title} (${existing.sponsorName}).",
                    timestamp = now
                )
            )
        }
        return Result.success(Unit)
    }

    suspend fun updateUserAccessibilityPreferences(
        userId: String?,
        preferredLanguage: String,
        lowDataMode: Boolean
    ): Result<UserEntity?> {
        val normalizedLang = if (preferredLanguage.equals("ha", ignoreCase = true)) "ha" else "en"
        db.systemSettingDao().insertOrUpdateSetting(
            SystemSettingEntity("preferred_language", normalizedLang, "Active accessibility UI language")
        )
        db.systemSettingDao().insertOrUpdateSetting(
            SystemSettingEntity("low_data_mode_default", lowDataMode.toString(), "Active Low-Data Mode toggle")
        )
        if (userId.isNullOrBlank()) return Result.success(null)
        val user = db.userDao().getUserById(userId) ?: return Result.success(null)
        val updated = user.copy(preferredLanguage = normalizedLang, lowDataMode = lowDataMode)
        db.userDao().updateUser(updated)
        return Result.success(updated)
    }

    // --- Task Verification & Submission Operations (E11) ---
    fun getUserSubmissions(userId: String): Flow<List<TaskSubmissionEntity>> =
        db.submissionDao().getSubmissionsByUser(userId)

    fun getAllSubmissions(): Flow<List<TaskSubmissionEntity>> =
        db.submissionDao().getAllSubmissions()

    fun getPendingSubmissions(): Flow<List<TaskSubmissionEntity>> =
        db.submissionDao().getPendingSubmissions()

    fun getPendingSubmissionsCount(): Flow<Int> =
        db.submissionDao().getPendingSubmissionsCount()

    fun getApprovedSubmissionsCount(): Flow<Int> =
        db.submissionDao().getApprovedSubmissionsCount()

    fun observeSubmissionById(submissionId: String): Flow<TaskSubmissionEntity?> =
        db.submissionDao().getSubmissionById(submissionId)

    suspend fun submitTask(
        userId: String,
        taskId: String,
        startTime: Long,
        textAnswer: String,
        proofAttachment: String,
        notes: String = ""
    ): Result<TaskSubmissionEntity> {
        val now = System.currentTimeMillis()
        var createdSubmission: TaskSubmissionEntity? = null

        val maintenanceMode = db.systemSettingDao().getSettingValue("maintenance_mode")?.toBooleanStrictOrNull() ?: false
        if (maintenanceMode) {
            return Result.failure(IllegalStateException("Platform is currently in maintenance mode. New task submissions are temporarily paused."))
        }
        val fraudBotGuardEnabled = db.systemSettingDao().getSettingValue("fraud_bot_check_active")?.toBooleanStrictOrNull() ?: true
        val launchMode = getLaunchMode()

        val txResult = runCatching {
            db.withTransaction {
                val user = db.userDao().getUserById(userId)
                    ?: throw IllegalArgumentException("User not found.")

                val task = db.taskDao().getTaskById(taskId)
                    ?: throw IllegalArgumentException("Task not found.")

                if (task.isDemoTask && !launchMode.allowsDemoTasks) {
                    throw IllegalStateException("Demo testing tasks (TEST ONLY) are disabled in ${launchMode.displayLabel}.")
                }

                if (!task.campaignId.isNullOrBlank()) {
                    val linkedCampaign = db.campaignDao().getCampaignById(task.campaignId)
                        ?: throw IllegalStateException("Linked advertiser campaign (${task.campaignId}) was not found.")
                    if (!linkedCampaign.fundingVerified || linkedCampaign.status != CampaignEntity.STATUS_ACTIVE) {
                        throw IllegalStateException("Unfunded or inactive campaign '${linkedCampaign.title}' cannot accept submissions.")
                    }
                    if (!linkedCampaign.hasRemainingPool(task.reward)) {
                        throw IllegalStateException("Campaign reward pool is depleted for '${linkedCampaign.title}'.")
                    }
                }

                val isSandboxFlow = task.isDemoTask || (launchMode.isSandboxTestingActive && task.campaignId.isNullOrBlank())

                val existingSubs = db.submissionDao().getSubmissionsForTaskAndUser(task.id, user.id)
                val validation = TaskModelValidator.validateTaskSubmission(
                    task = task,
                    user = user,
                    existingUserSubmissionsForTask = existingSubs,
                    textAnswer = textAnswer,
                    proofAttachment = proofAttachment,
                    now = now
                )
                validation.getOrThrow()

                // Anti-Rush Fraud Detection
                val durationSeconds = ((now - startTime) / 1000).coerceAtLeast(0L)
                val isFraud = fraudBotGuardEnabled && durationSeconds < task.minCompletionSeconds
                val fraudReason = if (isFraud) {
                    "Timer anomaly: Completed in ${durationSeconds}s, minimum required was ${task.minCompletionSeconds}s"
                } else null

                val submissionId = SecurityUtils.generateSubmissionId()
                val submission = TaskSubmissionEntity(
                    id = submissionId,
                    taskId = task.id,
                    taskTitle = task.title,
                    userId = user.id,
                    userFullName = user.fullName,
                    userEmail = user.email,
                    rewardAmount = task.reward,
                    startedAt = startTime,
                    submittedAt = now,
                    completionDurationSeconds = durationSeconds,
                    textAnswer = textAnswer.trim(),
                    proofAttachment = proofAttachment.trim(),
                    notes = notes.trim(),
                    status = "Under Review",
                    fraudFlagged = isFraud,
                    fraudReason = fraudReason,
                    submissionReference = submissionId,
                    submittedAnswers = textAnswer.trim(),
                    uploadedProof = proofAttachment.trim(),
                    isSandbox = isSandboxFlow
                )

                db.submissionDao().insertSubmission(submission)
                if (isSandboxFlow) {
                    // Sandbox testing rewards never touch real wallet balances
                    db.walletDao().addSandboxPendingBalance(user.id, task.reward, now)
                } else {
                    // Do not credit available wallet balance at submission time; add to pending review balance
                    db.walletDao().addPendingBalance(user.id, task.reward, now)
                }

                val titlePrefix = if (isSandboxFlow) "[TEST ONLY] " else ""
                val balanceNote = if (isSandboxFlow) {
                    "Simulated Sandbox Reward (TEST ONLY, non-withdrawable): ₦${task.reward}."
                } else {
                    "Reward: ₦${task.reward}."
                }
                db.notificationDao().insertNotification(
                    NotificationEntity(
                        id = SecurityUtils.generateId("NOTIF"),
                        userId = user.id,
                        title = "${titlePrefix}Task Submitted for Review",
                        message = "Your submission for '${task.title}' (Task: ${task.id}, Sub: $submissionId) is now Under Review. $balanceNote",
                        type = if (isSandboxFlow) "SYSTEM" else "TASK",
                        createdAt = now
                    )
                )
                createdSubmission = submission
            }
        }

        val finalSubmission = createdSubmission
        if (txResult.isFailure || finalSubmission == null) {
            return Result.failure(txResult.exceptionOrNull() ?: IllegalStateException("Submission failed."))
        }

        if (!finalSubmission.isSandbox) {
            checkAndProcessReferralQualification(finalSubmission.userId, "FIRST_TASK_COMPLETED")
        }

        return Result.success(finalSubmission)
    }

    suspend fun resubmitMoreInformation(
        submissionId: String,
        userId: String,
        additionalAnswer: String,
        additionalProof: String
    ): Result<TaskSubmissionEntity> {
        val maintenanceMode = db.systemSettingDao().getSettingValue("maintenance_mode")?.toBooleanStrictOrNull() ?: false
        if (maintenanceMode) {
            return Result.failure(IllegalStateException("Platform is currently in maintenance mode. Submission updates are temporarily paused."))
        }
        val user = db.userDao().getUserById(userId)
            ?: return Result.failure(IllegalArgumentException("User account not found."))
        if (!user.status.equals("ACTIVE", ignoreCase = true)) {
            return Result.failure(IllegalStateException("Suspended or inactive accounts cannot resubmit tasks."))
        }

        val sub = db.submissionDao().getSubmissionByIdSync(submissionId)
            ?: return Result.failure(IllegalArgumentException("Submission not found."))

        if (sub.userId != userId) {
            return Result.failure(SecurityException("Unauthorized access to this submission."))
        }

        if (sub.status != "More Information Required") {
            return Result.failure(IllegalStateException("This submission is not awaiting additional information."))
        }

        if (additionalAnswer.isBlank() && additionalProof.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter your updated response or proof attachment before resubmitting."))
        }

        val now = System.currentTimeMillis()
        val task = db.taskDao().getTaskById(sub.taskId)
            ?: return Result.failure(IllegalStateException("Referenced task (${sub.taskId}) no longer exists."))
        if (!task.taskStatus.equals(TaskEntity.STATUS_ACTIVE, ignoreCase = true)) {
            return Result.failure(IllegalStateException("This task is currently ${task.taskStatus} and cannot accept resubmissions."))
        }
        if (now > task.deadline) {
            return Result.failure(IllegalStateException("The deadline for this task has passed."))
        }

        val mergedAnswer = if (additionalAnswer.isNotBlank()) "${sub.textAnswer}\n[Update]: ${additionalAnswer.trim()}" else sub.textAnswer
        val mergedProof = if (additionalProof.isNotBlank()) additionalProof.trim() else sub.proofAttachment

        TaskModelValidator.validateSubmissionPiiSafety(mergedAnswer, mergedProof).getOrElse {
            return Result.failure(it)
        }

        val fraudBotGuardEnabled = db.systemSettingDao().getSettingValue("fraud_bot_check_active")?.toBooleanStrictOrNull() ?: true
        val fraudCheck = if (fraudBotGuardEnabled) {
            AntiFraudEngine.evaluateSubmission(
                minDurationSeconds = task.minCompletionSeconds.coerceAtLeast(10),
                actualDurationSeconds = sub.completionDurationSeconds,
                textAnswer = additionalAnswer.ifBlank { mergedAnswer },
                hasAttachment = mergedProof.isNotBlank()
            )
        } else null

        val updatedSub = sub.copy(
            textAnswer = mergedAnswer,
            proofAttachment = mergedProof,
            submittedAnswers = mergedAnswer,
            uploadedProof = mergedProof,
            status = "Under Review",
            fraudFlagged = sub.fraudFlagged || (fraudCheck?.isSuspicious == true),
            fraudReason = sub.fraudReason ?: fraudCheck?.reason,
            submittedAt = now
        )

        db.withTransaction {
            db.submissionDao().updateSubmission(updatedSub)
            db.auditLogDao().insertAuditLog(
                AuditLogEntity(
                    id = SecurityUtils.generateId("AUD"),
                    transactionReference = sub.id,
                    userId = userId,
                    adminUserId = userId,
                    adminName = user.fullName,
                    action = "SUBMISSION_RESUBMITTED",
                    previousStatus = sub.status,
                    newStatus = "Under Review",
                    targetEntity = "SUBMISSION",
                    targetId = sub.id,
                    details = "Earner updated requested information for task ${sub.taskTitle} (${sub.taskId}).",
                    timestamp = now
                )
            )
            db.notificationDao().insertNotification(
                NotificationEntity(
                    id = SecurityUtils.generateId("NOTIF"),
                    userId = userId,
                    title = "Information Updated",
                    message = "Your additional information for '${sub.taskTitle}' has been received and returned to Under Review.",
                    type = "TASK",
                    createdAt = now
                )
            )
        }

        return Result.success(updatedSub)
    }

    suspend fun adminApproveSubmission(
        adminUser: UserEntity,
        submissionId: String
    ): Result<Unit> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Only verified administrators can approve submissions."))
        }

        val sub = db.submissionDao().getSubmissionByIdSync(submissionId)
            ?: return Result.failure(IllegalArgumentException("Submission not found."))

        if (sub.status.equals("Approved", ignoreCase = true)) {
            return Result.failure(IllegalStateException("Duplicate Approval Prevented: Submission has already been approved."))
        }

        if (!sub.status.equals("Under Review", ignoreCase = true) && !sub.status.equals("More Information Required", ignoreCase = true)) {
            return Result.failure(IllegalStateException("Cannot approve submission with current status: ${sub.status}"))
        }

        val referencedTask = db.taskDao().getTaskById(sub.taskId)
            ?: return Result.failure(IllegalStateException("Referenced task (${sub.taskId}) not found."))

        val isSandboxFlow = sub.isSandbox || referencedTask.isDemoTask

        // Check if user already got rewarded for this task elsewhere when duplicate submissions are disallowed
        if (!referencedTask.allowMultipleSubmissions) {
            val alreadyRewarded = db.submissionDao().getApprovedSubmissionForTaskAndUser(sub.taskId, sub.userId)
            if (alreadyRewarded != null && alreadyRewarded.id != sub.id) {
                return Result.failure(IllegalStateException("User has already received a verified reward for this task (Sub ID: ${alreadyRewarded.id})."))
            }
        }

        val rewardRef = "TXN-RWD-${sub.id}"
        val existingRewardTxn = db.transactionDao().getTransactionByReferenceId(rewardRef)
        if (existingRewardTxn != null) {
            return Result.failure(IllegalStateException("Duplicate Reward Prevented: A reward transaction has already been recorded for submission ${sub.id}."))
        }

        val now = System.currentTimeMillis()
        val payoutAmount = if (sub.rewardAmount > 0.0) sub.rewardAmount else referencedTask.reward

        if (!isSandboxFlow && referencedTask.rewardBudgetTotal > 0.0 && referencedTask.rewardBudgetRemaining < payoutAmount) {
            return Result.failure(
                IllegalStateException(
                    "Funded Budget Depleted: Task '${referencedTask.title}' has ₦${referencedTask.rewardBudgetRemaining} left, below reward ₦$payoutAmount. Top up sponsor budget first."
                )
            )
        }

        val linkedCampaignId = if (isSandboxFlow) null else referencedTask.campaignId
        if (!linkedCampaignId.isNullOrBlank()) {
            val campaign = db.campaignDao().getCampaignById(linkedCampaignId)
                ?: return Result.failure(IllegalStateException("Linked campaign ($linkedCampaignId) not found."))
            if (!campaign.fundingVerified) {
                return Result.failure(IllegalStateException("Campaign Funding Unverified: '${campaign.title}' must have verified advertiser funding before payout approval."))
            }
            if (!campaign.hasRemainingPool(payoutAmount)) {
                return Result.failure(IllegalStateException("Campaign Pool Depleted: '${campaign.title}' has ₦${campaign.rewardPoolRemaining} left, below reward ₦$payoutAmount."))
            }
        }

        db.withTransaction {
            if (!linkedCampaignId.isNullOrBlank()) {
                val campaignRows = db.campaignDao().deductCampaignReward(linkedCampaignId, payoutAmount, now)
                if (campaignRows == 0) {
                    throw IllegalStateException("Campaign reward pool exhausted or capacity reached during approval.")
                }
                db.campaignDao().markCampaignCompletedIfFull(linkedCampaignId, now)
                db.businessLedgerDao().insertEntry(
                    BusinessLedgerEntity(
                        id = SecurityUtils.generateId("BLG"),
                        category = BusinessLedgerEntity.CAT_CAMPAIGN_EXPENSES,
                        direction = BusinessLedgerEntity.DIR_OUTFLOW,
                        amount = payoutAmount,
                        referenceId = rewardRef,
                        campaignId = linkedCampaignId,
                        advertiserId = referencedTask.advertiserId,
                        taskId = referencedTask.id,
                        userId = sub.userId,
                        description = "Campaign reward approved for ${referencedTask.title} (${sub.id})",
                        recordedByAdminId = adminUser.id,
                        timestamp = now
                    )
                )
            }

            if (!isSandboxFlow && referencedTask.rewardBudgetTotal > 0.0) {
                val budgetRows = db.taskDao().deductTaskBudget(referencedTask.id, payoutAmount, now)
                if (budgetRows == 0) {
                    throw IllegalStateException("Funded reward budget depleted during approval.")
                }
            }

            // 1. Update Submission status
            val updatedSub = sub.copy(
                status = "Approved",
                reviewedBy = adminUser.id,
                reviewedByAdminId = adminUser.id,
                reviewedAt = now,
                rejectionReason = null
            )
            db.submissionDao().updateSubmission(updatedSub)

            // 2. Atomically increment completed slots on referenced task & mark Completed if slots are full
            val slotRows = db.taskDao().incrementCompletedSlotsIfAvailable(referencedTask.id, now)
            if (slotRows == 0) {
                throw IllegalStateException("Task capacity reached: All ${referencedTask.totalSlots} slots for '${referencedTask.title}' are already filled.")
            }
            db.taskDao().markCompletedIfFull(referencedTask.id, now)

            // 3. Exactly one Reward Transaction linked via TXN-RWD-{subId}
            val transaction = TransactionEntity(
                id = SecurityUtils.generateId("TXN"),
                userId = sub.userId,
                type = if (isSandboxFlow) "Sandbox Reward [TEST ONLY]" else "Task reward",
                amount = payoutAmount,
                description = if (isSandboxFlow) {
                    "[TEST ONLY] Simulated Reward (${referencedTask.id}): ${referencedTask.title}"
                } else {
                    "Task Reward Approved (${referencedTask.id}): ${referencedTask.title}"
                },
                referenceId = rewardRef,
                status = "Completed",
                createdAt = now,
                isSandbox = isSandboxFlow
            )
            db.transactionDao().insertTransaction(transaction)

            // 4. Isolated Wallet Credit (Sandbox never touches real withdrawable funds)
            if (isSandboxFlow) {
                db.walletDao().creditSandboxAvailableBalance(sub.userId, payoutAmount, now)
                db.walletDao().deductSandboxPendingBalance(sub.userId, payoutAmount, now)
            } else {
                db.walletDao().creditAvailableBalance(sub.userId, payoutAmount, now)
                db.walletDao().deductPendingBalance(sub.userId, payoutAmount, now)
            }

            // 5. Audit Log (Structured Audit Trail)
            val audit = AuditLogEntity(
                id = SecurityUtils.generateId("AUD"),
                transactionReference = rewardRef,
                userId = sub.userId,
                action = if (isSandboxFlow) "SANDBOX_TASK_REWARD_CREDIT" else "TASK_REWARD_CREDIT",
                previousStatus = sub.status,
                newStatus = "Approved",
                amount = sub.rewardAmount,
                adminUserId = adminUser.id,
                adminName = adminUser.fullName,
                targetEntity = "SUBMISSION",
                targetId = sub.id,
                details = "${if (isSandboxFlow) "[TEST ONLY] " else ""}Approved ₦${sub.rewardAmount} for ${sub.userFullName} (${sub.userId}). Ref: $rewardRef. Task: ${sub.taskTitle}",
                reason = if (isSandboxFlow) "Verified sandbox demo submission (non-withdrawable)" else "Verified legitimate proof submission",
                timestamp = now
            )
            db.auditLogDao().insertAuditLog(audit)

            // 6. User Notification
            val notif = NotificationEntity(
                id = SecurityUtils.generateId("NOTIF"),
                userId = sub.userId,
                title = if (isSandboxFlow) {
                    "[TEST ONLY] Sandbox Reward: ₦${sub.rewardAmount}"
                } else {
                    "🎉 Task Approved: ₦${sub.rewardAmount} Credited"
                },
                message = if (isSandboxFlow) {
                    "[TEST ONLY] Your demo submission for '${sub.taskTitle}' was approved. ₦${sub.rewardAmount} was added to your Sandbox Balance (non-withdrawable). Ref: $rewardRef."
                } else {
                    "Congratulations! Your submission for '${sub.taskTitle}' was approved. ₦${sub.rewardAmount} has been credited to your available balance. Reference: $rewardRef."
                },
                type = if (isSandboxFlow) "SYSTEM" else "FINANCIAL",
                createdAt = now
            )
            db.notificationDao().insertNotification(notif)
        }

        if (!isSandboxFlow) {
            checkAndProcessReferralQualification(sub.userId, "FIRST_APPROVED_TASK")
        }

        return Result.success(Unit)
    }

    suspend fun adminRejectSubmission(
        adminUser: UserEntity,
        submissionId: String,
        reason: String
    ): Result<Unit> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Only verified administrators can reject submissions."))
        }

        if (reason.isBlank()) {
            return Result.failure(IllegalArgumentException("A valid rejection reason is mandatory."))
        }

        val sub = db.submissionDao().getSubmissionByIdSync(submissionId)
            ?: return Result.failure(IllegalArgumentException("Submission not found."))

        if (sub.status == "Approved") {
            return Result.failure(IllegalStateException("Cannot reject an already approved submission."))
        }

        val now = System.currentTimeMillis()
        val prevStatus = sub.status
        val referencedTask = db.taskDao().getTaskById(sub.taskId)
        val isSandboxFlow = sub.isSandbox || (referencedTask?.isDemoTask == true)

        db.withTransaction {
            // 1. Update Submission status
            val updatedSub = sub.copy(
                status = "Rejected",
                rejectionReason = reason.trim(),
                reviewedBy = adminUser.id,
                reviewedByAdminId = adminUser.id,
                reviewedAt = now
            )
            db.submissionDao().updateSubmission(updatedSub)

            // 2. Remove from matching pending balance (sandbox vs real)
            if (isSandboxFlow) {
                db.walletDao().deductSandboxPendingBalance(sub.userId, sub.rewardAmount, now)
            } else {
                db.walletDao().deductPendingBalance(sub.userId, sub.rewardAmount, now)
            }

            // 3. Audit Log (Structured Financial Audit Trail)
            val audit = AuditLogEntity(
                id = SecurityUtils.generateId("AUD"),
                transactionReference = "SUB-${sub.id}",
                userId = sub.userId,
                action = if (isSandboxFlow) "SANDBOX_SUBMISSION_REJECTED" else "TASK_SUBMISSION_REJECTED",
                previousStatus = prevStatus,
                newStatus = "Rejected",
                amount = sub.rewardAmount,
                adminUserId = adminUser.id,
                adminName = adminUser.fullName,
                targetEntity = "SUBMISSION",
                targetId = sub.id,
                details = "${if (isSandboxFlow) "[TEST ONLY] " else ""}Rejected submission ${sub.id} for user ${sub.userFullName}. Task: ${sub.taskTitle}. Reason: $reason",
                reason = reason,
                timestamp = now
            )
            db.auditLogDao().insertAuditLog(audit)

            // 4. User Notification
            val notif = NotificationEntity(
                id = SecurityUtils.generateId("NOTIF"),
                userId = sub.userId,
                title = "${if (isSandboxFlow) "[TEST ONLY] " else ""}Task Submission Rejected",
                message = "Your submission for '${sub.taskTitle}' was not approved. Reason: $reason.",
                type = "ALERT",
                createdAt = now
            )
            db.notificationDao().insertNotification(notif)
        }

        return Result.success(Unit)
    }

    suspend fun adminRequestMoreInfo(
        adminUser: UserEntity,
        submissionId: String,
        instructions: String
    ): Result<Unit> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Admin credentials required."))
        }

        if (instructions.isBlank()) {
            return Result.failure(IllegalArgumentException("Please specify the additional information or proof required."))
        }

        val sub = db.submissionDao().getSubmissionByIdSync(submissionId)
            ?: return Result.failure(IllegalArgumentException("Submission not found."))

        if (sub.status.equals("Approved", ignoreCase = true) || sub.status.equals("Rejected", ignoreCase = true)) {
            return Result.failure(IllegalStateException("Cannot request additional information for an already ${sub.status} submission."))
        }

        val now = System.currentTimeMillis()
        val prevStatus = sub.status
        val cleanInstructions = instructions.trim()

        db.withTransaction {
            val updatedSub = sub.copy(
                status = "More Information Required",
                notes = cleanInstructions,
                requestedInformation = cleanInstructions,
                reviewedBy = adminUser.id,
                reviewedByAdminId = adminUser.id,
                reviewedAt = now
            )
            db.submissionDao().updateSubmission(updatedSub)

            db.auditLogDao().insertAuditLog(
                AuditLogEntity(
                    id = SecurityUtils.generateId("AUD"),
                    adminUserId = adminUser.id,
                    adminName = adminUser.fullName,
                    action = "MORE_INFORMATION_REQUESTED",
                    targetEntity = "SUBMISSION",
                    targetId = sub.id,
                    details = "Requested information: $cleanInstructions. PrevStatus: $prevStatus, NewStatus: More Information Required",
                    timestamp = now
                )
            )

            db.notificationDao().insertNotification(
                NotificationEntity(
                    id = SecurityUtils.generateId("NOTIF"),
                    userId = sub.userId,
                    title = "Action Required: More Information Needed",
                    message = "Admin requested additional information for '${sub.taskTitle}': $cleanInstructions. Please open 'My Tasks' to update your submission.",
                    type = "TASK",
                    createdAt = now
                )
            )
        }

        return Result.success(Unit)
    }

    // --- Wallet & Withdrawal Operations (E12 Payout System) ---
    fun observeWallet(userId: String): Flow<WalletEntity?> = db.walletDao().observeWalletByUserId(userId)
    fun getTransactions(userId: String): Flow<List<TransactionEntity>> = db.transactionDao().getTransactionsByUser(userId)
    fun getAllTransactions(): Flow<List<TransactionEntity>> = db.transactionDao().getAllTransactions()
    fun getTotalRewardsPaid(): Flow<Double> = db.transactionDao().getTotalRewardsPaid()
    fun getTotalPlatformAvailableBalance(): Flow<Double> = db.walletDao().getTotalPlatformAvailableBalance()
    fun getTotalPlatformEarned(): Flow<Double> = db.walletDao().getTotalPlatformEarned()
    fun getTotalPlatformWithdrawn(): Flow<Double> = db.walletDao().getTotalPlatformWithdrawn()

    fun getUserWithdrawals(userId: String): Flow<List<WithdrawalEntity>> = db.withdrawalDao().getWithdrawalsByUser(userId)
    fun getAllWithdrawals(): Flow<List<WithdrawalEntity>> = db.withdrawalDao().getAllWithdrawals()
    fun getPendingWithdrawals(): Flow<List<WithdrawalEntity>> = db.withdrawalDao().getPendingWithdrawals()
    fun getPendingWithdrawalsCount(): Flow<Int> = db.withdrawalDao().getPendingWithdrawalsCount()
    fun getTotalPendingWithdrawalsAmount(): Flow<Double> = db.withdrawalDao().getTotalPendingWithdrawalsAmount()
    fun getTotalPaidWithdrawalsAmount(): Flow<Double> = db.withdrawalDao().getTotalPaidWithdrawalsAmount()

    suspend fun reconcileWalletWithLedger(userId: String): Result<WalletEntity> {
        val wallet = db.walletDao().getWalletByUserId(userId)
            ?: return Result.failure(IllegalStateException("Wallet not found for user: $userId"))

        val allTxns = db.transactionDao().getTransactionsByUserSnapshot(userId)
        val allWithdrawals = db.withdrawalDao().getWithdrawalsByUserSnapshot(userId)
        val allSubmissions = db.submissionDao().getSubmissionsByUserSnapshot(userId)

        val realTxns = allTxns.filter { !it.isSandbox }
        val realWithdrawals = allWithdrawals.filter { !it.isSandbox }
        val realSubmissions = allSubmissions.filter { !it.isSandbox }

        val totalApprovedEarned = realTxns
            .filter { (it.type.contains("reward", true) || it.type.contains("bonus", true) || it.type.contains("referral", true)) && it.status == "Completed" && it.amount > 0 }
            .sumOf { it.amount }

        val totalDisbursedWithdrawn = realWithdrawals
            .filter { it.status == "Paid" }
            .sumOf { it.amount }

        val totalPendingReview = realSubmissions
            .filter { it.status.equals("Under Review", true) || it.status.equals("More Information Required", true) }
            .sumOf { it.rewardAmount }

        val netCalculatedBalance = realTxns
            .filter { it.status == "Completed" || it.status == "Processing" || (it.status == "Rejected" && it.type.equals("Withdrawal", ignoreCase = true)) }
            .sumOf { it.amount }

        val sandboxTxns = allTxns.filter { it.isSandbox }
        val sandboxWithdrawals = allWithdrawals.filter { it.isSandbox }
        val sandboxSubmissions = allSubmissions.filter { it.isSandbox }

        val sandboxEarned = sandboxTxns
            .filter { (it.type.contains("reward", true) || it.type.contains("bonus", true)) && it.status == "Completed" && it.amount > 0 }
            .sumOf { it.amount }
        val sandboxWithdrawn = sandboxWithdrawals
            .filter { it.status == "Paid" }
            .sumOf { it.amount }
        val sandboxPending = sandboxSubmissions
            .filter { it.status.equals("Under Review", true) || it.status.equals("More Information Required", true) }
            .sumOf { it.rewardAmount }
        val sandboxNet = if (sandboxTxns.isNotEmpty()) {
            maxOf(0.0, sandboxTxns.filter { it.status == "Completed" }.sumOf { it.amount })
        } else {
            wallet.sandboxAvailableBalance
        }

        val now = System.currentTimeMillis()
        val reconciled = wallet.copy(
            availableBalance = maxOf(0.0, netCalculatedBalance),
            pendingBalance = totalPendingReview,
            totalEarned = totalApprovedEarned,
            totalWithdrawn = totalDisbursedWithdrawn,
            sandboxAvailableBalance = sandboxNet,
            sandboxPendingBalance = sandboxPending,
            sandboxTotalEarned = maxOf(wallet.sandboxTotalEarned, sandboxEarned),
            sandboxTotalWithdrawn = sandboxWithdrawn,
            updatedAt = now
        )

        db.walletDao().updateWallet(reconciled)
        return Result.success(reconciled)
    }

    suspend fun resolveBankAccountName(
        bankCode: String,
        accountNumber: String,
        preferredUserName: String? = null
    ): Result<String> {
        return PaymentGatewayService.resolveAccountNameRemote(
            bankCode = bankCode,
            accountNumber = accountNumber,
            preferredName = preferredUserName,
            secretKey = GatewayConfigProvider.secretKeyOrNull()
        ).map { it.accountName }
    }

    suspend fun requestSandboxWithdrawal(
        userId: String,
        amount: Double,
        bankName: String,
        accountNumber: String,
        accountName: String,
        bankCode: String
    ): Result<WithdrawalEntity> {
        val launchMode = getLaunchMode()
        if (!launchMode.allowsSandboxWithdrawals) {
            return Result.failure(IllegalStateException("Sandbox test withdrawals are disabled in ${launchMode.displayLabel}."))
        }
        val cleanBankName = bankName.trim()
        val cleanAccNumber = accountNumber.trim()
        val cleanAccName = accountName.trim()
        val cleanBankCode = bankCode.trim()
        if (cleanBankName.isBlank() || cleanBankCode.isBlank()) {
            return Result.failure(IllegalArgumentException("Please select a bank for sandbox payout testing."))
        }
        if (cleanAccNumber.length != 10 || !cleanAccNumber.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("Account number must be a valid 10-digit NUBAN."))
        }
        if (cleanAccName.isBlank()) {
            return Result.failure(IllegalArgumentException("Verify the destination bank account name first."))
        }
        if (!amount.isFinite() || amount <= 0.0) {
            return Result.failure(IllegalArgumentException("Enter a valid sandbox test withdrawal amount."))
        }
        val user = db.userDao().getUserById(userId)
            ?: return Result.failure(IllegalStateException("User account not found."))
        val wallet = db.walletDao().getWalletByUserId(userId)
            ?: return Result.failure(IllegalStateException("Wallet not found."))
        if (wallet.sandboxAvailableBalance < amount) {
            return Result.failure(IllegalArgumentException("Insufficient sandbox balance (Available Sandbox: ₦${wallet.sandboxAvailableBalance})."))
        }

        val now = System.currentTimeMillis()
        val withdrawalId = "SBX-${SecurityUtils.generateWithdrawalId()}"
        val testRef = "TEST-ONLY-SBX-${now % 1000000}"

        val withdrawal = WithdrawalEntity(
            id = withdrawalId,
            userId = user.id,
            userName = user.fullName,
            bankName = "$cleanBankName [TEST ONLY]",
            accountNumber = cleanAccNumber,
            accountName = cleanAccName,
            bankCode = cleanBankCode,
            amount = amount,
            fee = 0.0,
            netAmount = amount,
            status = "Paid",
            paymentReference = testRef,
            requestedAt = now,
            processedAt = now,
            processedBy = "SANDBOX_SIMULATOR",
            isSandbox = true
        )

        db.withTransaction {
            val rows = db.walletDao().debitSandboxAvailableBalance(userId, amount, now)
            if (rows == 0) {
                throw IllegalStateException("Concurrent sandbox balance check failed.")
            }
            db.walletDao().incrementSandboxTotalWithdrawn(userId, amount, now)
            db.withdrawalDao().insertWithdrawal(withdrawal)
            db.transactionDao().insertTransaction(
                TransactionEntity(
                    id = SecurityUtils.generateId("TXN"),
                    userId = user.id,
                    type = "Sandbox Withdrawal [TEST ONLY]",
                    amount = -amount,
                    description = "[TEST ONLY] Sandbox payout test to $cleanBankName (${SecurityUtils.maskAccountNumber(cleanAccNumber)}) — zero real money sent",
                    referenceId = withdrawalId,
                    status = "Completed",
                    createdAt = now,
                    isSandbox = true
                )
            )
            db.auditLogDao().insertAuditLog(
                AuditLogEntity(
                    id = SecurityUtils.generateId("AUD"),
                    transactionReference = testRef,
                    userId = user.id,
                    action = "SANDBOX_WITHDRAWAL_TEST",
                    previousStatus = "Sandbox Available",
                    newStatus = "Paid",
                    amount = amount,
                    adminUserId = user.id,
                    adminName = user.fullName,
                    targetEntity = "WITHDRAWAL",
                    targetId = withdrawalId,
                    details = "[TEST ONLY] Simulated sandbox withdrawal of ₦$amount to $cleanBankName. Excluded from real Paystack transfers & real accounting.",
                    timestamp = now
                )
            )
            db.notificationDao().insertNotification(
                NotificationEntity(
                    id = SecurityUtils.generateId("NOTIF"),
                    userId = user.id,
                    title = "[TEST ONLY] Sandbox Withdrawal Completed",
                    message = "Simulated sandbox payout of ₦$amount ($withdrawalId) succeeded in TEST ONLY mode. No real bank transfer occurred.",
                    type = "SYSTEM",
                    createdAt = now
                )
            )
        }
        return Result.success(withdrawal)
    }

    suspend fun requestWithdrawal(
        userId: String,
        amount: Double,
        bankName: String,
        accountNumber: String,
        accountName: String,
        bankCode: String
    ): Result<WithdrawalEntity> {
        val maintenanceMode = db.systemSettingDao().getSettingValue("maintenance_mode")?.toBooleanStrictOrNull() ?: false
        if (maintenanceMode) {
            return Result.failure(IllegalStateException("Platform is currently in maintenance mode. Withdrawals are temporarily paused."))
        }

        val cleanBankName = bankName.trim()
        val cleanAccNumber = accountNumber.trim()
        val cleanAccName = accountName.trim()
        val cleanBankCode = bankCode.trim()

        if (cleanBankName.isBlank() || cleanBankCode.isBlank()) {
            return Result.failure(IllegalArgumentException("Please select a valid destination bank."))
        }
        if (cleanAccNumber.length != 10 || !cleanAccNumber.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("Account number must be a valid 10-digit NUBAN."))
        }
        if (cleanAccName.isBlank()) {
            return Result.failure(IllegalArgumentException("Verified account holder name is required before submitting a withdrawal."))
        }
        if (!amount.isFinite() || amount <= 0.0) {
            return Result.failure(IllegalArgumentException("Please enter a valid withdrawal amount."))
        }

        val user = db.userDao().getUserById(userId)
            ?: return Result.failure(IllegalStateException("User record missing."))
        if (!user.status.equals("ACTIVE", ignoreCase = true)) {
            return Result.failure(IllegalStateException("Suspended or inactive accounts cannot request withdrawals."))
        }
        TaskModelValidator.validateUserWithdrawalEligibility(user).onFailure {
            return Result.failure(it)
        }

        val wallet = db.walletDao().getWalletByUserId(userId)
            ?: return Result.failure(IllegalStateException("Wallet not found."))

        // 1. Min withdrawal limit validation (reads admin setting, defaults to ₦2,000.0)
        val configuredMin = (
            db.systemSettingDao().getSettingValue("min_withdrawal")
                ?: db.systemSettingDao().getSettingValue("MIN_WITHDRAWAL_NGN")
        )?.toDoubleOrNull()?.coerceAtLeast(500.0) ?: 2000.0
        if (amount < configuredMin) {
            return Result.failure(IllegalArgumentException("Minimum withdrawal limit is ${SecurityUtils.formatNaira(configuredMin)}."))
        }

        if (wallet.availableBalance < amount) {
            if (wallet.sandboxAvailableBalance >= amount) {
                return Result.failure(
                    IllegalArgumentException(
                        "Insufficient real withdrawable balance (Real Available: ₦${wallet.availableBalance}). Your ₦${wallet.sandboxAvailableBalance} sandbox balance is TEST ONLY and cannot be withdrawn as real money."
                    )
                )
            }
            return Result.failure(IllegalArgumentException("Insufficient available balance (Available: ₦${wallet.availableBalance})."))
        }

        // 2. Duplicate active payout prevention
        val existingDuplicate = db.withdrawalDao().findActiveDuplicateWithdrawal(
            userId = userId,
            bankCode = cleanBankCode,
            accountNumber = cleanAccNumber,
            amount = amount
        )
        if (existingDuplicate != null) {
            return Result.failure(
                IllegalStateException(
                    "Duplicate payout prevented: You already have an active ${existingDuplicate.status} request (${existingDuplicate.id}) for ${SecurityUtils.formatNaira(amount)} to $cleanBankName (${SecurityUtils.maskAccountNumber(cleanAccNumber)})."
                )
            )
        }

        val now = System.currentTimeMillis()
        val velocityGuardEnabled = db.systemSettingDao().getSettingValue("velocity_guard_active")?.toBooleanStrictOrNull() ?: true
        if (velocityGuardEnabled) {
            val recent24hCount = db.withdrawalDao().getWithdrawalsByUserSnapshot(userId)
                .count { now - it.requestedAt <= 86_400_000L }
            if (recent24hCount >= 5) {
                return Result.failure(IllegalStateException("Rapid withdrawal velocity limit reached (max 5 requests per 24 hours). Please try again later."))
            }
        }
        val fee = 0.0
        val netAmount = amount - fee
        var withdrawalId = SecurityUtils.generateWithdrawalId()
        while (db.withdrawalDao().getWithdrawalById(withdrawalId) != null) {
            withdrawalId = SecurityUtils.generateWithdrawalId()
        }

        // Set state to "Processing" per E12 & Multi-Bank Payout Escrow workflow
        val withdrawal = WithdrawalEntity(
            id = withdrawalId,
            userId = user.id,
            userName = user.fullName,
            bankName = cleanBankName,
            accountNumber = cleanAccNumber,
            accountName = cleanAccName,
            bankCode = cleanBankCode,
            amount = amount,
            fee = fee,
            netAmount = netAmount,
            status = "Processing",
            requestedAt = now
        )

        db.withTransaction {
            val rows = db.walletDao().debitAvailableBalance(userId, amount, now)
            if (rows == 0) {
                throw IllegalStateException("Failed to deduct balance due to balance check.")
            }
            db.withdrawalDao().insertWithdrawal(withdrawal)

            db.transactionDao().insertTransaction(
                TransactionEntity(
                    id = SecurityUtils.generateId("TXN"),
                    userId = user.id,
                    type = "Withdrawal",
                    amount = -amount,
                    description = "Payout to $cleanBankName (${SecurityUtils.maskAccountNumber(cleanAccNumber)}) - $cleanAccName",
                    referenceId = withdrawalId,
                    status = "Processing",
                    createdAt = now
                )
            )

            // Audit Log: Withdrawal Requested & Escrow Debited
            val audit = AuditLogEntity(
                id = SecurityUtils.generateId("AUD"),
                transactionReference = withdrawalId,
                userId = user.id,
                action = "WITHDRAWAL_REQUEST",
                previousStatus = "Available",
                newStatus = "Processing",
                amount = amount,
                adminUserId = user.id,
                adminName = user.fullName,
                targetEntity = "WITHDRAWAL",
                targetId = withdrawalId,
                details = "Withdrawal requested of ₦$amount to $cleanBankName ($cleanBankCode / ${SecurityUtils.maskAccountNumber(cleanAccNumber)}) - $cleanAccName. Held in escrow.",
                reason = "Earner payout request",
                timestamp = now
            )
            db.auditLogDao().insertAuditLog(audit)

            db.notificationDao().insertNotification(
                NotificationEntity(
                    id = SecurityUtils.generateId("NOTIF"),
                    userId = user.id,
                    title = "Withdrawal Request Processing",
                    message = "Your withdrawal of ₦$amount ($withdrawalId) to $cleanBankName is now Processing. Funds are held in escrow pending provider confirmation.",
                    type = "FINANCIAL",
                    createdAt = now
                )
            )
        }

        return Result.success(withdrawal)
    }

    suspend fun adminApproveAndPayWithdrawal(
        adminUser: UserEntity,
        withdrawalId: String,
        gateway: String = "NIBSS"
    ): Result<String> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Only authorized administrators can disburse payouts."))
        }

        val wth = db.withdrawalDao().getWithdrawalById(withdrawalId)
            ?: return Result.failure(IllegalArgumentException("Withdrawal record not found."))

        // Double payout prevention check
        if (wth.status == "Paid") {
            return Result.failure(IllegalStateException("Double Payout Prevented: Payout has already been disbursed with reference ${wth.paymentReference}."))
        }

        if (wth.status != "Processing" && wth.status != "Pending") {
            return Result.failure(IllegalStateException("Cannot disburse payout for withdrawal with status: ${wth.status}"))
        }

        if (!wth.paymentReference.isNullOrBlank()) {
            return Result.failure(
                IllegalStateException("Transfer already initiated (Ref: ${wth.paymentReference}). Verify provider status or await webhook confirmation.")
            )
        }

        val configuredMin = (
            db.systemSettingDao().getSettingValue("min_withdrawal")
                ?: db.systemSettingDao().getSettingValue("MIN_WITHDRAWAL_NGN")
        )?.toDoubleOrNull()?.coerceAtLeast(500.0) ?: 2000.0

        val transferResult = PaymentGatewayService.initiatePaystackTransfer(
            withdrawal = wth,
            secretKey = GatewayConfigProvider.secretKeyOrNull(),
            gateway = gateway,
            minWithdrawal = configuredMin,
            publicKey = GatewayConfigProvider.publicKeyOrNull(),
            webhookSecret = GatewayConfigProvider.webhookSecretOrNull()
        )
        if (transferResult.isFailure) {
            val err = transferResult.exceptionOrNull()
            recordFailedPaymentAttempt(
                userId = wth.userId,
                reference = wth.id,
                amount = wth.amount,
                failureReason = err?.message ?: "Payment gateway transfer initiation failed.",
                gateway = gateway,
                actor = adminUser.id
            )
            return Result.failure(err ?: IllegalStateException("Payout transfer failed."))
        }

        val now = System.currentTimeMillis()
        val initiation = transferResult.getOrThrow()
        val transferRef = initiation.transferReference
        val isConfirmedPaid = initiation.providerStatus.equals("Success", ignoreCase = true) ||
            initiation.providerStatus.equals("Successful", ignoreCase = true)

        db.withTransaction {
            if (isConfirmedPaid) {
                val updated = wth.copy(
                    status = "Paid",
                    paymentReference = transferRef,
                    processedBy = adminUser.id,
                    processedAt = now
                )
                db.withdrawalDao().updateWithdrawal(updated)
                db.transactionDao().updateTransactionStatusByReferenceId(wth.id, "Completed")
                db.walletDao().incrementTotalWithdrawn(wth.userId, wth.amount, now)

                db.auditLogDao().insertAuditLog(
                    AuditLogEntity(
                        id = SecurityUtils.generateId("AUD"),
                        transactionReference = wth.id,
                        userId = wth.userId,
                        action = "PAYOUT_CONFIRMED",
                        previousStatus = wth.status,
                        newStatus = "Paid",
                        amount = wth.amount,
                        adminUserId = adminUser.id,
                        adminName = adminUser.fullName,
                        targetEntity = "WITHDRAWAL",
                        targetId = wth.id,
                        details = "Provider confirmed payout of ₦${wth.amount} to ${wth.userName} (${wth.bankName} ${SecurityUtils.maskAccountNumber(wth.accountNumber)}). Gateway: $gateway (${if (initiation.isSandbox) "SANDBOX" else "LIVE"}), TransferRef: $transferRef",
                        reason = "Verified payout transfer completed via $gateway",
                        timestamp = now
                    )
                )

                db.notificationDao().insertNotification(
                    NotificationEntity(
                        id = SecurityUtils.generateId("NOTIF"),
                        userId = wth.userId,
                        title = "🎉 Payout Successful: ₦${wth.amount}",
                        message = "Your withdrawal of ₦${wth.amount} (ID: ${wth.id}) has been paid! Transfer reference: $transferRef. Funds deposited to your ${wth.bankName} account.",
                        type = "FINANCIAL",
                        createdAt = now
                    )
                )
            } else {
                // Never mark Paid without verified provider confirmation — keep Processing with provider reference
                val updated = wth.copy(
                    status = "Processing",
                    paymentReference = transferRef,
                    processedBy = adminUser.id
                )
                db.withdrawalDao().updateWithdrawal(updated)

                db.auditLogDao().insertAuditLog(
                    AuditLogEntity(
                        id = SecurityUtils.generateId("AUD"),
                        transactionReference = wth.id,
                        userId = wth.userId,
                        action = "PAYOUT_INITIATED",
                        previousStatus = wth.status,
                        newStatus = "Processing",
                        amount = wth.amount,
                        adminUserId = adminUser.id,
                        adminName = adminUser.fullName,
                        targetEntity = "WITHDRAWAL",
                        targetId = wth.id,
                        details = "Initiated payout of ₦${wth.amount} to ${wth.userName} (${wth.bankName} ${SecurityUtils.maskAccountNumber(wth.accountNumber)}). Gateway: $gateway (${if (initiation.isSandbox) "SANDBOX" else "LIVE"}), TransferRef: $transferRef. Awaiting provider confirmation.",
                        reason = "Transfer queued; awaiting verified provider webhook/status confirmation",
                        timestamp = now
                    )
                )

                db.notificationDao().insertNotification(
                    NotificationEntity(
                        id = SecurityUtils.generateId("NOTIF"),
                        userId = wth.userId,
                        title = "Payout Transfer Queued: ₦${wth.amount}",
                        message = "Your transfer of ₦${wth.amount} (${wth.id}) to ${wth.bankName} has been dispatched with ref $transferRef and is awaiting bank confirmation.",
                        type = "FINANCIAL",
                        createdAt = now
                    )
                )
            }
        }

        return Result.success(transferRef)
    }

    suspend fun adminVerifyWithdrawalStatus(
        adminUser: UserEntity,
        withdrawalId: String
    ): Result<String> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Admin access required."))
        }
        val wth = db.withdrawalDao().getWithdrawalById(withdrawalId)
            ?: return Result.failure(IllegalArgumentException("Withdrawal record not found."))
        val ref = wth.paymentReference
            ?: return Result.failure(IllegalStateException("Transfer has not been initiated with the provider yet."))
        if (wth.status == "Paid") {
            return Result.success("Confirmed Paid (Ref: $ref)")
        }

        val verifyResult = PaymentGatewayService.verifyTransferStatusRemote(
            transferReference = ref,
            secretKey = GatewayConfigProvider.secretKeyOrNull()
        )
        if (verifyResult.isFailure) {
            return Result.failure(verifyResult.exceptionOrNull() ?: IllegalStateException("Provider verification failed."))
        }

        val statusResult = verifyResult.getOrThrow()
        val eventId = "EVT-VERIFY-${ref}-${System.currentTimeMillis()}"
        return when (statusResult.status) {
            "SUCCESSFUL" -> {
                handleWebhookTransferSuccess(wth.id, ref, eventId)
                    .map { "Provider confirmed settlement! Withdrawal marked Paid (Ref: $ref)." }
            }
            "FAILED", "REVERSED" -> {
                val reason = statusResult.failureReason ?: "Transfer ${statusResult.status.lowercase()} by provider."
                handleWebhookTransferFailure(wth.id, ref, reason, eventId)
                    .map { "Provider reported ${statusResult.status}. Debited funds auto-refunded to earner wallet." }
            }
            else -> Result.success("Transfer $ref is still Pending provider confirmation.")
        }
    }

    suspend fun adminConfirmSandboxWebhookForTesting(
        adminUser: UserEntity,
        withdrawalId: String,
        approve: Boolean,
        failureReason: String? = null
    ): Result<WebhookOutcome> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Admin access required."))
        }
        if (GatewayConfigProvider.currentConfig().isLiveMode) {
            return Result.failure(SecurityException("Sandbox webhook confirmation is strictly disabled in LIVE mode."))
        }
        val wth = db.withdrawalDao().getWithdrawalById(withdrawalId)
            ?: return Result.failure(IllegalArgumentException("Withdrawal record not found."))
        val ref = wth.paymentReference
            ?: return Result.failure(IllegalStateException("Initiate the payout transfer first before confirming webhook delivery."))

        val eventType = if (approve) "transfer.success" else "transfer.failed"
        val eventId = "EVT-SBX-${wth.id}-${System.currentTimeMillis()}"
        val webhookSecret = GatewayConfigProvider.webhookSecretOrNull() ?: "sandbox_local_webhook_secret"
        val payload = JSONObject().apply {
            put("event", eventType)
            put("data", JSONObject().apply {
                put("reference", ref)
                put("withdrawalId", wth.id)
                put("amount", (wth.netAmount * 100).toLong())
            })
        }.toString()
        val signature = SecurityUtils.computeHmacSha512(payload, webhookSecret)

        return PaymentGatewayService.processInboundWebhook(
            repository = this,
            payload = payload,
            signatureHeader = signature,
            webhookSecret = webhookSecret,
            eventId = eventId,
            eventType = eventType,
            withdrawalId = wth.id,
            providerReference = ref,
            failureReason = failureReason
        )
    }

    suspend fun adminRejectAndRefundWithdrawal(
        adminUser: UserEntity,
        withdrawalId: String,
        reason: String
    ): Result<Unit> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Only authorized administrators can reject payouts."))
        }

        if (reason.isBlank()) {
            return Result.failure(IllegalArgumentException("Rejection reason is mandatory."))
        }

        val wth = db.withdrawalDao().getWithdrawalById(withdrawalId)
            ?: return Result.failure(IllegalArgumentException("Withdrawal record not found."))

        if (wth.status == "Paid") {
            return Result.failure(IllegalStateException("Cannot reject an already disbursed payout."))
        }

        if (wth.status == "Rejected") {
            return Result.failure(IllegalStateException("Withdrawal has already been rejected and refunded."))
        }

        val now = System.currentTimeMillis()

        db.withTransaction {
            val updated = wth.copy(
                status = "Rejected",
                rejectionReason = reason.trim(),
                processedBy = adminUser.id,
                processedAt = now
            )
            db.withdrawalDao().updateWithdrawal(updated)

            // Update original withdrawal transaction status to Rejected
            db.transactionDao().updateTransactionStatusByReferenceId(wth.id, "Rejected")

            // Auto-refund debited balance to user's wallet
            db.walletDao().creditAvailableBalance(wth.userId, wth.amount, now)

            // Create refund transaction
            db.transactionDao().insertTransaction(
                TransactionEntity(
                    id = SecurityUtils.generateId("TXN"),
                    userId = wth.userId,
                    type = "Refund",
                    amount = wth.amount,
                    description = "Refund for rejected payout: $reason",
                    referenceId = "REFUND-" + wth.id,
                    status = "Completed",
                    createdAt = now
                )
            )

            // Audit Log: Withdrawal Rejected & Automatically Refunded
            val audit = AuditLogEntity(
                id = SecurityUtils.generateId("AUD"),
                transactionReference = "REFUND-${wth.id}",
                userId = wth.userId,
                action = "WITHDRAWAL_REJECTED",
                previousStatus = wth.status,
                newStatus = "Rejected",
                amount = wth.amount,
                adminUserId = adminUser.id,
                adminName = adminUser.fullName,
                targetEntity = "WITHDRAWAL",
                targetId = wth.id,
                details = "Rejected payout ${wth.id} of ₦${wth.amount} for ${wth.userName}. Auto-refunded to wallet balance. Reason: $reason",
                reason = reason,
                timestamp = now
            )
            db.auditLogDao().insertAuditLog(audit)

            // Instant notification to user
            val notif = NotificationEntity(
                id = SecurityUtils.generateId("NOTIF"),
                userId = wth.userId,
                title = "Withdrawal Rejected & Refunded",
                message = "Your withdrawal of ₦${wth.amount} (${wth.id}) was rejected: $reason. ₦${wth.amount} has been automatically refunded to your available wallet balance.",
                type = "ALERT",
                createdAt = now
            )
            db.notificationDao().insertNotification(notif)
        }

        return Result.success(Unit)
    }

    suspend fun adminAdjustUserWallet(
        adminUser: UserEntity,
        targetUserId: String,
        adjustmentAmount: Double,
        reason: String
    ): Result<TransactionEntity> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Only authorized administrators can adjust wallet balances."))
        }

        if (reason.isBlank()) {
            return Result.failure(IllegalArgumentException("Adjustment reason is mandatory for audit compliance."))
        }

        val wallet = db.walletDao().getWalletByUserId(targetUserId)
            ?: return Result.failure(IllegalArgumentException("Wallet not found for user: $targetUserId"))

        if (adjustmentAmount < 0 && wallet.availableBalance < -adjustmentAmount) {
            return Result.failure(IllegalArgumentException("Cannot debit more than available balance (Available: ₦${wallet.availableBalance})."))
        }

        val user = db.userDao().getUserById(targetUserId)
            ?: return Result.failure(IllegalArgumentException("User record not found."))

        val now = System.currentTimeMillis()
        val prevBalance = wallet.availableBalance
        val newBalance = prevBalance + adjustmentAmount
        val txnRef = "ADJ-${SecurityUtils.generateId("TXN")}"

        val transaction = TransactionEntity(
            id = SecurityUtils.generateId("TXN"),
            userId = targetUserId,
            type = if (adjustmentAmount >= 0) "Wallet Adjustment Credit" else "Wallet Adjustment Debit",
            amount = adjustmentAmount,
            description = "Admin Wallet Adjustment: $reason",
            referenceId = txnRef,
            status = "Completed",
            createdAt = now
        )

        db.withTransaction {
            if (adjustmentAmount >= 0) {
                db.walletDao().creditAvailableBalance(targetUserId, adjustmentAmount, now)
            } else {
                db.walletDao().debitAvailableBalance(targetUserId, -adjustmentAmount, now)
            }
            db.transactionDao().insertTransaction(transaction)

            // Audit Log: Admin Wallet Adjustment
            val audit = AuditLogEntity(
                id = SecurityUtils.generateId("AUD"),
                transactionReference = txnRef,
                userId = targetUserId,
                action = "WALLET_ADJUSTMENT",
                previousStatus = "₦$prevBalance",
                newStatus = "₦$newBalance",
                amount = adjustmentAmount,
                adminUserId = adminUser.id,
                adminName = adminUser.fullName,
                targetEntity = "WALLET",
                targetId = targetUserId,
                details = "Admin ${adminUser.fullName} adjusted wallet for ${user.fullName} (${user.id}) by ₦$adjustmentAmount. Previous: ₦$prevBalance, New: ₦$newBalance.",
                reason = reason,
                timestamp = now
            )
            db.auditLogDao().insertAuditLog(audit)

            db.notificationDao().insertNotification(
                NotificationEntity(
                    id = SecurityUtils.generateId("NOTIF"),
                    userId = targetUserId,
                    title = "Wallet Balance Adjusted",
                    message = "Your wallet balance was adjusted by ₦$adjustmentAmount by administration. Reason: $reason. Reference: $txnRef.",
                    type = "FINANCIAL",
                    createdAt = now
                )
            )
        }

        return Result.success(transaction)
    }

    suspend fun recordFailedPaymentAttempt(
        userId: String?,
        reference: String,
        amount: Double?,
        failureReason: String,
        gateway: String = "Paystack Sandbox",
        actor: String = "GATEWAY"
    ) {
        val now = System.currentTimeMillis()
        val audit = AuditLogEntity(
            id = SecurityUtils.generateId("AUD"),
            transactionReference = reference,
            userId = userId,
            action = "PAYMENT_FAILED",
            previousStatus = "Pending",
            newStatus = "Failed",
            amount = amount,
            adminUserId = actor,
            adminName = gateway,
            targetEntity = "PAYMENT_GATEWAY",
            targetId = reference,
            details = "Payment attempt failed on $gateway. Ref: $reference. Reason: $failureReason",
            reason = failureReason,
            timestamp = now
        )
        db.auditLogDao().insertAuditLog(audit)
    }

    suspend fun adminProcessWithdrawal(
        adminUser: UserEntity,
        withdrawalId: String,
        newStatus: String, // "Processing", "Paid", "Rejected"
        paymentReference: String? = null,
        rejectionReason: String? = null
    ): Result<Unit> {
        return if (newStatus == "Paid") {
            adminApproveAndPayWithdrawal(adminUser, withdrawalId, "NIBSS").map { }
        } else if (newStatus == "Rejected") {
            adminRejectAndRefundWithdrawal(adminUser, withdrawalId, rejectionReason ?: "Rejected by administrator")
        } else {
            if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
                return Result.failure(SecurityException("Unauthorized: Admin credentials required."))
            }
            val wth = db.withdrawalDao().getWithdrawalById(withdrawalId)
                ?: return Result.failure(IllegalArgumentException("Withdrawal record not found."))
            db.withdrawalDao().updateWithdrawal(wth.copy(status = newStatus))
            Result.success(Unit)
        }
    }

    // --- Bank Accounts ---
    fun getUserBankAccounts(userId: String): Flow<List<BankAccountEntity>> =
        db.bankAccountDao().getBankAccountsByUser(userId)

    suspend fun addBankAccount(
        userId: String,
        bankName: String,
        accountNumber: String,
        accountName: String,
        bankCode: String
    ): Result<BankAccountEntity> {
        return saveBankAccount(
            userId = userId,
            bankName = bankName,
            accountNumber = accountNumber,
            accountName = accountName,
            bankCode = bankCode,
            setAsDefault = true
        )
    }

    // --- Notifications ---
    fun getUserNotifications(userId: String): Flow<List<NotificationEntity>> =
        db.notificationDao().getNotificationsByUser(userId)

    fun getUnreadNotificationCount(userId: String): Flow<Int> =
        db.notificationDao().getUnreadCount(userId)

    suspend fun markNotificationAsRead(id: String) = db.notificationDao().markAsRead(id)
    suspend fun markAllNotificationsAsRead(userId: String) = db.notificationDao().markAllAsRead(userId)

    suspend fun sendBroadcastNotification(
        adminUser: UserEntity,
        title: String,
        message: String,
        targetUserId: String? = null
    ): Result<Unit> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Admin credentials required."))
        }

        val now = System.currentTimeMillis()
        if (targetUserId != null) {
            db.notificationDao().insertNotification(
                NotificationEntity(
                    id = SecurityUtils.generateId("NOTIF"),
                    userId = targetUserId,
                    title = title.trim(),
                    message = message.trim(),
                    type = "SYSTEM",
                    createdAt = now
                )
            )
        } else {
            val users = db.userDao().getAllUsersSnapshot()
            val notifs = users.map { u ->
                NotificationEntity(
                    id = SecurityUtils.generateId("NOTIF"),
                    userId = u.id,
                    title = title.trim(),
                    message = message.trim(),
                    type = "SYSTEM",
                    createdAt = now
                )
            }
            db.notificationDao().insertNotifications(notifs)
        }

        db.auditLogDao().insertAuditLog(
            AuditLogEntity(
                id = SecurityUtils.generateId("AUD"),
                adminUserId = adminUser.id,
                adminName = adminUser.fullName,
                action = "BROADCAST_NOTIFICATION_SENT",
                targetEntity = "NOTIFICATION",
                targetId = targetUserId ?: "ALL_USERS",
                details = "Title: $title",
                timestamp = now
            )
        )

        return Result.success(Unit)
    }

    // --- Audit Logs ---
    fun getAllAuditLogs(): Flow<List<AuditLogEntity>> = db.auditLogDao().getAllAuditLogs()

    // --- Support Desk & Ticket System (E15) ---
    fun getUserTickets(userId: String): Flow<List<SupportTicketEntity>> = db.supportTicketDao().getTicketsByUser(userId)
    fun getAllTickets(): Flow<List<SupportTicketEntity>> = db.supportTicketDao().getAllTickets()
    fun observeTicketById(ticketId: String): Flow<SupportTicketEntity?> = db.supportTicketDao().observeTicketById(ticketId)

    fun parseTicketMessages(json: String, initialDesc: String, initialTime: Long, userName: String): List<TicketMessage> {
        val list = mutableListOf<TicketMessage>()
        if (json.isBlank() || json == "[]") {
            if (initialDesc.isNotBlank()) {
                list.add(TicketMessage("USER", userName, initialDesc, initialTime))
            }
            return list
        }
        try {
            val arr = JSONArray(json)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    TicketMessage(
                        sender = obj.optString("sender", "USER"),
                        senderName = obj.optString("senderName", "User"),
                        message = obj.optString("message", ""),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                    )
                )
            }
        } catch (_: Exception) {
            if (initialDesc.isNotBlank()) {
                list.add(TicketMessage("USER", userName, initialDesc, initialTime))
            }
        }
        return list
    }

    fun serializeTicketMessages(messages: List<TicketMessage>): String {
        val arr = JSONArray()
        for (m in messages) {
            val obj = JSONObject()
            obj.put("sender", m.sender)
            obj.put("senderName", m.senderName)
            obj.put("message", m.message)
            obj.put("timestamp", m.timestamp)
            arr.put(obj)
        }
        return arr.toString()
    }

    suspend fun createSupportTicket(
        userId: String,
        userName: String,
        userEmail: String,
        subject: String,
        category: String,
        description: String,
        attachmentUrl: String? = null
    ): Result<SupportTicketEntity> {
        val user = db.userDao().getUserById(userId)
            ?: return Result.failure(IllegalArgumentException("User not found."))
        if (!user.status.equals("ACTIVE", ignoreCase = true)) {
            return Result.failure(IllegalStateException("Suspended or inactive accounts cannot open support tickets."))
        }
        val now = System.currentTimeMillis()
        val ticketId = SecurityUtils.generateTicketId()
        val initialMessages = listOf(
            TicketMessage(sender = "USER", senderName = userName, message = description.trim(), timestamp = now)
        )
        val ticket = SupportTicketEntity(
            id = ticketId,
            userId = userId,
            userName = userName,
            userEmail = userEmail,
            subject = subject.trim(),
            category = category.trim(),
            description = description.trim(),
            status = "OPEN",
            messagesJson = serializeTicketMessages(initialMessages),
            attachmentUrl = attachmentUrl?.trim(),
            createdAt = now,
            updatedAt = now
        )
        db.supportTicketDao().insertTicket(ticket)

        db.notificationDao().insertNotification(
            NotificationEntity(
                id = SecurityUtils.generateId("NOTIF"),
                userId = userId,
                title = "Support Ticket Created ($ticketId)",
                message = "Your support inquiry for '${ticket.subject}' has been submitted. Our officers will reply shortly.",
                category = "Support",
                targetRoute = "support",
                relatedEntityId = ticketId,
                createdAt = now
            )
        )

        db.auditLogDao().insertAuditLog(
            AuditLogEntity(
                id = SecurityUtils.generateId("AUD"),
                adminUserId = userId,
                adminName = userName,
                action = "SUPPORT_TICKET_CREATED",
                targetEntity = "TICKET",
                targetId = ticketId,
                details = "User created support ticket $ticketId: ${ticket.subject} (Category: ${ticket.category})",
                timestamp = now
            )
        )

        return Result.success(ticket)
    }

    suspend fun replyToTicketAsUser(
        userId: String,
        userName: String,
        ticketId: String,
        replyMessage: String
    ): Result<SupportTicketEntity> {
        val user = db.userDao().getUserById(userId)
            ?: return Result.failure(IllegalArgumentException("User not found."))
        if (!user.status.equals("ACTIVE", ignoreCase = true)) {
            return Result.failure(IllegalStateException("Suspended or inactive accounts cannot reply to tickets."))
        }
        if (replyMessage.isBlank()) {
            return Result.failure(IllegalArgumentException("Message cannot be empty."))
        }
        val ticket = db.supportTicketDao().getTicketById(ticketId)
            ?: return Result.failure(IllegalArgumentException("Ticket not found."))

        if (ticket.userId != userId) {
            return Result.failure(SecurityException("Unauthorized: You can only reply to your own tickets."))
        }

        val now = System.currentTimeMillis()
        val existingMessages = parseTicketMessages(ticket.messagesJson, ticket.description, ticket.createdAt, ticket.userName).toMutableList()
        existingMessages.add(TicketMessage("USER", userName, replyMessage.trim(), now))

        val updated = ticket.copy(
            messagesJson = serializeTicketMessages(existingMessages),
            status = if (ticket.status == "WAITING FOR USER") "IN PROGRESS" else ticket.status,
            updatedAt = now
        )
        db.supportTicketDao().updateTicket(updated)

        db.auditLogDao().insertAuditLog(
            AuditLogEntity(
                id = SecurityUtils.generateId("AUD"),
                adminUserId = userId,
                adminName = userName,
                action = "SUPPORT_TICKET_USER_REPLY",
                targetEntity = "TICKET",
                targetId = ticketId,
                details = "User replied to ticket $ticketId: ${replyMessage.take(50)}...",
                timestamp = now
            )
        )

        return Result.success(updated)
    }

    suspend fun adminReplyToTicket(
        adminUser: UserEntity,
        ticketId: String,
        replyMessage: String,
        newStatus: String = "WAITING FOR USER",
        assignedTo: String? = null,
        internalNote: String? = null
    ): Result<SupportTicketEntity> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Admin credentials required."))
        }
        val ticket = db.supportTicketDao().getTicketById(ticketId)
            ?: return Result.failure(IllegalArgumentException("Ticket not found."))

        val now = System.currentTimeMillis()
        val existingMessages = parseTicketMessages(ticket.messagesJson, ticket.description, ticket.createdAt, ticket.userName).toMutableList()
        if (replyMessage.isNotBlank()) {
            existingMessages.add(TicketMessage("SUPPORT", adminUser.fullName, replyMessage.trim(), now))
        }

        val updatedNotes = if (!internalNote.isNullOrBlank()) {
            val prev = ticket.internalNotes ?: ""
            if (prev.isNotBlank()) "$prev\n[${SecurityUtils.formatDate(now)} - ${adminUser.fullName}]: $internalNote"
            else "[${SecurityUtils.formatDate(now)} - ${adminUser.fullName}]: $internalNote"
        } else ticket.internalNotes

        val updated = ticket.copy(
            adminResponse = if (replyMessage.isNotBlank()) replyMessage.trim() else ticket.adminResponse,
            messagesJson = serializeTicketMessages(existingMessages),
            status = newStatus,
            assignedTo = assignedTo ?: ticket.assignedTo ?: adminUser.fullName,
            internalNotes = updatedNotes,
            updatedAt = now
        )
        db.supportTicketDao().updateTicket(updated)

        if (replyMessage.isNotBlank()) {
            db.notificationDao().insertNotification(
                NotificationEntity(
                    id = SecurityUtils.generateId("NOTIF"),
                    userId = ticket.userId,
                    title = "Support Response (#${ticket.id})",
                    message = "${adminUser.fullName}: ${replyMessage.take(120)}",
                    category = "Support",
                    targetRoute = "support",
                    relatedEntityId = ticket.id,
                    createdAt = now
                )
            )
        }

        db.auditLogDao().insertAuditLog(
            AuditLogEntity(
                id = SecurityUtils.generateId("AUD"),
                adminUserId = adminUser.id,
                adminName = adminUser.fullName,
                action = "SUPPORT_TICKET_ADMIN_REPLY",
                targetEntity = "TICKET",
                targetId = ticket.id,
                details = "Admin replied to ticket ${ticket.id}. Status changed to $newStatus. Assigned: ${updated.assignedTo}",
                timestamp = now
            )
        )

        return Result.success(updated)
    }

    suspend fun adminUpdateTicketStatus(
        adminUser: UserEntity,
        ticketId: String,
        newStatus: String,
        assignedTo: String? = null,
        internalNote: String? = null
    ): Result<SupportTicketEntity> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Admin credentials required."))
        }
        val ticket = db.supportTicketDao().getTicketById(ticketId)
            ?: return Result.failure(IllegalArgumentException("Ticket not found."))

        val now = System.currentTimeMillis()
        val updatedNotes = if (!internalNote.isNullOrBlank()) {
            val prev = ticket.internalNotes ?: ""
            if (prev.isNotBlank()) "$prev\n[${SecurityUtils.formatDate(now)} - ${adminUser.fullName}]: $internalNote"
            else "[${SecurityUtils.formatDate(now)} - ${adminUser.fullName}]: $internalNote"
        } else ticket.internalNotes

        val updated = ticket.copy(
            status = newStatus,
            assignedTo = assignedTo ?: ticket.assignedTo ?: adminUser.fullName,
            internalNotes = updatedNotes,
            updatedAt = now
        )
        db.supportTicketDao().updateTicket(updated)

        db.auditLogDao().insertAuditLog(
            AuditLogEntity(
                id = SecurityUtils.generateId("AUD"),
                adminUserId = adminUser.id,
                adminName = adminUser.fullName,
                action = "SUPPORT_TICKET_STATUS_UPDATED",
                targetEntity = "TICKET",
                targetId = ticket.id,
                details = "Admin updated status to $newStatus for ticket ${ticket.id}. Assigned: ${updated.assignedTo}",
                timestamp = now
            )
        )

        return Result.success(updated)
    }

    // --- Referral & Rewards System (E13) ---
    fun getUserReferrals(userId: String): Flow<List<ReferralEntity>> = db.referralDao().getReferralsByReferrer(userId)
    fun getAllReferrals(): Flow<List<ReferralEntity>> = db.referralDao().getAllReferrals()
    fun getReferralsByCode(code: String): Flow<List<ReferralEntity>> = db.referralDao().getReferralsByCode(code)
    fun getReferralCount(userId: String): Flow<Int> = db.referralDao().getReferralCount(userId)
    fun getSuccessfulReferralsCount(userId: String): Flow<Int> = db.referralDao().getSuccessfulReferralCount(userId)
    fun getPendingReferralsCount(userId: String): Flow<Int> = db.referralDao().getPendingReferralCount(userId)
    fun getTotalReferralEarnings(userId: String): Flow<Double> = db.referralDao().getTotalReferralEarnings(userId)

    suspend fun checkAndProcessReferralQualification(
        referredUserId: String,
        triggerEvent: String
    ): Result<Boolean> {
        return runCatching {
            val referralEnabled = db.systemSettingDao().getSettingValue("referral_enabled") ?: "true"
            if (referralEnabled.equals("false", ignoreCase = true)) {
                return@runCatching false
            }

            val requiredCondition = db.systemSettingDao().getSettingValue("referral_qualification_condition") ?: "FIRST_APPROVED_TASK"
            if (!requiredCondition.equals(triggerEvent, ignoreCase = true)) {
                return@runCatching false
            }

            val referral = db.referralDao().getReferralByReferredUser(referredUserId)
                ?: return@runCatching false

            // Idempotency: Prevent duplicate reward
            if (referral.rewardStatus == "Paid" || referral.status == "Rewarded") {
                return@runCatching false
            }

            val referrer = db.userDao().getUserById(referral.referrerUserId)
                ?: return@runCatching false

            // Self-referral protection check
            if (referrer.id == referredUserId) {
                return@runCatching false
            }

            val maxRewards = (db.systemSettingDao().getSettingValue("referral_max_rewards") ?: "50").toIntOrNull() ?: 50
            val currentRewardedCount = db.referralDao().getReferralsByReferrerSnapshot(referrer.id).count { it.status == "Rewarded" || it.rewardStatus == "Paid" }
            if (currentRewardedCount >= maxRewards) {
                db.referralDao().updateReferral(
                    referral.copy(
                        qualificationStatus = "Qualified",
                        qualifiedAt = System.currentTimeMillis(),
                        rewardStatus = "None"
                    )
                )
                return@runCatching false
            }

            val rewardAmount = (db.systemSettingDao().getSettingValue("referral_reward_amount") ?: "500.0").toDoubleOrNull() ?: 500.0
            val now = System.currentTimeMillis()

            db.withTransaction {
                // 1. Update referral status
                val updated = referral.copy(
                    status = "Rewarded",
                    qualificationStatus = "Qualified",
                    qualifiedAt = now,
                    rewardStatus = "Paid",
                    rewardAmount = rewardAmount,
                    rewardedAt = now
                )
                db.referralDao().updateReferral(updated)

                // 2. Credit referrer wallet securely
                db.walletDao().creditAvailableBalance(referrer.id, rewardAmount, now)

                // 3. Create exactly one referral reward transaction
                val txn = TransactionEntity(
                    id = SecurityUtils.generateId("TXN"),
                    userId = referrer.id,
                    type = "Referral reward",
                    amount = rewardAmount,
                    description = "Referral bonus for inviting ${referral.referredName}",
                    referenceId = "REF-RWD-${referral.id}",
                    status = "Completed",
                    createdAt = now
                )
                db.transactionDao().insertTransaction(txn)

                // 4. Notifications
                db.notificationDao().insertNotification(
                    NotificationEntity(
                        id = SecurityUtils.generateId("NOTIF"),
                        userId = referrer.id,
                        title = "🎉 ₦${SecurityUtils.formatNaira(rewardAmount)} Referral Reward Credited!",
                        message = "Your friend ${referral.referredName} has qualified ($triggerEvent). ₦$rewardAmount has been credited to your wallet balance.",
                        category = "Referral",
                        targetRoute = "referrals",
                        relatedEntityId = referral.id,
                        createdAt = now
                    )
                )

                db.notificationDao().insertNotification(
                    NotificationEntity(
                        id = SecurityUtils.generateId("NOTIF"),
                        userId = referredUserId,
                        title = "Referral Qualified!",
                        message = "You have met the referral qualification requirement ($triggerEvent) via ${referrer.fullName}.",
                        category = "Referral",
                        targetRoute = "referrals",
                        relatedEntityId = referral.id,
                        createdAt = now
                    )
                )

                // 5. Audit Log
                db.auditLogDao().insertAuditLog(
                    AuditLogEntity(
                        id = SecurityUtils.generateId("AUD"),
                        adminUserId = "SYSTEM",
                        adminName = "Automated Referral Engine",
                        action = "REFERRAL_REWARD_CREDITED",
                        targetEntity = "REFERRAL",
                        targetId = referral.id,
                        details = "Awarded ₦$rewardAmount to referrer ${referrer.fullName} (${referrer.id}) for user ${referral.referredName} ($referredUserId) on event $triggerEvent.",
                        timestamp = now
                    )
                )
            }
            true
        }
    }

    suspend fun updateReferralSettings(
        adminUser: UserEntity,
        enabled: Boolean,
        rewardAmount: Double,
        condition: String,
        maxRewards: Int
    ): Result<Unit> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Admin credentials required."))
        }
        if (!rewardAmount.isFinite() || rewardAmount < 0.0) {
            return Result.failure(IllegalArgumentException("Referral reward amount cannot be negative."))
        }
        if (maxRewards < 1) {
            return Result.failure(IllegalArgumentException("Maximum referral rewards per user must be at least 1."))
        }
        val now = System.currentTimeMillis()
        db.systemSettingDao().insertOrUpdateSetting(SystemSettingEntity("referral_enabled", enabled.toString(), "Master toggle for referral campaigns"))
        db.systemSettingDao().insertOrUpdateSetting(SystemSettingEntity("referral_reward_amount", rewardAmount.toString(), "Referral reward amount in NGN"))
        db.systemSettingDao().insertOrUpdateSetting(SystemSettingEntity("REFERRAL_BONUS_NGN", rewardAmount.toString(), "Synced referral reward amount in NGN"))
        db.systemSettingDao().insertOrUpdateSetting(SystemSettingEntity("referral_qualification_condition", condition, "Rule: ACCOUNT_CREATED, PROFILE_COMPLETED, FIRST_TASK_COMPLETED, FIRST_APPROVED_TASK"))
        db.systemSettingDao().insertOrUpdateSetting(SystemSettingEntity("referral_max_rewards", maxRewards.toString(), "Maximum referral rewards a single user can earn"))

        db.auditLogDao().insertAuditLog(
            AuditLogEntity(
                id = SecurityUtils.generateId("AUD"),
                adminUserId = adminUser.id,
                adminName = adminUser.fullName,
                action = "REFERRAL_SETTINGS_UPDATED",
                targetEntity = "SETTINGS",
                targetId = "REFERRAL",
                details = "Updated referral rules: enabled=$enabled, reward=₦$rewardAmount, condition=$condition, maxRewards=$maxRewards",
                timestamp = now
            )
        )
        return Result.success(Unit)
    }

    // --- Announcements & Messaging (E14) ---
    suspend fun adminCreateAnnouncement(
        adminUser: UserEntity,
        title: String,
        message: String,
        category: String = "Admin",
        targetRoute: String = ""
    ): Result<Int> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Admin credentials required."))
        }
        if (title.isBlank() || message.isBlank()) {
            return Result.failure(IllegalArgumentException("Title and message cannot be empty."))
        }
        val allUsers = db.userDao().getAllUsersSnapshot()
        val now = System.currentTimeMillis()
        val notifications = allUsers.map { user ->
            NotificationEntity(
                id = SecurityUtils.generateId("NOTIF"),
                userId = user.id,
                title = title.trim(),
                message = message.trim(),
                category = category,
                type = "SYSTEM",
                targetRoute = targetRoute,
                createdAt = now
            )
        }
        db.notificationDao().insertNotifications(notifications)

        db.auditLogDao().insertAuditLog(
            AuditLogEntity(
                id = SecurityUtils.generateId("AUD"),
                adminUserId = adminUser.id,
                adminName = adminUser.fullName,
                action = "ANNOUNCEMENT_BROADCAST_PUBLISHED",
                targetEntity = "NOTIFICATION",
                targetId = "ALL_USERS",
                details = "Broadcast announcement: '$title' to ${allUsers.size} users. Category: $category",
                timestamp = now
            )
        )

        return Result.success(allUsers.size)
    }

    suspend fun updateNotificationPreferences(
        userId: String,
        tasks: Boolean,
        wallet: Boolean,
        withdrawal: Boolean,
        referral: Boolean,
        support: Boolean,
        system: Boolean
    ): Result<Unit> {
        db.userDao().updateNotificationPreferences(userId, tasks, wallet, withdrawal, referral, support, system)
        return Result.success(Unit)
    }

    suspend fun updateDeviceToken(userId: String, token: String?): Result<Unit> {
        db.userDao().updateDeviceToken(userId, token)
        return Result.success(Unit)
    }

    // --- Settings System ---
    fun getSystemSettings(): Flow<List<SystemSettingEntity>> = db.systemSettingDao().getAllSettings()
    suspend fun getSettingValue(key: String): String? = db.systemSettingDao().getSettingValue(key)

    // --- Real Database Analytics (E16) ---
    suspend fun getAdminAnalytics(timeFilter: String): AdminAnalyticsData {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()
        cal.timeInMillis = now

        val startTimestamp: Long = when (timeFilter) {
            "Today" -> {
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis
            }
            "Yesterday" -> {
                cal.add(Calendar.DAY_OF_YEAR, -1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis
            }
            "Last 7 days" -> now - 7L * 24 * 60 * 60 * 1000
            "Last 30 days" -> now - 30L * 24 * 60 * 60 * 1000
            "This month" -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis
            }
            "Previous month" -> {
                cal.add(Calendar.MONTH, -1)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis
            }
            else -> 0L // All time
        }

        val endTimestamp: Long = when (timeFilter) {
            "Yesterday" -> {
                val endCal = Calendar.getInstance()
                endCal.timeInMillis = now
                endCal.add(Calendar.DAY_OF_YEAR, -1)
                endCal.set(Calendar.HOUR_OF_DAY, 23)
                endCal.set(Calendar.MINUTE, 59)
                endCal.set(Calendar.SECOND, 59)
                endCal.timeInMillis
            }
            "Previous month" -> {
                val endCal = Calendar.getInstance()
                endCal.timeInMillis = now
                endCal.set(Calendar.DAY_OF_MONTH, 1)
                endCal.set(Calendar.HOUR_OF_DAY, 0)
                endCal.set(Calendar.MINUTE, 0)
                endCal.set(Calendar.SECOND, 0)
                endCal.timeInMillis - 1
            }
            else -> 0L
        }

        fun inRange(time: Long): Boolean = time >= startTimestamp && (endTimestamp == 0L || time <= endTimestamp)

        val users = db.userDao().getAllUsersSnapshot()
        val tasks = db.taskDao().getAllTasksSnapshot()
        val submissions = db.submissionDao().getAllSubmissionsSnapshot().filter { !it.isSandbox }
        val withdrawals = db.withdrawalDao().getAllWithdrawalsSnapshot().filter { !it.isSandbox }
        val transactions = db.transactionDao().getAllTransactionsSnapshot().filter { !it.isSandbox }
        val referrals = db.referralDao().getAllReferralsSnapshot()
        val tickets = db.supportTicketDao().getAllTicketsSnapshot()

        val filteredUsers = users.filter { inRange(it.createdAt) }
        val activeUsers = users.count { it.status == "ACTIVE" }
        val newUsers = filteredUsers.size

        val filteredTasks = tasks.filter { inRange(it.createdAt) }
        val activeTasks = tasks.count { it.taskStatus == "Active" }
        val completedTasks = tasks.count { it.completedSlots >= it.totalSlots }

        val filteredSubmissions = submissions.filter { inRange(it.submittedAt ?: it.startedAt) }
        val pendingSubmissions = filteredSubmissions.count { it.status == "Under Review" || it.status == "More Information Required" }
        val approvedSubmissions = filteredSubmissions.count { it.status == "Approved" }
        val rejectedSubmissions = filteredSubmissions.count { it.status == "Rejected" }

        val filteredWithdrawals = withdrawals.filter { inRange(it.requestedAt) }
        val pendingWithdrawals = filteredWithdrawals.count { it.status == "Pending" }
        val processingWithdrawals = filteredWithdrawals.count { it.status == "Processing" }
        val paidWithdrawals = filteredWithdrawals.count { it.status == "Paid" }

        val filteredReferrals = referrals.filter { inRange(it.createdAt) }
        val totalReferrals = filteredReferrals.size
        val rewardedReferrals = filteredReferrals.count { it.status == "Rewarded" || it.rewardStatus == "Paid" }

        val filteredTickets = tickets.filter { inRange(it.createdAt) }
        val totalTickets = filteredTickets.size
        val openTickets = filteredTickets.count { it.status == "OPEN" || it.status == "IN PROGRESS" || it.status == "WAITING FOR USER" }
        val resolvedTickets = filteredTickets.count { it.status == "RESOLVED" || it.status == "CLOSED" }

        // Financials (STRICTLY SEPARATED)
        val filteredTransactions = transactions.filter { inRange(it.createdAt) }
        val approvedTaskRewardsSum = filteredTransactions.filter { it.type == "Task reward" && it.status == "Completed" }.sumOf { it.amount }
        val referralRewardsSum = filteredTransactions.filter { it.type == "Referral reward" && it.status == "Completed" }.sumOf { it.amount }
        val withdrawalRequestsSum = filteredWithdrawals.sumOf { it.amount }
        val successfulPayoutsSum = filteredWithdrawals.filter { it.status == "Paid" }.sumOf { it.amount }
        val pendingPayoutsSum = filteredWithdrawals.filter { it.status == "Pending" || it.status == "Processing" }.sumOf { it.amount }
        val rejectedWithdrawalsSum = filteredWithdrawals.filter { it.status == "Rejected" }.sumOf { it.amount }
        val withdrawalFeesSum = filteredWithdrawals.filter { it.status == "Paid" }.sumOf { it.fee }
        val platformNetRevenue = withdrawalFeesSum

        val taskCategoryCounts = filteredTasks.groupBy { it.category }.mapValues { it.value.size }

        val inactiveUsers = users.count { it.status != "ACTIVE" }
        val roleBreakdown = users.groupBy { it.role.lowercase() }.mapValues { it.value.size }

        // Deposits and Credits
        val depositTxns = filteredTransactions.filter { (it.type.contains("deposit", true) || it.type.contains("adjustment", true)) && it.amount > 0 }
        val totalDepositsCount = depositTxns.size
        val totalDepositsSum = depositTxns.sumOf { it.amount }

        // Withdrawals
        val totalWithdrawalsCount = filteredWithdrawals.count { it.status == "Paid" }
        val totalWithdrawalsSum = successfulPayoutsSum

        // Approved Rewards (Prevent double counting between submissions, referrals, and transaction ledger)
        val rewardTxns = filteredTransactions.filter { (it.type.contains("reward", true) || it.type.contains("bonus", true)) && it.status == "Completed" }
        val totalApprovedRewardsCount = if (rewardTxns.isNotEmpty()) {
            rewardTxns.size
        } else {
            approvedSubmissions + rewardedReferrals
        }
        val totalApprovedRewardsSum = approvedTaskRewardsSum + referralRewardsSum

        // Pending Transactions (Prevent duplicate counting between pending withdrawals and their corresponding ledger entries)
        val pendingWithdrawalIds = filteredWithdrawals.filter { it.status == "Pending" || it.status == "Processing" }.map { it.id }.toSet()
        val unlinkedPendingTxns = filteredTransactions.filter { (it.status.equals("Pending", true) || it.status.equals("Processing", true)) && !pendingWithdrawalIds.contains(it.referenceId) }
        val totalPendingTransactionsCount = pendingSubmissions + pendingWithdrawalIds.size + unlinkedPendingTxns.size
        val totalPendingTransactionsSum = pendingPayoutsSum + filteredSubmissions.filter { it.status == "Under Review" || it.status == "More Information Required" }.sumOf { it.rewardAmount }

        // Rejected Transactions (Prevent duplicate counting between rejected withdrawals and failed transaction logs)
        val rejectedWithdrawalIds = filteredWithdrawals.filter { it.status == "Rejected" }.map { it.id }.toSet()
        val unlinkedRejectedTxns = filteredTransactions.filter { (it.status.equals("Failed", true) || it.status.equals("Rejected", true)) && !rejectedWithdrawalIds.contains(it.referenceId) }
        val totalRejectedTransactionsCount = rejectedSubmissions + rejectedWithdrawalIds.size + unlinkedRejectedTxns.size
        val totalRejectedTransactionsSum = rejectedWithdrawalsSum

        // Daily Financial Activity (last 7 days)
        val dayFormat = SimpleDateFormat("MMM dd", Locale.getDefault())
        val dailyFinancialActivity = (6 downTo 0).map { dayOffset ->
            val dayCal = Calendar.getInstance().apply {
                timeInMillis = now
                add(Calendar.DAY_OF_YEAR, -dayOffset)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val dayStart = dayCal.timeInMillis
            val dayEnd = dayStart + 24L * 60 * 60 * 1000 - 1
            val dayTxns = transactions.filter { it.createdAt in dayStart..dayEnd }
            val dayInflow = dayTxns.filter { it.amount > 0 && (it.status.equals("Completed", true) || it.status.equals("Approved", true)) }.sumOf { it.amount }
            val dayOutflow = dayTxns.filter { it.amount < 0 && (it.status.equals("Completed", true) || it.status.equals("Approved", true)) }.sumOf { Math.abs(it.amount) } +
                withdrawals.filter { it.status == "Paid" && it.processedAt != null && it.processedAt in dayStart..dayEnd }.sumOf { it.amount }
            FinancialPeriodActivity(
                periodLabel = dayFormat.format(Date(dayStart)),
                timestamp = dayStart,
                inflowCredits = dayInflow,
                outflowDebits = dayOutflow,
                netVolume = dayInflow - dayOutflow
            )
        }

        // Weekly Financial Activity (last 4 weeks)
        val weeklyFinancialActivity = (3 downTo 0).map { weekOffset ->
            val weekStart = now - (weekOffset + 1) * 7L * 24 * 60 * 60 * 1000
            val weekEnd = now - weekOffset * 7L * 24 * 60 * 60 * 1000
            val weekTxns = transactions.filter { it.createdAt in weekStart until weekEnd }
            val weekInflow = weekTxns.filter { it.amount > 0 && (it.status.equals("Completed", true) || it.status.equals("Approved", true)) }.sumOf { it.amount }
            val weekOutflow = weekTxns.filter { it.amount < 0 && (it.status.equals("Completed", true) || it.status.equals("Approved", true)) }.sumOf { Math.abs(it.amount) }
            FinancialPeriodActivity(
                periodLabel = "Wk ${4 - weekOffset}",
                timestamp = weekStart,
                inflowCredits = weekInflow,
                outflowDebits = weekOutflow,
                netVolume = weekInflow - weekOutflow
            )
        }

        // Monthly Financial Activity (last 6 months)
        val monthFormat = SimpleDateFormat("MMM", Locale.getDefault())
        val monthlyFinancialActivity = (5 downTo 0).map { monthOffset ->
            val mCal = Calendar.getInstance().apply {
                timeInMillis = now
                add(Calendar.MONTH, -monthOffset)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val mStart = mCal.timeInMillis
            mCal.add(Calendar.MONTH, 1)
            val mEnd = mCal.timeInMillis - 1
            val mTxns = transactions.filter { it.createdAt in mStart..mEnd }
            val mInflow = mTxns.filter { it.amount > 0 && (it.status.equals("Completed", true) || it.status.equals("Approved", true)) }.sumOf { it.amount }
            val mOutflow = mTxns.filter { it.amount < 0 && (it.status.equals("Completed", true) || it.status.equals("Approved", true)) }.sumOf { Math.abs(it.amount) }
            FinancialPeriodActivity(
                periodLabel = monthFormat.format(Date(mStart)),
                timestamp = mStart,
                inflowCredits = mInflow,
                outflowDebits = mOutflow,
                netVolume = mInflow - mOutflow
            )
        }

        // User Growth Trend (last 7 days)
        val userGrowthTrend = (6 downTo 0).map { dayOffset ->
            val dCal = Calendar.getInstance().apply {
                timeInMillis = now
                add(Calendar.DAY_OF_YEAR, -dayOffset)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val dStart = dCal.timeInMillis
            val dEnd = dStart + 24L * 60 * 60 * 1000 - 1
            val count = users.count { it.createdAt in dStart..dEnd }
            UserGrowthPoint(
                periodLabel = dayFormat.format(Date(dStart)),
                count = count
            )
        }

        // Admin Monitoring Audit Counts
        val auditLogs = db.auditLogDao().getAllAuditLogsSnapshot()
        val adminAuditLogsCount = auditLogs.filter { inRange(it.timestamp) }.size
        val exportActivityCount = auditLogs.filter { inRange(it.timestamp) && it.action == "DATA_EXPORT" }.size

        return AdminAnalyticsData(
            filterName = timeFilter,
            totalUsers = users.size,
            activeUsers = activeUsers,
            inactiveUsers = inactiveUsers,
            newUsers = newUsers,
            totalDepositsCount = totalDepositsCount,
            totalDepositsSum = totalDepositsSum,
            totalWithdrawalsCount = totalWithdrawalsCount,
            totalWithdrawalsSum = totalWithdrawalsSum,
            totalApprovedRewardsCount = totalApprovedRewardsCount,
            totalApprovedRewardsSum = totalApprovedRewardsSum,
            totalPendingTransactionsCount = totalPendingTransactionsCount,
            totalPendingTransactionsSum = totalPendingTransactionsSum,
            totalRejectedTransactionsCount = totalRejectedTransactionsCount,
            totalRejectedTransactionsSum = totalRejectedTransactionsSum,
            totalTasks = tasks.size,
            activeTasks = activeTasks,
            completedTasks = completedTasks,
            pendingSubmissions = pendingSubmissions,
            approvedSubmissions = approvedSubmissions,
            rejectedSubmissions = rejectedSubmissions,
            pendingWithdrawals = pendingWithdrawals,
            processingWithdrawals = processingWithdrawals,
            paidWithdrawals = paidWithdrawals,
            totalReferrals = totalReferrals,
            rewardedReferrals = rewardedReferrals,
            totalTickets = totalTickets,
            openTickets = openTickets,
            resolvedTickets = resolvedTickets,
            approvedTaskRewardsSum = approvedTaskRewardsSum,
            referralRewardsSum = referralRewardsSum,
            withdrawalRequestsSum = withdrawalRequestsSum,
            successfulPayoutsSum = successfulPayoutsSum,
            pendingPayoutsSum = pendingPayoutsSum,
            rejectedWithdrawalsSum = rejectedWithdrawalsSum,
            withdrawalFeesSum = withdrawalFeesSum,
            platformNetRevenue = platformNetRevenue,
            taskCategoryCounts = taskCategoryCounts,
            dailyFinancialActivity = dailyFinancialActivity,
            weeklyFinancialActivity = weeklyFinancialActivity,
            monthlyFinancialActivity = monthlyFinancialActivity,
            userGrowthTrend = userGrowthTrend,
            adminAuditLogsCount = adminAuditLogsCount,
            exportActivityCount = exportActivityCount,
            roleBreakdown = roleBreakdown
        )
    }

    // --- User Status Management & Profile Controls (E14) ---
    suspend fun setUserStatus(
        adminUser: UserEntity,
        targetUserId: String,
        newStatus: String,
        reason: String?
    ): Result<Unit> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Admin credentials required."))
        }
        val targetUser = db.userDao().getUserById(targetUserId)
            ?: return Result.failure(IllegalArgumentException("User $targetUserId not found."))

        if (targetUser.role == "superadmin" && adminUser.role != "superadmin") {
            return Result.failure(SecurityException("Only a superadmin can modify a superadmin account."))
        }
        if (targetUser.id == adminUser.id && newStatus != "ACTIVE") {
            return Result.failure(IllegalStateException("Administrators cannot suspend or deactivate their own active account."))
        }

        val actionName = when (newStatus) {
            "ACTIVE" -> if (targetUser.status == "SUSPENDED") "USER_ACCOUNT_RESTORED" else "USER_ACCOUNT_ACTIVATED"
            "SUSPENDED" -> "USER_ACCOUNT_SUSPENDED"
            "INACTIVE" -> "USER_ACCOUNT_DEACTIVATED"
            "BANNED" -> "USER_ACCOUNT_BANNED"
            else -> "USER_STATUS_$newStatus"
        }

        db.userDao().updateUserStatus(targetUserId, newStatus, reason)
        db.auditLogDao().insertAuditLog(
            AuditLogEntity(
                id = SecurityUtils.generateId("AUD"),
                adminUserId = adminUser.id,
                adminName = adminUser.fullName,
                action = actionName,
                targetEntity = "USER",
                targetId = targetUserId,
                userId = targetUserId,
                previousStatus = targetUser.status,
                newStatus = newStatus,
                reason = reason,
                details = "User ${targetUser.fullName} ($targetUserId) status changed from ${targetUser.status} to $newStatus. Reason: ${reason ?: "Administrative action"}",
                timestamp = System.currentTimeMillis()
            )
        )
        return Result.success(Unit)
    }

    suspend fun adminUpdateUserProfile(
        adminUser: UserEntity,
        targetUserId: String,
        newFullName: String,
        newPhone: String,
        newRole: String,
        newKycVerified: Boolean,
        reason: String?
    ): Result<UserEntity> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Admin credentials required."))
        }
        if (newFullName.isBlank()) {
            return Result.failure(IllegalArgumentException("User full name cannot be blank."))
        }
        val targetUser = db.userDao().getUserById(targetUserId)
            ?: return Result.failure(IllegalArgumentException("User $targetUserId not found."))

        // Only superadmin can modify admin or superadmin roles
        if (newRole != targetUser.role && adminUser.role != "superadmin") {
            return Result.failure(SecurityException("Only a superadmin can modify administrative roles."))
        }
        if (targetUser.role == "superadmin" && adminUser.role != "superadmin") {
            return Result.failure(SecurityException("Only a superadmin can modify a superadmin profile."))
        }
        if (targetUser.id == adminUser.id && targetUser.role == "superadmin" && newRole != "superadmin") {
            return Result.failure(IllegalStateException("Root superadmin cannot demote their own account."))
        }

        val cleanName = newFullName.trim()
        val cleanPhone = newPhone.trim()
        db.userDao().updateProfileByAdmin(targetUserId, cleanName, cleanPhone, newRole, newKycVerified)
        if (cleanName != targetUser.fullName) {
            updateUserAssociatedRecords(targetUserId, cleanName)
        }
        val updatedUser = targetUser.copy(
            fullName = cleanName,
            phone = cleanPhone,
            role = newRole,
            kycVerified = newKycVerified
        )

        db.auditLogDao().insertAuditLog(
            AuditLogEntity(
                id = SecurityUtils.generateId("AUD"),
                adminUserId = adminUser.id,
                adminName = adminUser.fullName,
                action = "USER_PROFILE_UPDATED",
                targetEntity = "USER",
                targetId = targetUserId,
                userId = targetUserId,
                previousStatus = targetUser.status,
                newStatus = targetUser.status,
                reason = reason,
                details = "Updated user $targetUserId (${targetUser.fullName} -> ${updatedUser.fullName}, Phone: ${updatedUser.phone}, Role: ${targetUser.role} -> $newRole, KYC: ${targetUser.kycVerified} -> $newKycVerified). Reason: ${reason ?: "Admin update"}",
                timestamp = System.currentTimeMillis()
            )
        )
        return Result.success(updatedUser)
    }

    suspend fun getAdminUserDetails(targetUserId: String): Result<AdminUserDetails> {
        val user = db.userDao().getUserById(targetUserId)
            ?: return Result.failure(IllegalArgumentException("User not found: $targetUserId"))
        val wallet = db.walletDao().getWalletByUserId(targetUserId)
        val submissions = db.submissionDao().getSubmissionsByUserSnapshot(targetUserId)
        val transactions = db.transactionDao().getTransactionsByUserSnapshot(targetUserId)
        val auditLogs = db.auditLogDao().getAuditLogsByUserSnapshot(targetUserId)

        val approvedRewards = transactions.filter { it.type.contains("reward", true) && it.status == "Completed" }
        val approvedSum = approvedRewards.sumOf { it.amount }
        val approvedCount = approvedRewards.size

        return Result.success(
            AdminUserDetails(
                user = user,
                wallet = wallet,
                submissions = submissions,
                transactions = transactions,
                auditLogs = auditLogs,
                approvedTaskRewardsSum = approvedSum,
                approvedTaskRewardsCount = approvedCount
            )
        )
    }


    suspend fun handleWebhookTransferSuccess(
        withdrawalId: String,
        providerReference: String,
        eventId: String
    ): Result<Unit> {
        val wth = db.withdrawalDao().getWithdrawalById(withdrawalId)
            ?: return Result.failure(IllegalArgumentException("Withdrawal $withdrawalId not found."))

        if (wth.status == "Paid") {
            return Result.success(Unit) // Idempotent
        }

        val now = System.currentTimeMillis()
        db.withTransaction {
            val updated = wth.copy(
                status = "Paid",
                paymentReference = providerReference,
                processedBy = "PAYMENT_WEBHOOK",
                processedAt = now
            )
            db.withdrawalDao().updateWithdrawal(updated)
            db.transactionDao().updateTransactionStatusByReferenceId(wth.id, "Completed")
            db.walletDao().incrementTotalWithdrawn(wth.userId, wth.amount, now)

            db.auditLogDao().insertAuditLog(
                AuditLogEntity(
                    id = SecurityUtils.generateId("AUD"),
                    adminUserId = "WEBHOOK",
                    adminName = "Payment Provider Webhook",
                    action = "PAYOUT_CONFIRMED_BY_PROVIDER",
                    targetEntity = "WITHDRAWAL",
                    targetId = wth.id,
                    details = "Provider confirmed transfer for ₦${wth.amount}. Ref: $providerReference. WebhookEvent: $eventId",
                    timestamp = now
                )
            )

            db.notificationDao().insertNotification(
                NotificationEntity(
                    id = SecurityUtils.generateId("NOTIF"),
                    userId = wth.userId,
                    title = "🎉 Payout Confirmed by Bank",
                    message = "Your transfer of ₦${wth.amount} to ${wth.bankName} (${wth.accountNumber}) has been confirmed. Ref: $providerReference.",
                    type = "FINANCIAL",
                    createdAt = now
                )
            )
        }
        return Result.success(Unit)
    }

    suspend fun handleWebhookTransferFailure(
        withdrawalId: String,
        providerReference: String,
        reason: String,
        eventId: String
    ): Result<Unit> {
        val wth = db.withdrawalDao().getWithdrawalById(withdrawalId)
            ?: return Result.failure(IllegalArgumentException("Withdrawal $withdrawalId not found."))

        if (wth.status == "Rejected" || wth.status == "Failed") {
            return Result.success(Unit) // Idempotent
        }

        val now = System.currentTimeMillis()
        db.withTransaction {
            val updated = wth.copy(
                status = "Failed",
                paymentReference = providerReference,
                rejectionReason = reason,
                processedBy = "PAYMENT_WEBHOOK",
                processedAt = now
            )
            db.withdrawalDao().updateWithdrawal(updated)
            db.transactionDao().updateTransactionStatusByReferenceId(wth.id, "Rejected")

            // Atomic balance refund to user's available balance
            db.walletDao().creditAvailableBalance(wth.userId, wth.amount, now)

            // Distinct refund ledger entry
            db.transactionDao().insertTransaction(
                TransactionEntity(
                    id = SecurityUtils.generateId("TXN"),
                    userId = wth.userId,
                    type = "Refund",
                    amount = wth.amount,
                    description = "Provider Payout Reversal Refund: $reason",
                    referenceId = "REFUND-WH-" + wth.id,
                    status = "Completed",
                    createdAt = now
                )
            )

            db.auditLogDao().insertAuditLog(
                AuditLogEntity(
                    id = SecurityUtils.generateId("AUD"),
                    adminUserId = "WEBHOOK",
                    adminName = "Payment Provider Webhook",
                    action = "PAYOUT_FAILED_AUTO_REFUNDED",
                    targetEntity = "WITHDRAWAL",
                    targetId = wth.id,
                    details = "Provider reported failure for payout ${wth.id} (₦${wth.amount}). Funds auto-refunded to user. Reason: $reason. EventId: $eventId",
                    timestamp = now
                )
            )

            db.notificationDao().insertNotification(
                NotificationEntity(
                    id = SecurityUtils.generateId("NOTIF"),
                    userId = wth.userId,
                    title = "⚠️ Payout Failed: ₦${wth.amount} Refunded",
                    message = "Your transfer to ${wth.bankName} could not be completed by the banking network ($reason). ₦${wth.amount} has been safely refunded to your available balance.",
                    type = "FINANCIAL",
                    createdAt = now
                )
            )
        }
        return Result.success(Unit)
    }

    suspend fun hasWebhookEventBeenProcessed(eventId: String): Boolean =
        db.auditLogDao().hasWebhookEventBeenProcessed(eventId)

    suspend fun recordWebhookEventProcessed(
        eventId: String,
        eventType: String,
        withdrawalId: String,
        providerReference: String
    ) {
        db.auditLogDao().insertAuditLog(
            AuditLogEntity(
                id = SecurityUtils.generateId("AUD"),
                transactionReference = providerReference,
                adminUserId = "WEBHOOK",
                adminName = "Payment Provider Webhook",
                action = "WEBHOOK_${eventType.uppercase()}",
                targetEntity = "PAYMENT_WEBHOOK",
                targetId = eventId,
                details = "Processed webhook event $eventId ($eventType) for withdrawal $withdrawalId",
                timestamp = System.currentTimeMillis()
            )
        )
    }

    suspend fun recordAdminExportAudit(
        adminUser: UserEntity,
        exportType: String,
        recordCount: Int,
        filterDescription: String
    ): Result<AuditLogEntity> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Only administrators can export system data."))
        }
        val now = System.currentTimeMillis()
        val auditId = SecurityUtils.generateId("AUD-EXP")
        val audit = AuditLogEntity(
            id = auditId,
            transactionReference = "EXP-${exportType.replace(" ", "_").uppercase()}-${System.currentTimeMillis() % 100000}",
            userId = null,
            action = "DATA_EXPORT",
            previousStatus = "Ready",
            newStatus = "Exported",
            amount = null,
            adminUserId = adminUser.id,
            adminName = adminUser.fullName,
            targetEntity = "REPORT_EXPORT",
            targetId = exportType,
            details = "Admin ${adminUser.fullName} exported $recordCount $exportType records. $filterDescription",
            reason = "Administrative data export: $exportType",
            timestamp = now
        )
        db.auditLogDao().insertAuditLog(audit)
        return Result.success(audit)
    }

    // --- Advertiser Management, Campaign Isolation & 10-Category Business Accounting ---
    fun getAllAdvertisers(): Flow<List<AdvertiserEntity>> = db.advertiserDao().getAllAdvertisers()
    fun getAllCampaigns(): Flow<List<CampaignEntity>> = db.campaignDao().getAllCampaigns()
    fun getAllBusinessLedgerEntries(): Flow<List<BusinessLedgerEntity>> = db.businessLedgerDao().getAllEntries()

    private fun roundCurrency(value: Double): Double = (value * 100.0).roundToLong() / 100.0

    suspend fun createAdvertiser(
        adminUser: UserEntity,
        businessName: String,
        contactName: String,
        contactEmail: String,
        contactPhone: String,
        registrationNumber: String = "",
        category: String = "Commerce",
        notes: String = "",
        autoApprove: Boolean = false
    ): Result<AdvertiserEntity> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Admin credentials required."))
        }
        val cleanBiz = businessName.trim()
        val cleanContact = contactName.trim()
        val cleanEmail = contactEmail.trim()
        val cleanPhone = contactPhone.trim()
        if (cleanBiz.length < 2) {
            return Result.failure(IllegalArgumentException("Advertiser business name is required."))
        }
        if (cleanContact.length < 2) {
            return Result.failure(IllegalArgumentException("Contact person name is required."))
        }
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("A valid business contact email is required."))
        }
        if (normalizePhoneDigits(cleanPhone).length < 10) {
            return Result.failure(IllegalArgumentException("A valid 10 or 11-digit contact phone number is required."))
        }
        if (db.advertiserDao().getAdvertiserByEmail(cleanEmail) != null) {
            return Result.failure(IllegalArgumentException("An advertiser with email '$cleanEmail' is already registered."))
        }

        val now = System.currentTimeMillis()
        val status = if (autoApprove) AdvertiserEntity.STATUS_APPROVED else AdvertiserEntity.STATUS_PENDING
        val advertiser = AdvertiserEntity(
            id = SecurityUtils.generateId("ADV"),
            businessName = cleanBiz,
            contactName = cleanContact,
            contactEmail = cleanEmail,
            contactPhone = cleanPhone,
            registrationNumber = registrationNumber.trim(),
            category = category.trim().ifBlank { "Commerce" },
            verificationStatus = status,
            verifiedByAdminId = if (autoApprove) adminUser.id else null,
            verifiedAt = if (autoApprove) now else null,
            notes = notes.trim(),
            createdAt = now,
            updatedAt = now
        )
        db.withTransaction {
            db.advertiserDao().insertAdvertiser(advertiser)
            db.auditLogDao().insertAuditLog(
                AuditLogEntity(
                    id = SecurityUtils.generateId("AUD"),
                    adminUserId = adminUser.id,
                    adminName = adminUser.fullName,
                    action = "ADVERTISER_REGISTERED",
                    targetEntity = "ADVERTISER",
                    targetId = advertiser.id,
                    newStatus = status,
                    details = "Onboarded advertiser $cleanBiz ($cleanEmail), CAC: ${advertiser.registrationNumber.ifBlank { "Pending" }}",
                    timestamp = now
                )
            )
        }
        return Result.success(advertiser)
    }

    suspend fun verifyAdvertiserStatus(
        adminUser: UserEntity,
        advertiserId: String,
        newStatus: String,
        notes: String = ""
    ): Result<AdvertiserEntity> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Admin credentials required."))
        }
        val normalized = newStatus.trim().uppercase()
        if (normalized !in listOf(
                AdvertiserEntity.STATUS_PENDING,
                AdvertiserEntity.STATUS_APPROVED,
                AdvertiserEntity.STATUS_SUSPENDED
            )
        ) {
            return Result.failure(IllegalArgumentException("Invalid advertiser verification status: $newStatus"))
        }
        val existing = db.advertiserDao().getAdvertiserById(advertiserId)
            ?: return Result.failure(IllegalArgumentException("Advertiser not found: $advertiserId"))
        val now = System.currentTimeMillis()
        val updated = existing.copy(
            verificationStatus = normalized,
            verifiedByAdminId = if (normalized == AdvertiserEntity.STATUS_APPROVED) adminUser.id else existing.verifiedByAdminId,
            verifiedAt = if (normalized == AdvertiserEntity.STATUS_APPROVED) now else existing.verifiedAt,
            notes = notes.trim().ifBlank { existing.notes },
            updatedAt = now
        )
        db.withTransaction {
            db.advertiserDao().updateAdvertiser(updated)
            db.auditLogDao().insertAuditLog(
                AuditLogEntity(
                    id = SecurityUtils.generateId("AUD"),
                    adminUserId = adminUser.id,
                    adminName = adminUser.fullName,
                    action = "ADVERTISER_STATUS_UPDATED",
                    targetEntity = "ADVERTISER",
                    targetId = advertiserId,
                    previousStatus = existing.verificationStatus,
                    newStatus = normalized,
                    details = "Advertiser ${existing.businessName} verification updated to $normalized. Notes: ${notes.trim()}",
                    timestamp = now
                )
            )
        }
        return Result.success(updated)
    }

    suspend fun recordAdvertiserEscrowDeposit(
        adminUser: UserEntity,
        advertiserId: String,
        amount: Double,
        paymentReference: String,
        notes: String = ""
    ): Result<AdvertiserEntity> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Admin credentials required."))
        }
        if (!amount.isFinite() || amount <= 0.0) {
            return Result.failure(IllegalArgumentException("Escrow deposit amount must be greater than ₦0.00."))
        }
        val cleanRef = paymentReference.trim()
        if (cleanRef.length < 4) {
            return Result.failure(IllegalArgumentException("A verified payment reference is required for advertiser escrow deposits."))
        }
        if (db.businessLedgerDao().getEntryByReferenceId(cleanRef) != null) {
            return Result.failure(IllegalStateException("Duplicate deposit reference blocked: $cleanRef already recorded."))
        }
        val advertiser = db.advertiserDao().getAdvertiserById(advertiserId)
            ?: return Result.failure(IllegalArgumentException("Advertiser not found: $advertiserId"))
        if (advertiser.verificationStatus == AdvertiserEntity.STATUS_SUSPENDED) {
            return Result.failure(IllegalStateException("Suspended advertisers cannot deposit campaign escrow funds."))
        }

        val now = System.currentTimeMillis()
        val rounded = roundCurrency(amount)
        db.withTransaction {
            db.advertiserDao().creditAdvertiserEscrow(advertiserId, rounded, now)
            db.businessLedgerDao().insertEntry(
                BusinessLedgerEntity(
                    id = SecurityUtils.generateId("BLG"),
                    category = BusinessLedgerEntity.CAT_ADVERTISER_FUNDS,
                    direction = BusinessLedgerEntity.DIR_INFLOW,
                    amount = rounded,
                    referenceId = cleanRef,
                    advertiserId = advertiserId,
                    description = "Verified advertiser escrow deposit from ${advertiser.businessName}. ${notes.trim()}".trim(),
                    recordedByAdminId = adminUser.id,
                    timestamp = now
                )
            )
            db.auditLogDao().insertAuditLog(
                AuditLogEntity(
                    id = SecurityUtils.generateId("AUD"),
                    transactionReference = cleanRef,
                    adminUserId = adminUser.id,
                    adminName = adminUser.fullName,
                    action = "ADVERTISER_ESCROW_DEPOSIT",
                    targetEntity = "ADVERTISER",
                    targetId = advertiserId,
                    amount = rounded,
                    details = "Credited ₦$rounded escrow for ${advertiser.businessName} (Ref: $cleanRef).",
                    timestamp = now
                )
            )
        }
        val refreshed = db.advertiserDao().getAdvertiserById(advertiserId) ?: advertiser
        return Result.success(refreshed)
    }

    suspend fun createCampaign(
        adminUser: UserEntity,
        advertiserId: String,
        title: String,
        campaignType: String,
        grossDepositAmount: Double,
        serviceFeeRate: Double = 0.15,
        targetSlots: Int,
        rewardPerSlot: Double,
        deadline: Long,
        taskCategory: String = "Sponsored",
        taskDescription: String = "",
        taskInstructions: String = "",
        createLinkedTask: Boolean = true
    ): Result<CampaignEntity> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Admin credentials required."))
        }
        val advertiser = db.advertiserDao().getAdvertiserById(advertiserId)
            ?: return Result.failure(IllegalArgumentException("Advertiser not found: $advertiserId"))
        if (advertiser.verificationStatus != AdvertiserEntity.STATUS_APPROVED) {
            return Result.failure(IllegalStateException("Advertiser '${advertiser.businessName}' must be APPROVED before launching campaigns."))
        }
        val cleanTitle = title.trim()
        if (cleanTitle.length < 3) {
            return Result.failure(IllegalArgumentException("Campaign title must be at least 3 characters."))
        }
        if (!grossDepositAmount.isFinite() || grossDepositAmount <= 0.0) {
            return Result.failure(IllegalArgumentException("Campaign gross funding must be greater than ₦0.00."))
        }
        if (!serviceFeeRate.isFinite() || serviceFeeRate < 0.0 || serviceFeeRate > 0.50) {
            return Result.failure(IllegalArgumentException("Platform service fee rate must be between 0% and 50%."))
        }
        if (targetSlots <= 0 || !rewardPerSlot.isFinite() || rewardPerSlot <= 0.0) {
            return Result.failure(IllegalArgumentException("Target slots and reward per slot must be positive."))
        }

        val now = System.currentTimeMillis()
        if (deadline <= now) {
            return Result.failure(IllegalArgumentException("Campaign deadline must be in the future."))
        }

        val gross = roundCurrency(grossDepositAmount)
        val serviceFee = roundCurrency(gross * serviceFeeRate)
        val rewardPool = roundCurrency(gross - serviceFee)
        val requiredRewardTotal = roundCurrency(targetSlots * rewardPerSlot)
        if (rewardPool + 0.01 < requiredRewardTotal) {
            return Result.failure(
                IllegalArgumentException(
                    "Insufficient Net Reward Pool: After ${(serviceFeeRate * 100).toInt()}% service fee (₦$serviceFee), reward pool is ₦$rewardPool, below ₦$requiredRewardTotal required for $targetSlots slots × ₦$rewardPerSlot."
                )
            )
        }
        if (advertiser.escrowBalance + 0.001 < gross) {
            return Result.failure(
                IllegalArgumentException(
                    "Insufficient Advertiser Escrow Balance (Available: ₦${advertiser.escrowBalance}, Required: ₦$gross). Record an escrow deposit first."
                )
            )
        }

        val campaignId = SecurityUtils.generateId("CMP")
        val payRef = SecurityUtils.generateId("ESC")
        val linkedTaskId = if (createLinkedTask) SecurityUtils.generateTaskId() else null

        val taskEntity = if (createLinkedTask && linkedTaskId != null) {
            val rawTask = TaskEntity(
                id = linkedTaskId,
                title = cleanTitle,
                description = taskDescription.trim().ifBlank { "Verified campaign sponsored by ${advertiser.businessName}." },
                category = taskCategory.trim().ifBlank { "Sponsored" },
                reward = roundCurrency(rewardPerSlot),
                totalSlots = targetSlots,
                completedSlots = 0,
                taskStatus = TaskEntity.STATUS_ACTIVE,
                deadline = deadline,
                requirements = taskInstructions.trim().ifBlank { "Complete the campaign requirements accurately and upload genuine proof." },
                instructions = taskInstructions.trim().ifBlank { "Follow all steps carefully before submitting your proof." },
                proofRequirements = "Verified completion proof matching campaign instructions.",
                createdByAdminId = adminUser.id,
                createdAt = now,
                updatedAt = now,
                expiresAt = deadline,
                sponsorName = advertiser.businessName,
                fundingSource = "Campaign $campaignId Verified Escrow",
                rewardBudgetTotal = rewardPool,
                rewardBudgetRemaining = rewardPool,
                advertiserId = advertiser.id,
                campaignId = campaignId
            )
            TaskModelValidator.validateTaskForPersistence(
                task = rawTask,
                adminUser = adminUser,
                isNewTask = true,
                now = now
            ).getOrElse { return Result.failure(it) }
        } else null

        val campaign = CampaignEntity(
            id = campaignId,
            advertiserId = advertiser.id,
            advertiserName = advertiser.businessName,
            title = cleanTitle,
            campaignType = campaignType.trim().uppercase().ifBlank { "GENERAL" },
            linkedTaskId = linkedTaskId,
            grossDepositAmount = gross,
            serviceFeeRate = serviceFeeRate,
            serviceFeeAmount = serviceFee,
            rewardPoolAllocated = rewardPool,
            rewardPoolRemaining = rewardPool,
            rewardPoolSpent = 0.0,
            targetSlots = targetSlots,
            completedSlots = 0,
            fundingVerified = true,
            paymentReference = payRef,
            status = CampaignEntity.STATUS_ACTIVE,
            startDate = now,
            endDate = deadline,
            approvedByAdminId = adminUser.id,
            moderationNotes = "Funded & activated from verified advertiser escrow",
            createdAt = now,
            updatedAt = now
        )

        db.withTransaction {
            val allocRows = db.advertiserDao().allocateEscrowToCampaign(advertiser.id, gross, now)
            if (allocRows == 0) {
                throw IllegalStateException("Concurrent escrow check failed: insufficient advertiser escrow balance.")
            }
            db.campaignDao().insertCampaign(campaign)
            if (taskEntity != null) {
                db.taskDao().insertNewTask(taskEntity)
            }
            db.businessLedgerDao().insertEntry(
                BusinessLedgerEntity(
                    id = SecurityUtils.generateId("BLG"),
                    category = BusinessLedgerEntity.CAT_ADVERTISER_FUNDS,
                    direction = BusinessLedgerEntity.DIR_ALLOCATION,
                    amount = gross,
                    referenceId = payRef,
                    campaignId = campaignId,
                    advertiserId = advertiser.id,
                    taskId = linkedTaskId,
                    description = "Allocated ₦$gross from ${advertiser.businessName} escrow to Campaign $campaignId (Pool: ₦$rewardPool, Fee: ₦$serviceFee)",
                    recordedByAdminId = adminUser.id,
                    timestamp = now
                )
            )
            if (serviceFee > 0.0) {
                db.businessLedgerDao().insertEntry(
                    BusinessLedgerEntity(
                        id = SecurityUtils.generateId("BLG"),
                        category = BusinessLedgerEntity.CAT_PLATFORM_SERVICE_REVENUE,
                        direction = BusinessLedgerEntity.DIR_INFLOW,
                        amount = serviceFee,
                        referenceId = "FEE-$campaignId",
                        campaignId = campaignId,
                        advertiserId = advertiser.id,
                        taskId = linkedTaskId,
                        description = "Platform ${(serviceFeeRate * 100).toInt()}% service fee from ${advertiser.businessName} for $cleanTitle",
                        recordedByAdminId = adminUser.id,
                        timestamp = now
                    )
                )
            }
            db.auditLogDao().insertAuditLog(
                AuditLogEntity(
                    id = SecurityUtils.generateId("AUD"),
                    transactionReference = payRef,
                    adminUserId = adminUser.id,
                    adminName = adminUser.fullName,
                    action = "CAMPAIGN_CREATED_AND_FUNDED",
                    targetEntity = "CAMPAIGN",
                    targetId = campaignId,
                    newStatus = CampaignEntity.STATUS_ACTIVE,
                    amount = gross,
                    details = "Created campaign '$cleanTitle' for ${advertiser.businessName}. Gross: ₦$gross, Fee: ₦$serviceFee, Reward Pool: ₦$rewardPool",
                    timestamp = now
                )
            )
        }
        return Result.success(campaign)
    }

    suspend fun setCampaignStatus(
        adminUser: UserEntity,
        campaignId: String,
        newStatus: String,
        notes: String = ""
    ): Result<CampaignEntity> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Admin credentials required."))
        }
        val campaign = db.campaignDao().getCampaignById(campaignId)
            ?: return Result.failure(IllegalArgumentException("Campaign not found: $campaignId"))
        val normalized = newStatus.trim().uppercase()
        if (normalized !in listOf(
                CampaignEntity.STATUS_ACTIVE,
                CampaignEntity.STATUS_PAUSED,
                CampaignEntity.STATUS_COMPLETED,
                CampaignEntity.STATUS_REJECTED,
                CampaignEntity.STATUS_TERMINATED
            )
        ) {
            return Result.failure(IllegalArgumentException("Unsupported campaign status: $newStatus"))
        }

        val now = System.currentTimeMillis()
        val isRefundStatus = (normalized == CampaignEntity.STATUS_TERMINATED || normalized == CampaignEntity.STATUS_REJECTED)
        val refundAmount = if (isRefundStatus) roundCurrency(campaign.rewardPoolRemaining) else 0.0

        val updatedCampaign = campaign.copy(
            status = normalized,
            rewardPoolRemaining = if (isRefundStatus) 0.0 else campaign.rewardPoolRemaining,
            moderationNotes = notes.trim().ifBlank { campaign.moderationNotes },
            updatedAt = now
        )

        db.withTransaction {
            db.campaignDao().updateCampaign(updatedCampaign)
            if (refundAmount > 0.0) {
                db.advertiserDao().refundUnspentCampaignToEscrow(campaign.advertiserId, refundAmount, now)
                db.businessLedgerDao().insertEntry(
                    BusinessLedgerEntity(
                        id = SecurityUtils.generateId("BLG"),
                        category = BusinessLedgerEntity.CAT_ADVERTISER_FUNDS,
                        direction = BusinessLedgerEntity.DIR_RELEASE,
                        amount = refundAmount,
                        referenceId = "REFUND-$campaignId-$now",
                        campaignId = campaignId,
                        advertiserId = campaign.advertiserId,
                        taskId = campaign.linkedTaskId,
                        description = "Refunded unspent pool ₦$refundAmount back to advertiser escrow after campaign $normalized",
                        recordedByAdminId = adminUser.id,
                        timestamp = now
                    )
                )
            }
            val linkedId = campaign.linkedTaskId
            if (!linkedId.isNullOrBlank()) {
                val mappedTaskStatus = when (normalized) {
                    CampaignEntity.STATUS_ACTIVE -> TaskEntity.STATUS_ACTIVE
                    CampaignEntity.STATUS_PAUSED -> TaskEntity.STATUS_PAUSED
                    CampaignEntity.STATUS_COMPLETED -> TaskEntity.STATUS_COMPLETED
                    else -> TaskEntity.STATUS_ARCHIVED
                }
                db.taskDao().setTaskStatus(linkedId, mappedTaskStatus, now)
            }
            db.auditLogDao().insertAuditLog(
                AuditLogEntity(
                    id = SecurityUtils.generateId("AUD"),
                    adminUserId = adminUser.id,
                    adminName = adminUser.fullName,
                    action = "CAMPAIGN_STATUS_CHANGED",
                    targetEntity = "CAMPAIGN",
                    targetId = campaignId,
                    previousStatus = campaign.status,
                    newStatus = normalized,
                    amount = if (refundAmount > 0.0) refundAmount else null,
                    details = "Campaign '${campaign.title}' changed from ${campaign.status} to $normalized. Refunded to escrow: ₦$refundAmount. Notes: ${notes.trim()}",
                    timestamp = now
                )
            )
        }
        return Result.success(updatedCampaign)
    }

    suspend fun recordBusinessLedgerEntry(
        adminUser: UserEntity,
        category: String,
        direction: String,
        amount: Double,
        referenceId: String,
        description: String,
        campaignId: String? = null,
        advertiserId: String? = null
    ): Result<BusinessLedgerEntity> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Admin credentials required."))
        }
        if (!amount.isFinite() || amount <= 0.0) {
            return Result.failure(IllegalArgumentException("Amount must be greater than ₦0.00."))
        }
        val cleanCategory = category.trim().uppercase()
        val allowedCategories = setOf(
            BusinessLedgerEntity.CAT_ADMIN_CAPITAL,
            BusinessLedgerEntity.CAT_OPERATING_EXPENSES,
            BusinessLedgerEntity.CAT_EMERGENCY_RESERVE,
            BusinessLedgerEntity.CAT_PLATFORM_SERVICE_REVENUE
        )
        if (cleanCategory !in allowedCategories) {
            return Result.failure(IllegalArgumentException("Manual entries are restricted to Capital, Operating Expense, Reserve, or Direct Service Revenue."))
        }
        val cleanDirection = direction.trim().uppercase()
        if (cleanDirection !in setOf(
                BusinessLedgerEntity.DIR_INFLOW,
                BusinessLedgerEntity.DIR_OUTFLOW,
                BusinessLedgerEntity.DIR_ALLOCATION,
                BusinessLedgerEntity.DIR_RELEASE
            )
        ) {
            return Result.failure(IllegalArgumentException("Invalid accounting direction: $direction"))
        }
        if (description.isBlank()) {
            return Result.failure(IllegalArgumentException("A clear accounting description is mandatory."))
        }
        val cleanRef = referenceId.trim().ifBlank { SecurityUtils.generateId("BREF") }
        if (db.businessLedgerDao().getEntryByReferenceId(cleanRef) != null) {
            return Result.failure(IllegalStateException("Duplicate ledger reference blocked: $cleanRef"))
        }

        val now = System.currentTimeMillis()
        val entry = BusinessLedgerEntity(
            id = SecurityUtils.generateId("BLG"),
            category = cleanCategory,
            direction = cleanDirection,
            amount = roundCurrency(amount),
            referenceId = cleanRef,
            campaignId = campaignId?.trim()?.takeIf { it.isNotBlank() },
            advertiserId = advertiserId?.trim()?.takeIf { it.isNotBlank() },
            description = description.trim(),
            recordedByAdminId = adminUser.id,
            timestamp = now
        )
        db.withTransaction {
            db.businessLedgerDao().insertEntry(entry)
            db.auditLogDao().insertAuditLog(
                AuditLogEntity(
                    id = SecurityUtils.generateId("AUD"),
                    transactionReference = cleanRef,
                    adminUserId = adminUser.id,
                    adminName = adminUser.fullName,
                    action = "BUSINESS_LEDGER_$cleanCategory",
                    targetEntity = "BUSINESS_LEDGER",
                    targetId = entry.id,
                    newStatus = cleanDirection,
                    amount = entry.amount,
                    details = "$cleanCategory [$cleanDirection] ₦${entry.amount}: ${entry.description}",
                    timestamp = now
                )
            )
        }
        return Result.success(entry)
    }

    suspend fun computeBusinessAccountingSummary(): BusinessAccountingSummary {
        val advertisers = db.advertiserDao().getAllAdvertisersSnapshot()
        val campaigns = db.campaignDao().getAllCampaignsSnapshot()
        val ledgerEntries = db.businessLedgerDao().getAllEntriesSnapshot()
        val submissions = db.submissionDao().getAllSubmissionsSnapshot().filter { !it.isSandbox }
        val wallets = db.walletDao().getAllWalletsSnapshot()
        val withdrawals = db.withdrawalDao().getAllWithdrawalsSnapshot().filter { !it.isSandbox }
        val transactions = db.transactionDao().getAllTransactionsSnapshot().filter { !it.isSandbox }

        // 1. Admin Capital (Capital Injections minus Withdrawals of Capital — NEVER Profit)
        val adminCapital = ledgerEntries
            .filter { it.category == BusinessLedgerEntity.CAT_ADMIN_CAPITAL }
            .sumOf {
                if (it.direction == BusinessLedgerEntity.DIR_OUTFLOW || it.direction == BusinessLedgerEntity.DIR_RELEASE) -it.amount else it.amount
            }

        // 2. Advertiser Funds (Available Escrow + Unspent Funded Active/Paused Campaign Pools — Client Liability, NEVER Profit)
        val unallocatedEscrow = advertisers.sumOf { it.escrowBalance }
        val activeCampaignUnspentPool = campaigns
            .filter { it.fundingVerified && it.status in setOf(CampaignEntity.STATUS_ACTIVE, CampaignEntity.STATUS_PAUSED) }
            .sumOf { it.rewardPoolRemaining }
        val advertiserFundsTotal = roundCurrency(unallocatedEscrow + activeCampaignUnspentPool)

        // 3. Reserved User Rewards (Submissions Under Review / More Info Needed — Pending Liability, excludes TEST ONLY sandbox)
        val reservedUserRewards = roundCurrency(
            submissions
                .filter { it.status.equals("Under Review", true) || it.status.equals("More Information Required", true) }
                .sumOf { it.rewardAmount }
        )

        // 4. Approved User Rewards (Unpaid Payable Liability = Real User Available Balances + Real Processing/Pending Withdrawals)
        val unpaidAvailableWallets = wallets.sumOf { it.availableBalance }
        val inFlightPayouts = withdrawals
            .filter { it.status == "Pending" || it.status == "Processing" }
            .sumOf { it.amount }
        val approvedUserRewardsUnpaid = roundCurrency(unpaidAvailableWallets + inFlightPayouts)
        val totalApprovedRewardsLifetime = roundCurrency(
            transactions
                .filter { (it.type == "Task reward" || it.type == "Referral reward") && it.status == "Completed" }
                .sumOf { it.amount }
        )

        // 5. Paid User Rewards (Settled Real Bank Payouts)
        val paidUserRewards = roundCurrency(
            withdrawals.filter { it.status == "Paid" }.sumOf { it.amount }
        )

        // 6. Campaign Expenses (Rewards Deducted from Campaign Pools + Standalone Non-Campaign Real Task Rewards without double counting)
        val campaignRewardRefs = ledgerEntries
            .filter { it.category == BusinessLedgerEntity.CAT_CAMPAIGN_EXPENSES }
            .map { it.referenceId }
            .toSet()
        val campaignSpentPool = campaigns.filter { it.fundingVerified }.sumOf { it.rewardPoolSpent }
        val standaloneTaskExpenses = transactions
            .filter { it.type == "Task reward" && it.status == "Completed" && !campaignRewardRefs.contains(it.referenceId) }
            .sumOf { it.amount }
        val campaignExpenses = roundCurrency(campaignSpentPool + standaloneTaskExpenses)

        // 7. Platform Service Revenue (Verified Campaign Service Fees + Withdrawal Fees + Direct Fee Ledger Inflows without double counting)
        val campaignFeeRefs = campaigns.filter { it.fundingVerified }.map { "FEE-${it.id}" }.toSet()
        val campaignServiceFees = roundCurrency(
            campaigns.filter { it.fundingVerified }.sumOf { it.serviceFeeAmount }
        )
        val withdrawalFees = roundCurrency(
            withdrawals.filter { it.status == "Paid" }.sumOf { it.fee }
        )
        val directRevenueEntries = ledgerEntries
            .filter { it.category == BusinessLedgerEntity.CAT_PLATFORM_SERVICE_REVENUE && !campaignFeeRefs.contains(it.referenceId) }
            .sumOf { if (it.direction == BusinessLedgerEntity.DIR_OUTFLOW) -it.amount else it.amount }
        val platformServiceRevenue = roundCurrency(campaignServiceFees + withdrawalFees + directRevenueEntries)

        // 8. Operating Expenses
        val operatingExpenses = roundCurrency(
            ledgerEntries
                .filter { it.category == BusinessLedgerEntity.CAT_OPERATING_EXPENSES }
                .sumOf { if (it.direction == BusinessLedgerEntity.DIR_RELEASE) -it.amount else it.amount }
        )

        // 9. Emergency Reserve (Ring-Fenced Liquidity Buffer — NEVER Profit)
        val emergencyReserve = roundCurrency(
            ledgerEntries
                .filter { it.category == BusinessLedgerEntity.CAT_EMERGENCY_RESERVE }
                .sumOf {
                    if (it.direction == BusinessLedgerEntity.DIR_RELEASE || it.direction == BusinessLedgerEntity.DIR_OUTFLOW) -it.amount else it.amount
                }
        )

        // 10. Net Business Profit / Loss = Category 7 (Platform Service Revenue) - Category 8 (Operating Expenses)
        val netProfitLoss = roundCurrency(platformServiceRevenue - operatingExpenses)

        val totalLiabilities = roundCurrency(advertiserFundsTotal + reservedUserRewards + approvedUserRewardsUnpaid)
        val totalBacked = roundCurrency(adminCapital + advertiserFundsTotal + emergencyReserve + netProfitLoss)
        val solvencyBuffer = roundCurrency(totalBacked - totalLiabilities)

        return BusinessAccountingSummary(
            adminCapitalTotal = roundCurrency(adminCapital),
            advertiserEscrowFundsTotal = advertiserFundsTotal,
            reservedUserRewardsTotal = reservedUserRewards,
            approvedUserRewardsUnpaidTotal = approvedUserRewardsUnpaid,
            totalApprovedRewardsLifetime = totalApprovedRewardsLifetime,
            paidUserRewardsTotal = paidUserRewards,
            campaignExpensesTotal = campaignExpenses,
            platformServiceRevenueTotal = platformServiceRevenue,
            campaignServiceFeesTotal = campaignServiceFees,
            withdrawalFeesTotal = withdrawalFees,
            operatingExpensesTotal = operatingExpenses,
            emergencyReserveTotal = emergencyReserve,
            netBusinessProfitLoss = netProfitLoss,
            totalUserLiabilities = totalLiabilities,
            totalLiquidityBacked = totalBacked,
            solvencyBuffer = solvencyBuffer,
            totalAdvertisers = advertisers.size,
            approvedAdvertisers = advertisers.count { it.verificationStatus == AdvertiserEntity.STATUS_APPROVED },
            activeCampaignsCount = campaigns.count { it.status == CampaignEntity.STATUS_ACTIVE && it.fundingVerified },
            totalCampaignsCount = campaigns.size
        )
    }

    // --- Dual Launch Control & Mode 1/2/3 Operations ---
    suspend fun getLaunchMode(): LaunchMode {
        val raw = db.systemSettingDao().getSettingValue(LaunchMode.SETTING_KEY)
        return LaunchMode.fromKey(raw)
    }

    suspend fun getLaunchReadinessSnapshot(): LaunchReadinessSnapshot {
        val currentMode = getLaunchMode()
        val campaigns = db.campaignDao().getAllCampaignsSnapshot()
        val verifiedCount = campaigns.count { it.fundingVerified && it.status == CampaignEntity.STATUS_ACTIVE }
        val pendingFundingCount = campaigns.count { !it.fundingVerified && (it.status == CampaignEntity.STATUS_DRAFT || it.status == CampaignEntity.STATUS_PENDING_FUNDING) }
        val gwConfig = GatewayConfigProvider.currentConfig()
        return LaunchReadinessSnapshot(
            currentMode = currentMode,
            verifiedFundedCampaignsCount = verifiedCount,
            pendingFundingCampaignsCount = pendingFundingCount,
            gatewayLiveKeysConfigured = gwConfig.isLiveMode && gwConfig.hasPublicKey,
            webhookSecretConfigured = gwConfig.hasWebhookSecret,
            productionDisbursementReady = gwConfig.isProductionDisbursementEnabled
        )
    }

    suspend fun setLaunchMode(
        adminUser: UserEntity,
        targetMode: LaunchMode,
        notes: String = ""
    ): Result<LaunchMode> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Admin credentials required to change launch mode."))
        }
        val previous = getLaunchMode()
        val now = System.currentTimeMillis()
        db.withTransaction {
            db.systemSettingDao().insertOrUpdateSetting(
                SystemSettingEntity(
                    key = LaunchMode.SETTING_KEY,
                    value = targetMode.key,
                    description = targetMode.description,
                    updatedAt = now
                )
            )
            db.auditLogDao().insertAuditLog(
                AuditLogEntity(
                    id = SecurityUtils.generateId("AUD"),
                    adminUserId = adminUser.id,
                    adminName = adminUser.fullName,
                    action = "LAUNCH_MODE_CHANGED",
                    targetEntity = "SYSTEM_SETTING",
                    targetId = LaunchMode.SETTING_KEY,
                    previousStatus = previous.key,
                    newStatus = targetMode.key,
                    details = "Launch control switched from ${previous.displayLabel} to ${targetMode.displayLabel} (non-destructive). Notes: ${notes.trim()}",
                    timestamp = now
                )
            )
        }
        return Result.success(targetMode)
    }

    suspend fun sendTestNotification(
        userId: String,
        title: String,
        message: String
    ): Result<NotificationEntity> {
        val launchMode = getLaunchMode()
        if (!launchMode.isSandboxTestingActive) {
            return Result.failure(IllegalStateException("Sandbox notification testing is disabled in ${launchMode.displayLabel}."))
        }
        val now = System.currentTimeMillis()
        val notif = NotificationEntity(
            id = SecurityUtils.generateId("NOTIF"),
            userId = userId,
            title = "[TEST ONLY] ${title.trim().ifBlank { "Sandbox Test Alert" }}",
            message = message.trim().ifBlank { "Mode 1 notification pipeline check succeeded at ${SecurityUtils.formatDate(now)}." },
            category = "System",
            type = "SYSTEM",
            createdAt = now
        )
        db.notificationDao().insertNotification(notif)
        return Result.success(notif)
    }

    fun observeAdvertiserForUser(userId: String): Flow<AdvertiserEntity?> =
        db.advertiserDao().observeAdvertiserByOwnerUserId(userId)

    fun getCampaignsByAdvertiser(advertiserId: String): Flow<List<CampaignEntity>> =
        db.campaignDao().getCampaignsByAdvertiser(advertiserId)

    suspend fun registerOrUpdateAdvertiserProfile(
        ownerUserId: String,
        businessName: String,
        contactName: String,
        contactEmail: String,
        contactPhone: String,
        registrationNumber: String = "",
        category: String = "Commerce",
        notes: String = ""
    ): Result<AdvertiserEntity> {
        val cleanBiz = businessName.trim()
        val cleanContact = contactName.trim()
        val cleanEmail = contactEmail.trim()
        val cleanPhone = contactPhone.trim()
        if (cleanBiz.length < 2) {
            return Result.failure(IllegalArgumentException("Business name must be at least 2 characters."))
        }
        if (cleanContact.length < 2) {
            return Result.failure(IllegalArgumentException("Contact person name is required."))
        }
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("Enter a valid business email address."))
        }
        if (normalizePhoneDigits(cleanPhone).length < 10) {
            return Result.failure(IllegalArgumentException("Enter a valid 10 or 11-digit business phone number."))
        }

        val now = System.currentTimeMillis()
        val existingByUser = db.advertiserDao().getAdvertiserByOwnerUserId(ownerUserId)
        val emailOwner = db.advertiserDao().getAdvertiserByEmail(cleanEmail)
        if (emailOwner != null && emailOwner.id != existingByUser?.id) {
            return Result.failure(IllegalArgumentException("Business email '$cleanEmail' is already registered to another advertiser."))
        }

        val saved = if (existingByUser != null) {
            val updated = existingByUser.copy(
                businessName = cleanBiz,
                contactName = cleanContact,
                contactEmail = cleanEmail,
                contactPhone = cleanPhone,
                registrationNumber = registrationNumber.trim(),
                category = category.trim().ifBlank { "Commerce" },
                notes = notes.trim().ifBlank { existingByUser.notes },
                updatedAt = now
            )
            db.advertiserDao().updateAdvertiser(updated)
            updated
        } else {
            val created = AdvertiserEntity(
                id = SecurityUtils.generateId("ADV"),
                ownerUserId = ownerUserId,
                businessName = cleanBiz,
                contactName = cleanContact,
                contactEmail = cleanEmail,
                contactPhone = cleanPhone,
                registrationNumber = registrationNumber.trim(),
                category = category.trim().ifBlank { "Commerce" },
                verificationStatus = AdvertiserEntity.STATUS_PENDING,
                notes = notes.trim(),
                createdAt = now,
                updatedAt = now
            )
            db.advertiserDao().insertAdvertiser(created)
            db.auditLogDao().insertAuditLog(
                AuditLogEntity(
                    id = SecurityUtils.generateId("AUD"),
                    userId = ownerUserId,
                    adminUserId = ownerUserId,
                    adminName = cleanContact,
                    action = "ADVERTISER_SELF_REGISTERED",
                    targetEntity = "ADVERTISER",
                    targetId = created.id,
                    newStatus = AdvertiserEntity.STATUS_PENDING,
                    details = "Advertiser '$cleanBiz' ($cleanEmail) onboarded in Mode 2 acquisition.",
                    timestamp = now
                )
            )
            created
        }
        return Result.success(saved)
    }

    suspend fun saveOrSubmitCampaignDraft(
        actingUserId: String,
        advertiserId: String,
        existingCampaignId: String? = null,
        title: String,
        campaignType: String,
        grossBudget: Double,
        targetSlots: Int,
        rewardPerSlot: Double,
        deadline: Long,
        taskCategory: String,
        taskDescription: String,
        taskInstructions: String,
        submitForFundingReview: Boolean
    ): Result<CampaignEntity> {
        val advertiser = db.advertiserDao().getAdvertiserById(advertiserId)
            ?: return Result.failure(IllegalArgumentException("Advertiser business profile not found."))
        if (advertiser.ownerUserId != null && advertiser.ownerUserId != actingUserId) {
            return Result.failure(SecurityException("Unauthorized: You do not own this advertiser profile."))
        }
        if (advertiser.verificationStatus == AdvertiserEntity.STATUS_SUSPENDED) {
            return Result.failure(IllegalStateException("Suspended advertiser profiles cannot submit campaigns."))
        }
        val cleanTitle = title.trim()
        if (cleanTitle.length < 3) {
            return Result.failure(IllegalArgumentException("Campaign title must be at least 3 characters."))
        }
        if (!grossBudget.isFinite() || grossBudget < 1000.0) {
            return Result.failure(IllegalArgumentException("Minimum campaign gross budget is ₦1,000.00."))
        }
        if (targetSlots <= 0 || !rewardPerSlot.isFinite() || rewardPerSlot <= 0.0) {
            return Result.failure(IllegalArgumentException("Target slots and reward per slot must be positive."))
        }
        val now = System.currentTimeMillis()
        if (deadline <= now) {
            return Result.failure(IllegalArgumentException("Campaign deadline must be in the future."))
        }

        val breakdown = CampaignBudgetBreakdown.calculate(grossBudget, targetSlots, 0.15)
        val requiredRewards = roundCurrency(targetSlots * rewardPerSlot)
        if (breakdown.rewardPoolAllocated + 0.01 < requiredRewards) {
            return Result.failure(
                IllegalArgumentException(
                    "Net Reward Pool Insufficient: After 15% platform service fee (${SecurityUtils.formatNaira(breakdown.serviceFeeAmount)}), reward pool is ${SecurityUtils.formatNaira(breakdown.rewardPoolAllocated)}, below ${SecurityUtils.formatNaira(requiredRewards)} needed for $targetSlots × ${SecurityUtils.formatNaira(rewardPerSlot)}."
                )
            )
        }

        val existing = existingCampaignId?.let { db.campaignDao().getCampaignById(it) }
        if (existing != null && (existing.fundingVerified || existing.status == CampaignEntity.STATUS_ACTIVE)) {
            return Result.failure(IllegalStateException("Verified active campaigns cannot be overwritten via draft editor."))
        }

        val campaignId = existing?.id ?: SecurityUtils.generateId("CMP")
        val paymentRef = existing?.paymentReference?.takeIf { it.isNotBlank() } ?: "CMP-PAY-${campaignId.takeLast(6)}"
        val targetStatus = if (submitForFundingReview) CampaignEntity.STATUS_PENDING_FUNDING else CampaignEntity.STATUS_DRAFT
        val prevSpec = CampaignDraftSpec.decode(existing?.moderationNotes, breakdown.rewardPoolAllocated, targetSlots)
        val spec = CampaignDraftSpec(
            taskCategory = taskCategory.trim().ifBlank { "Sponsored" },
            description = taskDescription.trim(),
            instructions = taskInstructions.trim(),
            rewardPerSlot = roundCurrency(rewardPerSlot),
            submittedProofRef = prevSpec.submittedProofRef,
            adminNotes = if (submitForFundingReview) "Awaiting advertiser escrow payment & admin verification" else "Saved pre-launch draft"
        )

        // STRICT GUARD: Draft & Pending Funding campaigns always have fundingVerified = false and linkedTaskId = null
        val campaign = CampaignEntity(
            id = campaignId,
            advertiserId = advertiser.id,
            advertiserName = advertiser.businessName,
            title = cleanTitle,
            campaignType = campaignType.trim().uppercase().ifBlank { "GENERAL" },
            linkedTaskId = null,
            grossDepositAmount = breakdown.grossDeposit,
            serviceFeeRate = breakdown.serviceFeeRate,
            serviceFeeAmount = breakdown.serviceFeeAmount,
            rewardPoolAllocated = breakdown.rewardPoolAllocated,
            rewardPoolRemaining = breakdown.rewardPoolAllocated,
            rewardPoolSpent = 0.0,
            targetSlots = targetSlots,
            completedSlots = 0,
            fundingVerified = false,
            paymentReference = paymentRef,
            status = targetStatus,
            startDate = now,
            endDate = deadline,
            approvedByAdminId = null,
            moderationNotes = spec.encode(),
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )

        db.withTransaction {
            if (existing == null) {
                db.campaignDao().insertCampaign(campaign)
            } else {
                db.campaignDao().updateCampaign(campaign)
            }
            db.auditLogDao().insertAuditLog(
                AuditLogEntity(
                    id = SecurityUtils.generateId("AUD"),
                    transactionReference = paymentRef,
                    userId = actingUserId,
                    adminUserId = actingUserId,
                    adminName = advertiser.contactName,
                    action = if (submitForFundingReview) "CAMPAIGN_BUDGET_SUBMITTED" else "CAMPAIGN_DRAFT_SAVED",
                    targetEntity = "CAMPAIGN",
                    targetId = campaignId,
                    newStatus = targetStatus,
                    amount = breakdown.grossDeposit,
                    details = "Advertiser '${advertiser.businessName}' saved $targetStatus campaign '$cleanTitle' (Gross: ₦${breakdown.grossDeposit}, Pool: ₦${breakdown.rewardPoolAllocated}, Ref: $paymentRef). Tasks remain unpublished until funding is verified.",
                    timestamp = now
                )
            )
        }
        return Result.success(campaign)
    }

    suspend fun submitCampaignFundingProof(
        actingUserId: String,
        campaignId: String,
        submittedTransferReference: String
    ): Result<CampaignEntity> {
        val cleanProof = submittedTransferReference.trim()
        if (cleanProof.length < 4) {
            return Result.failure(IllegalArgumentException("Enter the bank transfer / Paystack payment reference (min 4 characters)."))
        }
        val campaign = db.campaignDao().getCampaignById(campaignId)
            ?: return Result.failure(IllegalArgumentException("Campaign not found: $campaignId"))
        val advertiser = db.advertiserDao().getAdvertiserById(campaign.advertiserId)
            ?: return Result.failure(IllegalArgumentException("Advertiser not found."))
        if (advertiser.ownerUserId != null && advertiser.ownerUserId != actingUserId) {
            return Result.failure(SecurityException("Unauthorized access to campaign."))
        }
        if (campaign.fundingVerified) {
            return Result.failure(IllegalStateException("Campaign funding is already verified."))
        }

        val existingSpec = CampaignDraftSpec.decode(campaign.moderationNotes, campaign.rewardPoolAllocated, campaign.targetSlots)
        val updatedSpec = existingSpec.copy(
            submittedProofRef = cleanProof,
            adminNotes = "Advertiser submitted payment ref '$cleanProof' — awaiting admin verification"
        )
        val now = System.currentTimeMillis()
        val updated = campaign.copy(
            status = CampaignEntity.STATUS_PENDING_FUNDING,
            fundingVerified = false,
            linkedTaskId = null,
            moderationNotes = updatedSpec.encode(),
            updatedAt = now
        )
        db.withTransaction {
            db.campaignDao().updateCampaign(updated)
            db.auditLogDao().insertAuditLog(
                AuditLogEntity(
                    id = SecurityUtils.generateId("AUD"),
                    transactionReference = cleanProof,
                    userId = actingUserId,
                    adminUserId = actingUserId,
                    adminName = advertiser.contactName,
                    action = "CAMPAIGN_PAYMENT_PROOF_SUBMITTED",
                    targetEntity = "CAMPAIGN",
                    targetId = campaignId,
                    newStatus = CampaignEntity.STATUS_PENDING_FUNDING,
                    amount = campaign.grossDepositAmount,
                    details = "Funding proof '$cleanProof' submitted for campaign '${campaign.title}'. Still UNVERIFIED until admin confirmation.",
                    timestamp = now
                )
            )
        }
        return Result.success(updated)
    }

    suspend fun adminVerifyCampaignFundingAndActivate(
        adminUser: UserEntity,
        campaignId: String,
        verifiedPaymentRef: String,
        confirmedGrossAmount: Double? = null,
        approvalNotes: String = ""
    ): Result<CampaignEntity> {
        if (!TaskModelValidator.isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Only verified administrators can confirm campaign funding."))
        }
        val campaign = db.campaignDao().getCampaignById(campaignId)
            ?: return Result.failure(IllegalArgumentException("Campaign not found: $campaignId"))
        if (campaign.fundingVerified && campaign.status == CampaignEntity.STATUS_ACTIVE) {
            return Result.failure(IllegalStateException("Campaign funding is already verified and active."))
        }
        val cleanRef = verifiedPaymentRef.trim()
        if (cleanRef.length < 4) {
            return Result.failure(IllegalArgumentException("A verified bank / gateway settlement reference is required."))
        }
        if (db.businessLedgerDao().getEntryByReferenceId(cleanRef) != null) {
            return Result.failure(IllegalStateException("Duplicate Funding Reference Blocked: '$cleanRef' is already recorded."))
        }
        val advertiser = db.advertiserDao().getAdvertiserById(campaign.advertiserId)
            ?: return Result.failure(IllegalArgumentException("Advertiser not found: ${campaign.advertiserId}"))

        val gross = roundCurrency(confirmedGrossAmount ?: campaign.grossDepositAmount)
        if (!gross.isFinite() || gross <= 0.0) {
            return Result.failure(IllegalArgumentException("Verified funding amount must be greater than ₦0.00."))
        }

        val breakdown = CampaignBudgetBreakdown.calculate(gross, campaign.targetSlots, campaign.serviceFeeRate)
        val spec = CampaignDraftSpec.decode(campaign.moderationNotes, breakdown.rewardPoolAllocated, campaign.targetSlots)
        val rewardPerSlot = if (spec.rewardPerSlot > 0.0) roundCurrency(spec.rewardPerSlot) else breakdown.maxRewardPerSlot
        val requiredPool = roundCurrency(rewardPerSlot * campaign.targetSlots)
        if (breakdown.rewardPoolAllocated + 0.01 < requiredPool) {
            return Result.failure(
                IllegalArgumentException(
                    "Confirmed net reward pool (${SecurityUtils.formatNaira(breakdown.rewardPoolAllocated)}) is below required ${SecurityUtils.formatNaira(requiredPool)} for ${campaign.targetSlots} slots × ${SecurityUtils.formatNaira(rewardPerSlot)}."
                )
            )
        }

        val now = System.currentTimeMillis()
        val futureDeadline = maxOf(campaign.endDate, now + 86_400_000L * 7L)
        var linkedTaskId = campaign.linkedTaskId ?: SecurityUtils.generateTaskId()
        while (campaign.linkedTaskId == null && db.taskDao().taskExists(linkedTaskId)) {
            linkedTaskId = SecurityUtils.generateTaskId()
        }

        val taskEntity = TaskModelValidator.validateTaskForPersistence(
            task = TaskEntity(
                id = linkedTaskId,
                title = campaign.title,
                description = spec.description.ifBlank { "Verified campaign sponsored by ${advertiser.businessName}." },
                category = spec.taskCategory.ifBlank { "Sponsored" },
                reward = rewardPerSlot,
                totalSlots = campaign.targetSlots,
                completedSlots = 0,
                taskStatus = TaskEntity.STATUS_ACTIVE,
                deadline = futureDeadline,
                requirements = spec.instructions.ifBlank { "Follow all advertiser instructions and upload clear completion proof." },
                instructions = spec.instructions.ifBlank { "Complete every required step and submit accurate proof." },
                proofRequirements = "Verified completion proof matching campaign instructions.",
                createdByAdminId = adminUser.id,
                createdAt = now,
                updatedAt = now,
                expiresAt = futureDeadline,
                sponsorName = advertiser.businessName,
                fundingSource = "Campaign ${campaign.id} Verified Escrow ($cleanRef)",
                rewardBudgetTotal = breakdown.rewardPoolAllocated,
                rewardBudgetRemaining = breakdown.rewardPoolAllocated,
                advertiserId = advertiser.id,
                campaignId = campaign.id,
                isDemoTask = false
            ),
            adminUser = adminUser,
            isNewTask = campaign.linkedTaskId == null,
            now = now
        ).getOrElse { return Result.failure(it) }

        val updatedCampaign = campaign.copy(
            linkedTaskId = linkedTaskId,
            grossDepositAmount = gross,
            serviceFeeAmount = breakdown.serviceFeeAmount,
            rewardPoolAllocated = breakdown.rewardPoolAllocated,
            rewardPoolRemaining = breakdown.rewardPoolAllocated,
            rewardPoolSpent = 0.0,
            fundingVerified = true,
            paymentReference = cleanRef,
            status = CampaignEntity.STATUS_ACTIVE,
            startDate = now,
            endDate = futureDeadline,
            approvedByAdminId = adminUser.id,
            moderationNotes = spec.copy(
                rewardPerSlot = rewardPerSlot,
                submittedProofRef = cleanRef,
                adminNotes = approvalNotes.trim().ifBlank { "Funding verified ($cleanRef) & live task published" }
            ).encode(),
            updatedAt = now
        )

        db.withTransaction {
            // Auto-approve pending advertiser upon confirmed funding if not suspended
            if (advertiser.verificationStatus == AdvertiserEntity.STATUS_PENDING) {
                db.advertiserDao().updateAdvertiser(
                    advertiser.copy(
                        verificationStatus = AdvertiserEntity.STATUS_APPROVED,
                        verifiedByAdminId = adminUser.id,
                        verifiedAt = now,
                        updatedAt = now
                    )
                )
            }
            db.advertiserDao().creditAdvertiserEscrow(advertiser.id, gross, now)
            db.advertiserDao().allocateEscrowToCampaign(advertiser.id, gross, now)
            db.campaignDao().updateCampaign(updatedCampaign)
            if (campaign.linkedTaskId == null) {
                db.taskDao().insertNewTask(taskEntity)
            } else {
                db.taskDao().updateTask(taskEntity)
            }

            db.businessLedgerDao().insertEntry(
                BusinessLedgerEntity(
                    id = SecurityUtils.generateId("BLG"),
                    category = BusinessLedgerEntity.CAT_ADVERTISER_FUNDS,
                    direction = BusinessLedgerEntity.DIR_INFLOW,
                    amount = gross,
                    referenceId = cleanRef,
                    campaignId = campaign.id,
                    advertiserId = advertiser.id,
                    taskId = linkedTaskId,
                    description = "Verified advertiser funding (${advertiser.businessName}) for '${campaign.title}' (Pool: ₦${breakdown.rewardPoolAllocated})",
                    recordedByAdminId = adminUser.id,
                    timestamp = now
                )
            )
            if (breakdown.serviceFeeAmount > 0.0) {
                db.businessLedgerDao().insertEntry(
                    BusinessLedgerEntity(
                        id = SecurityUtils.generateId("BLG"),
                        category = BusinessLedgerEntity.CAT_PLATFORM_SERVICE_REVENUE,
                        direction = BusinessLedgerEntity.DIR_INFLOW,
                        amount = breakdown.serviceFeeAmount,
                        referenceId = "FEE-${campaign.id}",
                        campaignId = campaign.id,
                        advertiserId = advertiser.id,
                        taskId = linkedTaskId,
                        description = "Platform ${(campaign.serviceFeeRate * 100).toInt()}% service fee from verified campaign '${campaign.title}'",
                        recordedByAdminId = adminUser.id,
                        timestamp = now
                    )
                )
            }
            db.auditLogDao().insertAuditLog(
                AuditLogEntity(
                    id = SecurityUtils.generateId("AUD"),
                    transactionReference = cleanRef,
                    userId = advertiser.ownerUserId,
                    adminUserId = adminUser.id,
                    adminName = adminUser.fullName,
                    action = "CAMPAIGN_FUNDING_VERIFIED_AND_ACTIVATED",
                    targetEntity = "CAMPAIGN",
                    targetId = campaign.id,
                    previousStatus = campaign.status,
                    newStatus = CampaignEntity.STATUS_ACTIVE,
                    amount = gross,
                    details = "Verified funding ref '$cleanRef' (₦$gross). Pool: ₦${breakdown.rewardPoolAllocated}, Fee: ₦${breakdown.serviceFeeAmount}. Published live task $linkedTaskId.",
                    timestamp = now
                )
            )
            advertiser.ownerUserId?.let { ownerId ->
                db.notificationDao().insertNotification(
                    NotificationEntity(
                        id = SecurityUtils.generateId("NOTIF"),
                        userId = ownerId,
                        title = "Campaign Funded & Activated!",
                        message = "Your campaign '${campaign.title}' payment ($cleanRef) is verified. Task $linkedTaskId is live with ₦${breakdown.rewardPoolAllocated} reward pool.",
                        type = "SYSTEM",
                        createdAt = now
                    )
                )
            }
        }
        return Result.success(updatedCampaign)
    }
}
