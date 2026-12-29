package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "task_categories")
data class TaskCategoryEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val description: String = "",
    val iconName: String = "Assignment",
    val status: String = "ACTIVE", // ACTIVE, PAUSED, ARCHIVED
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
