package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.WithdrawalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WithdrawalDao {
    @Query("SELECT * FROM withdrawals WHERE userId = :userId ORDER BY requestedAt DESC")
    fun getWithdrawalsByUser(userId: String): Flow<List<WithdrawalEntity>>

    @Query("SELECT * FROM withdrawals WHERE userId = :userId ORDER BY requestedAt DESC")
    suspend fun getWithdrawalsByUserSnapshot(userId: String): List<WithdrawalEntity>

    @Query("SELECT * FROM withdrawals ORDER BY requestedAt DESC")
    fun getAllWithdrawals(): Flow<List<WithdrawalEntity>>

    @Query("SELECT * FROM withdrawals")
    suspend fun getAllWithdrawalsSnapshot(): List<WithdrawalEntity>

    @Query("SELECT * FROM withdrawals WHERE status = 'Pending' OR status = 'Processing' ORDER BY requestedAt ASC")
    fun getPendingWithdrawals(): Flow<List<WithdrawalEntity>>

    @Query("SELECT * FROM withdrawals WHERE id = :id LIMIT 1")
    suspend fun getWithdrawalById(id: String): WithdrawalEntity?

    @Query("SELECT * FROM withdrawals WHERE userId = :userId AND bankCode = :bankCode AND accountNumber = :accountNumber AND ABS(amount - :amount) < 0.01 AND (status = 'Pending' OR status = 'Processing') LIMIT 1")
    suspend fun findActiveDuplicateWithdrawal(
        userId: String,
        bankCode: String,
        accountNumber: String,
        amount: Double
    ): WithdrawalEntity?

    @Query("SELECT COUNT(*) FROM withdrawals WHERE status = 'Pending' OR status = 'Processing'")
    fun getPendingWithdrawalsCount(): Flow<Int>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM withdrawals WHERE status = 'Pending' OR status = 'Processing'")
    fun getTotalPendingWithdrawalsAmount(): Flow<Double>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM withdrawals WHERE status = 'Paid'")
    fun getTotalPaidWithdrawalsAmount(): Flow<Double>

    @Query("DELETE FROM withdrawals WHERE userId = :userId AND id = 'WD-10001'")
    suspend fun clearMockWithdrawalsByUser(userId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWithdrawal(withdrawal: WithdrawalEntity)

    @Update
    suspend fun updateWithdrawal(withdrawal: WithdrawalEntity)

    @Query("UPDATE withdrawals SET userName = :newName, accountName = :newName WHERE userId = :userId")
    suspend fun updateUserNameByUserId(userId: String, newName: String)
}
