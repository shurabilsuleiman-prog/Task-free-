package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "notifications",
    indices = [
        Index(value = ["userId"])
    ]
)
data class NotificationEntity(
    @PrimaryKey
    val id: String,
    val userId: String,
    val title: String,
    val message: String,
    val category: String = "System", // "Tasks", "Task Verification", "Wallet", "Withdrawal", "Referral", "Support", "Account", "System", "Admin"
    val type: String = "SYSTEM",
    val isRead: Boolean = false,
    val targetRoute: String = "",
    val relatedEntityId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
