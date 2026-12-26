package com.personalvault.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.personalvault.data.local.entity.TaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Delete
    suspend fun deleteTask(task: TaskEntity)

    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, dueDate ASC, priority DESC, createdAt DESC")
    fun getSingleTasksFlow(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskByIdDirect(id: Long): TaskEntity?

    @Query("SELECT * FROM tasks WHERE reminderEnabled = 1 AND isCompleted = 0")
    suspend fun getTasksWithReminders(): List<TaskEntity>

    @Query("UPDATE tasks SET isCompleted = :completed, completedDateTimestamp = :completedDateTimestamp WHERE id = :taskId")
    suspend fun setTaskCompleted(taskId: Long, completed: Boolean, completedDateTimestamp: Long? = null)

    @Query("SELECT COUNT(*) FROM tasks WHERE category = :categoryName")
    suspend fun getTaskCountForCategory(categoryName: String): Int

    @Query("SELECT COUNT(*) FROM tasks WHERE category = :categoryName")
    fun getTaskCountForCategoryFlow(categoryName: String): Flow<Int>

    @Query("UPDATE tasks SET category = :newCategory WHERE category = :oldCategory")
    suspend fun reassignTasksCategory(oldCategory: String, newCategory: String)
}

