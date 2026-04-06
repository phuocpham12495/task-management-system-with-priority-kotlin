# 08 — Hướng Dẫn Code
> Vai trò: Mentor Lập Trình Viên Cao Cấp

## Điểm Vào Ứng Dụng

```
AndroidManifest.xml
    └── <activity android:name=".ui.MainActivity"> + LAUNCHER intent-filter
            ↓
        MainActivity.onCreate()
            ├── setupViewModel()     ← Khởi tạo Room + ViewModel
            ├── setupRecyclerView()  ← Tạo adapter + layout manager
            ├── setupFilterControls() ← Spinners cho filter/sort
            ├── setupButtons()       ← FAB + Clear Filters
            └── observeTasks()       ← Subscribe LiveData
```

---

## Luồng Quản Lý State

```
User action (filter change)
    │
    ▼
MainActivity.applyFilters()
    │  gọi
    ▼
TaskViewModel.setFilter(priority, status, sortBy, sortOrder)
    │  update
    ▼
MutableLiveData _filterPriority, _filterStatus, _sortBy, _sortOrder
    │  trigger
    ▼
MediatorLiveData filterParams (kết hợp 4 LiveData thành 1)
    │  trigger switchMap
    ▼
TaskDao.getFilteredTasksLive(params...)  ← Room query mới
    │  emit
    ▼
LiveData<List<Task>> tasks
    │  observe (MainActivity)
    ▼
taskAdapter.submitList(tasks)  ← DiffUtil diff + animate
    │
    ▼
UI cập nhật (chỉ re-render items thay đổi)
```

**Khác biệt với Java Desktop:**
```java
// Java: thủ công, gọi lại mỗi lần
private void onFilterChanged(...) {
    this.currentPriority = priority;
    loadTasks(); // ← phải gọi tường minh
}

// Kotlin: tự động qua reactive chain
fun setFilter(...) {
    _filterPriority.value = priority
    // filterParams tự trigger → query mới → UI update
    // Không cần gọi "loadTasks()"
}
```

---

## Luồng Tạo Task Mới

```
User click FAB
    │
    ▼
MainActivity → launch AddEditTaskActivity (intent, no extras)
    │
    ▼
AddEditTaskActivity.onCreate()
    ├── editingTask = null (không có extra)
    └── setupForm() ← không populate (form rỗng)
    │
User nhập → Save
    │
    ▼
AddEditTaskActivity.onSave()
    ├── validate title (không rỗng)
    ├── validate dueDate format
    ├── tạo Task object
    ├── setResult(RESULT_OK, intent với extras)
    └── finish()
    │
    ▼
MainActivity.addEditLauncher result callback
    │
    ▼
handleTaskFormResult(data)
    ├── reconstruct Task từ extras
    └── editingTask == null → viewModel.createTask(task)
                                    │
                                    ▼
                            TaskRepository.createTask()
                                    │  set createdAt, updatedAt
                                    ▼
                            TaskDao.insertTask()  ← Room INSERT
                                    │
                                    ▼
                            Room notifies LiveData  ← Tự động!
                                    │
                                    ▼
                            UI update (task mới xuất hiện)
```

---

## Luồng Toggle Complete

```
User click "○" button trong TaskViewHolder
    │
    ▼
onToggleComplete(task) lambda
    │
    ▼
TaskViewModel.toggleComplete(task)
    │  viewModelScope.launch (IO thread)
    ▼
TaskRepository.toggleComplete(task)
    ├── if completed → copy(completedAt = null)
    └── else → copy(completedAt = now)
    │
    ▼
TaskDao.updateTask(updatedTask)  ← Room UPDATE
    │
    ▼
Room notifies LiveData → UI update tự động
    (task hiện strike-through title, opacity 0.6)
```

---

## Chiến Lược Fetch & Cache Data

### Pattern: Room là Single Source of Truth

```
┌─────────────────────────────────────┐
│              Room DB                 │
│  (Single Source of Truth)           │
└──────────────┬──────────────────────┘
               │ LiveData (push)
               ▼
┌─────────────────────────────────────┐
│           ViewModel                  │
│  (filter params → switchMap query)  │
└──────────────┬──────────────────────┘
               │ observe
               ▼
┌─────────────────────────────────────┐
│              UI                      │
│  (chỉ nhận data, không giữ state)  │
└─────────────────────────────────────┘
```

**Không có caching riêng** — Room + LiveData đủ cho offline app. Nếu cần network: Repository sẽ là nơi kết hợp local DB + remote API.

---

## Các Mẫu Thiết Kế Chính

### 1. Observer Pattern (LiveData)

```kotlin
// ViewModel expose LiveData
val tasks: LiveData<List<Task>> = filterParams.switchMap { params ->
    repository.getFilteredTasks(...)
}

// Activity observe — auto-update khi data thay đổi
viewModel.tasks.observe(this) { tasks ->
    taskAdapter.submitList(tasks)
}
```

**Lý do:** Tách UI khỏi data source. UI không biết data đến từ đâu — chỉ cần react.

### 2. Repository Pattern

```kotlin
// TaskRepository là facade cho TaskDao
class TaskRepository(private val taskDao: TaskDao) {
    suspend fun createTask(task: Task): Long {
        val withTimestamp = task.copy(createdAt = now, updatedAt = now)
        return taskDao.insertTask(withTimestamp)
    }
}
```

**Lý do:** Khi thêm API calls sau này, chỉ cần sửa Repository, không đụng ViewModel/UI.

### 3. Factory Method (ViewModelFactory)

```kotlin
class TaskViewModelFactory(private val repository: TaskRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return TaskViewModel(repository) as T
    }
}

// Sử dụng
val viewModel = ViewModelProvider(this, factory)[TaskViewModel::class.java]
```

**Lý do:** ViewModel có constructor tùy chỉnh — Android cần Factory để tạo.

### 4. DiffUtil (Efficient List Updates)

```kotlin
class TaskDiffCallback : DiffUtil.ItemCallback<Task>() {
    // Cùng item nếu cùng ID
    override fun areItemsTheSame(old: Task, new: Task) = old.id == new.id
    // Cùng content nếu data class equals() trả true
    override fun areContentsTheSame(old: Task, new: Task) = old == new
}
```

**Lý do:** Thay vì `notifyDataSetChanged()` (redraw toàn bộ), DiffUtil chỉ animate các items thực sự thay đổi.

### 5. MediatorLiveData (Combine Multiple Sources)

```kotlin
private val filterParams = MediatorLiveData<FilterParams>().apply {
    fun update() { value = FilterParams(_priority.value, _status.value, ...) }
    addSource(_filterPriority) { update() }  // Observe 4 sources
    addSource(_filterStatus) { update() }
    addSource(_sortBy) { update() }
    addSource(_sortOrder) { update() }
}
```

**Lý do:** Gom 4 filter LiveData thành 1 trigger duy nhất, tránh query 4 lần khi reset tất cả filters.

---

## Cây Component (Tương Ứng Java Desktop)

```
MainActivity (JFrame MainFrame)
├── AppBarLayout (JPanel headerPanel)
│   ├── Toolbar (JLabel "✦ Task Manager")
│   ├── tvTaskCount (JLabel subtitleLabel)
│   ├── btnClearFilters
│   └── HorizontalScrollView (FilterSortPanel)
│       ├── spinnerPriority
│       ├── spinnerStatus
│       ├── spinnerSortBy
│       └── spinnerSortOrder
│
├── RecyclerView (TaskListPanel + JScrollPane)
│   └── TaskViewHolder[] (TaskItemPanel)
│       ├── viewPriorityBorder (left border 4dp)
│       ├── btnToggle ("○" / "✓")
│       ├── tvTitle (strike-through nếu completed)
│       ├── tvDescription
│       ├── tvPriority (priority badge)
│       ├── tvDueDate (⏰ với urgent highlight)
│       ├── btnEdit (✎)
│       └── btnDelete (✕)
│
├── layoutEmptyState (createEmptyState())
│   ├── "📋" emoji
│   ├── "Chưa có task nào..."
│   └── subtitle
│
└── fabAddTask (addButton ExtendedFAB)
```
