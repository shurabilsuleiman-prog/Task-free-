package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "support_tickets",
    indices = [
        Index(value = ["userId"])
    ]
)
data class SupportTicketEntity(
    @PrimaryKey
    val id: String,
    val userId: String,
    val userName: String,
    val userEmail: String,
    val subject: String,
    val category: String,
    val description: String,
    val status: String = "OPEN", // "OPEN", "IN PROGRESS", "WAITING FOR USER", "RESOLVED", "CLOSED"
    val adminResponse: String? = null,
    val assignedTo: String? = null,
    val internalNotes: String? = null,
    val messagesJson: String = "",
    val attachmentUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
