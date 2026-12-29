package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.AdvertiserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AdvertiserDao {
    @Query("SELECT * FROM advertisers ORDER BY createdAt DESC")
    fun getAllAdvertisers(): Flow<List<AdvertiserEntity>>

    @Query("SELECT * FROM advertisers ORDER BY createdAt DESC")
    suspend fun getAllAdvertisersSnapshot(): List<AdvertiserEntity>

    @Query("SELECT * FROM advertisers WHERE id = :advertiserId LIMIT 1")
    suspend fun getAdvertiserById(advertiserId: String): AdvertiserEntity?

    @Query("SELECT * FROM advertisers WHERE LOWER(contactEmail) = LOWER(:email) LIMIT 1")
    suspend fun getAdvertiserByEmail(email: String): AdvertiserEntity?

    @Query("SELECT * FROM advertisers WHERE ownerUserId = :userId LIMIT 1")
    suspend fun getAdvertiserByOwnerUserId(userId: String): AdvertiserEntity?

    @Query("SELECT * FROM advertisers WHERE ownerUserId = :userId LIMIT 1")
    fun observeAdvertiserByOwnerUserId(userId: String): Flow<AdvertiserEntity?>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAdvertiser(advertiser: AdvertiserEntity)

    @Update
    suspend fun updateAdvertiser(advertiser: AdvertiserEntity)

    @Query("UPDATE advertisers SET escrowBalance = escrowBalance + :amount, totalDeposited = totalDeposited + :amount, updatedAt = :updatedAt WHERE id = :advertiserId")
    suspend fun creditAdvertiserEscrow(advertiserId: String, amount: Double, updatedAt: Long = System.currentTimeMillis()): Int

    @Query("UPDATE advertisers SET escrowBalance = escrowBalance - :amount, totalSpentOnCampaigns = totalSpentOnCampaigns + :amount, updatedAt = :updatedAt WHERE id = :advertiserId AND escrowBalance >= :amount")
    suspend fun allocateEscrowToCampaign(advertiserId: String, amount: Double, updatedAt: Long = System.currentTimeMillis()): Int

    @Query("UPDATE advertisers SET escrowBalance = escrowBalance + :amount, totalSpentOnCampaigns = MAX(0.0, totalSpentOnCampaigns - :amount), updatedAt = :updatedAt WHERE id = :advertiserId")
    suspend fun refundUnspentCampaignToEscrow(advertiserId: String, amount: Double, updatedAt: Long = System.currentTimeMillis()): Int
}
