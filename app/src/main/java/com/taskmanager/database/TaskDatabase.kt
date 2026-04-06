package com.taskmanager.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.taskmanager.model.Task

/**
 * Room Database singleton.
 * Tương ứng DatabaseManager.java trong phiên bản Java Desktop.
 *
 * Room thay thế hoàn toàn việc quản lý kết nối SQLite thủ công:
 * - Không cần DriverManager.getConnection()
 * - Không cần tự tạo schema bằng SQL string
 * - Tự động migration với exportSchema
 */
@Database(
    entities = [Task::class],
    version = 1,
    exportSchema = false
)
abstract class TaskDatabase : RoomDatabase() {

    abstract fun taskDao(): TaskDao

    companion object {
        @Volatile
        private var INSTANCE: TaskDatabase? = null

        /**
         * Singleton getInstance() — tương ứng DatabaseManager.getInstance() trong Java.
         */
        fun getDatabase(context: Context): TaskDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    TaskDatabase::class.java,
                    "task_manager_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
