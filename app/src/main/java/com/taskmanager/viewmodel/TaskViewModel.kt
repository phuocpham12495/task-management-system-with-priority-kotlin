package com.taskmanager.viewmodel

import androidx.lifecycle.*
import com.taskmanager.model.Task
import com.taskmanager.repository.TaskRepository
import kotlinx.coroutines.launch

/**
 * ViewModel quản lý state và business logic của Task Manager.
 * Tương ứng với MainFrame.java trong Java Desktop (phần quản lý state).
 *
 * Khác biệt chính:
 * - Java Desktop: state lưu trực tiếp trong JFrame fields
 * - Android MVVM: state tập trung trong ViewModel, survive configuration changes (xoay màn hình)
 *
 * Filter state tương ứng với các biến trong MainFrame:
 *   currentPriority, currentStatus, currentSortBy, currentSortOrder
 */
class TaskViewModel(private val repository: TaskRepository) : ViewModel() {

    // === Filter/Sort State ===
    private val _filterPriority = MutableLiveData<String?>(null)
    private val _filterStatus = MutableLiveData<String?>(null)
    private val _sortBy = MutableLiveData<String?>(null)
    private val _sortOrder = MutableLiveData<String?>(null)

    // Exposed filter state cho UI binding
    val filterPriority: LiveData<String?> = _filterPriority
    val filterStatus: LiveData<String?> = _filterStatus
    val sortBy: LiveData<String?> = _sortBy
    val sortOrder: LiveData<String?> = _sortOrder

    /**
     * Kết hợp tất cả filter params thành 1 LiveData.
     * Khi bất kỳ filter nào thay đổi → tự động query lại database.
     * Tương ứng với việc gọi loadTasks() sau mỗi filter change trong MainFrame.java.
     */
    private val filterParams = MediatorLiveData<FilterParams>().apply {
        fun update() {
            value = FilterParams(
                priority = _filterPriority.value,
                status = _filterStatus.value,
                sortBy = _sortBy.value,
                sortOrder = _sortOrder.value
            )
        }
        addSource(_filterPriority) { update() }
        addSource(_filterStatus) { update() }
        addSource(_sortBy) { update() }
        addSource(_sortOrder) { update() }
        value = FilterParams()
    }

    /**
     * Danh sách tasks được lọc/sắp xếp — cập nhật tự động.
     * switchMap: khi filterParams thay đổi, tự động subscribe vào LiveData mới từ DB.
     */
    val tasks: LiveData<List<Task>> = filterParams.switchMap { params ->
        repository.getFilteredTasks(
            params.priority,
            params.status,
            params.sortBy,
            params.sortOrder
        )
    }

    // === Actions (tương ứng Event Handlers trong MainFrame.java) ===

    /**
     * Tạo task mới. Tương ứng taskDAO.createTask() được gọi trong showTaskForm().
     */
    fun createTask(task: Task) = viewModelScope.launch {
        repository.createTask(task)
    }

    /**
     * Cập nhật task. Tương ứng taskDAO.updateTask() trong showTaskForm().
     */
    fun updateTask(task: Task) = viewModelScope.launch {
        repository.updateTask(task)
    }

    /**
     * Xóa task. Tương ứng onDeleteTask() trong MainFrame.java.
     */
    fun deleteTask(id: Int) = viewModelScope.launch {
        repository.deleteTask(id)
    }

    /**
     * Toggle complete. Tương ứng onToggleComplete() trong MainFrame.java.
     */
    fun toggleComplete(task: Task) = viewModelScope.launch {
        repository.toggleComplete(task)
    }

    // === Filter/Sort Actions ===

    /**
     * Cập nhật filter. Tương ứng onFilterChanged() trong MainFrame.java.
     */
    fun setFilter(priority: String?, status: String?, sortBy: String?, sortOrder: String?) {
        _filterPriority.value = priority?.takeIf { it.isNotEmpty() }
        _filterStatus.value = status?.takeIf { it.isNotEmpty() }
        _sortBy.value = sortBy?.takeIf { it.isNotEmpty() }
        _sortOrder.value = sortOrder?.takeIf { it.isNotEmpty() }
    }

    /**
     * Xóa tất cả filter. Tương ứng onClearFilters() trong MainFrame.java.
     */
    fun clearFilters() {
        _filterPriority.value = null
        _filterStatus.value = null
        _sortBy.value = null
        _sortOrder.value = null
    }

    fun hasActiveFilters(): Boolean {
        return _filterPriority.value != null || _filterStatus.value != null ||
               _sortBy.value != null
    }

    // === Data class cho filter params ===
    data class FilterParams(
        val priority: String? = null,
        val status: String? = null,
        val sortBy: String? = null,
        val sortOrder: String? = null
    )
}
