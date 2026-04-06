package com.taskmanager.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.taskmanager.R
import com.taskmanager.database.TaskDatabase
import com.taskmanager.databinding.ActivityMainBinding
import com.taskmanager.model.Task
import com.taskmanager.repository.TaskRepository
import com.taskmanager.viewmodel.TaskViewModel
import com.taskmanager.viewmodel.TaskViewModelFactory

/**
 * Activity chính — entry point của ứng dụng Android.
 * Tương ứng MainFrame.java trong Java Desktop.
 *
 * Khác biệt kiến trúc:
 * - Java: MainFrame trực tiếp gọi TaskDAO
 * - Android MVVM: MainActivity chỉ quan sát LiveData từ ViewModel,
 *   không chứa business logic
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var viewModel: TaskViewModel
    private lateinit var taskAdapter: TaskAdapter

    // ActivityResult launcher thay thế startActivityForResult (deprecated)
    private val addEditLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data ?: return@registerForActivityResult
            handleTaskFormResult(data)
        }
    }

    // Task đang được edit (lưu để phân biệt create/update)
    private var editingTask: Task? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupViewModel()
        setupRecyclerView()
        setupFilterControls()
        setupButtons()
        observeTasks()
    }

    private fun setupViewModel() {
        val database = TaskDatabase.getDatabase(this)
        val repository = TaskRepository(database.taskDao())
        val factory = TaskViewModelFactory(repository)
        viewModel = ViewModelProvider(this, factory)[TaskViewModel::class.java]
    }

    private fun setupRecyclerView() {
        taskAdapter = TaskAdapter(
            onToggleComplete = { task -> viewModel.toggleComplete(task) },
            onEdit = { task -> openEditForm(task) },
            onDelete = { task -> confirmDelete(task) }
        )
        binding.recyclerTasks.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = taskAdapter
        }
    }

    /**
     * Thiết lập spinner filter/sort.
     * Tương ứng FilterSortPanel.java trong Java Desktop.
     */
    private fun setupFilterControls() {
        // Priority filter
        val priorities = arrayOf("Tất cả", Task.PRIORITY_HIGH, Task.PRIORITY_MEDIUM, Task.PRIORITY_LOW)
        binding.spinnerPriority.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, priorities)
            .also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }

        // Status filter
        val statuses = arrayOf("Tất cả", "Đang làm", "Hoàn thành")
        binding.spinnerStatus.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, statuses)
            .also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }

        // Sort by
        val sortOptions = arrayOf("Mặc định", "Ngày tạo", "Độ ưu tiên", "Hạn chót")
        binding.spinnerSortBy.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, sortOptions)
            .also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }

        // Sort order
        val sortOrders = arrayOf("Giảm dần", "Tăng dần")
        binding.spinnerSortOrder.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, sortOrders)
            .also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }

        // Listener — áp dụng filter khi spinner thay đổi
        val filterListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                applyFilters()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        binding.spinnerPriority.onItemSelectedListener = filterListener
        binding.spinnerStatus.onItemSelectedListener = filterListener
        binding.spinnerSortBy.onItemSelectedListener = filterListener
        binding.spinnerSortOrder.onItemSelectedListener = filterListener
    }

    private fun setupButtons() {
        // FAB thêm task mới — tương ứng addButton trong MainFrame.java
        binding.fabAddTask.setOnClickListener {
            editingTask = null
            val intent = Intent(this, AddEditTaskActivity::class.java)
            addEditLauncher.launch(intent)
        }

        // Xóa filter — tương ứng onClearFilters() trong MainFrame.java
        binding.btnClearFilters.setOnClickListener {
            viewModel.clearFilters()
            resetFilterUI()
        }
    }

    /**
     * Observe LiveData tasks và cập nhật UI.
     * Đây là điểm khác biệt lớn nhất với Java Desktop:
     * - Java: phải gọi loadTasks() thủ công sau mỗi thao tác
     * - Android: observe() tự động cập nhật khi data thay đổi
     */
    private fun observeTasks() {
        viewModel.tasks.observe(this) { tasks ->
            taskAdapter.submitList(tasks)

            // Hiện/ẩn empty state
            if (tasks.isEmpty()) {
                binding.layoutEmptyState.visibility = View.VISIBLE
                binding.recyclerTasks.visibility = View.GONE
            } else {
                binding.layoutEmptyState.visibility = View.GONE
                binding.recyclerTasks.visibility = View.VISIBLE
            }

            // Cập nhật counter
            binding.tvTaskCount.text = "${tasks.size} task${if (tasks.size != 1) "s" else ""}"
        }
    }

    /**
     * Áp dụng filter/sort từ spinners.
     * Tương ứng onFilterChanged() trong MainFrame.java.
     */
    private fun applyFilters() {
        val priority = when (binding.spinnerPriority.selectedItemPosition) {
            1 -> Task.PRIORITY_HIGH
            2 -> Task.PRIORITY_MEDIUM
            3 -> Task.PRIORITY_LOW
            else -> null
        }
        val status = when (binding.spinnerStatus.selectedItemPosition) {
            1 -> "pending"
            2 -> "completed"
            else -> null
        }
        val sortBy = when (binding.spinnerSortBy.selectedItemPosition) {
            1 -> "createdAt"
            2 -> "priority"
            3 -> "dueDate"
            else -> null
        }
        val sortOrder = if (binding.spinnerSortOrder.selectedItemPosition == 1) "asc" else "desc"

        viewModel.setFilter(priority, status, sortBy, sortOrder)
    }

    private fun resetFilterUI() {
        binding.spinnerPriority.setSelection(0)
        binding.spinnerStatus.setSelection(0)
        binding.spinnerSortBy.setSelection(0)
        binding.spinnerSortOrder.setSelection(0)
    }

    /**
     * Mở form chỉnh sửa task.
     * Tương ứng onEditTask() trong MainFrame.java.
     */
    private fun openEditForm(task: Task) {
        editingTask = task
        val intent = Intent(this, AddEditTaskActivity::class.java).apply {
            putExtra(AddEditTaskActivity.EXTRA_TASK, task)
        }
        addEditLauncher.launch(intent)
    }

    /**
     * Xác nhận và xóa task.
     * Tương ứng onDeleteTask() trong MainFrame.java (JOptionPane.showConfirmDialog).
     */
    private fun confirmDelete(task: Task) {
        AlertDialog.Builder(this)
            .setTitle("Xác nhận xóa")
            .setMessage("Bạn có chắc muốn xóa task \"${task.title}\"?")
            .setPositiveButton("Xóa") { _, _ -> viewModel.deleteTask(task.id) }
            .setNegativeButton("Hủy", null)
            .show()
    }

    /**
     * Xử lý kết quả từ AddEditTaskActivity.
     * Tương ứng với việc nhận result từ TaskFormDialog trong Java Desktop.
     */
    private fun handleTaskFormResult(data: Intent) {
        val task = Task(
            id = data.getIntExtra(AddEditTaskActivity.EXTRA_TASK_ID, 0),
            title = data.getStringExtra(AddEditTaskActivity.EXTRA_TITLE) ?: return,
            description = data.getStringExtra(AddEditTaskActivity.EXTRA_DESCRIPTION),
            priority = data.getStringExtra(AddEditTaskActivity.EXTRA_PRIORITY) ?: Task.PRIORITY_MEDIUM,
            dueDate = data.getStringExtra(AddEditTaskActivity.EXTRA_DUE_DATE),
            completedAt = data.getStringExtra(AddEditTaskActivity.EXTRA_COMPLETED_AT),
            createdAt = data.getStringExtra(AddEditTaskActivity.EXTRA_CREATED_AT) ?: com.taskmanager.utils.DateUtils.nowIso()
        )

        if (editingTask != null) {
            viewModel.updateTask(task)
        } else {
            viewModel.createTask(task)
        }
    }
}
