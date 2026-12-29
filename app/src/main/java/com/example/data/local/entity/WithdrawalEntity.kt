package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "withdrawals",
    indices = [
        Index(value = ["userId"])
    ]
)
data class WithdrawalEntity(
    @PrimaryKey
    val id: String,
    val userId: String,
    val userName: String,
    val bankName: String,
    val accountNumber: String,
    val accountName: String,
    val bankCode: String,
    val amount: Double,
    val fee: Double = 0.0,
    val netAmount: Double,
    val status: String = "Pending", // "Pending", "Processing", "Paid", "Rejected"
    val paymentReference: String? = null,
    val rejectionReason: String? = null,
    val requestedAt: Long = System.currentTimeMillis(),
    val processedAt: Long? = null,
    val processedBy: String? = null,
    val isSandbox: Boolean = false
)
