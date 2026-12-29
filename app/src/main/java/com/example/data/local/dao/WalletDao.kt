package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.WalletEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WalletDao {
    @Query("SELECT * FROM wallets WHERE userId = :userId LIMIT 1")
    fun observeWalletByUserId(userId: String): Flow<WalletEntity?>

    @Query("SELECT * FROM wallets WHERE userId = :userId LIMIT 1")
    suspend fun getWalletByUserId(userId: String): WalletEntity?

    @Query("SELECT * FROM wallets")
    suspend fun getAllWalletsSnapshot(): List<WalletEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWallet(wallet: WalletEntity)

    @Update
    suspend fun updateWallet(wallet: WalletEntity)

    @Query("UPDATE wallets SET availableBalance = availableBalance + :amount, totalEarned = totalEarned + :amount, updatedAt = :updatedAt WHERE userId = :userId")
    suspend fun creditAvailableBalance(userId: String, amount: Double, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE wallets SET availableBalance = availableBalance - :amount, updatedAt = :updatedAt WHERE userId = :userId AND availableBalance >= :amount")
    suspend fun debitAvailableBalance(userId: String, amount: Double, updatedAt: Long = System.currentTimeMillis()): Int

    @Query("UPDATE wallets SET pendingBalance = pendingBalance + :amount, updatedAt = :updatedAt WHERE userId = :userId")
    suspend fun addPendingBalance(userId: String, amount: Double, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE wallets SET pendingBalance = MAX(0.0, pendingBalance - :amount), updatedAt = :updatedAt WHERE userId = :userId")
    suspend fun deductPendingBalance(userId: String, amount: Double, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE wallets SET totalWithdrawn = totalWithdrawn + :amount, updatedAt = :updatedAt WHERE userId = :userId")
    suspend fun incrementTotalWithdrawn(userId: String, amount: Double, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE wallets SET sandboxPendingBalance = sandboxPendingBalance + :amount, updatedAt = :updatedAt WHERE userId = :userId")
    suspend fun addSandboxPendingBalance(userId: String, amount: Double, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE wallets SET sandboxPendingBalance = MAX(0.0, sandboxPendingBalance - :amount), updatedAt = :updatedAt WHERE userId = :userId")
    suspend fun deductSandboxPendingBalance(userId: String, amount: Double, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE wallets SET sandboxAvailableBalance = sandboxAvailableBalance + :amount, sandboxTotalEarned = sandboxTotalEarned + :amount, updatedAt = :updatedAt WHERE userId = :userId")
    suspend fun creditSandboxAvailableBalance(userId: String, amount: Double, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE wallets SET sandboxAvailableBalance = sandboxAvailableBalance - :amount, updatedAt = :updatedAt WHERE userId = :userId AND sandboxAvailableBalance >= :amount")
    suspend fun debitSandboxAvailableBalance(userId: String, amount: Double, updatedAt: Long = System.currentTimeMillis()): Int

    @Query("UPDATE wallets SET sandboxTotalWithdrawn = sandboxTotalWithdrawn + :amount, updatedAt = :updatedAt WHERE userId = :userId")
    suspend fun incrementSandboxTotalWithdrawn(userId: String, amount: Double, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE wallets SET availableBalance = :newBalance, updatedAt = :updatedAt WHERE userId = :userId")
    suspend fun adjustAvailableBalance(userId: String, newBalance: Double, updatedAt: Long = System.currentTimeMillis())

    @Query("SELECT COALESCE(SUM(availableBalance), 0.0) FROM wallets")
    fun getTotalPlatformAvailableBalance(): Flow<Double>

    @Query("SELECT COALESCE(SUM(totalEarned), 0.0) FROM wallets")
    fun getTotalPlatformEarned(): Flow<Double>

    @Query("SELECT COALESCE(SUM(totalWithdrawn), 0.0) FROM wallets")
    fun getTotalPlatformWithdrawn(): Flow<Double>
}
