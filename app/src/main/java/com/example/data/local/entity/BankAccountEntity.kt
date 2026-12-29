package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "bank_accounts",
    indices = [
        Index(value = ["userId"])
    ]
)
data class BankAccountEntity(
    @PrimaryKey
    val id: String,
    val userId: String,
    val bankName: String,
    val accountNumber: String,
    val accountName: String,
    val bankCode: String,
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
