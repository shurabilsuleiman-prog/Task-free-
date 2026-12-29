package com.example

import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.AppDatabase
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.UserEntity
import com.example.util.AppLanguage
import com.example.util.AudioQualityEvaluator
import com.example.util.EasyTaskInteractiveData
import com.example.util.EasyTaskPayloadParser
import com.example.util.LocalizationHelper
import com.example.util.TaskModelValidator
import org.junit.Assert.*
import org.junit.Test
import java.lang.reflect.Proxy

/**
 * Automated verification test suite for:
 * 1. All 7 Easy Task subtypes & interactive payload encoding/decoding
 * 2. Preserved Skill Task categories
 * 3. Funded reward budget transparency & depletion blocking
 * 4. Anti-scam & anti-PII submission safety enforcement
 * 5. Age eligibility & minor parental safeguard rules
 * 6. Voice Task audio quality checks (duration, amplitude, size)
 * 7. Hausa & English first-class localization & TaskEntity bilingual display
 * 8. Room Schema Migration 6 -> 7 verification (preserving v6 users/tasks/wallets/txns)
 */
class EasyTasksAndHausaAccessibilityTest {

    private val verifiedAdmin = UserEntity(
        id = "ADM-TEST-01",
        fullName = "Test Admin",
        email = "admin@taskfree.ng",
        phone = "08000000001",
        passwordHash = "hash",
        salt = "salt_admin",
        role = "admin",
        status = "ACTIVE",
        referralCode = "ADMIN01"
    )

    private fun baseAdultEarner(id: String = "USR-TEST-01") = UserEntity(
        id = id,
        fullName = "Amina Danjuma",
        email = "amina@taskfree.ng",
        phone = "08012345678",
        passwordHash = "hash",
        salt = "salt_amina",
        role = "user",
        status = "ACTIVE",
        referralCode = "AMINA01",
        preferredLanguage = "ha",
        birthYear = 1998,
        isMinor = false,
        parentalConsentApproved = false
    )

    @Test
    fun test01_AllSevenEasyTaskSubtypesValidateAndSerializeCleanly() {
        val now = 1_750_000_000_000L
        assertEquals(7, TaskEntity.EASY_SUBTYPES.size)

        TaskEntity.EASY_SUBTYPES.forEachIndexed { idx, subtype ->
            val payload = EasyTaskPayloadParser.encode(
                EasyTaskInteractiveData(
                    questionEn = "Sample question for $subtype",
                    questionHa = "Tambaya ta Hausa don $subtype",
                    optionsEn = listOf("Yes", "No"),
                    optionsHa = listOf("Eh", "A'a"),
                    correctOptionIndex = 0,
                    voiceSentenceHa = "Ina jin daɗin TASK FREE",
                    listenAudioScriptHa = "Saurari wannan saƙo cikin Hausa.",
                    matchingPairs = listOf("Ruwa" to "Water", "Rana" to "Sun")
                )
            )
            val parsed = EasyTaskPayloadParser.parse(payload)
            assertEquals("Sample question for $subtype", parsed.questionEn)
            assertEquals("Tambaya ta Hausa don $subtype", parsed.questionHa)
            assertEquals(listOf("Eh", "A'a"), parsed.optionsHa)
            assertEquals(0, parsed.correctOptionIndex)
            assertEquals("Ina jin daɗin TASK FREE", parsed.voiceSentenceHa)
            assertEquals(2, parsed.matchingPairs.size)

            val task = TaskEntity(
                id = "TSK-EASY-$idx",
                title = "Easy Task $subtype",
                description = "Accessible micro-task for $subtype",
                category = subtype,
                reward = 300.0,
                totalSlots = 50,
                deadline = now + 86_400_000L,
                requirements = "Follow the Hausa audio steps.",
                instructions = "Tap play, listen or record, and submit.",
                estimatedMinutes = 2,
                taskMode = TaskEntity.MODE_EASY,
                easyTaskType = subtype,
                hausaTitle = "Aiki Mai Sauƙi $subtype",
                hausaDescription = "Bayani mai sauƙi cikin Hausa",
                hausaInstructions = "Bi matakai cikin Hausa",
                hausaAudioScript = "Barka da zuwa aiki $subtype",
                sponsorName = "Kano Digital Foundation",
                fundingSource = "Partner Grant Pool",
                rewardBudgetTotal = 15000.0,
                rewardBudgetRemaining = 15000.0,
                minAgeRequired = 13,
                interactivePayloadJson = payload
            )

            val result = TaskModelValidator.validateTaskForPersistence(
                task = task,
                adminUser = verifiedAdmin,
                isNewTask = true,
                now = now
            )
            assertTrue("Easy task $subtype should validate: ${result.exceptionOrNull()?.message}", result.isSuccess)
            val saved = result.getOrThrow()
            assertTrue(saved.isEasyTask())
            assertTrue(saved.hasFundedBudget())
            assertEquals(TaskEntity.MODE_EASY, saved.taskMode)
        }
    }

    @Test
    fun test02_SkillTaskCategoriesPreservedAndValidated() {
        val requiredSkills = listOf(
            "Data Entry",
            "Translation",
            "Graphic Design",
            "Video Editing",
            "Writing",
            "Online Research",
            "Virtual Assistance"
        )
        requiredSkills.forEach { cat ->
            assertTrue("Missing skill category $cat", TaskEntity.SKILL_CATEGORIES.contains(cat))
        }

        val skillTask = TaskEntity(
            id = "TSK-SKILL-TR-01",
            title = "Translate Health Brochure to Hausa",
            description = "Translate 250 English community health words into clear Hausa.",
            category = "Translation",
            reward = 2500.0,
            totalSlots = 15,
            deadline = System.currentTimeMillis() + 86_400_000L,
            requirements = "Accurate Hausa spelling",
            instructions = "Translate paragraphs 1-4 clearly.",
            estimatedMinutes = 20,
            taskMode = TaskEntity.MODE_SKILL,
            sponsorName = "Arewa Health Outreach",
            rewardBudgetTotal = 37500.0,
            rewardBudgetRemaining = 37500.0,
            minAgeRequired = 18
        )
        val res = TaskModelValidator.validateTaskForPersistence(skillTask, verifiedAdmin, isNewTask = true)
        assertTrue(res.isSuccess)
        assertFalse(res.getOrThrow().isEasyTask())
    }

    @Test
    fun test03_FundedBudgetTransparencyAndDepletionGuard() {
        val now = 1_750_000_000_000L
        val fundedTask = TaskEntity(
            id = "TSK-BUDGET-01",
            title = "Watch Community Hygiene Video",
            description = "Watch short Hausa video and answer question.",
            category = "Watch & Earn",
            reward = 250.0,
            totalSlots = 10,
            deadline = now + 86_400_000L,
            requirements = "Complete video view",
            instructions = "Press play then pick answer",
            taskMode = TaskEntity.MODE_EASY,
            easyTaskType = TaskEntity.EASY_WATCH_EARN,
            rewardBudgetTotal = 2500.0,
            rewardBudgetRemaining = 2500.0,
            minAgeRequired = 13
        )
        assertTrue(fundedTask.hasFundedBudget())

        // Depleted funded budget must block new submissions
        val depletedTask = fundedTask.copy(rewardBudgetRemaining = 100.0)
        assertFalse(depletedTask.hasFundedBudget())
        val submitAttempt = TaskModelValidator.validateTaskSubmission(
            task = depletedTask,
            user = baseAdultEarner(),
            existingUserSubmissionsForTask = emptyList(),
            textAnswer = "Wash hands with soap",
            proofAttachment = "video_watch_10s",
            now = now
        )
        assertTrue(submitAttempt.isFailure)
        assertTrue(submitAttempt.exceptionOrNull()?.message?.contains("budget", ignoreCase = true) == true)

        // Over-allocated remaining > total rejected
        val invalidBudgetTask = fundedTask.copy(rewardBudgetRemaining = 5000.0)
        val adminSave = TaskModelValidator.validateTaskForPersistence(invalidBudgetTask, verifiedAdmin, isNewTask = false, now = now)
        assertTrue(adminSave.isFailure)
    }

    @Test
    fun test04_AntiScamAndAntiPiiSafetyProtections() {
        val now = 1_750_000_000_000L
        val scamPhrases = listOf(
            "Users must deposit to unlock higher rewards",
            "Please share your OTP code as proof",
            "Join now for guaranteed daily cash"
        )
        scamPhrases.forEachIndexed { idx, phrase ->
            val badTask = TaskEntity(
                id = "TSK-SCAM-$idx",
                title = "Suspicious Offer $idx",
                description = phrase,
                category = "Surveys",
                reward = 500.0,
                totalSlots = 10,
                deadline = now + 86_400_000L,
                requirements = "Complete offer",
                instructions = phrase
            )
            val check = TaskModelValidator.validateTaskForPersistence(badTask, verifiedAdmin, isNewTask = true, now = now)
            assertTrue("Scam task '$phrase' must be blocked", check.isFailure)
        }

        // PII guard on submissions
        val otpSub = TaskModelValidator.validateSubmissionPiiSafety("My OTP: 482910", "proof.jpg")
        assertTrue("OTP in submission must fail", otpSub.isFailure)

        val bvnSub = TaskModelValidator.validateSubmissionPiiSafety("Completed task", "BVN: 22345678901")
        assertTrue("BVN in submission must fail", bvnSub.isFailure)

        val safeSub = TaskModelValidator.validateSubmissionPiiSafety("Selected option B: Safe drinking water", "photo_101.jpg")
        assertTrue("Safe task answer must pass", safeSub.isSuccess)
    }

    @Test
    fun test05_AgeEligibilityAndMinorParentalSafeguard() {
        val now = 1_750_000_000_000L
        val youthUser = UserEntity(
            id = "USR-YOUTH-01",
            fullName = "Musa Ibrahim",
            email = "musa@taskfree.ng",
            phone = "08023456789",
            passwordHash = "hash",
            salt = "salt_musa",
            referralCode = "MUSA01",
            birthYear = 2010, // age 16 in 2026
            isMinor = true,
            parentalConsentApproved = false,
            parentalGuardianName = "Ibrahim Bala"
        )
        val easyYouthTask = TaskEntity(
            id = "TSK-YOUTH-OK",
            title = "Hausa Vocabulary Match",
            description = "Match basic Hausa words to pictures.",
            category = "Educational Games",
            reward = 200.0,
            totalSlots = 20,
            deadline = now + 86_400_000L,
            requirements = "Match 4 pairs",
            instructions = "Tap matching pairs",
            taskMode = TaskEntity.MODE_EASY,
            easyTaskType = TaskEntity.EASY_EDUCATIONAL_GAME,
            rewardBudgetTotal = 4000.0,
            rewardBudgetRemaining = 4000.0,
            minAgeRequired = 13
        )
        val adultSkillTask = easyYouthTask.copy(id = "TSK-ADULT-18", minAgeRequired = 18)

        assertTrue(TaskModelValidator.validateUserTaskEligibility(easyYouthTask, youthUser, currentYear = 2026).isSuccess)
        assertTrue(TaskModelValidator.validateUserTaskEligibility(adultSkillTask, youthUser, currentYear = 2026).isFailure)

        // Bank withdrawal blocked for unapproved minor
        val withdrawMinor = TaskModelValidator.validateUserWithdrawalEligibility(youthUser, currentYear = 2026)
        assertTrue("Minor without parental approval cannot withdraw directly to bank", withdrawMinor.isFailure)

        // Approved adult can withdraw
        val withdrawAdult = TaskModelValidator.validateUserWithdrawalEligibility(baseAdultEarner(), currentYear = 2026)
        assertTrue(withdrawAdult.isSuccess)
    }

    @Test
    fun test06_VoiceAudioQualityEvaluatorChecksDurationAndLoudness() {
        val tooShort = AudioQualityEvaluator.evaluate(durationSeconds = 2, peakAmplitude = 1800, fileSizeBytes = 4096)
        assertFalse(tooShort.isAcceptable)
        assertTrue(tooShort.feedbackEn.contains("short", ignoreCase = true))
        assertTrue(tooShort.feedbackHa.contains("gajarta", ignoreCase = true))

        val tooQuiet = AudioQualityEvaluator.evaluate(durationSeconds = 4, peakAmplitude = 80, fileSizeBytes = 4096)
        assertFalse(tooQuiet.isAcceptable)
        assertTrue(tooQuiet.feedbackHa.contains("fito sosai", ignoreCase = true))

        val emptyFile = AudioQualityEvaluator.evaluate(durationSeconds = 4, peakAmplitude = 1500, fileSizeBytes = 128)
        assertFalse(emptyFile.isAcceptable)

        val clearClip = AudioQualityEvaluator.evaluate(durationSeconds = 4, peakAmplitude = 1400, fileSizeBytes = 12_000)
        assertTrue(clearClip.isAcceptable)
        assertTrue(clearClip.feedbackEn.contains("verified", ignoreCase = true))
        assertTrue(clearClip.feedbackHa.contains("tabbatar", ignoreCase = true))
    }

    @Test
    fun test07_HausaAndEnglishLocalizationAndBilingualTaskHelpers() {
        val requiredKeys = listOf(
            "easy_tasks", "watch_earn", "answer_earn", "voice_tasks",
            "photo_tasks", "simple_surveys", "educational_games", "listen_answer",
            "skill_tasks", "how_task_free_works", "low_data_mode",
            "listen_instructions", "photo_privacy_notice", "reward_transparency"
        )
        requiredKeys.forEach { key ->
            val en = LocalizationHelper.get(key, AppLanguage.ENGLISH)
            val ha = LocalizationHelper.get(key, AppLanguage.HAUSA)
            assertNotEquals("Missing EN key $key", key, en)
            assertNotEquals("Missing HA key $key", key, ha)
            assertTrue(en.isNotBlank())
            assertTrue(ha.isNotBlank())
        }

        val task = TaskEntity(
            id = "TSK-BI-01",
            title = "Identify Clean Energy Poster",
            description = "English desc",
            category = "Photo Tasks",
            reward = 300.0,
            totalSlots = 10,
            deadline = 1_800_000_000_000L,
            requirements = "EN req",
            instructions = "EN steps",
            hausaTitle = "Ɗaukar Hoton Kayan Gida",
            hausaDescription = "Bayani na Hausa",
            hausaInstructions = "Matakan Hausa",
            hausaAudioScript = "Saurari umarnin Hausa"
        )
        assertEquals("Identify Clean Energy Poster", task.displayTitle(AppLanguage.ENGLISH))
        assertEquals("Ɗaukar Hoton Kayan Gida", task.displayTitle(AppLanguage.HAUSA))
        assertEquals("Bayani na Hausa", task.displayDescription(AppLanguage.HAUSA))
        assertEquals("Matakan Hausa", task.displayInstructions(AppLanguage.HAUSA))
        assertEquals("Saurari umarnin Hausa", task.displayAudioScript(AppLanguage.HAUSA))
    }

    @Test
    fun test08_DatabaseMigration6To7PreservesRecordsAndAddsAccessibilityColumns() {
        assertEquals(5, AppDatabase.MIGRATION_5_6.startVersion)
        assertEquals(6, AppDatabase.MIGRATION_5_6.endVersion)
        assertEquals(6, AppDatabase.MIGRATION_6_7.startVersion)
        assertEquals(7, AppDatabase.MIGRATION_6_7.endVersion)

        val executedSql = mutableListOf<String>()
        val recordingDb = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java)
        ) { _, method, args ->
            if (method.name == "execSQL" && args != null && args.isNotEmpty()) {
                executedSql.add(args[0].toString())
            }
            when (method.returnType) {
                java.lang.Boolean.TYPE -> false
                java.lang.Integer.TYPE -> 0
                java.lang.Long.TYPE -> 0L
                else -> null
            }
        } as SupportSQLiteDatabase

        AppDatabase.MIGRATION_6_7.migrate(recordingDb)

        assertTrue(executedSql.any { it.contains("ALTER TABLE users ADD COLUMN preferredLanguage") })
        assertTrue(executedSql.any { it.contains("ALTER TABLE users ADD COLUMN lowDataMode") })
        assertTrue(executedSql.any { it.contains("ALTER TABLE users ADD COLUMN birthYear") })
        assertTrue(executedSql.any { it.contains("ALTER TABLE users ADD COLUMN isMinor") })
        assertTrue(executedSql.any { it.contains("ALTER TABLE tasks ADD COLUMN taskMode") })
        assertTrue(executedSql.any { it.contains("ALTER TABLE tasks ADD COLUMN easyTaskType") })
        assertTrue(executedSql.any { it.contains("ALTER TABLE tasks ADD COLUMN hausaTitle") })
        assertTrue(executedSql.any { it.contains("ALTER TABLE tasks ADD COLUMN sponsorName") })
        assertTrue(executedSql.any { it.contains("ALTER TABLE tasks ADD COLUMN rewardBudgetTotal") })
        assertTrue(executedSql.any { it.contains("ALTER TABLE tasks ADD COLUMN rewardBudgetRemaining") })
        assertTrue(executedSql.any { it.contains("ALTER TABLE tasks ADD COLUMN interactivePayloadJson") })
        // Must NEVER drop or clear existing user/task/wallet/transaction tables
        assertFalse(executedSql.any { it.contains("DROP TABLE", ignoreCase = true) || it.contains("DELETE FROM", ignoreCase = true) })
    }
}
