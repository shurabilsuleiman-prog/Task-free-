package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.AuditLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC")
    fun getAllAuditLogs(): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC")
    suspend fun getAllAuditLogsSnapshot(): List<AuditLogEntity>

    @Query("SELECT * FROM audit_logs WHERE transactionReference = :ref ORDER BY timestamp DESC")
    fun getAuditLogsByReference(ref: String): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs WHERE userId = :userId OR targetId = :userId ORDER BY timestamp DESC")
    fun getAuditLogsByUser(userId: String): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs WHERE userId = :userId OR targetId = :userId ORDER BY timestamp DESC")
    suspend fun getAuditLogsByUserSnapshot(userId: String): List<AuditLogEntity>

    @Query("SELECT * FROM audit_logs WHERE action = :action ORDER BY timestamp DESC")
    fun getAuditLogsByAction(action: String): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs WHERE timestamp >= :since ORDER BY timestamp DESC")
    fun getAuditLogsSince(since: Long): Flow<List<AuditLogEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM audit_logs WHERE targetEntity = 'PAYMENT_WEBHOOK' AND targetId = :eventId)")
    suspend fun hasWebhookEventBeenProcessed(eventId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAuditLog(log: AuditLogEntity)
}
