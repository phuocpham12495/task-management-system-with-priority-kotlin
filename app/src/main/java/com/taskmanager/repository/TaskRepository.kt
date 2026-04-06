package com.taskmanager.repository

import androidx.lifecycle.LiveData
import com.taskmanager.database.TaskDao
import com.taskmanager.model.Task
import java.time.LocalDateTime

/**
 * Repository lớp trung gian giữa ViewModel và Database.
 * Pattern này không có trong Java Desktop (DAO gọi trực tiếp từ UI).
 *
 * Lợi ích:
 * - Tách biệt logic truy cập data khỏi UI
 * - Dễ dàng thêm nguồn data khác (API, cache) sau này
 * - Tất cả database operations chạy trên background thread (coroutines)
 */
class TaskRepository(private val taskDao: TaskDao) {

    /**
     * LiveData danh sách tasks với filter/sort.
     * UI tự động cập nhật khi data thay đổi — không cần gọi loadTasks() thủ công
     * như trong Java Desktop (MainFrame.loadTasks()).
     */
    fun getFilteredTasks(
        priority: String?,
        status: String?,
        sortBy: String?,
        sortOrder: String?
    ): LiveData<List<Task>> {
        return taskDao.getFilteredTasksLive(priority, status, sortBy, sortOrder)
    }

    /**
     * Lấy tất cả tasks (không filter).
     */
    fun getAllTasks(): LiveData<List<Task>> = taskDao.getAllTasksLive()

    /**
     * Tạo mới task.
     * Tương ứng taskDAO.createTask() trong Java Desktop.
     */
    suspend fun createTask(task: Task): Long {
        val now = LocalDateTime.now().toString()
        val newTask = task.copy(createdAt = now, updatedAt = now)
        return taskDao.insertTask(newTask)
    }

    /**
     * Cập nhật task.
     * Tương ứng taskDAO.updateTask() trong Java Desktop.
     */
    suspend fun updateTask(task: Task) {
        val updatedTask = task.copy(updatedAt = LocalDateTime.now().toString())
        taskDao.updateTask(updatedTask)
    }

    /**
     * Xóa task theo ID.
     * Tương ứng taskDAO.deleteTask() trong Java Desktop.
     */
    suspend fun deleteTask(id: Int) {
        taskDao.deleteTaskById(id)
    }

    /**
     * Toggle trạng thái hoàn thành.
     * Tương ứng onToggleComplete() trong MainFrame.java.
     */
    suspend fun toggleComplete(task: Task) {
        val updatedTask = if (task.isCompleted) {
            task.copy(completedAt = null, updatedAt = LocalDateTime.now().toString())
        } else {
            task.copy(
                completedAt = LocalDateTime.now().toString(),
                updatedAt = LocalDateTime.now().toString()
            )
        }
        taskDao.updateTask(updatedTask)
    }
}
