package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.AppErrorLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AppErrorLogDao {
    @Query("SELECT * FROM app_error_logs ORDER BY timestamp DESC")
    fun getAllErrorLogs(): Flow<List<AppErrorLogEntity>>

    @Query("SELECT * FROM app_error_logs WHERE severity = 'CRITICAL' OR severity = 'ERROR' ORDER BY timestamp DESC")
    fun getCriticalAndErrorLogs(): Flow<List<AppErrorLogEntity>>

    @Query("SELECT * FROM app_error_logs ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentLogsSync(limit: Int = 100): List<AppErrorLogEntity>

    @Query("SELECT COUNT(*) FROM app_error_logs")
    fun getErrorLogCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM app_error_logs WHERE severity = 'CRITICAL'")
    fun getCriticalErrorCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertErrorLog(log: AppErrorLogEntity)

    @Query("DELETE FROM app_error_logs WHERE timestamp < :cutoffTime")
    suspend fun deleteOldLogs(cutoffTime: Long)

    @Query("DELETE FROM app_error_logs")
    suspend fun clearAllLogs()
}
