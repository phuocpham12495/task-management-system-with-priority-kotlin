package com.taskmanager.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable
import java.time.LocalDateTime

/**
 * Data class đại diện cho một nhiệm vụ (Task).
 * Được ánh xạ vào bảng 'tasks' trong Room database.
 *
 * Tương ứng với Task.java trong phiên bản Java Desktop.
 */
@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val title: String,
    val description: String? = null,
    val priority: String = PRIORITY_MEDIUM,

    // Lưu dưới dạng ISO string: "yyyy-MM-ddTHH:mm:ss"
    val dueDate: String? = null,
    val completedAt: String? = null,
    val createdAt: String = LocalDateTime.now().toString(),
    val updatedAt: String = LocalDateTime.now().toString()
) : Serializable {
    companion object {
        const val PRIORITY_LOW = "Low"
        const val PRIORITY_MEDIUM = "Medium"
        const val PRIORITY_HIGH = "High"
    }

    val isCompleted: Boolean
        get() = completedAt != null

    /**
     * Kiểm tra task có deadline trong vòng 24h hoặc đã quá hạn.
     * Tương ứng isUrgent() trong Task.java.
     */
    val isUrgent: Boolean
        get() {
            if (dueDate == null || isCompleted) return false
            return try {
                val due = LocalDateTime.parse(dueDate)
                val deadline24h = LocalDateTime.now().plusHours(24)
                due.isBefore(deadline24h)
            } catch (e: Exception) {
                false
            }
        }

    /**
     * Priority order cho việc sắp xếp: High=1, Medium=2, Low=3.
     */
    val priorityOrder: Int
        get() = when (priority) {
            PRIORITY_HIGH -> 1
            PRIORITY_MEDIUM -> 2
            PRIORITY_LOW -> 3
            else -> 2
        }
}
