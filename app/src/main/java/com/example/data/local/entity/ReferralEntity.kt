package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "referrals",
    indices = [
        Index(value = ["referrerUserId"]),
        Index(value = ["referredUserId"], unique = true)
    ]
)
data class ReferralEntity(
    @PrimaryKey
    val id: String,
    val referrerUserId: String,
    val referrerName: String = "Referrer",
    val referredUserId: String,
    val referredName: String,
    val referralCode: String,
    val bonusAmount: Double = 500.0,
    val status: String = "Pending", // "Pending", "Qualified", "Rewarded", "Suspicious"
    val qualificationStatus: String = "Pending", // "Pending", "Qualified", "Disqualified"
    val qualifiedAt: Long? = null,
    val rewardStatus: String = "Pending", // "Pending", "Paid", "None"
    val rewardAmount: Double = 500.0,
    val rewardedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)
