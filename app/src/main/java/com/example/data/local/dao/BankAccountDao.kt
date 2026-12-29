package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.BankAccountEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BankAccountDao {
    @Query("SELECT * FROM bank_accounts WHERE userId = :userId ORDER BY isDefault DESC, createdAt DESC")
    fun getBankAccountsByUser(userId: String): Flow<List<BankAccountEntity>>

    @Query("SELECT * FROM bank_accounts WHERE userId = :userId ORDER BY isDefault DESC, createdAt DESC")
    suspend fun getBankAccountsByUserSnapshot(userId: String): List<BankAccountEntity>

    @Query("SELECT * FROM bank_accounts WHERE id = :id LIMIT 1")
    suspend fun getBankAccountById(id: String): BankAccountEntity?

    @Query("SELECT * FROM bank_accounts WHERE userId = :userId AND bankCode = :bankCode AND accountNumber = :accountNumber LIMIT 1")
    suspend fun findDuplicateBankAccount(userId: String, bankCode: String, accountNumber: String): BankAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBankAccount(account: BankAccountEntity)

    @Update
    suspend fun updateBankAccount(account: BankAccountEntity)

    @Query("UPDATE bank_accounts SET isDefault = 0 WHERE userId = :userId")
    suspend fun clearDefaultForUser(userId: String)

    @Query("UPDATE bank_accounts SET isDefault = 1 WHERE id = :id AND userId = :userId")
    suspend fun markAsDefault(id: String, userId: String)

    @Query("UPDATE bank_accounts SET accountName = :newName WHERE userId = :userId")
    suspend fun updateAccountNameByUserId(userId: String, newName: String)

    @Query("DELETE FROM bank_accounts WHERE id = :id AND userId = :userId")
    suspend fun deleteBankAccount(id: String, userId: String)
}
