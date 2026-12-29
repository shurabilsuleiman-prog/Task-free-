package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.SupportTicketEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SupportTicketDao {
    @Query("SELECT * FROM support_tickets WHERE userId = :userId ORDER BY updatedAt DESC")
    fun getTicketsByUser(userId: String): Flow<List<SupportTicketEntity>>

    @Query("SELECT * FROM support_tickets ORDER BY updatedAt DESC")
    fun getAllTickets(): Flow<List<SupportTicketEntity>>

    @Query("SELECT * FROM support_tickets")
    suspend fun getAllTicketsSnapshot(): List<SupportTicketEntity>

    @Query("SELECT * FROM support_tickets WHERE id = :ticketId LIMIT 1")
    suspend fun getTicketById(ticketId: String): SupportTicketEntity?

    @Query("SELECT * FROM support_tickets WHERE id = :ticketId LIMIT 1")
    fun observeTicketById(ticketId: String): Flow<SupportTicketEntity?>

    @Query("SELECT COUNT(*) FROM support_tickets")
    fun getTotalTicketsCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM support_tickets WHERE status = 'OPEN' OR status = 'IN PROGRESS' OR status = 'WAITING FOR USER'")
    fun getOpenTicketsCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM support_tickets WHERE status = 'RESOLVED' OR status = 'CLOSED'")
    fun getResolvedTicketsCount(): Flow<Int>

    @Query("SELECT * FROM support_tickets WHERE status = :status ORDER BY updatedAt DESC")
    fun getTicketsByStatus(status: String): Flow<List<SupportTicketEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTicket(ticket: SupportTicketEntity)

    @Update
    suspend fun updateTicket(ticket: SupportTicketEntity)
}
