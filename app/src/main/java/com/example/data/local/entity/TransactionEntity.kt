package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["userId"]),
        Index(value = ["referenceId"], unique = true)
    ]
)
data class TransactionEntity(
    @PrimaryKey
    val id: String,
    val userId: String,
    val type: String, // "Task reward", "Referral reward", "Withdrawal", "Refund", "Adjustment"
    val amount: Double,
    val description: String,
    val referenceId: String,
    val status: String = "Completed", // "Completed", "Pending", "Failed"
    val createdAt: Long = System.currentTimeMillis(),
    val isSandbox: Boolean = false
)
