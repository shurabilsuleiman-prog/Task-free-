package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.TaskSubmissionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SubmissionDao {
    @Query("SELECT * FROM task_submissions WHERE userId = :userId ORDER BY startedAt DESC")
    fun getSubmissionsByUser(userId: String): Flow<List<TaskSubmissionEntity>>

    @Query("SELECT * FROM task_submissions WHERE userId = :userId ORDER BY startedAt DESC")
    suspend fun getSubmissionsByUserSnapshot(userId: String): List<TaskSubmissionEntity>

    @Query("SELECT * FROM task_submissions WHERE userId = :userId AND status = :status ORDER BY startedAt DESC")
    fun getSubmissionsByUserAndStatus(userId: String, status: String): Flow<List<TaskSubmissionEntity>>

    @Query("SELECT * FROM task_submissions WHERE taskId = :taskId ORDER BY startedAt DESC")
    fun getSubmissionsByTask(taskId: String): Flow<List<TaskSubmissionEntity>>

    @Query("SELECT * FROM task_submissions WHERE taskId = :taskId ORDER BY startedAt DESC")
    suspend fun getSubmissionsByTaskSnapshot(taskId: String): List<TaskSubmissionEntity>

    @Query("SELECT COUNT(*) FROM task_submissions WHERE taskId = :taskId")
    suspend fun countSubmissionsForTask(taskId: String): Int

    @Query("SELECT * FROM task_submissions WHERE id = :submissionId LIMIT 1")
    fun getSubmissionById(submissionId: String): Flow<TaskSubmissionEntity?>

    @Query("SELECT * FROM task_submissions WHERE id = :submissionId LIMIT 1")
    suspend fun getSubmissionByIdSync(submissionId: String): TaskSubmissionEntity?

    @Query("SELECT * FROM task_submissions WHERE taskId = :taskId AND userId = :userId ORDER BY startedAt DESC")
    suspend fun getSubmissionsForTaskAndUser(taskId: String, userId: String): List<TaskSubmissionEntity>

    @Query("SELECT * FROM task_submissions WHERE taskId = :taskId AND userId = :userId ORDER BY startedAt DESC LIMIT 1")
    suspend fun getSubmissionForTaskAndUser(taskId: String, userId: String): TaskSubmissionEntity?

    @Query("SELECT * FROM task_submissions WHERE taskId = :taskId AND userId = :userId AND LOWER(status) = 'approved' LIMIT 1")
    suspend fun getApprovedSubmissionForTaskAndUser(taskId: String, userId: String): TaskSubmissionEntity?

    @Query("SELECT * FROM task_submissions ORDER BY startedAt DESC")
    fun getAllSubmissions(): Flow<List<TaskSubmissionEntity>>

    @Query("SELECT * FROM task_submissions")
    suspend fun getAllSubmissionsSnapshot(): List<TaskSubmissionEntity>

    @Query("SELECT * FROM task_submissions WHERE status = 'Under Review' OR status = 'More Information Required' ORDER BY startedAt DESC")
    fun getPendingSubmissions(): Flow<List<TaskSubmissionEntity>>

    @Query("SELECT COUNT(*) FROM task_submissions WHERE status = 'Under Review' OR status = 'More Information Required'")
    fun getPendingSubmissionsCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM task_submissions WHERE status = 'Approved'")
    fun getApprovedSubmissionsCount(): Flow<Int>

    @Query("SELECT * FROM task_submissions WHERE fraudFlagged = 1 ORDER BY startedAt DESC")
    fun getFraudFlaggedSubmissions(): Flow<List<TaskSubmissionEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSubmission(submission: TaskSubmissionEntity)

    @Update
    suspend fun updateSubmission(submission: TaskSubmissionEntity)

    @Query("UPDATE task_submissions SET userFullName = :newName WHERE userId = :userId")
    suspend fun updateUserFullNameByUserId(userId: String, newName: String)

    @Query("DELETE FROM task_submissions WHERE id = :submissionId")
    suspend fun deleteSubmission(submissionId: String)
}
