package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.ReferralEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReferralDao {
    @Query("SELECT * FROM referrals WHERE referrerUserId = :userId ORDER BY createdAt DESC")
    fun getReferralsByReferrer(userId: String): Flow<List<ReferralEntity>>

    @Query("SELECT * FROM referrals ORDER BY createdAt DESC")
    fun getAllReferrals(): Flow<List<ReferralEntity>>

    @Query("SELECT COUNT(*) FROM referrals WHERE referrerUserId = :userId")
    fun getReferralCount(userId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM referrals WHERE referrerUserId = :userId AND (status = 'Rewarded' OR rewardStatus = 'Paid')")
    fun getSuccessfulReferralCount(userId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM referrals WHERE referrerUserId = :userId AND status = 'Pending'")
    fun getPendingReferralCount(userId: String): Flow<Int>

    @Query("SELECT COALESCE(SUM(rewardAmount), 0.0) FROM referrals WHERE referrerUserId = :userId AND (status = 'Rewarded' OR rewardStatus = 'Paid')")
    fun getTotalReferralEarnings(userId: String): Flow<Double>

    @Query("SELECT * FROM referrals WHERE referredUserId = :referredUserId LIMIT 1")
    suspend fun getReferralByReferredUser(referredUserId: String): ReferralEntity?

    @Query("SELECT * FROM referrals WHERE referrerUserId = :userId")
    suspend fun getReferralsByReferrerSnapshot(userId: String): List<ReferralEntity>

    @Query("SELECT * FROM referrals")
    suspend fun getAllReferralsSnapshot(): List<ReferralEntity>

    @Query("SELECT * FROM referrals WHERE referralCode = :code")
    fun getReferralsByCode(code: String): Flow<List<ReferralEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReferral(referral: ReferralEntity)

    @Update
    suspend fun updateReferral(referral: ReferralEntity)
}
