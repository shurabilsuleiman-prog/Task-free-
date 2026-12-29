package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "advertisers",
    indices = [
        Index(value = ["verificationStatus"]),
        Index(value = ["contactEmail"], unique = true)
    ]
)
data class AdvertiserEntity(
    @PrimaryKey
    val id: String,
    val businessName: String,
    val contactName: String,
    val contactEmail: String,
    val contactPhone: String,
    val registrationNumber: String = "",
    val category: String = "Commerce",
    val verificationStatus: String = STATUS_PENDING, // PENDING, APPROVED, SUSPENDED
    val escrowBalance: Double = 0.0,
    val totalDeposited: Double = 0.0,
    val totalSpentOnCampaigns: Double = 0.0,
    val verifiedByAdminId: String? = null,
    val verifiedAt: Long? = null,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val ownerUserId: String? = null
) {
    companion object {
        const val STATUS_PENDING = "PENDING"
        const val STATUS_APPROVED = "APPROVED"
        const val STATUS_SUSPENDED = "SUSPENDED"
    }
}
