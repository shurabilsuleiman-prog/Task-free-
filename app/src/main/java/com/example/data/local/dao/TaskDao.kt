package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TaskWithSubmissions
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE LOWER(taskStatus) = 'active' ORDER BY createdAt DESC")
    fun getActiveTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY createdAt DESC")
    fun getAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks")
    suspend fun getAllTasksSnapshot(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    suspend fun getTaskById(taskId: String): TaskEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM tasks WHERE id = :taskId)")
    suspend fun taskExists(taskId: String): Boolean

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    fun observeTaskById(taskId: String): Flow<TaskEntity?>

    @Query("SELECT * FROM tasks WHERE category = :category AND LOWER(taskStatus) = 'active' ORDER BY createdAt DESC")
    fun getTasksByCategory(category: String): Flow<List<TaskEntity>>

    @Query("SELECT COUNT(*) FROM tasks")
    fun getTotalTasksCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM tasks WHERE LOWER(taskStatus) = 'active'")
    fun getActiveTasksCount(): Flow<Int>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    suspend fun getTaskWithSubmissions(taskId: String): TaskWithSubmissions?

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    fun observeTaskWithSubmissions(taskId: String): Flow<TaskWithSubmissions?>

    @Transaction
    @Query("SELECT * FROM tasks ORDER BY createdAt DESC")
    fun observeAllTasksWithSubmissions(): Flow<List<TaskWithSubmissions>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertNewTask(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<TaskEntity>)

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("UPDATE tasks SET taskStatus = :status, updatedAt = :updatedAt WHERE id = :taskId")
    suspend fun setTaskStatus(taskId: String, status: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE tasks SET completedSlots = completedSlots + 1, updatedAt = :updatedAt WHERE id = :taskId")
    suspend fun incrementCompletedSlots(taskId: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE tasks SET completedSlots = completedSlots + 1, updatedAt = :updatedAt WHERE id = :taskId AND completedSlots < totalSlots")
    suspend fun incrementCompletedSlotsIfAvailable(taskId: String, updatedAt: Long = System.currentTimeMillis()): Int

    @Query("UPDATE tasks SET taskStatus = 'Completed', updatedAt = :updatedAt WHERE id = :taskId AND completedSlots >= totalSlots AND LOWER(taskStatus) = 'active'")
    suspend fun markCompletedIfFull(taskId: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE tasks SET rewardBudgetRemaining = rewardBudgetRemaining - :amount, updatedAt = :updatedAt WHERE id = :taskId AND (rewardBudgetTotal <= 0.0 OR rewardBudgetRemaining >= :amount)")
    suspend fun deductTaskBudget(taskId: String, amount: Double, updatedAt: Long = System.currentTimeMillis()): Int

    @Query("UPDATE tasks SET rewardBudgetTotal = rewardBudgetTotal + :addedAmount, rewardBudgetRemaining = rewardBudgetRemaining + :addedAmount, updatedAt = :updatedAt WHERE id = :taskId")
    suspend fun topUpTaskBudget(taskId: String, addedAmount: Double, updatedAt: Long = System.currentTimeMillis()): Int

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTask(taskId: String)
}
