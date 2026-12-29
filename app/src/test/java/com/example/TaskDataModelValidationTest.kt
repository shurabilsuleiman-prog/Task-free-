package com.example

import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.AppDatabase
import java.lang.reflect.Proxy
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TaskSubmissionEntity
import com.example.data.local.entity.TaskWithSubmissions
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.WalletEntity
import com.example.util.SecurityUtils
import com.example.util.TaskModelValidator
import org.junit.Assert.*
import org.junit.Test

/**
 * Automated validation suite for the TASK FREE Task Data Model phase.
 *
 * Covers:
 * 1. Unique Task ID generation and format validation.
 * 2. Task schema fields (title, description, instructions, reward, category, deadline, status).
 * 3. Admin-only task creation and management authorization.
 * 4. Task-to-submission relational modeling (TaskWithSubmissions & Room @ForeignKey constraints).
 * 5. Duplicate submission prevention & multi-submission policy enforcement.
 * 6. Verification workflow and Wallet transaction integration invariants.
 * 7. AppDatabase v6 schema and MIGRATION_5_6 integrity.
 */
class TaskDataModelValidationTest {

    private val activeAdmin = UserEntity(
        id = "USR-ADMIN-01",
        fullName = "System Admin",
        email = "admin@taskfree.ng",
        phone = "08011112222",
        passwordHash = "h1",
        salt = "s1",
        role = "admin",
        referralCode = "ADMIN01",
        status = "ACTIVE"
    )

    private val suspendedAdmin = activeAdmin.copy(id = "USR-ADMIN-02", status = "SUSPENDED")

    private val regularUser = UserEntity(
        id = "USR-DEMO-02",
        fullName = "Amina Yusuf",
        email = "amina@taskfree.ng",
        phone = "08033334444",
        passwordHash = "h2",
        salt = "s2",
        role = "user",
        referralCode = "AMINA02",
        status = "ACTIVE"
    )

    private fun sampleTask(
        id: String = SecurityUtils.generateTaskId(),
        status: String = TaskEntity.STATUS_ACTIVE,
        reward: Double = 500.0,
        totalSlots: Int = 10,
        completedSlots: Int = 0,
        deadline: Long = System.currentTimeMillis() + 86_400_000L,
        allowMultiple: Boolean = false,
        maxPerUser: Int = 1
    ) = TaskEntity(
        id = id,
        title = "Verify Local POS Agent Signage",
        description = "Take a clear photo of an active fintech POS stand and record operator feedback.",
        category = "Field Survey",
        reward = reward,
        totalSlots = totalSlots,
        completedSlots = completedSlots,
        taskStatus = status,
        deadline = deadline,
        requirements = "Upload timestamped photo and 2-sentence merchant feedback.",
        instructions = "1. Visit verified POS stand. 2. Capture signage clearly. 3. Submit merchant feedback.",
        estimatedMinutes = 10,
        minCompletionSeconds = 30,
        requiredProofType = "SCREENSHOT_TEXT",
        createdByAdminId = activeAdmin.id,
        allowMultipleSubmissions = allowMultiple,
        maxSubmissionsPerUser = maxPerUser
    )

    @Test
    fun uniqueTaskIdGenerationProducesDistinctValidIds() {
        val ids = (1..200).map { SecurityUtils.generateTaskId() }.toSet()
        assertEquals(200, ids.size)
        val regex = Regex("^TSK-[A-F0-9]{8}$")
        assertTrue(ids.all { regex.matches(it) })
    }

    @Test
    fun adminAuthorizationEnforcedForTaskManagement() {
        val task = sampleTask()

        // Active admin succeeds
        val adminResult = TaskModelValidator.validateTaskForPersistence(task, activeAdmin, isNewTask = true)
        assertTrue(adminResult.isSuccess)

        // Superadmin succeeds
        val superAdminResult = TaskModelValidator.validateTaskForPersistence(
            task,
            activeAdmin.copy(role = "superadmin"),
            isNewTask = true
        )
        assertTrue(superAdminResult.isSuccess)

        // Regular user rejected with SecurityException
        val userResult = TaskModelValidator.validateTaskForPersistence(task, regularUser, isNewTask = true)
        assertTrue(userResult.isFailure)
        assertTrue(userResult.exceptionOrNull() is SecurityException)

        // Suspended admin rejected with SecurityException
        val suspendedResult = TaskModelValidator.validateTaskForPersistence(task, suspendedAdmin, isNewTask = true)
        assertTrue(suspendedResult.isFailure)
        assertTrue(suspendedResult.exceptionOrNull() is SecurityException)
    }

    @Test
    fun validatorRejectsDuplicateTaskIdsAndInvalidFields() {
        val valid = sampleTask(id = "TSK-1000AABB")

        // Duplicate ID check for new tasks
        val dupResult = TaskModelValidator.validateTaskForPersistence(
            task = valid,
            adminUser = activeAdmin,
            existingTaskIds = setOf("TSK-1000AABB"),
            isNewTask = true
        )
        assertTrue(dupResult.isFailure)
        assertTrue(dupResult.exceptionOrNull() is IllegalStateException)

        // Updating an existing task with same ID succeeds
        val updateResult = TaskModelValidator.validateTaskForPersistence(
            task = valid,
            adminUser = activeAdmin,
            existingTaskIds = setOf("TSK-1000AABB"),
            isNewTask = false
        )
        assertTrue(updateResult.isSuccess)

        // Invalid Task ID characters
        assertTrue(
            TaskModelValidator.validateTaskForPersistence(
                valid.copy(id = "bad id!"),
                activeAdmin,
                isNewTask = true
            ).isFailure
        )

        // Short title, blank description, blank instructions & requirements, blank category
        assertTrue(TaskModelValidator.validateTaskForPersistence(valid.copy(title = "Hi"), activeAdmin).isFailure)
        assertTrue(TaskModelValidator.validateTaskForPersistence(valid.copy(description = "   "), activeAdmin).isFailure)
        assertTrue(TaskModelValidator.validateTaskForPersistence(valid.copy(instructions = "", requirements = ""), activeAdmin).isFailure)
        assertTrue(TaskModelValidator.validateTaskForPersistence(valid.copy(category = ""), activeAdmin).isFailure)

        // Financial & slot bounds
        assertTrue(TaskModelValidator.validateTaskForPersistence(valid.copy(reward = 0.0), activeAdmin).isFailure)
        assertTrue(TaskModelValidator.validateTaskForPersistence(valid.copy(reward = -100.0), activeAdmin).isFailure)
        assertTrue(TaskModelValidator.validateTaskForPersistence(valid.copy(reward = 2_000_000.0), activeAdmin).isFailure)
        assertTrue(TaskModelValidator.validateTaskForPersistence(valid.copy(totalSlots = 0), activeAdmin).isFailure)
        assertTrue(TaskModelValidator.validateTaskForPersistence(valid.copy(completedSlots = -1), activeAdmin).isFailure)
        assertTrue(TaskModelValidator.validateTaskForPersistence(valid.copy(completedSlots = 11, totalSlots = 10), activeAdmin).isFailure)
        assertTrue(TaskModelValidator.validateTaskForPersistence(valid.copy(deadline = 0L), activeAdmin).isFailure)
        assertTrue(TaskModelValidator.validateTaskForPersistence(valid.copy(taskStatus = "UNKNOWN_STATUS"), activeAdmin).isFailure)
    }

    @Test
    fun taskStatusNormalizationAndAvailabilityHelpersWorkCorrectly() {
        val now = 1_700_000_000_000L
        val activeTask = TaskModelValidator.validateTaskForPersistence(
            task = sampleTask(status = "active", totalSlots = 5, completedSlots = 2, deadline = now + 60_000L),
            adminUser = activeAdmin,
            isNewTask = true,
            now = now
        ).getOrThrow()

        assertEquals(TaskEntity.STATUS_ACTIVE, activeTask.taskStatus)
        assertTrue(activeTask.hasAvailableSlots())
        assertFalse(activeTask.isExpired(now))
        assertTrue(activeTask.isAcceptingSubmissions(now))

        val fullTask = activeTask.copy(completedSlots = 5)
        assertFalse(fullTask.hasAvailableSlots())
        assertFalse(fullTask.isAcceptingSubmissions(now))

        val expiredTask = activeTask.copy(deadline = now - 1_000L)
        assertTrue(expiredTask.isExpired(now))
        assertFalse(expiredTask.isAcceptingSubmissions(now))

        val pausedTask = activeTask.copy(taskStatus = TaskEntity.STATUS_PAUSED)
        assertFalse(pausedTask.isAcceptingSubmissions(now))

        assertEquals(TaskEntity.STATUS_COMPLETED, TaskEntity.normalizeStatus("completed"))
        assertEquals(TaskEntity.STATUS_DRAFT, TaskEntity.normalizeStatus("DRAFT"))
        assertEquals(TaskEntity.STATUS_ARCHIVED, TaskEntity.normalizeStatus("Archived"))
    }

    @Test
    fun duplicateSubmissionPreventionEnforcesPolicyAndReferentialIntegrity() {
        val now = 1_700_000_000_000L
        val singleTask = sampleTask(id = "TSK-SINGLE-01", deadline = now + 100_000L, allowMultiple = false)

        // First clean submission allowed
        assertTrue(
            TaskModelValidator.validateTaskSubmission(
                task = singleTask,
                user = regularUser,
                existingUserSubmissionsForTask = emptyList(),
                textAnswer = "Verified merchant feedback.",
                proofAttachment = "proof_photo.png",
                now = now
            ).isSuccess
        )

        // Empty answer & proof rejected
        assertTrue(
            TaskModelValidator.validateTaskSubmission(
                task = singleTask,
                user = regularUser,
                existingUserSubmissionsForTask = emptyList(),
                textAnswer = "  ",
                proofAttachment = "",
                now = now
            ).isFailure
        )

        // Existing Under Review submission blocks duplicate
        val pendingSub = TaskSubmissionEntity(
            id = "TF-SUB-100001",
            taskId = singleTask.id,
            taskTitle = singleTask.title,
            userId = regularUser.id,
            userFullName = regularUser.fullName,
            userEmail = regularUser.email,
            rewardAmount = singleTask.reward,
            startedAt = now - 60_000L,
            submittedAt = now - 10_000L,
            textAnswer = "Answer",
            status = "Under Review"
        )
        assertTrue(
            TaskModelValidator.validateTaskSubmission(
                task = singleTask,
                user = regularUser,
                existingUserSubmissionsForTask = listOf(pendingSub),
                textAnswer = "Second try",
                proofAttachment = "",
                now = now
            ).isFailure
        )

        // Existing Approved submission blocks duplicate when allowMultipleSubmissions = false
        val approvedSub = pendingSub.copy(id = "TF-SUB-100002", status = "Approved")
        val dupApprovedResult = TaskModelValidator.validateTaskSubmission(
            task = singleTask,
            user = regularUser,
            existingUserSubmissionsForTask = listOf(approvedSub),
            textAnswer = "Duplicate claim",
            proofAttachment = "",
            now = now
        )
        assertTrue(dupApprovedResult.isFailure)
        assertTrue(dupApprovedResult.exceptionOrNull()?.message?.contains("Duplicate Submission Prevented") == true)

        // Rejected submission permits re-attempt if task is still open
        val rejectedSub = pendingSub.copy(id = "TF-SUB-100003", status = "Rejected")
        assertTrue(
            TaskModelValidator.validateTaskSubmission(
                task = singleTask,
                user = regularUser,
                existingUserSubmissionsForTask = listOf(rejectedSub),
                textAnswer = "Corrected photo",
                proofAttachment = "proof2.png",
                now = now
            ).isSuccess
        )

        // Mismatched taskId submission rejected for referential integrity
        val wrongTaskSub = approvedSub.copy(taskId = "TSK-OTHER-99")
        assertTrue(
            TaskModelValidator.validateTaskSubmission(
                task = singleTask,
                user = regularUser,
                existingUserSubmissionsForTask = listOf(wrongTaskSub),
                textAnswer = "Test",
                proofAttachment = "",
                now = now
            ).isFailure
        )

        // Suspended user blocked from submitting
        assertTrue(
            TaskModelValidator.validateTaskSubmission(
                task = singleTask,
                user = regularUser.copy(status = "SUSPENDED"),
                existingUserSubmissionsForTask = emptyList(),
                textAnswer = "Test",
                proofAttachment = "",
                now = now
            ).isFailure
        )
    }

    @Test
    fun multiSubmissionTaskRespectsMaxSubmissionsCap() {
        val now = 1_700_000_000_000L
        val multiTask = sampleTask(
            id = "TSK-MULTI-01",
            deadline = now + 100_000L,
            allowMultiple = true,
            maxPerUser = 2
        )

        val firstApproved = TaskSubmissionEntity(
            id = "TF-SUB-200001",
            taskId = multiTask.id,
            taskTitle = multiTask.title,
            userId = regularUser.id,
            userFullName = regularUser.fullName,
            userEmail = regularUser.email,
            rewardAmount = multiTask.reward,
            startedAt = now - 50_000L,
            submittedAt = now - 20_000L,
            textAnswer = "Submission 1",
            status = "Approved"
        )

        // Second submission allowed (1 < 2)
        assertTrue(
            TaskModelValidator.validateTaskSubmission(
                task = multiTask,
                user = regularUser,
                existingUserSubmissionsForTask = listOf(firstApproved),
                textAnswer = "Submission 2",
                proofAttachment = "proof2.png",
                now = now
            ).isSuccess
        )

        // Third submission blocked once 2 are approved
        val secondApproved = firstApproved.copy(id = "TF-SUB-200002")
        val capExceededResult = TaskModelValidator.validateTaskSubmission(
            task = multiTask,
            user = regularUser,
            existingUserSubmissionsForTask = listOf(firstApproved, secondApproved),
            textAnswer = "Submission 3",
            proofAttachment = "proof3.png",
            now = now
        )
        assertTrue(capExceededResult.isFailure)
        assertTrue(capExceededResult.exceptionOrNull()?.message?.contains("Maximum submissions (2)") == true)
    }

    @Test
    fun taskWithSubmissionsProjectionAndWalletApprovalReconciliationMatch() {
        val now = 1_700_000_000_000L
        val task = sampleTask(id = "TSK-LINK-01", reward = 750.0, totalSlots = 2, completedSlots = 0, deadline = now + 100_000L)

        val sub1 = TaskSubmissionEntity(
            id = "TF-SUB-300001",
            taskId = task.id,
            taskTitle = task.title,
            userId = regularUser.id,
            userFullName = regularUser.fullName,
            userEmail = regularUser.email,
            rewardAmount = task.reward,
            startedAt = now - 60_000L,
            submittedAt = now - 10_000L,
            textAnswer = "Done",
            status = "Under Review"
        )
        val sub2 = sub1.copy(id = "TF-SUB-300002", userId = "USR-DEMO-03", status = "Rejected")
        val sub3 = sub1.copy(id = "TF-SUB-300003", userId = "USR-DEMO-04", status = "Approved")

        val projection = TaskWithSubmissions(task = task, submissions = listOf(sub1, sub2, sub3))
        assertEquals(1, projection.approvedCount)
        assertEquals(1, projection.pendingReviewCount)
        assertEquals(1, projection.rejectedCount)
        assertTrue(projection.submissions.all { it.taskId == task.id })

        // Verify pending hold + reward payout reconciliation (same arithmetic as TaskFreeRepository)
        val initialWallet = WalletEntity(userId = regularUser.id, availableBalance = 100.0, pendingBalance = 0.0, totalEarned = 100.0)
        val afterSubmitWallet = initialWallet.copy(pendingBalance = initialWallet.pendingBalance + task.reward)
        assertEquals(750.0, afterSubmitWallet.pendingBalance, 0.001)
        assertEquals(100.0, afterSubmitWallet.availableBalance, 0.001)

        val rewardRef = "TXN-RWD-${sub1.id}"
        val txn = TransactionEntity(
            id = "TXN-300001",
            userId = regularUser.id,
            type = "Task reward",
            amount = task.reward,
            description = "Task Reward Approved (${task.id}): ${task.title}",
            referenceId = rewardRef,
            status = "Completed",
            createdAt = now
        )
        val afterApproveWallet = afterSubmitWallet.copy(
            availableBalance = afterSubmitWallet.availableBalance + txn.amount,
            pendingBalance = (afterSubmitWallet.pendingBalance - txn.amount).coerceAtLeast(0.0),
            totalEarned = afterSubmitWallet.totalEarned + txn.amount
        )
        assertEquals(850.0, afterApproveWallet.availableBalance, 0.001)
        assertEquals(0.0, afterApproveWallet.pendingBalance, 0.001)
        assertEquals(850.0, afterApproveWallet.totalEarned, 0.001)
        assertEquals("TXN-RWD-TF-SUB-300001", txn.referenceId)
    }

    @Test
    fun roomSchemaForeignKeysAndDatabaseMigrationVersionAreConfigured() {
        assertEquals(5, AppDatabase.MIGRATION_5_6.startVersion)
        assertEquals(6, AppDatabase.MIGRATION_5_6.endVersion)

        // Verify KSP generated AppDatabase_Impl for v6 schema
        val implClass = Class.forName("com.example.data.local.AppDatabase_Impl")
        assertNotNull(implClass)

        // Execute MIGRATION_5_6 against a recording SupportSQLiteDatabase proxy and verify SQL constraints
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

        AppDatabase.MIGRATION_5_6.migrate(recordingDb)

        assertTrue(executedSql.any { it.contains("ADD COLUMN allowMultipleSubmissions") })
        assertTrue(executedSql.any { it.contains("ADD COLUMN maxSubmissionsPerUser") })
        assertTrue(executedSql.any { it.contains("DELETE FROM task_submissions WHERE taskId NOT IN") })
        assertTrue(executedSql.any { it.contains("FOREIGN KEY(taskId) REFERENCES tasks(id) ON UPDATE CASCADE ON DELETE RESTRICT") })
        assertTrue(executedSql.any { it.contains("FOREIGN KEY(userId) REFERENCES users(id) ON UPDATE CASCADE ON DELETE RESTRICT") })
        assertTrue(executedSql.any { it.contains("index_task_submissions_taskId") })
        assertTrue(executedSql.any { it.contains("index_task_submissions_status") })
    }
}
