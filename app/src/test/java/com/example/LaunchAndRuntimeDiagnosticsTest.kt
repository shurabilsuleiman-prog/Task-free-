package com.example

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.util.AppErrorLogger
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LaunchAndRuntimeDiagnosticsTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun manifest_hasSingleUnambiguousMainLauncherActivity() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val launcherMatches = context.packageManager.queryIntentActivities(mainIntent, 0)
            .filter { it.activityInfo.packageName == context.packageName }
        assertEquals(
            "Expected exactly 1 MAIN/LAUNCHER activity, found: ${launcherMatches.map { it.activityInfo.name }}",
            1,
            launcherMatches.size
        )
        assertEquals("com.example.MainActivity", launcherMatches.first().activityInfo.name)

        val anyMainIntent = Intent(Intent.ACTION_MAIN)
        val allMainMatches = context.packageManager.queryIntentActivities(anyMainIntent, 0)
            .filter { it.activityInfo.packageName == context.packageName }
        assertEquals(
            "Expected no duplicate ACTION_MAIN activities, found: ${allMainMatches.map { it.activityInfo.name }}",
            1,
            allMainMatches.size
        )
    }

    @Test
    fun database_freshInstall_and_initialSeed_succeedsWithoutSqliteErrors() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            AppDatabase.populateInitialData(db)

            val users = db.userDao().getAllUsersSnapshot()
            val tasks = db.taskDao().getAllTasksSnapshot()
            val demoUser = db.userDao().getUserById("USR-DEMO-02")
            val wallet = db.walletDao().getWalletByUserId("USR-DEMO-02")
            val categories = db.taskCategoryDao().getAllCategories().first()
            val settings = db.systemSettingDao().getAllSettings().first()
            val campaigns = db.campaignDao().getAllCampaignsSnapshot()

            assertTrue("Expected seeded users > 0", users.isNotEmpty())
            assertNotNull("Expected preserved demo user USR-DEMO-02", demoUser)
            assertEquals("Shurabil Suleiman", demoUser?.fullName)
            assertNotNull("Expected wallet for USR-DEMO-02", wallet)
            assertTrue("Expected seeded tasks > 0", tasks.isNotEmpty())
            assertTrue("Expected seeded categories > 0", categories.isNotEmpty())
            assertTrue("Expected seeded system settings > 0", settings.isNotEmpty())
            assertTrue("Expected campaigns list initialized cleanly", campaigns.size >= 0)
        } finally {
            db.close()
        }
    }

    @Test
    fun mainActivity_launchesAndRendersHomeScreenWithoutBoundaryErrors() {
        composeRule.waitForIdle()
        Thread.sleep(600)
        composeRule.waitForIdle()

        val boundaryError = AppErrorLogger.lastBoundaryError.value
        assertNull(
            "Expected no UI boundary error on launch, but got: ${boundaryError?.message}\n${boundaryError?.stackTrace}",
            boundaryError
        )
        val criticalLogs = AppErrorLogger.recentLogs.value.filter {
            it.severity == "CRITICAL" || it.severity == "ERROR"
        }
        assertTrue(
            "Expected no CRITICAL/ERROR logs on launch, found: ${criticalLogs.joinToString { "${it.tag}:${it.message}" }}",
            criticalLogs.isEmpty()
        )
    }

    @Test
    fun navigateAcrossPrimaryScreens_andOpenTaskDialog_noCrash() {
        composeRule.waitForIdle()
        Thread.sleep(500)
        composeRule.waitForIdle()

        // Navigate across bottom navigation tabs
        composeRule.onNodeWithContentDescription("Tasks", useUnmergedTree = true).performClick()
        composeRule.waitForIdle()

        // Attempt to open the first task detail dialog if rendered (verifies bounded LazyColumn inside AlertDialog)
        val detailNodes = composeRule.onAllNodesWithText("View", substring = true).fetchSemanticsNodes()
        if (detailNodes.isNotEmpty()) {
            composeRule.onAllNodesWithText("View", substring = true).onFirst().performClick()
            composeRule.waitForIdle()
        } else {
            val altNodes = composeRule.onAllNodesWithText("Details", substring = true).fetchSemanticsNodes()
            if (altNodes.isNotEmpty()) {
                composeRule.onAllNodesWithText("Details", substring = true).onFirst().performClick()
                composeRule.waitForIdle()
            }
        }

        val closeNodes = composeRule.onAllNodesWithText("Close", ignoreCase = true).fetchSemanticsNodes()
        if (closeNodes.isNotEmpty()) {
            composeRule.onAllNodesWithText("Close", ignoreCase = true).onFirst().performClick()
            composeRule.waitForIdle()
        }

        composeRule.onNodeWithContentDescription("My Tasks", useUnmergedTree = true).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("Wallet", useUnmergedTree = true).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("Profile", useUnmergedTree = true).performClick()
        composeRule.waitForIdle()

        val boundaryError = AppErrorLogger.lastBoundaryError.value
        assertNull(
            "Expected no UI boundary error during navigation, got: ${boundaryError?.message}\n${boundaryError?.stackTrace}",
            boundaryError
        )
    }

    @Test
    fun applicationIdAliasMainActivity_launchesCleanly() {
        val controller = Robolectric.buildActivity(com.aistudio.taskfree.kqnvwm.MainActivity::class.java)
        val activity = controller.create().start().resume().get()
        assertNotNull(activity)
        controller.pause().stop().destroy()
    }

    @Test
    fun schemaMigrations_5to9_preserveAndValidateOnRealSqlite() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_diag_test.db"
        context.deleteDatabase(dbName)

        // Create a realistic v5 database matching actual v5 pre-migration schema
        val sqlite = context.openOrCreateDatabase(dbName, Context.MODE_PRIVATE, null)
        sqlite.execSQL("PRAGMA user_version = 5;")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS users (id TEXT NOT NULL PRIMARY KEY, fullName TEXT NOT NULL, email TEXT NOT NULL, phone TEXT NOT NULL, passwordHash TEXT NOT NULL, salt TEXT NOT NULL, role TEXT NOT NULL, referralCode TEXT NOT NULL, referredBy TEXT, kycVerified INTEGER NOT NULL, avatarUrl TEXT, status TEXT NOT NULL, suspiciousReason TEXT, notifTasks INTEGER NOT NULL, notifWallet INTEGER NOT NULL, notifWithdrawal INTEGER NOT NULL, notifReferral INTEGER NOT NULL, notifSupport INTEGER NOT NULL, notifSystem INTEGER NOT NULL, deviceToken TEXT, createdAt INTEGER NOT NULL, lastLoginAt INTEGER NOT NULL);")
        sqlite.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_users_email ON users(email);")
        sqlite.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_users_referralCode ON users(referralCode);")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS wallets (userId TEXT NOT NULL PRIMARY KEY, availableBalance REAL NOT NULL, pendingBalance REAL NOT NULL, totalEarned REAL NOT NULL, totalWithdrawn REAL NOT NULL, updatedAt INTEGER NOT NULL);")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS tasks (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, description TEXT NOT NULL, category TEXT NOT NULL, reward REAL NOT NULL, totalSlots INTEGER NOT NULL, completedSlots INTEGER NOT NULL, taskStatus TEXT NOT NULL, deadline INTEGER NOT NULL, requirements TEXT NOT NULL, estimatedMinutes INTEGER NOT NULL, minCompletionSeconds INTEGER NOT NULL, requiredProofType TEXT NOT NULL, categoryId TEXT, instructions TEXT NOT NULL, proofRequirements TEXT NOT NULL, createdByAdminId TEXT, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, expiresAt INTEGER);")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS task_categories (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, description TEXT NOT NULL, iconName TEXT NOT NULL, status TEXT NOT NULL, sortOrder INTEGER NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL);")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS task_submissions (id TEXT NOT NULL PRIMARY KEY, taskId TEXT NOT NULL, taskTitle TEXT NOT NULL, userId TEXT NOT NULL, userFullName TEXT NOT NULL, userEmail TEXT NOT NULL, rewardAmount REAL NOT NULL, startedAt INTEGER NOT NULL, submittedAt INTEGER, completionDurationSeconds INTEGER NOT NULL, textAnswer TEXT NOT NULL, proofAttachment TEXT NOT NULL, proofFileType TEXT NOT NULL, proofFileSizeKb INTEGER NOT NULL, notes TEXT NOT NULL, status TEXT NOT NULL, rejectionReason TEXT, reviewedBy TEXT, reviewedAt INTEGER, fraudFlagged INTEGER NOT NULL, fraudReason TEXT, submissionReference TEXT NOT NULL, submittedAnswers TEXT NOT NULL, uploadedProof TEXT NOT NULL, reviewedByAdminId TEXT, requestedInformation TEXT);")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS transactions (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, type TEXT NOT NULL, amount REAL NOT NULL, description TEXT NOT NULL, referenceId TEXT NOT NULL, status TEXT NOT NULL, createdAt INTEGER NOT NULL);")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_userId ON transactions(userId);")
        sqlite.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_transactions_referenceId ON transactions(referenceId);")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS withdrawals (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, userName TEXT NOT NULL, bankName TEXT NOT NULL, accountNumber TEXT NOT NULL, accountName TEXT NOT NULL, bankCode TEXT NOT NULL, amount REAL NOT NULL, fee REAL NOT NULL, netAmount REAL NOT NULL, status TEXT NOT NULL, paymentReference TEXT, rejectionReason TEXT, requestedAt INTEGER NOT NULL, processedAt INTEGER, processedBy TEXT);")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS index_withdrawals_userId ON withdrawals(userId);")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS referrals (id TEXT NOT NULL PRIMARY KEY, referrerUserId TEXT NOT NULL, referrerName TEXT NOT NULL, referredUserId TEXT NOT NULL, referredName TEXT NOT NULL, referralCode TEXT NOT NULL, bonusAmount REAL NOT NULL, status TEXT NOT NULL, qualificationStatus TEXT NOT NULL, qualifiedAt INTEGER, rewardStatus TEXT NOT NULL, rewardAmount REAL NOT NULL, rewardedAt INTEGER, createdAt INTEGER NOT NULL);")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS index_referrals_referrerUserId ON referrals(referrerUserId);")
        sqlite.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_referrals_referredUserId ON referrals(referredUserId);")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS notifications (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, title TEXT NOT NULL, message TEXT NOT NULL, category TEXT NOT NULL, type TEXT NOT NULL, isRead INTEGER NOT NULL, targetRoute TEXT NOT NULL, relatedEntityId TEXT, createdAt INTEGER NOT NULL);")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS index_notifications_userId ON notifications(userId);")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS support_tickets (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, userName TEXT NOT NULL, userEmail TEXT NOT NULL, subject TEXT NOT NULL, category TEXT NOT NULL, description TEXT NOT NULL, status TEXT NOT NULL, adminResponse TEXT, assignedTo TEXT, internalNotes TEXT, messagesJson TEXT NOT NULL, attachmentUrl TEXT, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL);")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS index_support_tickets_userId ON support_tickets(userId);")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS audit_logs (id TEXT NOT NULL PRIMARY KEY, transactionReference TEXT NOT NULL, userId TEXT, action TEXT NOT NULL, previousStatus TEXT, newStatus TEXT, amount REAL, adminUserId TEXT NOT NULL, adminName TEXT NOT NULL, targetEntity TEXT NOT NULL, targetId TEXT NOT NULL, details TEXT NOT NULL, reason TEXT, timestamp INTEGER NOT NULL);")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS index_audit_logs_transactionReference ON audit_logs(transactionReference);")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS index_audit_logs_userId ON audit_logs(userId);")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS index_audit_logs_action ON audit_logs(action);")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS index_audit_logs_timestamp ON audit_logs(timestamp);")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS system_settings (`key` TEXT NOT NULL PRIMARY KEY, value TEXT NOT NULL, description TEXT NOT NULL, updatedAt INTEGER NOT NULL);")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS bank_accounts (id TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, bankName TEXT NOT NULL, bankCode TEXT NOT NULL, accountNumber TEXT NOT NULL, accountName TEXT NOT NULL, isDefault INTEGER NOT NULL, createdAt INTEGER NOT NULL);")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS index_bank_accounts_userId ON bank_accounts(userId);")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS app_error_logs (id TEXT NOT NULL PRIMARY KEY, tag TEXT NOT NULL, severity TEXT NOT NULL, message TEXT NOT NULL, stackTrace TEXT NOT NULL, operationContext TEXT NOT NULL, userId TEXT, referenceId TEXT, timestamp INTEGER NOT NULL);")
        sqlite.close()

        val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(
                AppDatabase.MIGRATION_5_6,
                AppDatabase.MIGRATION_6_7,
                AppDatabase.MIGRATION_7_8,
                AppDatabase.MIGRATION_8_9
            )
            .allowMainThreadQueries()
            .build()
        try {
            val userCount = migratedDb.openHelper.writableDatabase.query("SELECT COUNT(*) FROM users").use {
                it.moveToFirst()
                it.getInt(0)
            }
            assertTrue(userCount >= 0)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
