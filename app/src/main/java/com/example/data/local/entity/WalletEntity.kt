package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "wallets")
data class WalletEntity(
    @PrimaryKey
    val userId: String,
    val availableBalance: Double = 0.0,
    val pendingBalance: Double = 0.0,
    val totalEarned: Double = 0.0,
    val totalWithdrawn: Double = 0.0,
    val updatedAt: Long = System.currentTimeMillis(),
    val sandboxAvailableBalance: Double = 0.0,
    val sandboxPendingBalance: Double = 0.0,
    val sandboxTotalEarned: Double = 0.0,
    val sandboxTotalWithdrawn: Double = 0.0
)
