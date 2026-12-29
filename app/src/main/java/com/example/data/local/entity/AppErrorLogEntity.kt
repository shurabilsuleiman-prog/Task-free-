package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_error_logs")
data class AppErrorLogEntity(
    @PrimaryKey
    val id: String, // e.g. "ERR-1728604800000-8472"
    val tag: String, // "WALLET_OP", "TASK_OP", "AUTH", "DATABASE", "GLOBAL_BOUNDARY", "UNCAUGHT_EXCEPTION"
    val severity: String, // "INFO", "WARNING", "ERROR", "CRITICAL"
    val message: String,
    val stackTrace: String = "",
    val operationContext: String = "",
    val userId: String? = null,
    val referenceId: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)
