package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [
        Index(value = ["email"], unique = true),
        Index(value = ["referralCode"], unique = true)
    ]
)
data class UserEntity(
    @PrimaryKey
    val id: String,
    val fullName: String,
    val email: String,
    val phone: String,
    val passwordHash: String,
    val salt: String,
    val role: String = "user", // "user", "admin", "superadmin"
    val referralCode: String,
    val referredBy: String? = null,
    val kycVerified: Boolean = false,
    val avatarUrl: String? = null,
    val status: String = "ACTIVE", // "ACTIVE", "SUSPENDED"
    val suspiciousReason: String? = null,
    val notifTasks: Boolean = true,
    val notifWallet: Boolean = true,
    val notifWithdrawal: Boolean = true,
    val notifReferral: Boolean = true,
    val notifSupport: Boolean = true,
    val notifSystem: Boolean = true,
    val deviceToken: String? = null,
    val preferredLanguage: String = "en",
    val lowDataMode: Boolean = false,
    val birthYear: Int? = null,
    val isMinor: Boolean = false,
    val parentalConsentApproved: Boolean = false,
    val parentalGuardianName: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val lastLoginAt: Long = System.currentTimeMillis()
) {
    fun effectiveAge(currentYear: Int = 2026): Int? = birthYear?.let { (currentYear - it).coerceAtLeast(0) }
}
