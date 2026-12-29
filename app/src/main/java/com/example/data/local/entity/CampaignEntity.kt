package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "campaigns",
    foreignKeys = [
        ForeignKey(
            entity = AdvertiserEntity::class,
            parentColumns = ["id"],
            childColumns = ["advertiserId"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["advertiserId"]),
        Index(value = ["status"]),
        Index(value = ["linkedTaskId"])
    ]
)
data class CampaignEntity(
    @PrimaryKey
    val id: String,
    val advertiserId: String,
    val advertiserName: String,
    val title: String,
    val campaignType: String, // SPONSORED_VIDEO, SURVEY, APP_TESTING, DATA_COLLECTION, TRANSLATION, GENERAL
    val linkedTaskId: String? = null,
    val grossDepositAmount: Double,
    val serviceFeeRate: Double = 0.15,
    val serviceFeeAmount: Double,
    val rewardPoolAllocated: Double,
    val rewardPoolRemaining: Double,
    val rewardPoolSpent: Double = 0.0,
    val targetSlots: Int,
    val completedSlots: Int = 0,
    val fundingVerified: Boolean = false,
    val paymentReference: String = "",
    val status: String = STATUS_PENDING_FUNDING, // DRAFT, PENDING_FUNDING, ACTIVE, PAUSED, COMPLETED, REJECTED, TERMINATED
    val startDate: Long = System.currentTimeMillis(),
    val endDate: Long,
    val approvedByAdminId: String? = null,
    val moderationNotes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun hasRemainingPool(requiredAmount: Double): Boolean =
        fundingVerified && rewardPoolRemaining + 0.0001 >= requiredAmount

    companion object {
        const val STATUS_DRAFT = "DRAFT"
        const val STATUS_PENDING_FUNDING = "PENDING_FUNDING"
        const val STATUS_ACTIVE = "ACTIVE"
        const val STATUS_PAUSED = "PAUSED"
        const val STATUS_COMPLETED = "COMPLETED"
        const val STATUS_REJECTED = "REJECTED"
        const val STATUS_TERMINATED = "TERMINATED"

        val VALID_TYPES = listOf(
            "SPONSORED_VIDEO",
            "SURVEY",
            "APP_TESTING",
            "DATA_COLLECTION",
            "TRANSLATION",
            "GENERAL"
        )
    }
}
