package com.taskmanager.database

import androidx.lifecycle.LiveData
import androidx.room.*
import com.taskmanager.model.Task

/**
 * Data Access Object cho bảng tasks.
 * Tương ứng TaskDAO.java trong phiên bản Java Desktop.
 *
 * Mapping từ Java DAO:
 *   getAllTasks()   → getFilteredTasks() / getAllTasksLive()
 *   getTaskById()  → getTaskById()
 *   createTask()   → insertTask()
 *   updateTask()   → updateTask()
 *   deleteTask()   → deleteTask()
 */
@Dao
interface TaskDao {

    /**
     * Lấy tất cả tasks, quan sát bằng LiveData.
     * Tự động cập nhật UI khi data thay đổi.
     */
    @Query("SELECT * FROM tasks ORDER BY createdAt DESC")
    fun getAllTasksLive(): LiveData<List<Task>>

    /**
     * Lấy tasks theo filter priority (không reactive).
     */
    @Query("SELECT * FROM tasks WHERE (:priority IS NULL OR priority = :priority) ORDER BY createdAt DESC")
    suspend fun getTasksByPriority(priority: String?): List<Task>

    /**
     * Lấy tasks theo status completed/pending.
     */
    @Query("""
        SELECT * FROM tasks
        WHERE (:status IS NULL OR
               (:status = 'completed' AND completedAt IS NOT NULL) OR
               (:status = 'pending' AND completedAt IS NULL))
        ORDER BY createdAt DESC
    """)
    suspend fun getTasksByStatus(status: String?): List<Task>

    /**
     * Lấy tất cả tasks với filter + sort đầy đủ.
     * Logic tương ứng getAllTasks() trong TaskDAO.java với SQL động.
     */
    @Query("""
        SELECT * FROM tasks
        WHERE (:priority IS NULL OR priority = :priority)
          AND (:status IS NULL OR
               (:status = 'completed' AND completedAt IS NOT NULL) OR
               (:status = 'pending' AND completedAt IS NULL))
        ORDER BY
          CASE WHEN :sortBy = 'priority' AND :sortOrder = 'asc'
               THEN CASE priority WHEN 'High' THEN 1 WHEN 'Medium' THEN 2 WHEN 'Low' THEN 3 END
          END ASC,
          CASE WHEN :sortBy = 'priority' AND :sortOrder = 'desc'
               THEN CASE priority WHEN 'High' THEN 1 WHEN 'Medium' THEN 2 WHEN 'Low' THEN 3 END
          END DESC,
          CASE WHEN :sortBy = 'dueDate' AND :sortOrder = 'asc'
               THEN IFNULL(dueDate, '9999-12-31') END ASC,
          CASE WHEN :sortBy = 'dueDate' AND :sortOrder = 'desc'
               THEN IFNULL(dueDate, '9999-12-31') END DESC,
          CASE WHEN :sortBy = 'createdAt' AND :sortOrder = 'asc' THEN createdAt END ASC,
          CASE WHEN :sortBy = 'createdAt' AND :sortOrder = 'desc' THEN createdAt END DESC,
          createdAt DESC
    """)
    fun getFilteredTasksLive(
        priority: String?,
        status: String?,
        sortBy: String?,
        sortOrder: String?
    ): LiveData<List<Task>>

    /**
     * Lấy 1 task theo ID.
     */
    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskById(id: Int): Task?

    /**
     * Tạo mới task. Trả về ID được sinh tự động.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: Task): Long

    /**
     * Cập nhật task hiện có.
     */
    @Update
    suspend fun updateTask(task: Task)

    /**
     * Xóa task.
     */
    @Delete
    suspend fun deleteTask(task: Task)

    /**
     * Xóa task theo ID.
     */
    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Int)
}
