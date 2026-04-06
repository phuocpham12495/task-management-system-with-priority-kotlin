package com.taskmanager.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.taskmanager.databinding.ActivityAddEditTaskBinding
import com.taskmanager.model.Task
import com.taskmanager.utils.DateUtils

/**
 * Activity cho tạo mới và chỉnh sửa task.
 * Tương ứng TaskFormDialog.java trong Java Desktop.
 *
 * Khác biệt:
 * - Java: JDialog modal popup
 * - Android: Activity riêng biệt (hoặc có thể dùng DialogFragment)
 * - Giao tiếp qua Intent extras thay vì dialog.getResult()
 */
class AddEditTaskActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddEditTaskBinding
    private var editingTask: Task? = null

    companion object {
        const val EXTRA_TASK = "extra_task"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_DESCRIPTION = "extra_description"
        const val EXTRA_PRIORITY = "extra_priority"
        const val EXTRA_DUE_DATE = "extra_due_date"
        const val EXTRA_COMPLETED_AT = "extra_completed_at"
        const val EXTRA_CREATED_AT = "extra_created_at"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddEditTaskBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Nhận task đang edit (nếu có)
        editingTask = intent.getSerializableExtra(EXTRA_TASK) as? Task

        setupToolbar()
        setupPrioritySpinner()
        setupForm()
        setupButtons()
    }

    private fun setupToolbar() {
        val isEditing = editingTask != null
        supportActionBar?.apply {
            title = if (isEditing) "Chỉnh sửa Task" else "Thêm Task mới"
            setDisplayHomeAsUpEnabled(true)
        }
        binding.tvFormTitle.text = if (isEditing) "✏  Chỉnh sửa Task" else "＋  Thêm Task mới"
    }

    private fun setupPrioritySpinner() {
        val priorities = arrayOf(Task.PRIORITY_LOW, Task.PRIORITY_MEDIUM, Task.PRIORITY_HIGH)
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, priorities)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerPriority.adapter = adapter
        // Mặc định Medium
        binding.spinnerPriority.setSelection(1)
    }

    /**
     * Điền dữ liệu vào form khi đang edit.
     * Tương ứng populateForm() trong TaskFormDialog.java.
     */
    private fun setupForm() {
        editingTask?.let { task ->
            binding.etTitle.setText(task.title)
            binding.etDescription.setText(task.description ?: "")

            // Set priority spinner
            val priorities = listOf(Task.PRIORITY_LOW, Task.PRIORITY_MEDIUM, Task.PRIORITY_HIGH)
            val idx = priorities.indexOf(task.priority)
            if (idx >= 0) binding.spinnerPriority.setSelection(idx)

            // Due date
            binding.etDueDate.setText(DateUtils.formatForInput(task.dueDate))
        }
    }

    private fun setupButtons() {
        binding.btnCancel.setOnClickListener { finish() }
        binding.btnSave.text = if (editingTask != null) "Cập nhật" else "Lưu Task"
        binding.btnSave.setOnClickListener { onSave() }
    }

    /**
     * Xử lý Save với validation.
     * Tương ứng onSave() trong TaskFormDialog.java.
     */
    private fun onSave() {
        val title = binding.etTitle.text.toString().trim()
        if (title.isEmpty()) {
            binding.etTitle.error = "Tiêu đề không được để trống"
            binding.etTitle.requestFocus()
            return
        }

        val description = binding.etDescription.text.toString().trim()
        val priority = binding.spinnerPriority.selectedItem.toString()
        val dueDateInput = binding.etDueDate.text.toString().trim()

        // Validate date format
        var dueDateIso: String? = null
        if (dueDateInput.isNotEmpty()) {
            dueDateIso = DateUtils.parseFromInput(dueDateInput)
            if (dueDateIso == null) {
                binding.etDueDate.error = "Định dạng không hợp lệ. Dùng yyyy-MM-ddTHH:mm"
                binding.etDueDate.requestFocus()
                return
            }
        }

        // Tạo Task object để trả về MainActivity
        val task = Task(
            id = editingTask?.id ?: 0,
            title = title,
            description = description.ifEmpty { null },
            priority = priority,
            dueDate = dueDateIso,
            completedAt = editingTask?.completedAt,
            createdAt = editingTask?.createdAt ?: DateUtils.nowIso()
        )

        // Trả kết quả về MainActivity qua Intent
        val resultIntent = Intent().apply {
            putExtra(EXTRA_TASK_ID, task.id)
            putExtra(EXTRA_TITLE, task.title)
            putExtra(EXTRA_DESCRIPTION, task.description)
            putExtra(EXTRA_PRIORITY, task.priority)
            putExtra(EXTRA_DUE_DATE, task.dueDate)
            putExtra(EXTRA_COMPLETED_AT, task.completedAt)
            putExtra(EXTRA_CREATED_AT, task.createdAt)
        }
        setResult(Activity.RESULT_OK, resultIntent)
        finish()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
