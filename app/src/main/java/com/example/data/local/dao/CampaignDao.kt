package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.CampaignEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CampaignDao {
    @Query("SELECT * FROM campaigns ORDER BY createdAt DESC")
    fun getAllCampaigns(): Flow<List<CampaignEntity>>

    @Query("SELECT * FROM campaigns ORDER BY createdAt DESC")
    suspend fun getAllCampaignsSnapshot(): List<CampaignEntity>

    @Query("SELECT * FROM campaigns WHERE id = :campaignId LIMIT 1")
    suspend fun getCampaignById(campaignId: String): CampaignEntity?

    @Query("SELECT * FROM campaigns WHERE linkedTaskId = :taskId LIMIT 1")
    suspend fun getCampaignByLinkedTaskId(taskId: String): CampaignEntity?

    @Query("SELECT * FROM campaigns WHERE advertiserId = :advertiserId ORDER BY createdAt DESC")
    fun getCampaignsByAdvertiser(advertiserId: String): Flow<List<CampaignEntity>>

    @Query("SELECT * FROM campaigns WHERE advertiserId = :advertiserId ORDER BY createdAt DESC")
    suspend fun getCampaignsByAdvertiserSnapshot(advertiserId: String): List<CampaignEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCampaign(campaign: CampaignEntity)

    @Update
    suspend fun updateCampaign(campaign: CampaignEntity)

    @Query("UPDATE campaigns SET rewardPoolRemaining = rewardPoolRemaining - :amount, rewardPoolSpent = rewardPoolSpent + :amount, completedSlots = completedSlots + 1, updatedAt = :updatedAt WHERE id = :campaignId AND fundingVerified = 1 AND rewardPoolRemaining >= :amount AND completedSlots < targetSlots")
    suspend fun deductCampaignReward(campaignId: String, amount: Double, updatedAt: Long = System.currentTimeMillis()): Int

    @Query("UPDATE campaigns SET status = 'COMPLETED', updatedAt = :updatedAt WHERE id = :campaignId AND completedSlots >= targetSlots AND status = 'ACTIVE'")
    suspend fun markCampaignCompletedIfFull(campaignId: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE campaigns SET status = :status, moderationNotes = :notes, updatedAt = :updatedAt WHERE id = :campaignId")
    suspend fun updateCampaignStatus(campaignId: String, status: String, notes: String, updatedAt: Long = System.currentTimeMillis())
}
