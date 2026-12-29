package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "audit_logs",
    indices = [
        Index(value = ["transactionReference"]),
        Index(value = ["userId"]),
        Index(value = ["action"]),
        Index(value = ["timestamp"])
    ]
)
data class AuditLogEntity(
    @PrimaryKey
    val id: String,
    val transactionReference: String = "",
    val userId: String? = null,
    val action: String, // e.g. "TASK_REWARD_CREDIT", "WITHDRAWAL_REQUEST", "WITHDRAWAL_APPROVED", "WITHDRAWAL_REJECTED", "PAYOUT_CONFIRMED", "PAYMENT_FAILED", "WALLET_ADJUSTMENT"
    val previousStatus: String? = null,
    val newStatus: String? = null,
    val amount: Double? = null,
    val adminUserId: String = "SYSTEM",
    val adminName: String = "System",
    val targetEntity: String = "FINANCIAL",
    val targetId: String = "",
    val details: String = "",
    val reason: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)
