# 06 — API Reference (Internal)
> Vai trò: Người Viết Kỹ Thuật

> **Lưu ý:** Đây là ứng dụng Android offline-first, không có REST API. Tài liệu này mô tả "API nội bộ" — các interface giữa các layer trong ứng dụng.

---

## TaskDao — Database Interface

### `getAllTasksLive(): LiveData<List<Task>>`
Trả về tất cả tasks, tự cập nhật khi data thay đổi.

**SQL tương đương:**
```sql
SELECT * FROM tasks ORDER BY createdAt DESC
```

**Return:** `LiveData<List<Task>>` — không bao giờ null, emit list rỗng khi không có task.

---

### `getFilteredTasksLive(priority, status, sortBy, sortOrder): LiveData<List<Task>>`

**Parameters:**

| Tham số | Kiểu | Mô tả | Giá trị hợp lệ |
|---|---|---|---|
| `priority` | `String?` | Lọc theo độ ưu tiên | `"Low"`, `"Medium"`, `"High"`, `null` (tất cả) |
| `status` | `String?` | Lọc theo trạng thái | `"completed"`, `"pending"`, `null` (tất cả) |
| `sortBy` | `String?` | Trường sắp xếp | `"priority"`, `"dueDate"`, `"createdAt"`, `null` (mặc định) |
| `sortOrder` | `String?` | Thứ tự sắp xếp | `"asc"`, `"desc"` |

**Logic sắp xếp theo priority:**
```sql
CASE priority WHEN 'High' THEN 1 WHEN 'Medium' THEN 2 WHEN 'Low' THEN 3 END
```

**Logic sắp xếp theo dueDate:**
```sql
IFNULL(dueDate, '9999-12-31')  -- Tasks không có deadline sắp xếp cuối
```

---

### `getTaskById(id: Int): Task?`

**Parameters:**
- `id: Int` — ID của task

**Return:** `Task?` — task tìm được, hoặc `null` nếu không tồn tại.

---

### `insertTask(task: Task): Long`

**Parameters:**
- `task: Task` — task cần thêm (id = 0 để auto-generate)

**Return:** `Long` — ID được sinh tự động của task vừa tạo.

**Conflict strategy:** `REPLACE` — nếu đã tồn tại ID, thay thế.

---

### `updateTask(task: Task)`

**Parameters:**
- `task: Task` — task cần cập nhật (phải có `id` hợp lệ)

**Throws:** Không throws, silent nếu ID không tồn tại.

---

### `deleteTaskById(id: Int)`

**Parameters:**
- `id: Int` — ID task cần xóa

---

## TaskRepository — Business Logic Interface

### `createTask(task: Task): Long`

**Mô tả:** Tạo task mới, tự động set `createdAt` và `updatedAt` = now.

```kotlin
// Signature
suspend fun createTask(task: Task): Long

// Ví dụ
val newTask = Task(
    title = "Hoàn thành báo cáo",
    priority = Task.PRIORITY_HIGH,
    dueDate = "2026-04-10T17:00:00"
)
val id = repository.createTask(newTask)
```

---

### `updateTask(task: Task)`

**Mô tả:** Cập nhật task, tự động set `updatedAt` = now.

```kotlin
suspend fun updateTask(task: Task)
```

---

### `deleteTask(id: Int)`

**Mô tả:** Xóa task theo ID.

```kotlin
suspend fun deleteTask(id: Int)
```

---

### `toggleComplete(task: Task)`

**Mô tả:** Đảo trạng thái hoàn thành.
- Nếu `completedAt == null` → set `completedAt = now`
- Nếu `completedAt != null` → set `completedAt = null`

```kotlin
suspend fun toggleComplete(task: Task)
```

---

### `getFilteredTasks(...): LiveData<List<Task>>`

Delegate trực tiếp xuống `TaskDao.getFilteredTasksLive()`.

---

## Task Data Class

```kotlin
data class Task(
    val id: Int = 0,                      // Auto-generated, 0 = chưa lưu
    val title: String,                     // Required, không rỗng
    val description: String? = null,       // Optional
    val priority: String = PRIORITY_MEDIUM, // "Low" | "Medium" | "High"
    val dueDate: String? = null,           // ISO: "yyyy-MM-ddTHH:mm:ss"
    val completedAt: String? = null,       // ISO: "yyyy-MM-ddTHH:mm:ss", null = chưa hoàn thành
    val createdAt: String,                 // ISO: tự set khi tạo
    val updatedAt: String                  // ISO: tự set khi update
)
```

**Computed Properties:**

| Property | Kiểu | Mô tả |
|---|---|---|
| `isCompleted` | `Boolean` | `completedAt != null` |
| `isUrgent` | `Boolean` | `dueDate` trong vòng 24h hoặc đã qua |
| `priorityOrder` | `Int` | High=1, Medium=2, Low=3 (dùng để sort) |

---

## TaskViewModel — State & Actions

### State (LiveData)

| Property | Kiểu | Mô tả |
|---|---|---|
| `tasks` | `LiveData<List<Task>>` | Danh sách tasks hiện tại (reactive) |
| `filterPriority` | `LiveData<String?>` | Filter priority hiện tại |
| `filterStatus` | `LiveData<String?>` | Filter status hiện tại |
| `sortBy` | `LiveData<String?>` | Sort field hiện tại |
| `sortOrder` | `LiveData<String?>` | Sort order hiện tại |

### Actions

```kotlin
fun createTask(task: Task)           // Tạo task mới
fun updateTask(task: Task)           // Cập nhật task
fun deleteTask(id: Int)              // Xóa task
fun toggleComplete(task: Task)       // Toggle hoàn thành
fun setFilter(priority, status, sortBy, sortOrder)  // Đặt filter
fun clearFilters()                   // Xóa tất cả filter
fun hasActiveFilters(): Boolean      // Kiểm tra có filter đang active
```

---

## AddEditTaskActivity — Result Contract

### Input (Intent Extras)

| Extra key | Kiểu | Khi nào có | Mô tả |
|---|---|---|---|
| `extra_task` | `Task (Serializable)` | Khi edit | Task đang chỉnh sửa |

### Output (Result Intent Extras — khi `RESULT_OK`)

| Extra key | Kiểu | Mô tả |
|---|---|---|
| `extra_task_id` | `Int` | ID (0 nếu task mới) |
| `extra_title` | `String` | Tiêu đề |
| `extra_description` | `String?` | Mô tả |
| `extra_priority` | `String` | "Low" / "Medium" / "High" |
| `extra_due_date` | `String?` | ISO datetime |
| `extra_completed_at` | `String?` | ISO datetime |
| `extra_created_at` | `String` | ISO datetime |

### Result Codes

| Code | Ý nghĩa |
|---|---|
| `RESULT_OK` | User đã save task |
| `RESULT_CANCELED` | User đã cancel |

---

## Mã Lỗi & Validation

| Trường | Rule | Thông báo lỗi |
|---|---|---|
| `title` | Không được rỗng | "Tiêu đề không được để trống" |
| `dueDate` | Format `yyyy-MM-ddTHH:mm` | "Định dạng không hợp lệ. Dùng yyyy-MM-ddTHH:mm" |
| `priority` | Phải là Low/Medium/High | Không thể sai (Spinner giới hạn) |
