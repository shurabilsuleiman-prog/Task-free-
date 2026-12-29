package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.UserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeUserById(id: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE phone = :phone LIMIT 1")
    suspend fun getUserByPhone(phone: String): UserEntity?

    @Query("SELECT * FROM users WHERE referralCode = :code LIMIT 1")
    suspend fun getUserByReferralCode(code: String): UserEntity?

    @Query("SELECT * FROM users ORDER BY createdAt DESC")
    fun getAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users ORDER BY createdAt DESC")
    suspend fun getAllUsersSnapshot(): List<UserEntity>

    @Query("SELECT COUNT(*) FROM users")
    fun getTotalUsersCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM users WHERE status = 'ACTIVE'")
    fun getActiveUsersCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity)

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("UPDATE users SET status = :status, suspiciousReason = :reason WHERE id = :userId")
    suspend fun updateUserStatus(userId: String, status: String, reason: String?)

    @Query("UPDATE users SET fullName = :fullName, phone = :phone, role = :role, kycVerified = :kycVerified WHERE id = :userId")
    suspend fun updateProfileByAdmin(userId: String, fullName: String, phone: String, role: String, kycVerified: Boolean)

    @Query("UPDATE users SET kycVerified = :verified WHERE id = :userId")
    suspend fun updateKyc(userId: String, verified: Boolean)

    @Query("UPDATE users SET passwordHash = :hash, salt = :salt WHERE id = :userId")
    suspend fun updatePassword(userId: String, hash: String, salt: String)

    @Query("UPDATE users SET notifTasks = :tasks, notifWallet = :wallet, notifWithdrawal = :withdrawal, notifReferral = :referral, notifSupport = :support, notifSystem = :system WHERE id = :userId")
    suspend fun updateNotificationPreferences(
        userId: String,
        tasks: Boolean,
        wallet: Boolean,
        withdrawal: Boolean,
        referral: Boolean,
        support: Boolean,
        system: Boolean
    )

    @Query("UPDATE users SET deviceToken = :token WHERE id = :userId")
    suspend fun updateDeviceToken(userId: String, token: String?)

    @Query("DELETE FROM users WHERE id = :userId")
    suspend fun deleteUser(userId: String)
}
