package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.AdvertiserDao
import com.example.data.local.dao.AppErrorLogDao
import com.example.data.local.dao.AuditLogDao
import com.example.data.local.dao.BankAccountDao
import com.example.data.local.dao.BusinessLedgerDao
import com.example.data.local.dao.CampaignDao
import com.example.data.local.dao.NotificationDao
import com.example.data.local.dao.ReferralDao
import com.example.data.local.dao.SubmissionDao
import com.example.data.local.dao.SupportTicketDao
import com.example.data.local.dao.SystemSettingDao
import com.example.data.local.dao.TaskCategoryDao
import com.example.data.local.dao.TaskDao
import com.example.data.local.dao.TransactionDao
import com.example.data.local.dao.UserDao
import com.example.data.local.dao.WalletDao
import com.example.data.local.dao.WithdrawalDao
import com.example.data.local.entity.AdvertiserEntity
import com.example.data.local.entity.AppErrorLogEntity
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
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.WalletEntity
import com.example.data.local.entity.WithdrawalEntity
import com.example.util.EasyTaskInteractiveData
import com.example.util.EasyTaskPayloadParser
import com.example.util.SecurityUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Database(
    entities = [
        UserEntity::class,
        WalletEntity::class,
        TaskEntity::class,
        TaskCategoryEntity::class,
        TaskSubmissionEntity::class,
        TransactionEntity::class,
        WithdrawalEntity::class,
        ReferralEntity::class,
        NotificationEntity::class,
        SupportTicketEntity::class,
        AuditLogEntity::class,
        SystemSettingEntity::class,
        BankAccountEntity::class,
        AppErrorLogEntity::class,
        AdvertiserEntity::class,
        CampaignEntity::class,
        BusinessLedgerEntity::class
    ],
    version = 9,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun walletDao(): WalletDao
    abstract fun taskDao(): TaskDao
    abstract fun taskCategoryDao(): TaskCategoryDao
    abstract fun submissionDao(): SubmissionDao
    abstract fun transactionDao(): TransactionDao
    abstract fun withdrawalDao(): WithdrawalDao
    abstract fun referralDao(): ReferralDao
    abstract fun notificationDao(): NotificationDao
    abstract fun supportTicketDao(): SupportTicketDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun systemSettingDao(): SystemSettingDao
    abstract fun bankAccountDao(): BankAccountDao
    abstract fun errorLogDao(): AppErrorLogDao
    abstract fun advertiserDao(): AdvertiserDao
    abstract fun campaignDao(): CampaignDao
    abstract fun businessLedgerDao(): BusinessLedgerDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null
        private val seedMutex = Mutex()

        /**
         * Preserves existing v5 user, task, wallet, and transaction records when upgrading to v6
         * relational Task-to-Submission schema.
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN allowMultipleSubmissions INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE tasks ADD COLUMN maxSubmissionsPerUser INTEGER NOT NULL DEFAULT 1")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_taskStatus ON tasks(taskStatus)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_category ON tasks(category)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_deadline ON tasks(deadline)")

                db.execSQL("DELETE FROM task_submissions WHERE taskId NOT IN (SELECT id FROM tasks) OR userId NOT IN (SELECT id FROM users)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS task_submissions_new (
                        id TEXT NOT NULL PRIMARY KEY,
                        taskId TEXT NOT NULL,
                        taskTitle TEXT NOT NULL,
                        userId TEXT NOT NULL,
                        userFullName TEXT NOT NULL,
                        userEmail TEXT NOT NULL,
                        rewardAmount REAL NOT NULL,
                        startedAt INTEGER NOT NULL,
                        submittedAt INTEGER,
                        completionDurationSeconds INTEGER NOT NULL,
                        textAnswer TEXT NOT NULL,
                        proofAttachment TEXT NOT NULL,
                        proofFileType TEXT NOT NULL,
                        proofFileSizeKb INTEGER NOT NULL,
                        notes TEXT NOT NULL,
                        status TEXT NOT NULL,
                        rejectionReason TEXT,
                        reviewedBy TEXT,
                        reviewedAt INTEGER,
                        fraudFlagged INTEGER NOT NULL,
                        fraudReason TEXT,
                        submissionReference TEXT NOT NULL,
                        submittedAnswers TEXT NOT NULL,
                        uploadedProof TEXT NOT NULL,
                        reviewedByAdminId TEXT,
                        requestedInformation TEXT,
                        FOREIGN KEY(taskId) REFERENCES tasks(id) ON UPDATE CASCADE ON DELETE RESTRICT,
                        FOREIGN KEY(userId) REFERENCES users(id) ON UPDATE CASCADE ON DELETE RESTRICT
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO task_submissions_new (
                        id, taskId, taskTitle, userId, userFullName, userEmail, rewardAmount,
                        startedAt, submittedAt, completionDurationSeconds, textAnswer, proofAttachment,
                        proofFileType, proofFileSizeKb, notes, status, rejectionReason, reviewedBy,
                        reviewedAt, fraudFlagged, fraudReason, submissionReference, submittedAnswers,
                        uploadedProof, reviewedByAdminId, requestedInformation
                    )
                    SELECT
                        id, taskId, taskTitle, userId, userFullName, userEmail, rewardAmount,
                        startedAt, submittedAt, completionDurationSeconds, textAnswer, proofAttachment,
                        proofFileType, proofFileSizeKb, notes, status, rejectionReason, reviewedBy,
                        reviewedAt, fraudFlagged, fraudReason, submissionReference, submittedAnswers,
                        uploadedProof, reviewedByAdminId, requestedInformation
                    FROM task_submissions
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE task_submissions")
                db.execSQL("ALTER TABLE task_submissions_new RENAME TO task_submissions")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_task_submissions_taskId ON task_submissions(taskId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_task_submissions_userId ON task_submissions(userId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_task_submissions_taskId_userId ON task_submissions(taskId, userId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_task_submissions_status ON task_submissions(status)")
            }
        }

        /**
         * Preserves all existing v6 users, tasks, submissions, wallets, transactions, and withdrawals
         * while adding Easy Tasks, Hausa accessibility, Low-Data Mode, Reward Transparency, and Age Safeguards.
         */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE users ADD COLUMN preferredLanguage TEXT NOT NULL DEFAULT 'en'")
                db.execSQL("ALTER TABLE users ADD COLUMN lowDataMode INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE users ADD COLUMN birthYear INTEGER")
                db.execSQL("ALTER TABLE users ADD COLUMN isMinor INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE users ADD COLUMN parentalConsentApproved INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE users ADD COLUMN parentalGuardianName TEXT")

                db.execSQL("ALTER TABLE tasks ADD COLUMN taskMode TEXT NOT NULL DEFAULT 'SKILL'")
                db.execSQL("ALTER TABLE tasks ADD COLUMN easyTaskType TEXT")
                db.execSQL("ALTER TABLE tasks ADD COLUMN hausaTitle TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tasks ADD COLUMN hausaDescription TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tasks ADD COLUMN hausaInstructions TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tasks ADD COLUMN hausaAudioScript TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tasks ADD COLUMN illustrationKey TEXT NOT NULL DEFAULT 'default'")
                db.execSQL("ALTER TABLE tasks ADD COLUMN videoUrl TEXT")
                db.execSQL("ALTER TABLE tasks ADD COLUMN videoDurationSeconds INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE tasks ADD COLUMN dataUsageMb REAL NOT NULL DEFAULT 0.2")
                db.execSQL("ALTER TABLE tasks ADD COLUMN sponsorName TEXT NOT NULL DEFAULT 'TASK FREE Verified Sponsor'")
                db.execSQL("ALTER TABLE tasks ADD COLUMN fundingSource TEXT NOT NULL DEFAULT 'Authorized Sponsor Pool'")
                db.execSQL("ALTER TABLE tasks ADD COLUMN rewardBudgetTotal REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE tasks ADD COLUMN rewardBudgetRemaining REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE tasks ADD COLUMN approvalConditions TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tasks ADD COLUMN minAgeRequired INTEGER NOT NULL DEFAULT 18")
                db.execSQL("ALTER TABLE tasks ADD COLUMN interactivePayloadJson TEXT")
            }
        }

        /**
         * Preserves all existing v7 user, task, wallet, submission, and transaction data
         * while introducing Advertiser Management, Isolated Campaign Budgets, and 10-Category Business Accounting.
         */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN advertiserId TEXT")
                db.execSQL("ALTER TABLE tasks ADD COLUMN campaignId TEXT")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS advertisers (
                        id TEXT NOT NULL PRIMARY KEY,
                        businessName TEXT NOT NULL,
                        contactName TEXT NOT NULL,
                        contactEmail TEXT NOT NULL,
                        contactPhone TEXT NOT NULL,
                        registrationNumber TEXT NOT NULL,
                        category TEXT NOT NULL,
                        verificationStatus TEXT NOT NULL,
                        escrowBalance REAL NOT NULL,
                        totalDeposited REAL NOT NULL,
                        totalSpentOnCampaigns REAL NOT NULL,
                        verifiedByAdminId TEXT,
                        verifiedAt INTEGER,
                        notes TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_advertisers_verificationStatus ON advertisers(verificationStatus)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_advertisers_contactEmail ON advertisers(contactEmail)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS campaigns (
                        id TEXT NOT NULL PRIMARY KEY,
                        advertiserId TEXT NOT NULL,
                        advertiserName TEXT NOT NULL,
                        title TEXT NOT NULL,
                        campaignType TEXT NOT NULL,
                        linkedTaskId TEXT,
                        grossDepositAmount REAL NOT NULL,
                        serviceFeeRate REAL NOT NULL,
                        serviceFeeAmount REAL NOT NULL,
                        rewardPoolAllocated REAL NOT NULL,
                        rewardPoolRemaining REAL NOT NULL,
                        rewardPoolSpent REAL NOT NULL,
                        targetSlots INTEGER NOT NULL,
                        completedSlots INTEGER NOT NULL,
                        fundingVerified INTEGER NOT NULL,
                        paymentReference TEXT NOT NULL,
                        status TEXT NOT NULL,
                        startDate INTEGER NOT NULL,
                        endDate INTEGER NOT NULL,
                        approvedByAdminId TEXT,
                        moderationNotes TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        FOREIGN KEY(advertiserId) REFERENCES advertisers(id) ON UPDATE CASCADE ON DELETE RESTRICT
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_campaigns_advertiserId ON campaigns(advertiserId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_campaigns_status ON campaigns(status)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_campaigns_linkedTaskId ON campaigns(linkedTaskId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS business_ledger (
                        id TEXT NOT NULL PRIMARY KEY,
                        category TEXT NOT NULL,
                        direction TEXT NOT NULL,
                        amount REAL NOT NULL,
                        referenceId TEXT NOT NULL,
                        campaignId TEXT,
                        advertiserId TEXT,
                        taskId TEXT,
                        userId TEXT,
                        description TEXT NOT NULL,
                        recordedByAdminId TEXT NOT NULL,
                        timestamp INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_business_ledger_category ON business_ledger(category)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_business_ledger_campaignId ON business_ledger(campaignId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_business_ledger_advertiserId ON business_ledger(advertiserId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_business_ledger_timestamp ON business_ledger(timestamp)")
            }
        }

        /**
         * Preserves all existing v8 user, wallet, task, submission, transaction, withdrawal,
         * advertiser, campaign, and ledger rows while adding Dual Launch sandbox isolation columns.
         */
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE advertisers ADD COLUMN ownerUserId TEXT")
                db.execSQL("ALTER TABLE tasks ADD COLUMN isDemoTask INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE wallets ADD COLUMN sandboxAvailableBalance REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE wallets ADD COLUMN sandboxPendingBalance REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE wallets ADD COLUMN sandboxTotalEarned REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE wallets ADD COLUMN sandboxTotalWithdrawn REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE task_submissions ADD COLUMN isSandbox INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE transactions ADD COLUMN isSandbox INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE withdrawals ADD COLUMN isSandbox INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "taskfree_production.db"
                )
                    .addMigrations(MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
                    .fallbackToDestructiveMigration()
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                INSTANCE?.let { populateInitialData(it) }
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                CoroutineScope(Dispatchers.IO).launch {
                    populateInitialData(instance)
                }
                instance
            }
        }

        suspend fun populateInitialData(db: AppDatabase) = withContext(Dispatchers.IO) {
            seedMutex.withLock {
                val now = System.currentTimeMillis()
                val existingDemoUser = db.userDao().getUserById("USR-DEMO-02")
                    ?: db.userDao().getUserByEmail("user@taskfree.ng")
                if (existingDemoUser != null) {
                    if (existingDemoUser.fullName != "Shurabil Suleiman" || existingDemoUser.fullName.contains("Chinedu", ignoreCase = true)) {
                        db.userDao().updateUser(existingDemoUser.copy(fullName = "Shurabil Suleiman", referralCode = "SHURABIL7"))
                        db.bankAccountDao().updateAccountNameByUserId(existingDemoUser.id, "Shurabil Suleiman")
                        db.submissionDao().updateUserFullNameByUserId(existingDemoUser.id, "Shurabil Suleiman")
                        db.withdrawalDao().updateUserNameByUserId(existingDemoUser.id, "Shurabil Suleiman")
                    }
                }

                if (db.userDao().getUserByEmail("admin@taskfree.ng") != null ||
                    db.userDao().getUserById("USR-ADMIN-01") != null
                ) {
                    ensureCoreSystemSettings(db)
                    ensureEasyAndSkillCatalogSeeded(db, now)
                    return@withContext
                }

                // 1. Seed Admin
                val adminSalt = SecurityUtils.generateSalt()
                val adminPassHash = SecurityUtils.hashPassword("Admin123#", adminSalt)
                val adminUser = UserEntity(
                    id = "USR-ADMIN-01",
                    fullName = "System Administrator",
                    email = "admin@taskfree.ng",
                    phone = "08012345678",
                    passwordHash = adminPassHash,
                    salt = adminSalt,
                    role = "admin",
                    referralCode = "ADMIN1",
                    status = "ACTIVE",
                    birthYear = 1990,
                    createdAt = now
                )
                db.userDao().insertUser(adminUser)
                db.walletDao().insertWallet(
                    WalletEntity(
                        userId = adminUser.id,
                        availableBalance = 50000.0,
                        pendingBalance = 0.0,
                        totalEarned = 50000.0,
                        totalWithdrawn = 0.0,
                        updatedAt = now
                    )
                )

                // 2. Seed Demo User
                val userSalt = SecurityUtils.generateSalt()
                val userPassHash = SecurityUtils.hashPassword("User123#", userSalt)
                val demoUser = UserEntity(
                    id = "USR-DEMO-02",
                    fullName = "Shurabil Suleiman",
                    email = "user@taskfree.ng",
                    phone = "08087654321",
                    passwordHash = userPassHash,
                    salt = userSalt,
                    role = "user",
                    referralCode = "SHURABIL7",
                    status = "ACTIVE",
                    kycVerified = true,
                    birthYear = 1998,
                    createdAt = now
                )
                db.userDao().insertUser(demoUser)
                db.walletDao().insertWallet(
                    WalletEntity(
                        userId = demoUser.id,
                        availableBalance = 3750.0,
                        pendingBalance = 850.0,
                        totalEarned = 6250.0,
                        totalWithdrawn = 2500.0,
                        updatedAt = now,
                        sandboxAvailableBalance = 1500.0,
                        sandboxPendingBalance = 0.0,
                        sandboxTotalEarned = 1500.0,
                        sandboxTotalWithdrawn = 0.0
                    )
                )

                // 3. Bank Account for Demo User
                db.bankAccountDao().insertBankAccount(
                    BankAccountEntity(
                        id = "BANK-01",
                        userId = demoUser.id,
                        bankName = "Kuda Bank",
                        accountNumber = "2001928374",
                        accountName = "Shurabil Suleiman",
                        bankCode = "090267",
                        isDefault = true,
                        createdAt = now
                    )
                )

                // 3b & 4. Seed Categories + Easy Tasks + Skill Tasks
                ensureEasyAndSkillCatalogSeeded(db, now)

                // 5. Initial Sample Submission
                val sampleSub = TaskSubmissionEntity(
                    id = "TF-SUB-90214",
                    taskId = "TSK-101",
                    taskTitle = "Nigerian Mobile Banking User Experience Survey",
                    userId = demoUser.id,
                    userFullName = demoUser.fullName,
                    userEmail = demoUser.email,
                    rewardAmount = 850.0,
                    startedAt = now - 3600000,
                    submittedAt = now - 3450000,
                    completionDurationSeconds = 150,
                    textAnswer = "I use OPay for daily transfers and GTBank for salary. OPay has 99.8% uptime with zero pending status glitches. The only recommendation is to add automated scheduled bill payments.",
                    proofAttachment = "screenshot_proof_survey_01.png",
                    notes = "Survey completed accurately with all 10 responses.",
                    status = "Under Review",
                    fraudFlagged = false
                )
                db.submissionDao().insertSubmission(sampleSub)

                // 6. Legitimate Ledger Transactions for Demo User
                db.transactionDao().insertTransaction(
                    TransactionEntity(
                        id = "TXN-INIT-00",
                        userId = demoUser.id,
                        type = "Task reward",
                        amount = 3750.0,
                        description = "Approved task reward: Market Price Research",
                        referenceId = "TXN-RWD-INIT-00",
                        status = "Completed",
                        createdAt = now - 172800000
                    )
                )
                db.transactionDao().insertTransaction(
                    TransactionEntity(
                        id = "TXN-INIT-01",
                        userId = demoUser.id,
                        type = "Task reward",
                        amount = 2500.0,
                        description = "Approved task reward: FinTech Usability Study",
                        referenceId = "TXN-RWD-INIT-01",
                        status = "Completed",
                        createdAt = now - 86400000
                    )
                )
                db.transactionDao().insertTransaction(
                    TransactionEntity(
                        id = "TXN-INIT-02",
                        userId = demoUser.id,
                        type = "Withdrawal",
                        amount = -2500.0,
                        description = "Payout to Kuda Bank (2001928374) - Shurabil Suleiman",
                        referenceId = "WD-10001",
                        status = "Completed",
                        createdAt = now - 43200000
                    )
                )

                // 6b. Legitimate Withdrawal Record matching TXN-INIT-02
                db.withdrawalDao().insertWithdrawal(
                    WithdrawalEntity(
                        id = "WD-10001",
                        userId = demoUser.id,
                        userName = demoUser.fullName,
                        bankName = "Kuda Bank",
                        accountNumber = "2001928374",
                        accountName = "Shurabil Suleiman",
                        bankCode = "090267",
                        amount = 2500.0,
                        fee = 0.0,
                        netAmount = 2500.0,
                        status = "Paid",
                        paymentReference = "NIBSS-KD-9920147",
                        requestedAt = now - 43200000,
                        processedBy = adminUser.id,
                        processedAt = now - 43000000
                    )
                )

                // 7. Initial Notifications
                db.notificationDao().insertNotification(
                    NotificationEntity(
                        id = "NOTIF-01",
                        userId = demoUser.id,
                        title = "Welcome to TASK FREE!",
                        message = "Explore Easy Tasks in Hausa & English or Skill Tasks. Verified task rewards are credited directly to your wallet.",
                        type = "SYSTEM",
                        createdAt = now
                    )
                )
                db.notificationDao().insertNotification(
                    NotificationEntity(
                        id = "NOTIF-02",
                        userId = demoUser.id,
                        title = "₦2,500 Withdrawal Paid Successfully",
                        message = "Your transfer to Kuda Bank (2001928374) for Shurabil Suleiman with reference NIBSS-KD-9920147 has been processed.",
                        type = "FINANCIAL",
                        createdAt = now - 43000000
                    )
                )

                ensureCoreSystemSettings(db)

                // 9. Initial Audit Log
                db.auditLogDao().insertAuditLog(
                    AuditLogEntity(
                        id = "AUD-INIT-01",
                        adminUserId = adminUser.id,
                        adminName = adminUser.fullName,
                        action = "SYSTEM_INITIALIZED",
                        targetEntity = "PLATFORM",
                        targetId = "SYS-01",
                        details = "Platform initialized with v7 schema, Easy Tasks, Hausa accessibility, Skill Tasks, and security parameters.",
                        timestamp = now
                    )
                )
            }
        }

        private suspend fun ensureEasyAndSkillCatalogSeeded(db: AppDatabase, now: Long) {
            val oneDayMs = 86400000L

            val categories = listOf(
                TaskCategoryEntity(id = "CAT-EASY", name = "Easy Tasks", description = "Accessible Hausa & English voice, video, photo & quiz tasks", iconName = "Bolt", sortOrder = 1),
                TaskCategoryEntity(id = "CAT-WATCH", name = "Watch & Earn", description = "Sponsored, educational & Hausa video tasks", iconName = "PlayCircle", sortOrder = 2),
                TaskCategoryEntity(id = "CAT-ANSWER", name = "Answer & Earn", description = "Simple Hausa & picture-based knowledge questions", iconName = "QuestionAnswer", sortOrder = 3),
                TaskCategoryEntity(id = "CAT-VOICE", name = "Voice Tasks", description = "Hausa voice reading and speech clarity recordings", iconName = "Mic", sortOrder = 4),
                TaskCategoryEntity(id = "CAT-PHOTO", name = "Photo Tasks", description = "Everyday product and object photography", iconName = "PhotoCamera", sortOrder = 5),
                TaskCategoryEntity(id = "CAT-SIMPLE-SURVEY", name = "Simple Surveys", description = "Short, safe consumer feedback surveys", iconName = "Poll", sortOrder = 6),
                TaskCategoryEntity(id = "CAT-GAMES", name = "Educational Games", description = "Picture matching, spot difference, and word quizzes", iconName = "Extension", sortOrder = 7),
                TaskCategoryEntity(id = "CAT-LISTEN", name = "Listen & Answer", description = "Short Hausa audio clips with spoken questions", iconName = "Headphones", sortOrder = 8),
                TaskCategoryEntity(id = "CAT-DATA", name = "Data Entry", description = "Price audits, contact validation, and catalog entries", iconName = "Keyboard", sortOrder = 9),
                TaskCategoryEntity(id = "CAT-TRANSLATE", name = "Translation", description = "Hausa, Yoruba, Igbo & English localization", iconName = "Translate", sortOrder = 10),
                TaskCategoryEntity(id = "CAT-DESIGN", name = "Graphic Design", description = "Posters, flyers, and social brand visuals", iconName = "Palette", sortOrder = 11),
                TaskCategoryEntity(id = "CAT-VIDEO-EDIT", name = "Video Editing", description = "Short reel cuts, captions, and visual polish", iconName = "Movie", sortOrder = 12),
                TaskCategoryEntity(id = "CAT-WRITING", name = "Writing", description = "Product copy, articles, and guides", iconName = "EditNote", sortOrder = 13),
                TaskCategoryEntity(id = "CAT-RESEARCH", name = "Online Research", description = "Field reviews, local business checks & market reports", iconName = "Search", sortOrder = 14),
                TaskCategoryEntity(id = "CAT-VA", name = "Virtual Assistance", description = "Scheduling, spreadsheet cleanup & inbox support", iconName = "SupportAgent", sortOrder = 15),
                TaskCategoryEntity(id = "CAT-SURVEY", name = "Surveys", description = "Market and user experience questionnaires", iconName = "Poll", sortOrder = 16),
                TaskCategoryEntity(id = "CAT-TESTING", name = "App Testing", description = "Mobile app usability diagnostics", iconName = "PhoneAndroid", sortOrder = 17)
            )
            categories.forEach { cat ->
                if (db.taskCategoryDao().getCategoryById(cat.id) == null) {
                    db.taskCategoryDao().insertCategory(cat)
                }
            }

            val seedTasks = listOf(
                // === SECTION 1: EASY TASKS (All 7 Subtypes) ===
                TaskEntity(
                    id = "TSK-EASY-WATCH-01",
                    title = "Watch & Earn: Hausa Digital Safety & Wallet Guide",
                    description = "Watch a 45-second Hausa educational clip on keeping your mobile wallet safe from PIN scammers, then answer 1 simple question.",
                    category = "Watch & Earn",
                    reward = 250.0,
                    totalSlots = 400,
                    completedSlots = 62,
                    deadline = now + (14 * oneDayMs),
                    requirements = "Watch at least 20 seconds and answer the 1-tap comprehension question.",
                    instructions = "1. Tap Play (or Listen in Low-Data Mode).\n2. Watch/listen until the timer completes.\n3. Pick the correct safety answer and submit.",
                    estimatedMinutes = 2,
                    minCompletionSeconds = 20,
                    requiredProofType = "VIDEO_QUIZ",
                    taskMode = TaskEntity.MODE_EASY,
                    easyTaskType = TaskEntity.EASY_WATCH_EARN,
                    hausaTitle = "Kalla & Samu: Kare Asusun Kuɗi da Wayar Salula",
                    hausaDescription = "Kalli gajeren bidiyon ilmantarwa na Hausa na dakika 45 kan yadda za a kare asusun kuɗi daga masu yaudara, sannan ka amsa tambaya guda 1.",
                    hausaInstructions = "1. Danna Play (ko saurari murya a Low-Data Mode).\n2. Kalla har zuwa ƙarshen lokaci.\n3. Zaɓi amsar gaskiya ka aika.",
                    hausaAudioScript = "Barka da zuwa wannan aiki mai sauƙi. Danna maballin bidiyo domin kallon darasin kare lambar sirri, sannan ka amsa tambayar ƙasa.",
                    illustrationKey = "watch",
                    videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
                    videoDurationSeconds = 45,
                    dataUsageMb = 1.4,
                    sponsorName = "Arewa Digital Literacy Initiative",
                    fundingSource = "Verified Education Grant Pool",
                    rewardBudgetTotal = 100000.0,
                    rewardBudgetRemaining = 84500.0,
                    approvalConditions = "Requires 20s verified watch time + correct comprehension choice.",
                    minAgeRequired = 16,
                    interactivePayloadJson = EasyTaskPayloadParser.encode(
                        EasyTaskInteractiveData(
                            questionEn = "Should you ever share your wallet PIN or OTP with anyone claiming to be support?",
                            questionHa = "Shin ya kamata ka taɓa ba wani lambar sirri (PIN) ko OTP?",
                            optionsEn = listOf("Yes, share with callers", "No, never share PIN or OTP with anyone", "Post it on social media"),
                            optionsHa = listOf("Eh, a ba mai kira", "A'a, kada a taɓa ba kowa PIN ko OTP", "A saka a shafin sada zumunta"),
                            correctOptionIndex = 1
                        )
                    ),
                    createdAt = now - 5000
                ),
                TaskEntity(
                    id = "TSK-EASY-ANSWER-01",
                    title = "Answer & Earn: Everyday Picture & Hausa Knowledge",
                    description = "Look at the picture clue and answer a simple Hausa/English everyday question. No reading or formal schooling required when using audio!",
                    category = "Answer & Earn",
                    reward = 200.0,
                    totalSlots = 500,
                    completedSlots = 110,
                    deadline = now + (14 * oneDayMs),
                    requirements = "Listen or read the question and pick the matching answer.",
                    instructions = "1. Tap the speaker icon to hear the question in Hausa.\n2. Look at the picture card.\n3. Tap your answer and submit.",
                    estimatedMinutes = 2,
                    minCompletionSeconds = 10,
                    requiredProofType = "QUIZ",
                    taskMode = TaskEntity.MODE_EASY,
                    easyTaskType = TaskEntity.EASY_ANSWER_EARN,
                    hausaTitle = "Amsa & Samu: Tambayar Hoto da Ilimin Yau da Kullum",
                    hausaDescription = "Duba hoto ko saurari tambaya mai sauƙi da Hausa, sannan ka zaɓi amsa guda ɗaya.",
                    hausaInstructions = "1. Danna alamar lasifikar murya don jin tambaya.\n2. Duba hoton da ke ƙasa.\n3. Zaɓi amsarka ka danna Aika.",
                    hausaAudioScript = "Tambaya mai sauƙi: Wane kayan abinci ake amfani da shi wajen dafa tuwon shinkafa a gida?",
                    illustrationKey = "photo",
                    dataUsageMb = 0.1,
                    sponsorName = "Kano Agri-Market Insights",
                    fundingSource = "Sponsor Research Budget",
                    rewardBudgetTotal = 100000.0,
                    rewardBudgetRemaining = 78000.0,
                    approvalConditions = "Correct answer verified automatically + admin audit.",
                    minAgeRequired = 15,
                    interactivePayloadJson = EasyTaskPayloadParser.encode(
                        EasyTaskInteractiveData(
                            questionEn = "Which grain is traditionally used to cook Tuwon Shinkafa?",
                            questionHa = "Wane irin hatsi ake amfani da shi wajen dafa Tuwon Shinkafa?",
                            optionsEn = listOf("Rice (Shinkafa)", "Cassava (Rogo)", "Watermelon (Kankana)"),
                            optionsHa = listOf("Shinkafa (Rice)", "Rogo (Cassava)", "Kankana (Watermelon)"),
                            correctOptionIndex = 0,
                            pictureHintEmoji = "🍚🌾"
                        )
                    ),
                    createdAt = now - 6000
                ),
                TaskEntity(
                    id = "TSK-EASY-VOICE-01",
                    title = "Voice Task: Read Short Hausa Greeting Aloud",
                    description = "Help improve Hausa voice accessibility by clearly reading 1 short Hausa sentence into your microphone (3–8 seconds).",
                    category = "Voice Tasks",
                    reward = 350.0,
                    totalSlots = 300,
                    completedSlots = 48,
                    deadline = now + (10 * oneDayMs),
                    requirements = "Clear audible voice recording at least 3 seconds long in a quiet spot.",
                    instructions = "1. Listen to the example if needed.\n2. Allow microphone access and tap Record.\n3. Read the Hausa sentence clearly, then stop and submit.",
                    estimatedMinutes = 2,
                    minCompletionSeconds = 12,
                    requiredProofType = "VOICE_AUDIO",
                    taskMode = TaskEntity.MODE_EASY,
                    easyTaskType = TaskEntity.EASY_VOICE_TASK,
                    hausaTitle = "Aikin Murya: Karanta Gajeriyar Jimlar Hausa",
                    hausaDescription = "Taimaka wajen inganta fasahar muryar Hausa ta hanyar karanta gajeriyar jimla cikin nutsuwa na dakika 3 zuwa 8.",
                    hausaInstructions = "1. Danna Saurara idan kana son jin misali.\n2. Bada izinin makirufo ka danna Naɗi Murya.\n3. Karanta jimlar a sarari sannan ka aika.",
                    hausaAudioScript = "Ka karanta wannan jimla a fili: Sannu da zuwa TASK FREE, ina fatan kana lafiya yau.",
                    illustrationKey = "voice",
                    dataUsageMb = 0.15,
                    sponsorName = "Arewa Speech Accessibility Lab",
                    fundingSource = "Authorized Language Dataset Pool",
                    rewardBudgetTotal = 105000.0,
                    rewardBudgetRemaining = 88200.0,
                    approvalConditions = "Audio must be clear, >= 3 seconds, and match the Hausa prompt.",
                    minAgeRequired = 16,
                    interactivePayloadJson = EasyTaskPayloadParser.encode(
                        EasyTaskInteractiveData(
                            voiceSentenceHa = "Sannu da zuwa TASK FREE, ina fatan kana lafiya yau.",
                            voiceSentenceEn = "Read aloud in Hausa: 'Sannu da zuwa TASK FREE, ina fatan kana lafiya yau.' (Welcome to TASK FREE, I hope you are well today.)"
                        )
                    ),
                    createdAt = now - 7000
                ),
                TaskEntity(
                    id = "TSK-EASY-PHOTO-01",
                    title = "Photo Task: Everyday Household Product Packaging",
                    description = "Select or snap a privacy-safe photo of an everyday food pack or beverage bottle (no people, faces, or ID cards) and pick its product type.",
                    category = "Photo Tasks",
                    reward = 400.0,
                    totalSlots = 250,
                    completedSlots = 31,
                    deadline = now + (12 * oneDayMs),
                    requirements = "Photo must show only a common retail item with NO faces, ID cards, or private addresses.",
                    instructions = "1. Tap 'Select Photo' using Android Photo Picker.\n2. Pick the matching product category.\n3. Confirm privacy check and submit.",
                    estimatedMinutes = 3,
                    minCompletionSeconds = 15,
                    requiredProofType = "PHOTO",
                    taskMode = TaskEntity.MODE_EASY,
                    easyTaskType = TaskEntity.EASY_PHOTO_TASK,
                    hausaTitle = "Aikin Hoto: Ɗaukar Hoton Kayan Amfani na Yau da Kullum",
                    hausaDescription = "Zaɓi hoton kwalbar ruwa, kayan abinci, ko kayan masarufi (banda fuskar mutum ko katin shaida) sannan ka raba shi zuwa rukuni.",
                    hausaInstructions = "1. Danna Zaɓi Hoto daga wayarka.\n2. Zaɓi nau'in kayan da ke hoton.\n3. Tabbatar babu fuskar mutum ko sirri sannan ka aika.",
                    hausaAudioScript = "Zaɓi hoton kwalba, gwangwani, ko fakitin abinci mai tsabta. Kada a saka hoton mutum ko katin shaida.",
                    illustrationKey = "photo",
                    dataUsageMb = 0.35,
                    sponsorName = "Naija Retail Shelf Audit",
                    fundingSource = "Authorized Merchant Research Pool",
                    rewardBudgetTotal = 100000.0,
                    rewardBudgetRemaining = 87600.0,
                    approvalConditions = "Clear item photo, correct category label, zero PII/faces.",
                    minAgeRequired = 18,
                    interactivePayloadJson = EasyTaskPayloadParser.encode(
                        EasyTaskInteractiveData(
                            questionEn = "Which everyday category best describes the product in your photo?",
                            questionHa = "Wane rukuni ya fi dacewa da kayan da ke cikin hotonka?",
                            optionsEn = listOf("Beverage / Water Bottle", "Packaged Food / Grain", "Soap / Household Care", "Fruit / Fresh Produce"),
                            optionsHa = listOf("Abin Sha / Kwalbar Ruwa", "Abinci a Fakiti / Hatsi", "Sabulu / Kayan Tsabta", "Ya'yan Itatuwa / Kayan Miya"),
                            correctOptionIndex = -1,
                            pictureHintEmoji = "🧺🥛🍅"
                        )
                    ),
                    createdAt = now - 8000
                ),
                TaskEntity(
                    id = "TSK-EASY-SURVEY-01",
                    title = "Simple Survey: Mobile Network & Data Affordability",
                    description = "Answer 1 quick non-sensitive feedback question about which mobile data bundle size works best for you.",
                    category = "Simple Surveys",
                    reward = 200.0,
                    totalSlots = 600,
                    completedSlots = 185,
                    deadline = now + (10 * oneDayMs),
                    requirements = "Select the option that reflects your honest daily preference.",
                    instructions = "1. Listen or read the short question.\n2. Tap one option.\n3. Add an optional 1-line comment and submit.",
                    estimatedMinutes = 2,
                    minCompletionSeconds = 10,
                    requiredProofType = "QUIZ",
                    taskMode = TaskEntity.MODE_EASY,
                    easyTaskType = TaskEntity.EASY_SIMPLE_SURVEY,
                    hausaTitle = "Tambaya Mai Sauƙi: Tsarin Data da Wayar Salula",
                    hausaDescription = "Amsa gajeriyar tambaya 1 kan irin tsarin data da ya fi sauƙi da dacewa da kai a kullum.",
                    hausaInstructions = "1. Saurari ko karanta tambayar.\n2. Zaɓi amsa guda ɗaya.\n3. Aika don dubawa.",
                    hausaAudioScript = "Wane irin tsarin data ka fi amfani da shi a wayarka? Zaɓi ɗaya daga cikin zaɓuɓɓukan da ke ƙasa.",
                    illustrationKey = "photo",
                    dataUsageMb = 0.08,
                    sponsorName = "Northern Telecom Consumer Panel",
                    fundingSource = "Consumer Feedback Grant",
                    rewardBudgetTotal = 120000.0,
                    rewardBudgetRemaining = 83000.0,
                    approvalConditions = "Honest selection completed cleanly without spam.",
                    minAgeRequired = 16,
                    interactivePayloadJson = EasyTaskPayloadParser.encode(
                        EasyTaskInteractiveData(
                            questionEn = "Which type of internet data plan do you prefer most?",
                            questionHa = "Wane irin tsarin data ka fi amfani da shi a waya?",
                            optionsEn = listOf("Small Daily Bundles (₦100–₦300)", "Weekly Bundles", "Monthly Plans", "Only Wi-Fi / Low-Data"),
                            optionsHa = listOf("Ƙananan Data na Kullum (₦100–₦300)", "Data na Mako-mako", "Data na Wata-wata", "Wi-Fi ko Yanayin Rage Data"),
                            correctOptionIndex = -1
                        )
                    ),
                    createdAt = now - 9000
                ),
                TaskEntity(
                    id = "TSK-EASY-GAME-01",
                    title = "Educational Game: Hausa–English Picture Matching",
                    description = "Play a fun picture and word matching game! Match 3 everyday Hausa words with their picture & English meaning to earn a reward.",
                    category = "Educational Games",
                    reward = 300.0,
                    totalSlots = 400,
                    completedSlots = 94,
                    deadline = now + (15 * oneDayMs),
                    requirements = "Match all 3 pairs correctly inside the interactive game.",
                    instructions = "1. Tap a Hausa card on the left.\n2. Tap the matching English + picture card on the right.\n3. Match all 3 pairs and submit!",
                    estimatedMinutes = 3,
                    minCompletionSeconds = 12,
                    requiredProofType = "GAME",
                    taskMode = TaskEntity.MODE_EASY,
                    easyTaskType = TaskEntity.EASY_EDUCATIONAL_GAME,
                    hausaTitle = "Wasan Ilmantarwa: Haɗa Hotuna da Kalmomin Hausa",
                    hausaDescription = "Yi wasan haɗa kalmomin Hausa guda 3 da hotuna da ma'anarsu don ƙara ilimi da samun lada.",
                    hausaInstructions = "1. Taɓa kalmar Hausa a gefen hagu.\n2. Taɓa hoto mai dacewa a gefen dama.\n3. Kammala duka 3 sannan ka aika!",
                    hausaAudioScript = "Wasan haɗa hoto da kalma. Haɗa Ruwa, Littafi, da Waya da hotunansu da ke gefen dama.",
                    illustrationKey = "games",
                    dataUsageMb = 0.1,
                    sponsorName = "Hausa Literacy Champions",
                    fundingSource = "Educational Outreach Fund",
                    rewardBudgetTotal = 120000.0,
                    rewardBudgetRemaining = 91800.0,
                    approvalConditions = "Complete all 3 picture-word matches accurately.",
                    minAgeRequired = 14,
                    interactivePayloadJson = EasyTaskPayloadParser.encode(
                        EasyTaskInteractiveData(
                            questionEn = "Match each Hausa word to its picture & meaning:",
                            questionHa = "Haɗa kowace kalmar Hausa da hotonta:",
                            matchingPairs = listOf(
                                "Ruwa" to "💧 Water",
                                "Littafi" to "📖 Book",
                                "Kasuwa" to "🛒 Market"
                            ),
                            differenceHintEn = "Bonus Tip: Spot the odd symbol out in every market row!",
                            differenceHintHa = "Shawara: Duba alamar kowace kalma a hankali."
                        )
                    ),
                    createdAt = now - 9500
                ),
                TaskEntity(
                    id = "TSK-EASY-LISTEN-01",
                    title = "Listen & Answer: Short Hausa Audio Story",
                    description = "Tap Listen to hear a short Hausa market story, then select the correct answer. Built especially for non-readers!",
                    category = "Listen & Answer",
                    reward = 250.0,
                    totalSlots = 450,
                    completedSlots = 72,
                    deadline = now + (14 * oneDayMs),
                    requirements = "Listen to the Hausa audio clip and select the right answer.",
                    instructions = "1. Tap the green Play Audio button.\n2. Listen carefully to the Hausa clip.\n3. Tap the matching answer button.",
                    estimatedMinutes = 2,
                    minCompletionSeconds = 12,
                    requiredProofType = "AUDIO_QUIZ",
                    taskMode = TaskEntity.MODE_EASY,
                    easyTaskType = TaskEntity.EASY_LISTEN_ANSWER,
                    hausaTitle = "Saurara & Amsa: Gajeren Labarin Hausa na Murya",
                    hausaDescription = "Danna maballin sauraro domin jin gajeren labarin Hausa, sannan ka zaɓi amsar gaskiya.",
                    hausaInstructions = "1. Danna Saurari Murya.\n2. Ji labarin da kyau.\n3. Zaɓi amsar gaskiya ka aika.",
                    hausaAudioScript = "Labarin Murya: Musa ya je kasuwa da safe, ya sayi mangwaro guda biyar akan naira ɗari biyar, sannan ya koma gida lafiya.",
                    illustrationKey = "voice",
                    dataUsageMb = 0.05,
                    sponsorName = "Arewa Community Radio Network",
                    fundingSource = "Audio Literacy Grant",
                    rewardBudgetTotal = 112500.0,
                    rewardBudgetRemaining = 94500.0,
                    approvalConditions = "Must play audio prompt and pick the verified answer.",
                    minAgeRequired = 14,
                    interactivePayloadJson = EasyTaskPayloadParser.encode(
                        EasyTaskInteractiveData(
                            questionEn = "Based on the Hausa audio clip, what fruit did Musa buy at the market?",
                            questionHa = "Daga labarin da ka saurara, me Musa ya saya a kasuwa?",
                            optionsEn = listOf("5 Mangoes (Mangwaro)", "2 Pineapples (Abarba)", "10 Bananas (Ayaba)"),
                            optionsHa = listOf("Mangwaro guda 5", "Abarba guda 2", "Ayaba guda 10"),
                            correctOptionIndex = 0,
                            listenAudioScriptHa = "Labarin Murya: Musa ya je kasuwa da safe, ya sayi mangwaro guda biyar akan naira ɗari biyar, sannan ya koma gida lafiya.",
                            listenAudioScriptEn = "Audio Story: Musa went to the market in the morning, bought five mangoes for 500 Naira, and returned home safely.",
                            pictureHintEmoji = "🥭🎧"
                        )
                    ),
                    createdAt = now - 10000
                ),

                // === SECTION 2: SKILL TASKS (All Requested Professional Categories + Existing Core Tasks) ===
                TaskEntity(
                    id = "TSK-101",
                    title = "Nigerian Mobile Banking User Experience Survey",
                    description = "Answer 10 short questions regarding transaction speed, USSD reliability, and customer service satisfaction of your primary Nigerian bank (OPay, GTBank, Zenith, Access).",
                    category = "Surveys",
                    reward = 850.0,
                    totalSlots = 500,
                    completedSlots = 142,
                    deadline = now + (3 * oneDayMs),
                    requirements = "1. Must reside in Nigeria\n2. Must actively use at least one Nigerian bank or fintech app\n3. Provide detailed 2-sentence response for question #10",
                    estimatedMinutes = 6,
                    minCompletionSeconds = 45,
                    requiredProofType = "TEXT",
                    taskMode = TaskEntity.MODE_SKILL,
                    hausaTitle = "Binciken Ra'ayi: Aikin Bankunan Wayar Salula a Najeriya",
                    hausaDescription = "Amsa tambayoyi 10 kan saurin tura kuɗi da ingancin sabis na bankinka (OPay, GTBank, Zenith, Access).",
                    hausaInstructions = "1. Kasance mazaunin Najeriya.\n2. Yi amfani da akalla banki ko manhajar kuɗi guda ɗaya.\n3. Rubuta cikakken bayani na jimloli 2.",
                    illustrationKey = "photo",
                    dataUsageMb = 0.2,
                    sponsorName = "FinTech UX Benchmark NG",
                    rewardBudgetTotal = 425000.0,
                    rewardBudgetRemaining = 304300.0,
                    approvalConditions = "Detailed banking experience answers + valid app screenshot.",
                    createdAt = now - 200000
                ),
                TaskEntity(
                    id = "TSK-102",
                    title = "Local Market Commodity Price Data Entry",
                    description = "Submit verified retail prices for common staples (50kg bag of local rice, 5L vegetable oil, carton of noodles) from a local open market in your vicinity.",
                    category = "Data Entry",
                    reward = 1200.0,
                    totalSlots = 250,
                    completedSlots = 68,
                    deadline = now + (5 * oneDayMs),
                    requirements = "1. Minimum 5 grocery items with unit and price in Naira\n2. Specify market location (e.g. Mile 12, Bodija, Wuse)\n3. Clear readable input with no duplicates",
                    estimatedMinutes = 8,
                    minCompletionSeconds = 60,
                    requiredProofType = "TEXT",
                    taskMode = TaskEntity.MODE_SKILL,
                    hausaTitle = "Shigar da Bayanai: Farashin Kayan Abinci a Kasuwa",
                    hausaDescription = "Tattara farashin kayan masarufi (buhun shinkafa, man girki, taliya) daga kasuwar kusa da kai.",
                    hausaInstructions = "1. Rubuta akalla kayan abinci 5 da farashinsu a Naira.\n2. Faɗi sunan kasuwar.\n3. Ka tabbatar bayanan sun fito fili.",
                    illustrationKey = "photo",
                    dataUsageMb = 0.2,
                    sponsorName = "Naija Price Index",
                    rewardBudgetTotal = 300000.0,
                    rewardBudgetRemaining = 218400.0,
                    approvalConditions = "Minimum 5 valid grocery items with verified local market name.",
                    createdAt = now - 180000
                ),
                TaskEntity(
                    id = "TSK-103",
                    title = "E-Commerce App Usability & Checkout Testing",
                    description = "Test an upcoming Nigerian online fashion marketplace app build. Search for an item, add to bag, proceed to payment preview screen, and document any bugs or layout glitches.",
                    category = "App Testing",
                    reward = 1500.0,
                    totalSlots = 100,
                    completedSlots = 35,
                    deadline = now + (2 * oneDayMs),
                    requirements = "1. Test on Android device (Android 10+)\n2. Note device model & OS version\n3. Upload screenshot of order review screen\n4. Report any lag, crash, or UI misalignment",
                    estimatedMinutes = 12,
                    minCompletionSeconds = 90,
                    requiredProofType = "SCREENSHOT_TEXT",
                    taskMode = TaskEntity.MODE_SKILL,
                    hausaTitle = "Gwada Manhaja: Tsarin Siyayya da Biya",
                    hausaDescription = "Gwada sabuwar manhajar kasuwanci ta waya, duba yadda take aiki ka rubuta duk wata matsala da ka gani.",
                    hausaInstructions = "1. Yi gwaji a wayar Android.\n2. Rubuta sunan wayarka.\n3. Ɗora hoton allon gwaji da cikakken rahoto.",
                    illustrationKey = "guide",
                    dataUsageMb = 0.6,
                    sponsorName = "KasuwaTech QA Lab",
                    rewardBudgetTotal = 150000.0,
                    rewardBudgetRemaining = 97500.0,
                    approvalConditions = "Clear device diagnostics + screenshot attachment.",
                    createdAt = now - 150000
                ),
                TaskEntity(
                    id = "TSK-SKILL-TRANS-01",
                    title = "Translation: English to Natural Hausa Health Flyer",
                    description = "Translate a 4-sentence community clean-water hygiene message from English into clear, everyday Hausa suitable for radio broadcast.",
                    category = "Translation",
                    reward = 1400.0,
                    totalSlots = 120,
                    completedSlots = 18,
                    deadline = now + (7 * oneDayMs),
                    requirements = "Accurate, natural Hausa grammar without machine-translation errors.",
                    instructions = "Translate: 'Boil or filter drinking water before storage. Wash hands with soap after using the restroom and before preparing meals.'",
                    estimatedMinutes = 10,
                    minCompletionSeconds = 60,
                    requiredProofType = "TEXT",
                    taskMode = TaskEntity.MODE_SKILL,
                    hausaTitle = "Fassara: Turanci zuwa Hausa mai Kyau (Takardar Lafiya)",
                    hausaDescription = "Fassara gajeren saƙon tsaftar ruwan sha daga Turanci zuwa Hausa mai sauƙin fahimta.",
                    hausaInstructions = "Fassara: 'A tafasa ko a tace ruwan sha kafin a ajiye. A wanke hannu da sabulu bayan fitowa daga banɗaki da kafin dafa abinci.'",
                    illustrationKey = "voice",
                    dataUsageMb = 0.1,
                    sponsorName = "Sahel Public Health Media",
                    rewardBudgetTotal = 168000.0,
                    rewardBudgetRemaining = 142800.0,
                    approvalConditions = "Fluent human Hausa translation matching all original facts.",
                    createdAt = now - 135000
                ),
                TaskEntity(
                    id = "TSK-SKILL-DESIGN-01",
                    title = "Graphic Design: Local Bakery WhatsApp Promo Card",
                    description = "Design a clean square promo graphic (1080x1080) advertising fresh daily bread & pastries for a Kano neighborhood bakery.",
                    category = "Graphic Design",
                    reward = 2200.0,
                    totalSlots = 40,
                    completedSlots = 9,
                    deadline = now + (6 * oneDayMs),
                    requirements = "High contrast layout, readable typography, export PNG/JPG proof.",
                    instructions = "Include bakery headline 'Fresh Golden Bread Daily', clear price badge, and upload preview image.",
                    estimatedMinutes = 20,
                    minCompletionSeconds = 90,
                    requiredProofType = "SCREENSHOT_TEXT",
                    taskMode = TaskEntity.MODE_SKILL,
                    hausaTitle = "Zane (Graphic Design): Tallan Gidan Burodi",
                    hausaDescription = "Zana kyakkyawan hoton talla na shafin WhatsApp ga gidan burodi.",
                    hausaInstructions = "Saka rubutun talla a sarari ka ɗora hoton zanen da ka yi.",
                    illustrationKey = "games",
                    dataUsageMb = 0.8,
                    sponsorName = "Northern SME Creative Studio",
                    rewardBudgetTotal = 88000.0,
                    rewardBudgetRemaining = 68200.0,
                    approvalConditions = "Original high-contrast design preview attached.",
                    createdAt = now - 125000
                ),
                TaskEntity(
                    id = "TSK-SKILL-VIDEO-01",
                    title = "Video Editing: 30s Vertical Reel Subtitles (Hausa)",
                    description = "Create synchronized Hausa/English subtitle script timestamps and edit plan for a 30-second small-business product showcase reel.",
                    category = "Video Editing",
                    reward = 2500.0,
                    totalSlots = 50,
                    completedSlots = 11,
                    deadline = now + (8 * oneDayMs),
                    requirements = "Provide frame/timestamp breakdown (0:00–0:30) and exported proof screenshot.",
                    instructions = "Outline cuts, color balance, and Hausa caption timing for a 30s vertical video.",
                    estimatedMinutes = 20,
                    minCompletionSeconds = 90,
                    requiredProofType = "SCREENSHOT_TEXT",
                    taskMode = TaskEntity.MODE_SKILL,
                    hausaTitle = "Gyaran Bidiyo: Rubutun Hausa a Kan Gajeren Bidiyo",
                    hausaDescription = "Shirya tsarin gyara da rubutun fassarar Hausa na gajeren bidiyon talla na dakika 30.",
                    hausaInstructions = "Rubuta lokutan da rubutu zai fito (0:00-0:30) ka ɗora hoton aikin gyaran.",
                    illustrationKey = "watch",
                    dataUsageMb = 1.2,
                    sponsorName = "Kaduna Creator Guild",
                    rewardBudgetTotal = 125000.0,
                    rewardBudgetRemaining = 97500.0,
                    approvalConditions = "Complete timestamped subtitle list + timeline proof.",
                    createdAt = now - 115000
                ),
                TaskEntity(
                    id = "TSK-SKILL-WRITE-01",
                    title = "Writing: 150-Word Small Business Savings Guide",
                    description = "Write a practical, jargon-free 150-word guide explaining how market traders can separate daily capital from profit.",
                    category = "Writing",
                    reward = 1300.0,
                    totalSlots = 80,
                    completedSlots = 24,
                    deadline = now + (9 * oneDayMs),
                    requirements = "Minimum 120 original words, bulleted takeaways, no copied AI boilerplate.",
                    instructions = "Write 3 actionable steps for separating business cash and personal expenses.",
                    estimatedMinutes = 12,
                    minCompletionSeconds = 75,
                    requiredProofType = "TEXT",
                    taskMode = TaskEntity.MODE_SKILL,
                    hausaTitle = "Rubutu: Jagoran Adana Ribar Kasuwanci ga 'Yan Kasuwa",
                    hausaDescription = "Rubuta gajeren bayani mai kalmomi 150 kan yadda ɗan kasuwa zai raba uwar kuɗi da riba.",
                    hausaInstructions = "Rubuta matakai 3 masu amfani da misalan gaskiya.",
                    illustrationKey = "guide",
                    dataUsageMb = 0.1,
                    sponsorName = "MSME Finance Digest",
                    rewardBudgetTotal = 104000.0,
                    rewardBudgetRemaining = 72800.0,
                    approvalConditions = "Original 120+ words with clear business examples.",
                    createdAt = now - 105000
                ),
                TaskEntity(
                    id = "TSK-104",
                    title = "Online Research: Renewable Solar Energy Adoption Study",
                    description = "Academic micro-research project studying home inverter and solar kit usage across Nigerian households. Document local solar pricing and daily grid hours.",
                    category = "Online Research",
                    reward = 950.0,
                    totalSlots = 300,
                    completedSlots = 89,
                    deadline = now + (4 * oneDayMs),
                    requirements = "1. State average daily grid electricity hours in your area\n2. Estimate monthly fuel costs vs solar savings\n3. Provide 3-sentence research summary",
                    estimatedMinutes = 7,
                    minCompletionSeconds = 40,
                    requiredProofType = "TEXT",
                    taskMode = TaskEntity.MODE_SKILL,
                    hausaTitle = "Bincike: Amfani da Wutar Rana (Solar) a Gidaje",
                    hausaDescription = "Bayyana yadda mutane ke amfani da wutar solar ko janareta a yankinku da farashin su.",
                    hausaInstructions = "1. Faɗi awannin wuta a rana.\n2. Kwatanta kuɗin man fetur da solar.\n3. Rubuta taƙaitaccen bayani.",
                    illustrationKey = "photo",
                    dataUsageMb = 0.25,
                    sponsorName = "GreenGrid Energy Research",
                    rewardBudgetTotal = 285000.0,
                    rewardBudgetRemaining = 200450.0,
                    approvalConditions = "Complete 3-sentence quantitative power source summary.",
                    createdAt = now - 95000
                ),
                TaskEntity(
                    id = "TSK-SKILL-VA-01",
                    title = "Virtual Assistance: Categorize 10 Store Inquiries",
                    description = "Organize 10 customer messages into 'Order Status', 'Refund Request', or 'Product Question' with polite suggested reply drafts.",
                    category = "Virtual Assistance",
                    reward = 1100.0,
                    totalSlots = 150,
                    completedSlots = 39,
                    deadline = now + (6 * oneDayMs),
                    requirements = "Polite tone, clear tags, accurate response summary.",
                    instructions = "Tag 3 sample messages (late parcel, wrong size exchange, delivery fee inquiry) and write brief professional replies.",
                    estimatedMinutes = 8,
                    minCompletionSeconds = 45,
                    requiredProofType = "TEXT",
                    taskMode = TaskEntity.MODE_SKILL,
                    hausaTitle = "Mataimakin Aiki: Tsara Saƙonnin Abokan Ciniki",
                    hausaDescription = "Raba saƙonnin abokan ciniki zuwa rukuni da rubuta amsa cikin ladabi.",
                    hausaInstructions = "Raba misalan saƙonni guda 3 ka rubuta amsoshi masu kyau.",
                    illustrationKey = "guide",
                    dataUsageMb = 0.15,
                    sponsorName = "Zaria Commerce Hub",
                    rewardBudgetTotal = 165000.0,
                    rewardBudgetRemaining = 122100.0,
                    approvalConditions = "All 3 inquiries tagged + polite sample replies.",
                    createdAt = now - 85000
                ),
                // === DUAL LAUNCH MODE 1: CLEARLY LABELED [TEST ONLY] DEMO TASKS ===
                TaskEntity(
                    id = "TSK-DEMO-SANDBOX-01",
                    title = "[TEST ONLY] Demo Survey: Platform Usability Walkthrough",
                    description = "DEMO TASK (TEST ONLY): Test the TASK FREE submission and verification workflow safely. Sandbox rewards stay in your non-withdrawable TEST ONLY balance.",
                    category = "Simple Surveys",
                    reward = 500.0,
                    totalSlots = 999,
                    completedSlots = 12,
                    deadline = now + (30 * oneDayMs),
                    requirements = "Select one option below to test submission and sandbox reward verification.",
                    instructions = "1. Pick an option to evaluate the onboarding flow.\n2. Submit to see your TEST ONLY pending balance update.",
                    estimatedMinutes = 2,
                    minCompletionSeconds = 8,
                    requiredProofType = "QUIZ",
                    taskMode = TaskEntity.MODE_EASY,
                    easyTaskType = TaskEntity.EASY_SIMPLE_SURVEY,
                    hausaTitle = "[TEST ONLY] Aikin Gwaji: Binciken Sauƙin Amfani da Manhaja",
                    hausaDescription = "AIKIN GWAJI (TEST ONLY): Gwada yadda ake tura aiki da samun ladan gwaji. Kuɗin gwaji ba sa cirewa zuwa banki.",
                    hausaInstructions = "1. Zaɓi amsa guda ɗaya.\n2. Danna Aika don gwada tsarin.",
                    hausaAudioScript = "Wannan aikin gwaji ne kawai (TEST ONLY) domin gwada tsarin manhaja.",
                    illustrationKey = "guide",
                    dataUsageMb = 0.05,
                    sponsorName = "TASK FREE Sandbox (TEST ONLY)",
                    fundingSource = "Simulated Sandbox Pool (TEST ONLY — Non-Withdrawable)",
                    rewardBudgetTotal = 0.0,
                    rewardBudgetRemaining = 0.0,
                    approvalConditions = "TEST ONLY: Admin approval credits Sandbox Testing Balance only.",
                    minAgeRequired = 13,
                    interactivePayloadJson = EasyTaskPayloadParser.encode(
                        EasyTaskInteractiveData(
                            questionEn = "[TEST ONLY] How clear was the TASK FREE onboarding and Hausa/English toggle?",
                            questionHa = "[TEST ONLY] Yaya kake ganin sauƙin amfani da TASK FREE da zaɓin Hausa/Turanci?",
                            optionsEn = listOf("Very clear and easy to follow", "Clear, minor tips helpful", "Need more audio prompts"),
                            optionsHa = listOf("Yana da sauƙi sosai", "Yana da kyau sosai", "Ina buƙatar ƙarin bayanin murya"),
                            correctOptionIndex = -1
                        )
                    ),
                    isDemoTask = true,
                    createdAt = now - 2000
                ),
                TaskEntity(
                    id = "TSK-DEMO-SANDBOX-02",
                    title = "[TEST ONLY] Demo App Testing: End-to-End Proof Check",
                    description = "DEMO TASK (TEST ONLY): Submit sample UI diagnostic notes to test Admin Verification & Sandbox Ledger logging without using real advertiser funds.",
                    category = "App Testing",
                    reward = 750.0,
                    totalSlots = 999,
                    completedSlots = 8,
                    deadline = now + (30 * oneDayMs),
                    requirements = "Provide a brief test diagnostic note describing screen clarity.",
                    instructions = "1. Enter sample test notes.\n2. Submit to credit TEST ONLY pending balance.",
                    estimatedMinutes = 3,
                    minCompletionSeconds = 10,
                    requiredProofType = "TEXT",
                    taskMode = TaskEntity.MODE_SKILL,
                    hausaTitle = "[TEST ONLY] Aikin Gwaji: Duba Ingancin Manhaja",
                    hausaDescription = "AIKIN GWAJI (TEST ONLY): Rubuta gajeren rahoton gwaji don gwada asusun gwaji (TEST ONLY).",
                    hausaInstructions = "1. Rubuta bayanin gwaji.\n2. Tura don gani a tarihin gwaji.",
                    illustrationKey = "guide",
                    dataUsageMb = 0.1,
                    sponsorName = "TASK FREE QA Sandbox (TEST ONLY)",
                    fundingSource = "Simulated Sandbox Pool (TEST ONLY — Non-Withdrawable)",
                    rewardBudgetTotal = 0.0,
                    rewardBudgetRemaining = 0.0,
                    approvalConditions = "TEST ONLY: Simulated testing reward only; cannot be withdrawn as real Naira.",
                    minAgeRequired = 13,
                    isDemoTask = true,
                    createdAt = now - 3000
                )
            )

            seedTasks.forEach { task ->
                if (!db.taskDao().taskExists(task.id)) {
                    db.taskDao().insertTask(task)
                }
            }
        }

        private suspend fun ensureCoreSystemSettings(db: AppDatabase) {
            val defaults = listOf(
                SystemSettingEntity("platform_launch_mode", com.example.util.LaunchMode.FREE_TESTING_MODE.key, "Dual Launch Control Mode: DEVELOPMENT_MODE, FREE_TESTING_MODE, ADVERTISER_ACQUISITION_MODE, FUNDED_PUBLIC_LAUNCH_MODE"),
                SystemSettingEntity("min_withdrawal", "2000.0", "Minimum withdrawal limit in NGN"),
                SystemSettingEntity("MIN_WITHDRAWAL_NGN", "2000.0", "Minimum withdrawal threshold in NGN"),
                SystemSettingEntity("fraud_bot_check_active", "true", "Anti-rush completion bot guard toggle"),
                SystemSettingEntity("velocity_guard_active", "true", "Rapid withdrawal velocity guard toggle"),
                SystemSettingEntity("maintenance_mode", "false", "Pause new task submissions during maintenance"),
                SystemSettingEntity("referral_enabled", "true", "Master toggle for referral campaigns"),
                SystemSettingEntity("referral_reward_amount", "500.0", "Referral reward amount in NGN"),
                SystemSettingEntity("REFERRAL_BONUS_NGN", "500.0", "Bonus awarded to referrer upon qualification"),
                SystemSettingEntity("referral_qualification_condition", "FIRST_APPROVED_TASK", "Rule: ACCOUNT_CREATED, PROFILE_COMPLETED, FIRST_TASK_COMPLETED, FIRST_APPROVED_TASK"),
                SystemSettingEntity("referral_max_rewards", "50", "Maximum referral rewards a single user can earn"),
                SystemSettingEntity("low_data_mode_default", "false", "Default Low-Data Mode accessibility state"),
                SystemSettingEntity("preferred_language", "en", "Default UI accessibility language (en or ha)")
            )
            defaults.forEach { setting ->
                if (db.systemSettingDao().getSettingValue(setting.key) == null) {
                    db.systemSettingDao().insertOrUpdateSetting(setting)
                }
            }
        }
    }
}
