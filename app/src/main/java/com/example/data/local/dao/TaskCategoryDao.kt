package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.TaskCategoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskCategoryDao {
    @Query("SELECT * FROM task_categories WHERE status = 'ACTIVE' ORDER BY sortOrder ASC, name ASC")
    fun getActiveCategories(): Flow<List<TaskCategoryEntity>>

    @Query("SELECT * FROM task_categories ORDER BY sortOrder ASC, name ASC")
    fun getAllCategories(): Flow<List<TaskCategoryEntity>>

    @Query("SELECT * FROM task_categories WHERE id = :id LIMIT 1")
    suspend fun getCategoryById(id: String): TaskCategoryEntity?

    @Query("SELECT * FROM task_categories WHERE name = :name LIMIT 1")
    suspend fun getCategoryByName(name: String): TaskCategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: TaskCategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<TaskCategoryEntity>)

    @Update
    suspend fun updateCategory(category: TaskCategoryEntity)

    @Query("UPDATE task_categories SET status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setCategoryStatus(id: String, status: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM task_categories WHERE id = :id")
    suspend fun deleteCategory(id: String)
}
