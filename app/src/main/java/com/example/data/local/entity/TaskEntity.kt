package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.util.AppLanguage

@Entity(
    tableName = "tasks",
    indices = [
        Index(value = ["taskStatus"]),
        Index(value = ["category"]),
        Index(value = ["deadline"])
    ]
)
data class TaskEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val reward: Double,
    val totalSlots: Int,
    val completedSlots: Int = 0,
    val taskStatus: String = STATUS_ACTIVE, // Draft, Active, Paused, Completed, Archived, Expired
    val deadline: Long,
    val requirements: String,
    val estimatedMinutes: Int = 5,
    val minCompletionSeconds: Int = 30,
    val requiredProofType: String = "TEXT", // "TEXT", "SCREENSHOT_TEXT", "VOICE_AUDIO", "PHOTO", "VIDEO_QUIZ", "QUIZ", "GAME", "AUDIO_QUIZ"
    val categoryId: String? = null,
    val instructions: String = "",
    val proofRequirements: String = "",
    val createdByAdminId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val expiresAt: Long? = null,
    val allowMultipleSubmissions: Boolean = false,
    val maxSubmissionsPerUser: Int = 1,
    // Easy Tasks, Hausa Accessibility, Video/Audio & Reward Transparency fields (Schema v7)
    val taskMode: String = MODE_SKILL, // "EASY" or "SKILL"
    val easyTaskType: String? = null, // "WATCH_EARN", "ANSWER_EARN", "VOICE_TASK", "PHOTO_TASK", "SIMPLE_SURVEY", "EDUCATIONAL_GAME", "LISTEN_ANSWER"
    val hausaTitle: String = "",
    val hausaDescription: String = "",
    val hausaInstructions: String = "",
    val hausaAudioScript: String = "",
    val illustrationKey: String = "default",
    val videoUrl: String? = null,
    val videoDurationSeconds: Int = 0,
    val dataUsageMb: Double = 0.2,
    val sponsorName: String = "TASK FREE Verified Sponsor",
    val fundingSource: String = "Authorized Sponsor Pool",
    val rewardBudgetTotal: Double = 0.0,
    val rewardBudgetRemaining: Double = 0.0,
    val approvalConditions: String = "",
    val minAgeRequired: Int = 18,
    val interactivePayloadJson: String? = null,
    // Advertiser & Campaign linkage (Schema v8)
    val advertiserId: String? = null,
    val campaignId: String? = null,
    // Dual Launch Sandbox Isolation (Schema v9)
    val isDemoTask: Boolean = false
) {
    fun hasAvailableSlots(): Boolean = completedSlots < totalSlots

    fun isExpired(now: Long = System.currentTimeMillis()): Boolean = now > deadline

    fun hasFundedBudget(): Boolean = rewardBudgetTotal <= 0.0 || rewardBudgetRemaining >= reward

    fun isAcceptingSubmissions(now: Long = System.currentTimeMillis()): Boolean =
        taskStatus.equals(STATUS_ACTIVE, ignoreCase = true) &&
            hasAvailableSlots() &&
            !isExpired(now) &&
            hasFundedBudget()

    fun isEasyTask(): Boolean = taskMode.equals(MODE_EASY, ignoreCase = true) || !easyTaskType.isNullOrBlank()

    fun displayTitle(language: AppLanguage): String =
        if (language == AppLanguage.HAUSA && hausaTitle.isNotBlank()) hausaTitle else title

    fun displayDescription(language: AppLanguage): String =
        if (language == AppLanguage.HAUSA && hausaDescription.isNotBlank()) hausaDescription else description

    fun displayInstructions(language: AppLanguage): String {
        val baseEn = instructions.ifBlank { requirements }
        return if (language == AppLanguage.HAUSA && hausaInstructions.isNotBlank()) hausaInstructions else baseEn
    }

    fun displayAudioScript(language: AppLanguage): String {
        if (language == AppLanguage.HAUSA) {
            return hausaAudioScript.ifBlank {
                listOf(displayTitle(AppLanguage.HAUSA), displayDescription(AppLanguage.HAUSA), displayInstructions(AppLanguage.HAUSA))
                    .filter { it.isNotBlank() }
                    .joinToString(". ")
            }
        }
        return listOf(title, description, instructions.ifBlank { requirements })
            .filter { it.isNotBlank() }
            .joinToString(". ")
    }

    companion object {
        const val STATUS_DRAFT = "Draft"
        const val STATUS_ACTIVE = "Active"
        const val STATUS_PAUSED = "Paused"
        const val STATUS_COMPLETED = "Completed"
        const val STATUS_ARCHIVED = "Archived"
        const val STATUS_EXPIRED = "Expired"

        const val MODE_EASY = "EASY"
        const val MODE_SKILL = "SKILL"

        const val EASY_WATCH_EARN = "WATCH_EARN"
        const val EASY_ANSWER_EARN = "ANSWER_EARN"
        const val EASY_VOICE_TASK = "VOICE_TASK"
        const val EASY_PHOTO_TASK = "PHOTO_TASK"
        const val EASY_SIMPLE_SURVEY = "SIMPLE_SURVEY"
        const val EASY_EDUCATIONAL_GAME = "EDUCATIONAL_GAME"
        const val EASY_LISTEN_ANSWER = "LISTEN_ANSWER"

        val EASY_SUBTYPES = listOf(
            EASY_WATCH_EARN,
            EASY_ANSWER_EARN,
            EASY_VOICE_TASK,
            EASY_PHOTO_TASK,
            EASY_SIMPLE_SURVEY,
            EASY_EDUCATIONAL_GAME,
            EASY_LISTEN_ANSWER
        )

        val SKILL_CATEGORIES = listOf(
            "Data Entry",
            "Translation",
            "Graphic Design",
            "Video Editing",
            "Writing",
            "Online Research",
            "Virtual Assistance",
            "Surveys",
            "App Testing",
            "Research"
        )

        val VALID_STATUSES = setOf(
            STATUS_DRAFT,
            STATUS_ACTIVE,
            STATUS_PAUSED,
            STATUS_COMPLETED,
            STATUS_ARCHIVED,
            STATUS_EXPIRED
        )

        fun normalizeStatus(raw: String): String? {
            return when (raw.trim().uppercase()) {
                "DRAFT" -> STATUS_DRAFT
                "ACTIVE" -> STATUS_ACTIVE
                "PAUSED" -> STATUS_PAUSED
                "COMPLETED" -> STATUS_COMPLETED
                "ARCHIVED" -> STATUS_ARCHIVED
                "EXPIRED" -> STATUS_EXPIRED
                else -> null
            }
        }
    }
}
