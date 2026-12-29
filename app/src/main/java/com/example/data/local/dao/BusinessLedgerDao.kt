package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.BusinessLedgerEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BusinessLedgerDao {
    @Query("SELECT * FROM business_ledger ORDER BY timestamp DESC")
    fun getAllEntries(): Flow<List<BusinessLedgerEntity>>

    @Query("SELECT * FROM business_ledger ORDER BY timestamp DESC")
    suspend fun getAllEntriesSnapshot(): List<BusinessLedgerEntity>

    @Query("SELECT * FROM business_ledger WHERE category = :category ORDER BY timestamp DESC")
    suspend fun getEntriesByCategory(category: String): List<BusinessLedgerEntity>

    @Query("SELECT * FROM business_ledger WHERE referenceId = :referenceId LIMIT 1")
    suspend fun getEntryByReferenceId(referenceId: String): BusinessLedgerEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertEntry(entry: BusinessLedgerEntity)
}
