package com.example.util

import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TaskSubmissionEntity
import com.example.data.local.entity.UserEntity

/**
 * Domain and database validation layer for TaskEntity and TaskSubmissionEntity.
 * Enforces unique Task IDs, admin role checks, field boundaries, duplicate submission rules,
 * funded reward budgets, anti-scam / anti-PII user safety, age eligibility, and referential integrity.
 */
object TaskModelValidator {

    const val MIN_REGISTRATION_AGE = 13
    const val MIN_BANK_WITHDRAWAL_AGE = 18

    private val TASK_ID_REGEX = Regex("^[A-Za-z0-9_-]{4,64}$")

    private val PROHIBITED_TASK_PATTERNS = listOf(
        "deposit to unlock",
        "pay fee to unlock",
        "send registration fee",
        "transfer money to earn",
        "enter your pin",
        "share your otp",
        "send your otp",
        "enter your bvn",
        "bank password",
        "atm card pin",
        "cvv number",
        "guaranteed daily cash",
        "guaranteed daily income"
    )

    private val SUBMISSION_SENSITIVE_PII_PATTERNS = listOf(
        Regex("\\b(?:otp|pin|bvn|cvv)\\s*[:=]?\\s*\\d{4,11}\\b", RegexOption.IGNORE_CASE),
        Regex("\\bpassword\\s*[:=]\\s*\\S{4,}\\b", RegexOption.IGNORE_CASE)
    )

    fun validateTaskSafetyAndEthics(task: TaskEntity): Result<Unit> {
        val combinedText = listOf(
            task.title,
            task.description,
            task.instructions,
            task.requirements,
            task.hausaTitle,
            task.hausaDescription,
            task.hausaInstructions,
            task.approvalConditions
        ).joinToString(" ").lowercase()

        val matchedViolation = PROHIBITED_TASK_PATTERNS.firstOrNull { combinedText.contains(it) }
        if (matchedViolation != null) {
            return Result.failure(
                IllegalArgumentException(
                    "Safety Policy Violation: Task content cannot ask for deposits, fees, OTPs, PINs, passwords, or make guaranteed daily earnings claims ('$matchedViolation')."
                )
            )
        }

        if (task.minAgeRequired !in 13..21) {
            return Result.failure(
                IllegalArgumentException("Minimum age requirement must be between 13 and 21 years.")
            )
        }

        if (!task.rewardBudgetTotal.isFinite() || task.rewardBudgetTotal < 0.0) {
            return Result.failure(IllegalArgumentException("Reward budget cannot be negative."))
        }
        if (!task.rewardBudgetRemaining.isFinite() || task.rewardBudgetRemaining < 0.0) {
            return Result.failure(IllegalArgumentException("Remaining reward budget cannot be negative."))
        }
        if (task.rewardBudgetTotal > 0.0 && task.rewardBudgetRemaining > task.rewardBudgetTotal + 0.001) {
            return Result.failure(IllegalArgumentException("Remaining budget cannot exceed total funded reward budget."))
        }

        return Result.success(Unit)
    }

    fun validateSubmissionPiiSafety(
        textAnswer: String,
        proofAttachment: String
    ): Result<Unit> {
        val combined = "$textAnswer $proofAttachment"
        if (SUBMISSION_SENSITIVE_PII_PATTERNS.any { it.containsMatchIn(combined) }) {
            return Result.failure(
                IllegalArgumentException(
                    "Safety Protection: Do not enter OTPs, PINs, BVNs, passwords, or banking secrets in your task submission."
                )
            )
        }
        return Result.success(Unit)
    }

    fun validateUserTaskEligibility(
        task: TaskEntity,
        user: UserEntity,
        currentYear: Int = 2026
    ): Result<Unit> {
        val age = user.effectiveAge(currentYear)
        if (user.isMinor) {
            if (task.minAgeRequired >= 18 && !user.parentalConsentApproved) {
                return Result.failure(
                    IllegalStateException(
                        "Age Restriction: Users under 18 require verified parent/guardian consent for this task (18+)."
                    )
                )
            }
            if (age != null && age < task.minAgeRequired) {
                return Result.failure(
                    IllegalStateException(
                        "Age Eligibility: Minimum age for this task is ${task.minAgeRequired} years."
                    )
                )
            }
        } else if (age != null && age < task.minAgeRequired) {
            return Result.failure(
                IllegalStateException(
                    "Age Eligibility: Minimum age for this task is ${task.minAgeRequired} years."
                )
            )
        }
        return Result.success(Unit)
    }

    fun validateUserWithdrawalEligibility(
        user: UserEntity,
        currentYear: Int = 2026
    ): Result<Unit> {
        val age = user.effectiveAge(currentYear)
        if (user.isMinor || (age != null && age < 18)) {
            if (!user.parentalConsentApproved || user.parentalGuardianName.isNullOrBlank()) {
                return Result.failure(
                    IllegalStateException(
                        "Parental Safeguard: Bank withdrawals are restricted to users aged 18+ or verified accounts with approved guardian supervision."
                    )
                )
            }
        }
        return Result.success(Unit)
    }

    fun validateTaskForPersistence(
        task: TaskEntity,
        adminUser: UserEntity,
        existingTaskIds: Set<String> = emptySet(),
        isNewTask: Boolean = false,
        now: Long = System.currentTimeMillis()
    ): Result<TaskEntity> {
        // 1. Admin Role-Based Authorization
        if (!isAuthorizedAdmin(adminUser)) {
            return Result.failure(SecurityException("Unauthorized: Only verified administrators can create or manage tasks."))
        }

        // 2. Unique & Valid Task ID
        val normalizedId = task.id.trim()
        if (normalizedId.isBlank() || !TASK_ID_REGEX.matches(normalizedId)) {
            return Result.failure(IllegalArgumentException("Invalid Task ID format. Task ID must be 4-64 alphanumeric/hyphen characters."))
        }
        if (isNewTask && existingTaskIds.contains(normalizedId)) {
            return Result.failure(IllegalStateException("Duplicate Task ID detected: $normalizedId already exists."))
        }

        // 3. Required Descriptive & Instructional Fields
        val cleanTitle = task.title.trim()
        if (cleanTitle.length < 3) {
            return Result.failure(IllegalArgumentException("Task title must be at least 3 characters."))
        }
        val cleanDescription = task.description.trim()
        if (cleanDescription.isBlank()) {
            return Result.failure(IllegalArgumentException("Task description is required."))
        }
        val cleanInstructions = task.instructions.trim().ifBlank { task.requirements.trim() }
        if (cleanInstructions.isBlank()) {
            return Result.failure(IllegalArgumentException("Task instructions or requirements are required."))
        }
        val cleanRequirements = task.requirements.trim().ifBlank { cleanInstructions }
        val cleanCategory = task.category.trim()
        if (cleanCategory.isBlank()) {
            return Result.failure(IllegalArgumentException("Task category is required."))
        }

        // 4. Financial & Capacity Validation
        if (!task.reward.isFinite() || task.reward <= 0.0) {
            return Result.failure(IllegalArgumentException("Task reward must be strictly greater than ₦0.00."))
        }
        if (task.reward > 1_000_000.0) {
            return Result.failure(IllegalArgumentException("Task reward exceeds maximum single-task threshold (₦1,000,000.00)."))
        }
        if (task.totalSlots <= 0) {
            return Result.failure(IllegalArgumentException("Total task slots must be greater than 0."))
        }
        if (task.completedSlots < 0 || task.completedSlots > task.totalSlots) {
            return Result.failure(IllegalArgumentException("Completed slots (${task.completedSlots}) must be between 0 and ${task.totalSlots}."))
        }
        if (task.estimatedMinutes <= 0) {
            return Result.failure(IllegalArgumentException("Estimated minutes must be at least 1."))
        }
        if (task.minCompletionSeconds < 0) {
            return Result.failure(IllegalArgumentException("Minimum completion seconds cannot be negative."))
        }
        if (task.deadline <= 0L) {
            return Result.failure(IllegalArgumentException("A valid task deadline is required."))
        }

        // 5. Status Normalization & Validation
        val normalizedStatus = TaskEntity.normalizeStatus(task.taskStatus)
            ?: return Result.failure(IllegalArgumentException("Invalid task status '${task.taskStatus}'. Allowed: ${TaskEntity.VALID_STATUSES.joinToString()}"))

        // 6. Submission Limit Policy
        val sanitizedMaxPerUser = if (!task.allowMultipleSubmissions) {
            1
        } else {
            task.maxSubmissionsPerUser.coerceAtLeast(1)
        }

        val cleanProofRequirements = task.proofRequirements.trim().ifBlank { cleanRequirements }
        val normalizedMode = if (task.taskMode.equals(TaskEntity.MODE_EASY, ignoreCase = true) || !task.easyTaskType.isNullOrBlank()) {
            TaskEntity.MODE_EASY
        } else {
            TaskEntity.MODE_SKILL
        }
        val cleanSponsor = task.sponsorName.trim().ifBlank { "TASK FREE Verified Sponsor" }
        val cleanFunding = task.fundingSource.trim().ifBlank { "Authorized Sponsor Pool" }
        val totalBudget = task.rewardBudgetTotal.coerceAtLeast(0.0)
        val remainingBudget = if (totalBudget > 0.0 && isNewTask && task.rewardBudgetRemaining <= 0.0) {
            totalBudget
        } else {
            task.rewardBudgetRemaining.coerceAtLeast(0.0)
        }

        val candidate = task.copy(
            id = normalizedId,
            title = cleanTitle,
            description = cleanDescription,
            category = cleanCategory,
            requirements = cleanRequirements,
            instructions = cleanInstructions,
            proofRequirements = cleanProofRequirements,
            taskStatus = normalizedStatus,
            createdByAdminId = task.createdByAdminId ?: adminUser.id,
            updatedAt = now,
            expiresAt = task.expiresAt ?: task.deadline,
            maxSubmissionsPerUser = sanitizedMaxPerUser,
            taskMode = normalizedMode,
            sponsorName = cleanSponsor,
            fundingSource = cleanFunding,
            rewardBudgetTotal = totalBudget,
            rewardBudgetRemaining = remainingBudget,
            dataUsageMb = task.dataUsageMb.coerceAtLeast(0.05)
        )

        validateTaskSafetyAndEthics(candidate).getOrElse { return Result.failure(it) }

        return Result.success(candidate)
    }

    fun validateTaskSubmission(
        task: TaskEntity,
        user: UserEntity,
        existingUserSubmissionsForTask: List<TaskSubmissionEntity>,
        textAnswer: String,
        proofAttachment: String,
        now: Long = System.currentTimeMillis()
    ): Result<Unit> {
        // 1. Account Security Status
        if (!user.status.equals("ACTIVE", ignoreCase = true)) {
            return Result.failure(IllegalStateException("Suspended or inactive accounts cannot submit tasks."))
        }

        // 2. Age Eligibility & User Protection
        validateUserTaskEligibility(task, user).getOrElse { return Result.failure(it) }
        validateSubmissionPiiSafety(textAnswer, proofAttachment).getOrElse { return Result.failure(it) }

        // 3. Task Availability & Budget Checks
        if (!task.taskStatus.equals(TaskEntity.STATUS_ACTIVE, ignoreCase = true)) {
            return Result.failure(IllegalStateException("This task is currently ${task.taskStatus} and not accepting submissions."))
        }
        if (now > task.deadline) {
            return Result.failure(IllegalStateException("The deadline for this task has passed."))
        }
        if (!task.hasAvailableSlots()) {
            return Result.failure(IllegalStateException("All slots for this task have been filled."))
        }
        if (!task.hasFundedBudget()) {
            return Result.failure(IllegalStateException("The funded reward budget for this task has been depleted."))
        }

        // 4. Proof & Answer Content Check
        if (textAnswer.isBlank() && proofAttachment.isBlank()) {
            return Result.failure(IllegalArgumentException("Please provide your task answer or proof attachment before submitting."))
        }

        // 5. Verify Existing Submissions Reference Integrity
        if (existingUserSubmissionsForTask.any { it.taskId != task.id || it.userId != user.id }) {
            return Result.failure(IllegalStateException("Referential integrity mismatch between task submission and task/user ID."))
        }

        // 6. Duplicate Task Submission Prevention
        val hasPending = existingUserSubmissionsForTask.any {
            it.status.equals("Under Review", ignoreCase = true) ||
                it.status.equals("UNDER_REVIEW", ignoreCase = true) ||
                it.status.equals("More Information Required", ignoreCase = true) ||
                it.status.equals("MORE_INFORMATION_REQUIRED", ignoreCase = true)
        }
        if (hasPending) {
            return Result.failure(IllegalStateException("You already have an active submission under review for this task."))
        }

        val approvedCount = existingUserSubmissionsForTask.count {
            it.status.equals("Approved", ignoreCase = true)
        }
        if (!task.allowMultipleSubmissions && approvedCount > 0) {
            return Result.failure(IllegalStateException("Duplicate Submission Prevented: You have already completed and received a reward for this task."))
        }

        if (task.allowMultipleSubmissions && approvedCount >= task.maxSubmissionsPerUser) {
            return Result.failure(IllegalStateException("Maximum submissions (${task.maxSubmissionsPerUser}) reached for this task."))
        }

        return Result.success(Unit)
    }

    fun isAuthorizedAdmin(user: UserEntity?): Boolean {
        if (user == null) return false
        return user.status.equals("ACTIVE", ignoreCase = true) &&
            (user.role.equals("admin", ignoreCase = true) || user.role.equals("superadmin", ignoreCase = true))
    }
}
